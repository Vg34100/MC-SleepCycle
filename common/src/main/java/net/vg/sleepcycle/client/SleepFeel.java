package net.vg.sleepcycle.client;

import dev.architectury.event.events.client.ClientTickEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.vg.sleepcycle.effect.ModEffects;
import net.vg.sleepcycle.sounds.ModSounds;
import net.vg.sleepcycle.config.ModConfigs;

/**
 * Client-only sleep ambience: night sounds that fade out as the night fast-forwards,
 * a bird chorus on waking in the morning, and the odd yawn while Tired.
 */
public final class SleepFeel {
    private static final RandomSource RANDOM = RandomSource.create();
    private static long lastTime = -1;
    private static double rate = 1;
    private static float ambience;
    private static int ambienceCooldown;
    private static boolean wasSleeping;
    private static int chorusLeft;
    private static int chorusDelay;
    private static int yawnCooldown = 400;
    /** Vignette strength held while Tired (vanilla eases it between 0 in daylight and 1 in the dark). */
    private static final float TIRED_VIGNETTE = 0.5F;

    private SleepFeel() {}

    public static void init() {
        ClientTickEvent.CLIENT_POST.register(SleepFeel::tick);
    }

    /** The Z particle uses vanilla's heart particle behaviour with its own sprite. Call early on the client. */
    public static void registerParticles() {
        dev.architectury.registry.client.particle.ParticleProviderRegistry.register(
                net.vg.sleepcycle.particle.ModParticles.SLEEP_Z, sprites -> new net.minecraft.client.particle.HeartParticle.Provider(sprites));
    }

    private static void tick(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) {
            lastTime = -1;
            ambience = 0;
            wasSleeping = false;
            chorusLeft = 0;
            return;
        }
        if (mc.isPaused()) return;

        long time = dayTime(mc.level);
        long delta = lastTime < 0 ? 1 : time - lastTime;
        lastTime = time;
        if (delta < 0 || delta > 2000) delta = 1;
        rate = rate * 0.9D + delta * 0.1D;
        long timeOfDay = Math.floorMod(time, 24000L);
        boolean sleeping = player.isSleeping();

        // Night ambience: only while time is being fast-forwarded in bed, quieter as dawn nears.
        float target = sleeping && rate > 3.0D ? nightLevel(timeOfDay) : 0.0F;
        ambience += (target - ambience) * (target > ambience ? 0.04F : 0.08F);
        if (ambience > 0.03F && --ambienceCooldown <= 0) {
            play(mc, player, nightSound(), 0.15F * ambience, nightPitch());
            ambienceCooldown = 12 + RANDOM.nextInt(14);
        }

        // Bird chorus when getting up in the morning.
        if (wasSleeping && !sleeping && (timeOfDay >= 23000 || timeOfDay < 6000)) {
            chorusLeft = 5 + RANDOM.nextInt(3);
            chorusDelay = 12;
        }
        if (chorusLeft > 0 && --chorusDelay <= 0) {
            play(mc, player, ModSounds.DAWN_CHORUS.get(), 0.45F, 1.25F + RANDOM.nextFloat() * 0.5F);
            chorusLeft--;
            chorusDelay = 5 + RANDOM.nextInt(12);
        }
        wasSleeping = sleeping;

        // A small Z now and then above sleeping players and villagers.
        if (ModConfigs.SLEEP_PARTICLES) {
            for (net.minecraft.world.entity.Entity entity : mc.level.entitiesForRendering()) {
                if (!(entity instanceof net.minecraft.world.entity.LivingEntity living) || !living.isSleeping()) continue;
                if (living == player && mc.options.getCameraType().isFirstPerson()) continue;
                if (living.distanceToSqr(player) > 32 * 32 || RANDOM.nextInt(60) != 0) continue;
                net.minecraft.world.phys.Vec3 head = living.getSleepingPos()
                        .map(pos -> new net.minecraft.world.phys.Vec3(pos.getX() + 0.5D, pos.getY() + 0.6D, pos.getZ() + 0.5D))
                        .orElse(living.position().add(0.0D, 0.6D, 0.0D));
                mc.level.addParticle(net.vg.sleepcycle.particle.ModParticles.SLEEP_Z.get(),
                        head.x + (RANDOM.nextDouble() - 0.5D) * 0.3D, head.y, head.z + (RANDOM.nextDouble() - 0.5D) * 0.3D, 0.0D, 0.0D, 0.0D);
            }
        }

        // Tired: vanilla's own screen-edge vignette, held a little darker.
        if (ModConfigs.TIRED_CUE && player.hasEffect(ModEffects.getTiredHolder())) {
            //? if >=26.2 {
            /*mc.gui.hud.vignetteBrightness = Math.max(mc.gui.hud.vignetteBrightness, TIRED_VIGNETTE);
            *///? } else {
            mc.gui.vignetteBrightness = Math.max(mc.gui.vignetteBrightness, TIRED_VIGNETTE);
            //? }
        }

        // The odd yawn while Tired and awake.
        if (!sleeping && player.hasEffect(ModEffects.getTiredHolder())) {
            if (--yawnCooldown <= 0) {
                play(mc, player, ModSounds.YAWN.get(), 1.0F, 0.92F + RANDOM.nextFloat() * 0.16F);
                yawnCooldown = 900 + RANDOM.nextInt(900);
            }
        } else if (yawnCooldown < 200) {
            yawnCooldown = 200;
        }
    }

    /** 1 from dusk to midnight, fading to 0 by dawn (23500). */
    private static float nightLevel(long timeOfDay) {
        if (timeOfDay >= 12500 && timeOfDay < 18000) return 1.0F;
        if (timeOfDay >= 18000 && timeOfDay < 23500) return 1.0F - (timeOfDay - 18000) / 5500.0F;
        return 0.0F;
    }

    private static SoundEvent nightSound() {
        return ModSounds.NIGHT_AMBIENCE.get();
    }

    private static float nightPitch() {
        return 0.9F + RANDOM.nextFloat() * 0.2F;
    }

    private static void play(Minecraft mc, LocalPlayer player, SoundEvent sound, float volume, float pitch) {
        mc.level.playLocalSound(player.getX(), player.getEyeY(), player.getZ(), sound, SoundSource.AMBIENT, volume, pitch, false);
    }

    private static long dayTime(Level level) {
        //? if >=26.1 {
        var clock = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.WORLD_CLOCK)
                .getOrThrow(net.minecraft.world.clock.WorldClocks.OVERWORLD);
        //? if >=26.3 {
        /*return level.clockManager().getInstance(clock).totalTicks();
        *///? } else {
        return level.clockManager().getTotalTicks(clock);
        //? }
        //? } else {
        /*return level.getDayTime();
        *///? }
    }
}
