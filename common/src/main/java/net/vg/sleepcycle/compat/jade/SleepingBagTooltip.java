package net.vg.sleepcycle.compat.jade;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.vg.sleepcycle.util.ModIds;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.config.IPluginConfig;

/** Client side: who is sleeping in the bag, and that bags never set your spawn point. */
public enum SleepingBagTooltip implements IBlockComponentProvider {
    INSTANCE;

    static final Identifier UID = ModIds.id("sleeping_bag");

    @Override
    public Identifier getUid() {
        return UID;
    }

    @Override
    public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
        BlockState state = accessor.getBlockState();
        BlockPos pos = accessor.getPosition();
        BlockPos head = state.getValue(BedBlock.PART) == BedPart.HEAD ? pos : pos.relative(state.getValue(BedBlock.FACING));
        BlockPos foot = head.relative(state.getValue(BedBlock.FACING).getOpposite());
        Player sleeper = null;
        for (Player player : accessor.getLevel().players()) {
            if (!player.isSleeping()) continue;
            BlockPos at = player.getSleepingPos().orElse(null);
            if (at != null && (at.equals(head) || at.equals(foot))) {
                sleeper = player;
                break;
            }
        }
        if (sleeper != null) {
            tooltip.add(Component.translatable("jade.sleepcycle.sleeping_bag.sleeper", sleeper.getDisplayName()));
        } else if (state.getValue(BedBlock.OCCUPIED)) {
            tooltip.add(Component.translatable("jade.sleepcycle.sleeping_bag.occupied"));
        }
        tooltip.add(Component.translatable("jade.sleepcycle.sleeping_bag.no_spawn").withStyle(ChatFormatting.GRAY));
    }
}
