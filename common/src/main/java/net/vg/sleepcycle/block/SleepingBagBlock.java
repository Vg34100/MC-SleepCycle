package net.vg.sleepcycle.block;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.stats.Stats;
import net.vg.sleepcycle.sounds.SleepSounds;
//? if >=26.1 {
import net.minecraft.world.attribute.BedRule;
import net.minecraft.world.attribute.EnvironmentAttributes;
//? }
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.vg.sleepcycle.block.entity.ModBlockEntities;
import net.vg.sleepcycle.block.entity.SleepingBagBlockEntity;
import net.vg.sleepcycle.util.TimeProgressionHandler;
import net.vg.sleepcycle.advancement.CampAdvancement;
import net.vg.sleepcycle.config.ModConfigs;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;

public class SleepingBagBlock extends BedBlock implements EntityBlock {
    public static final EnumProperty<BedPart> PART = BlockStateProperties.BED_PART;
    protected static final VoxelShape SHAPE = Block.box(0.0D, 0.0D, 0.0D, 16.0D, 3.0D, 16.0D);

    public SleepingBagBlock(DyeColor dyeColor, Properties properties) {
        super(dyeColor, properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(PART, BedPart.FOOT).setValue(OCCUPIED, Boolean.FALSE));
    }

    @Override
    public @NotNull VoxelShape getShape(BlockState state, BlockGetter worldIn, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SleepingBagBlockEntity(pos, state);
    }

    @Override
    //? if >=1.21 {
    public @NotNull InteractionResult useWithoutItem(BlockState blockState, Level level, BlockPos blockPos, Player player, BlockHitResult blockHitResult) {
    //? } else {
    /*public @NotNull InteractionResult use(BlockState blockState, Level level, BlockPos blockPos, Player player, InteractionHand hand, BlockHitResult blockHitResult) {
    *///? }
        //? if >=1.21 {
        if (level.isClientSide()) {
        //? } else {
        /*if (level.isClientSide) {
        *///? }
            //? if >=26.1 {
            return InteractionResult.SUCCESS_SERVER;
            //? } else {
            /*return InteractionResult.CONSUME;
            *///? }
        } else {
            if (blockState.getValue(PART) != BedPart.HEAD) {
                blockPos = blockPos.relative(blockState.getValue(FACING));
                blockState = level.getBlockState(blockPos);
                if (!blockState.is(this)) {
                    return InteractionResult.CONSUME;
                }
            }

            // Sneak + use with an empty hand rolls an empty bag straight back into the inventory.
            if (ModConfigs.BAG_PICKUP && player.isShiftKeyDown() && !blockState.getValue(OCCUPIED)) {
                BlockPos foot = blockPos.relative(blockState.getValue(FACING).getOpposite());
                level.removeBlock(blockPos, false);
                if (level.getBlockState(foot).is(this)) level.removeBlock(foot, false);
                if (!player.getAbilities().instabuild) {
                    ItemStack bag = new ItemStack(this.asItem());
                    if (!player.getInventory().add(bag)) Block.popResource(level, blockPos, bag);
                }
                SleepSounds.bagRustle(level, blockPos, 1.3F);
                return InteractionResult.SUCCESS;
            }

            //? if >=26.1 {
            BedRule bedRule = level.environmentAttributes().getValue(EnvironmentAttributes.BED_RULE, blockPos);
            //? if >=26.3 {
            /*if (bedRule.destroyOnUse()) {
            *///? } else {
            if (bedRule.explodes()) {
            //? }
            //? } else {
            /*if (!BedBlock.canSetSpawn(level)) {
            *///? }
                level.removeBlock(blockPos, false);
                BlockPos blockpos = blockPos.relative(blockState.getValue(FACING).getOpposite());
                if (level.getBlockState(blockpos).is(this)) {
                    level.removeBlock(blockpos, false);
                }

                level.explode(null, blockPos.getX() + 0.5D, blockPos.getY() + 0.5D, blockPos.getZ() + 0.5D, 5.0F, true, Level.ExplosionInteraction.BLOCK);
                return InteractionResult.SUCCESS;
            } else if (blockState.getValue(OCCUPIED)) {
                player.sendSystemMessage(net.minecraft.network.chat.Component.translatable("block.minecraft.bed.occupied"));
                return InteractionResult.SUCCESS;
            } else {
                player.startSleeping(blockPos);
                player.setSleepingPos(player.blockPosition());
                level.setBlock(blockPos, blockState.setValue(OCCUPIED, Boolean.TRUE), 3);
                if (player instanceof ServerPlayer serverPlayer) {
                    sleepBookkeeping(serverPlayer, (ServerLevel) level);
                    SleepSounds.bagRustle(level, blockPos, 1.0F);
                    TimeProgressionHandler.markBagSleeper(serverPlayer, blockPos);
                    CampAdvancement.bagSleep(serverPlayer, (ServerLevel) level, blockPos);
                    TimeProgressionHandler.addWorld((ServerLevel) level);
                }
                return InteractionResult.SUCCESS;
            }
        }
    }

    /**
     * What vanilla's ServerPlayer.startSleepInBed does after a successful sleep, minus the
     * respawn point (bags never set spawn). startSleeping already resets time since rest.
     */
    private static void sleepBookkeeping(ServerPlayer player, ServerLevel level) {
        player.awardStat(Stats.SLEEP_IN_BED);
        //? if >=26.2 {
        /*net.minecraft.advancements.triggers.CriteriaTriggers.SLEPT_IN_BED.trigger(player);
        *///? } else {
        net.minecraft.advancements.CriteriaTriggers.SLEPT_IN_BED.trigger(player);
        //? }
        level.updateSleepingPlayerList();
    }

    @Override
    public @NotNull RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, PART, OCCUPIED);
    }
}
