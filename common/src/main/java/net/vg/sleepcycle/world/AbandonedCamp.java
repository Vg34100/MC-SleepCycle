package net.vg.sleepcycle.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.vg.sleepcycle.block.SleepingBagBlock;
import net.vg.sleepcycle.config.ModConfigs;
import net.vg.sleepcycle.item.BagLootAndTrades;
import net.vg.sleepcycle.item.ModItems;

import java.util.Set;

/**
 * Prototype: a small abandoned camp in taiga, snowy plains and badlands. A burnt-out campfire on
 * a patch of coarse dirt, a rolled-out sleeping bag, a log to sit on and a barrel with
 * sleepcycle:chests/abandoned_camp loot. Vanilla blocks only, placed during chunk decoration and
 * always inside the chunk being decorated.
 */
public final class AbandonedCamp {
    private AbandonedCamp() {}

    /** About one camp per this many chunks of a matching biome. */
    public static final int RARITY = 120;

    private static final Set<String> BIOMES = Set.of(
            "minecraft:taiga", "minecraft:snowy_taiga", "minecraft:old_growth_pine_taiga", "minecraft:old_growth_spruce_taiga",
            "minecraft:snowy_plains", "minecraft:badlands", "minecraft:wooded_badlands", "minecraft:eroded_badlands");
    private static final DyeColor[] COLORS = {DyeColor.BROWN, DyeColor.GREEN, DyeColor.GRAY, DyeColor.LIGHT_GRAY, DyeColor.RED};

    /** Called after vanilla decorated a chunk. */
    public static void decorate(WorldGenLevel level, ChunkAccess chunk) {
        if (!ModConfigs.ABANDONED_CAMPS || level.getLevel().dimension() != Level.OVERWORLD) return;
        int cx = chunk.getPos().getMinBlockX(), cz = chunk.getPos().getMinBlockZ();
        RandomSource random = RandomSource.create(level.getSeed() ^ (cx * 341873128712L + cz * 132897987541L) ^ 0x5EEDCA4FL);
        if (random.nextInt(RARITY) != 0) return;
        int x = cx + 5 + random.nextInt(6), z = cz + 5 + random.nextInt(6);
        BlockPos center = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
        if (!BIOMES.contains(biomeId(level, center))) return;
        place(level, center, random);
    }

    private static String biomeId(WorldGenLevel level, BlockPos pos) {
        return level.getBiome(pos).unwrapKey().map(key -> {
            //? if >=26.1 {
            return key.identifier().toString();
            //? } else {
            /*return key.location().toString();
            *///? }
        }).orElse("");
    }

    /** Places a camp with its campfire at {@code center} (the air block above the ground). False if the spot is unsuitable. */
    public static boolean place(WorldGenLevel level, BlockPos center, RandomSource random) {
        // Dry, fairly flat natural ground in a 5x5 area.
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                BlockPos ground = center.offset(dx, -1, dz);
                BlockState below = level.getBlockState(ground);
                if (!level.getFluidState(ground).isEmpty() || !level.getFluidState(ground.above()).isEmpty()) return reject("water at " + ground);
                if (!natural(below)) return reject("not natural ground at " + ground + ": " + below);
                if (!replaceable(level.getBlockState(ground.above()))) return reject("blocked at " + ground.above() + ": " + level.getBlockState(ground.above()));
                if (!solid(level, ground.below())) return reject("hollow under " + ground);
            }
        }
        Direction facing = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        Direction side = facing.getClockWise();

        // Ash: coarse dirt (or packed snow in the snow) around the old fire.
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if ((dx != 0 || dz != 0) && random.nextInt(3) == 0) continue;
                BlockPos ground = center.offset(dx, -1, dz);
                BlockState was = level.getBlockState(ground);
                if (was.is(Blocks.GRASS_BLOCK) || was.is(Blocks.DIRT) || was.is(Blocks.PODZOL) || was.is(Blocks.SNOW_BLOCK) || was.is(BlockTags.DIRT)) {
                    set(level, ground, Blocks.COARSE_DIRT.defaultBlockState());
                }
                set(level, ground.above(), Blocks.AIR.defaultBlockState());
            }
        }
        set(level, center, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, false)
                .setValue(CampfireBlock.FACING, facing));

        // Rolled-out sleeping bag beside the fire, head away from it.
        Block bag = ModItems.SLEEPING_BAGS.get(COLORS[random.nextInt(COLORS.length)]).get();
        BlockPos foot = center.relative(side, 2);
        BlockPos head = foot.relative(facing);
        set(level, foot, bag.defaultBlockState().setValue(SleepingBagBlock.FACING, facing).setValue(SleepingBagBlock.PART, BedPart.FOOT));
        set(level, head, bag.defaultBlockState().setValue(SleepingBagBlock.FACING, facing).setValue(SleepingBagBlock.PART, BedPart.HEAD));

        // A log to sit on across the fire, and the barrel.
        Block log = biomeId(level, center).contains("badlands") ? Blocks.OAK_LOG : Blocks.SPRUCE_LOG;
        set(level, center.relative(side.getOpposite(), 2), log.defaultBlockState().setValue(RotatedPillarBlock.AXIS, facing.getAxis()));
        BlockPos barrel = center.relative(side.getOpposite(), 2).relative(facing, 2);
        set(level, barrel, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP));
        //? if >=1.21 {
        net.minecraft.world.RandomizableContainer.setBlockEntityLootTable(level, random, barrel, BagLootAndTrades.ABANDONED_CAMP);
        //? } else {
        /*net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity.setLootTable(level, random, barrel, BagLootAndTrades.ABANDONED_CAMP);
        *///? }
        return true;
    }

    /** Why the last {@link #place} call refused its spot (for tests and debugging). */
    public static String lastReject = "";

    private static boolean reject(String why) {
        lastReject = why;
        return false;
    }

    private static boolean natural(BlockState state) {
        return state.is(Blocks.GRASS_BLOCK) || state.is(Blocks.DIRT) || state.is(Blocks.COARSE_DIRT) || state.is(Blocks.PODZOL)
                || state.is(Blocks.ROOTED_DIRT) || state.is(Blocks.SAND) || state.is(Blocks.RED_SAND) || state.is(Blocks.GRAVEL)
                || state.is(Blocks.SNOW_BLOCK) || state.is(Blocks.TERRACOTTA) || state.is(BlockTags.DIRT) || state.is(BlockTags.TERRACOTTA);
    }

    private static boolean replaceable(BlockState state) {
        return state.isAir() || state.is(Blocks.SNOW) || state.is(shortGrass()) || state.is(Blocks.FERN)
                || state.is(Blocks.DEAD_BUSH) || state.is(BlockTags.FLOWERS);
    }

    private static boolean solid(WorldGenLevel level, BlockPos pos) {
        //? if >=26.1 {
        return level.getBlockState(pos).isSolidRender();
        //? } else {
        /*return level.getBlockState(pos).isSolidRender(level, pos);
        *///? }
    }

    private static Block shortGrass() {
        //? if >=1.21 {
        return Blocks.SHORT_GRASS;
        //? } else {
        /*return Blocks.GRASS;
        *///? }
    }

    private static void set(WorldGenLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state, Block.UPDATE_CLIENTS);
    }
}
