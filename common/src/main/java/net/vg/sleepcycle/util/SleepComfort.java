package net.vg.sleepcycle.util;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CampfireBlock;
import net.vg.sleepcycle.config.ModConfigs;
import net.vg.sleepcycle.effect.ModEffects;

/** Camp sleeps (a lit campfire close by) and the phantom timer while Well Rested or Tired. */
public final class SleepComfort {
    private SleepComfort() {}

    public static final int CAMPFIRE_RANGE = 5;

    /** A lit campfire (or soul campfire) within 5 blocks. */
    public static boolean nearLitCampfire(Level level, BlockPos center) {
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-CAMPFIRE_RANGE, -2, -CAMPFIRE_RANGE),
                center.offset(CAMPFIRE_RANGE, 2, CAMPFIRE_RANGE))) {
            if (pos.distSqr(center) <= CAMPFIRE_RANGE * CAMPFIRE_RANGE && CampfireBlock.isLitCampfire(level.getBlockState(pos))) {
                return true;
            }
        }
        return false;
    }

    /** Where snow falls instead of rain: snowy biomes and high mountains. */
    public static boolean cold(Level level, BlockPos pos) {
        //? if >=26.1 {
        return level.getBiome(pos).value().coldEnoughToSnow(pos, level.getSeaLevel());
        //? } else {
        /*return level.getBiome(pos).value().coldEnoughToSnow(pos);
        *///? }
    }

    /**
     * Server player tick: Well Rested keeps vanilla's time-since-rest counter at 0 (no phantoms
     * while it lasts), Tired makes it climb twice as fast.
     */
    public static void tickPhantomTimer(ServerPlayer player) {
        if (!ModConfigs.PHANTOM_TIE_IN || player.isSleeping()) return;
        // Oversleeping gives both effects; Tired wins.
        if (player.hasEffect(ModEffects.getTiredHolder())) {
            player.awardStat(Stats.TIME_SINCE_REST, 1);
        } else if (player.hasEffect(ModEffects.getWellRestedHolder())) {
            player.resetStat(Stats.CUSTOM.get(Stats.TIME_SINCE_REST));
        }
    }
}
