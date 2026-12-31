package net.vg.sleepcycle.sounds;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;

/** Server-side sounds that everyone nearby hears. Own events that re-pitch vanilla sounds (sounds.json). */
public final class SleepSounds {
    private SleepSounds() {}

    /** Cloth rustle of a sleeping bag: lying down (pitch 1) or getting up (a bit higher). */
    public static void bagRustle(Level level, BlockPos pos, float pitch) {
        double x = pos.getX() + 0.5D, y = pos.getY() + 0.2D, z = pos.getZ() + 0.5D;
        level.playSound(null, x, y, z, ModSounds.BAG_RUSTLE.get(), SoundSource.BLOCKS, 1.0F, pitch);
    }

    /** Soft chime and a few sparkles when Well Rested is applied. */
    public static void restedChime(ServerPlayer player) {
        ServerLevel level = (ServerLevel) player.level();
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                ModSounds.RESTED_CHIME.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, player.getX(), player.getY() + 0.6D, player.getZ(),
                8, 0.5D, 0.3D, 0.5D, 0.0D);
    }

    /** A slow snore, now and then, from a player who has slept past the Tired mark. */
    public static void snore(ServerPlayer player) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                ModSounds.SNORE.get(), SoundSource.PLAYERS, 1.0F, 0.9F + player.getRandom().nextFloat() * 0.2F);
    }

    /** A slow, low exhale when Tired is applied. */
    public static void tiredSigh(ServerPlayer player) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                ModSounds.SIGH.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
    }
}
