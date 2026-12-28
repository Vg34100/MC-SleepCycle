package net.vg.sleepcycle.sounds;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;

/** Server-side sounds that everyone nearby hears. Vanilla sound events only. */
public final class SleepSounds {
    private SleepSounds() {}

    /** Cloth rustle of a sleeping bag: lying down (pitch 1) or getting up (a bit higher). */
    public static void bagRustle(Level level, BlockPos pos, float pitch) {
        double x = pos.getX() + 0.5D, y = pos.getY() + 0.2D, z = pos.getZ() + 0.5D;
        level.playSound(null, x, y, z, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.8F, 0.85F * pitch);
        level.playSound(null, x, y, z, SoundEvents.WOOL_STEP, SoundSource.BLOCKS, 0.6F, 0.7F * pitch);
    }

    /** Soft chime and a few sparkles when Well Rested is applied. */
    public static void restedChime(ServerPlayer player) {
        ServerLevel level = (ServerLevel) player.level();
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.2F);
        level.sendParticles(ParticleTypes.HAPPY_VILLAGER, player.getX(), player.getY() + 0.6D, player.getZ(),
                8, 0.5D, 0.3D, 0.5D, 0.0D);
    }

    /** A slow, low exhale when Tired is applied. */
    public static void tiredSigh(ServerPlayer player) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_BREATH, SoundSource.PLAYERS, 0.7F, 0.55F);
    }
}
