package net.vg.sleepcycle.item;

import dev.architectury.event.events.common.LootEvent;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.EmptyLootItem;
import net.minecraft.world.level.storage.loot.entries.LootItem;

/**
 * Sleeping bags found in the world: rolled-up bags in igloo, pillager outpost and cold-village
 * chests, and master shepherds selling one bag in their village's colour.
 * On 26.1+ the shepherd trade is data (data/sleepcycle/villager_trade); older versions register it here.
 */
public final class BagLootAndTrades {
    private BagLootAndTrades() {}

    /** What a pet cat brings after sleeping on its owner's sleeping bag, and the abandoned camp barrel. */
    //? if >=1.21 {
    public static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.LootTable> CAMP_GIFT =
            net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE, net.vg.sleepcycle.util.ModIds.id("gameplay/cat_camp_gift"));
    public static final net.minecraft.resources.ResourceKey<net.minecraft.world.level.storage.loot.LootTable> ABANDONED_CAMP =
            net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE, net.vg.sleepcycle.util.ModIds.id("chests/abandoned_camp"));
    //? } else {
    /*public static final net.minecraft.resources.Identifier CAMP_GIFT = net.vg.sleepcycle.util.ModIds.id("gameplay/cat_camp_gift");
    public static final net.minecraft.resources.Identifier ABANDONED_CAMP = net.vg.sleepcycle.util.ModIds.id("chests/abandoned_camp");
    *///? }

    public static void register() {
        //? if >=26.3 {
        /*LootEvent.MODIFY_LOOT_TABLE.register((lookup, key, context, builtin) -> addLoot(key, context, builtin));
        *///? } elif >=1.21 {
        LootEvent.MODIFY_LOOT_TABLE.register((key, context, builtin) -> addLoot(key, context, builtin));
        //? } else {
        /*LootEvent.MODIFY_LOOT_TABLE.register((data, key, context, builtin) -> addLoot(key, context, builtin));
        *///? }
        //? if <26.1 {
        /*dev.architectury.registry.level.entity.trade.TradeRegistry.registerVillagerTrade(
                net.minecraft.world.entity.npc.VillagerProfession.SHEPHERD, 5, BagLootAndTrades::shepherdOffer);
        *///? }
    }

    private static void addLoot(Object key, LootEvent.LootTableModificationContext context, boolean builtin) {
        if (!builtin) return;
        if (key.equals(BuiltInLootTables.IGLOO_CHEST)) {
            context.addPool(chance(bag(DyeColor.WHITE), 1, 1));
        } else if (key.equals(BuiltInLootTables.PILLAGER_OUTPOST)) {
            context.addPool(chance(bag(DyeColor.GRAY), 1, 2));
        } else if (key.equals(BuiltInLootTables.VILLAGE_SNOWY_HOUSE)) {
            context.addPool(chance(bag(DyeColor.LIGHT_BLUE), 1, 3));
        } else if (key.equals(BuiltInLootTables.VILLAGE_TAIGA_HOUSE)) {
            context.addPool(chance(bag(DyeColor.BROWN), 1, 3));
        } else if (key.equals(BuiltInLootTables.VILLAGE_SHEPHERD)) {
            LootPool.Builder pool = LootPool.lootPool().add(EmptyLootItem.emptyItem().setWeight(16));
            for (DyeColor color : DyeColor.values()) pool.add(LootItem.lootTableItem(bag(color)).setWeight(1));
            context.addPool(pool);
        }
    }

    /** One roll: the bag with weight {@code hit}, nothing with weight {@code miss}. */
    private static LootPool.Builder chance(Item item, int hit, int miss) {
        return LootPool.lootPool()
                .add(LootItem.lootTableItem(item).setWeight(hit))
                .add(EmptyLootItem.emptyItem().setWeight(miss));
    }

    static Item bag(DyeColor color) {
        return ModItems.SLEEPING_BAG_ITEMS.get(color).get();
    }

    //? if <26.1 {
    /*private static net.minecraft.world.item.trading.MerchantOffer shepherdOffer(net.minecraft.world.entity.Entity trader, net.minecraft.util.RandomSource random) {
        DyeColor color = DyeColor.RED;
        if (trader instanceof net.minecraft.world.entity.npc.VillagerDataHolder holder) {
            color = colorFor(holder.getVillagerData().getType());
        }
        net.minecraft.world.item.ItemStack result = new net.minecraft.world.item.ItemStack(bag(color));
        //? if >=1.21 {
        return new net.minecraft.world.item.trading.MerchantOffer(
                new net.minecraft.world.item.trading.ItemCost(net.minecraft.world.item.Items.EMERALD, 4), result, 12, 30, 0.05F);
        //? } else {
        /^return new net.minecraft.world.item.trading.MerchantOffer(
                new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.EMERALD, 4), result, 12, 30, 0.05F);
        ^///? }
    }

    private static DyeColor colorFor(net.minecraft.world.entity.npc.VillagerType type) {
        if (type == net.minecraft.world.entity.npc.VillagerType.DESERT) return DyeColor.YELLOW;
        if (type == net.minecraft.world.entity.npc.VillagerType.JUNGLE) return DyeColor.LIME;
        if (type == net.minecraft.world.entity.npc.VillagerType.SAVANNA) return DyeColor.ORANGE;
        if (type == net.minecraft.world.entity.npc.VillagerType.SNOW) return DyeColor.LIGHT_BLUE;
        if (type == net.minecraft.world.entity.npc.VillagerType.SWAMP) return DyeColor.GREEN;
        if (type == net.minecraft.world.entity.npc.VillagerType.TAIGA) return DyeColor.BROWN;
        return DyeColor.RED;
    }
    *///? }
}
