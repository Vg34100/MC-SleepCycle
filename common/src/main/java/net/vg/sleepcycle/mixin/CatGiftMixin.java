package net.vg.sleepcycle.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootTable;
import net.vg.sleepcycle.block.SleepingBagBlock;
import net.vg.sleepcycle.item.BagLootAndTrades;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** A pet cat that slept on its owner's sleeping bag brings a camp gift instead of the house one. */
//? if >=26.1 {
@Mixin(targets = "net.minecraft.world.entity.animal.feline.Cat$CatRelaxOnOwnerGoal")
//? } else {
/*@Mixin(targets = "net.minecraft.world.entity.animal.Cat$CatRelaxOnOwnerGoal")
*///? }
public abstract class CatGiftMixin {
    @Shadow private Player ownerPlayer;
    @Shadow private BlockPos goalPos;

    //? if >=1.21 {
    @Redirect(method = "giveMorningGift", at = @At(value = "FIELD", opcode = org.objectweb.asm.Opcodes.GETSTATIC,
            target = "Lnet/minecraft/world/level/storage/loot/BuiltInLootTables;CAT_MORNING_GIFT:Lnet/minecraft/resources/ResourceKey;"))
    private ResourceKey<LootTable> sleepcycle$campGift() {
        return onBag() ? BagLootAndTrades.CAMP_GIFT : BuiltInLootTables.CAT_MORNING_GIFT;
    }
    //? } else {
    /*@Redirect(method = "giveMorningGift", at = @At(value = "FIELD", opcode = org.objectweb.asm.Opcodes.GETSTATIC,
            target = "Lnet/minecraft/world/level/storage/loot/BuiltInLootTables;CAT_MORNING_GIFT:Lnet/minecraft/resources/ResourceLocation;"))
    private Identifier sleepcycle$campGift() {
        return onBag() ? BagLootAndTrades.CAMP_GIFT : BuiltInLootTables.CAT_MORNING_GIFT;
    }
    *///? }

    private boolean onBag() {
        return ownerPlayer != null && goalPos != null
                && ownerPlayer.level().getBlockState(goalPos).getBlock() instanceof SleepingBagBlock;
    }
}
