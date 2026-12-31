package net.vg.sleepcycle.advancement;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.vg.sleepcycle.util.ModIds;

/**
 * "Camp Out": sleep in a sleeping bag in 5 different biomes. Each biome is remembered as a
 * criterion of the hidden sleepcycle:camp_biomes advancement, so vanilla saves the progress.
 */
public final class CampAdvancement {
    private CampAdvancement() {}

    public static final int BIOMES_NEEDED = 5;

    public static void bagSleep(ServerPlayer player, ServerLevel level, BlockPos pos) {
        String biome = level.getBiome(pos).unwrapKey().map(key -> {
            //? if >=26.1 {
            return key.identifier().toString();
            //? } else {
            /*return key.location().toString();
            *///? }
        }).orElse(null);
        if (biome == null) return;
        MinecraftServer server = level.getServer();
        var biomes = advancement(server, ModIds.id("camp_biomes"));
        var campOut = advancement(server, ModIds.id("camp_out"));
        if (biomes == null || campOut == null) return;
        var advancements = player.getAdvancements();
        advancements.award(biomes, biome); // biomes without a criterion (modded ones) are ignored
        int count = 0;
        for (String ignored : advancements.getOrStartProgress(biomes).getCompletedCriteria()) count++;
        if (count >= BIOMES_NEEDED) advancements.award(campOut, "camped");
    }

    //? if >=1.21 {
    private static net.minecraft.advancements.AdvancementHolder advancement(MinecraftServer server, Identifier id) {
        return server.getAdvancements().get(id);
    }
    //? } else {
    /*private static net.minecraft.advancements.Advancement advancement(MinecraftServer server, Identifier id) {
        return server.getAdvancements().getAdvancement(id);
    }
    *///? }
}
