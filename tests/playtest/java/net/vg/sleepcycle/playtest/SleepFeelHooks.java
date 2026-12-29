package net.vg.sleepcycle.playtest;

import java.lang.reflect.Method;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.vg.playtest.Playtest;

/** Sleeping-bag bookkeeping, cat, trade checks (test only). */
public final class SleepFeelHooks {
    private SleepFeelHooks() {}

    private static ServerPlayer player(Minecraft mc) {
        return mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());
    }

    /** server ...#restHigh : pretend the player hasn't slept for a long time. playtest-allow: setup: time since rest starts high */
    public static void restHigh(ServerPlayer player, String args) {
        player.awardStat(Stats.TIME_SINCE_REST, 100000);
        Playtest.note("time since rest set high: " + rest(player));
    }

    /** server ...#tameCat : the nearest cat becomes the player's pet. playtest-allow: setup: a pet cat */
    public static void tameCat(ServerPlayer player, String args) {
        List<TamableAnimal> pets = player.level().getEntitiesOfClass(TamableAnimal.class, player.getBoundingBox().inflate(8));
        for (TamableAnimal pet : pets) {
            pet.tame(player);
            Playtest.note("tamed " + pet.getType());
        }
    }

    /** expect ...#slept MIN : the sleep_in_bed stat is at least MIN. */
    public static boolean slept(Minecraft mc, String args) {
        int n = player(mc).getStats().getValue(Stats.CUSTOM.get(Stats.SLEEP_IN_BED));
        Playtest.note("sleep_in_bed stat " + n);
        return n >= Integer.parseInt(args.trim());
    }

    /** expect ...#rest MAX : time since rest is at most MAX ticks. */
    public static boolean rest(Minecraft mc, String args) {
        int n = rest(player(mc));
        Playtest.note("time_since_rest " + n);
        return n <= Integer.parseInt(args.trim());
    }

    private static int rest(ServerPlayer player) {
        return player.getStats().getValue(Stats.CUSTOM.get(Stats.TIME_SINCE_REST));
    }

    /** expect ...#advancement ID yes|no : whether the player has completed advancement ID. */
    public static boolean advancement(Minecraft mc, String args) {
        String[] a = args.trim().split("\\s+");
        ServerPlayer sp = player(mc);
        var server = mc.getSingleplayerServer();
        boolean done;
        //#if >=26.1
        var holder = server.getAdvancements().get(net.minecraft.resources.Identifier.parse(a[0]));
        done = holder != null && sp.getAdvancements().getOrStartProgress(holder).isDone();
        //#elif >=1.21
        //var holder = server.getAdvancements().get(net.minecraft.resources.ResourceLocation.parse(a[0]));
        //done = holder != null && sp.getAdvancements().getOrStartProgress(holder).isDone();
        //#else
        //var adv = server.getAdvancements().getAdvancement(new net.minecraft.resources.ResourceLocation(a[0]));
        //done = adv != null && sp.getAdvancements().getOrStartProgress(adv).isDone();
        //#endif
        Playtest.note("advancement " + a[0] + " done: " + done);
        return done == a[1].equals("yes");
    }

    /** expect ...#catLying : a pet cat near the player is lying down (on the bag / owner). */
    public static boolean catLying(Minecraft mc, String args) {
        ServerPlayer sp = player(mc);
        for (TamableAnimal pet : sp.level().getEntitiesOfClass(TamableAnimal.class, sp.getBoundingBox().inflate(8))) {
            try {
                Method lying = pet.getClass().getMethod("isLying");
                boolean is = (Boolean) lying.invoke(pet);
                Playtest.note("cat at " + pet.blockPosition() + " lying: " + is + ", player at " + sp.blockPosition());
                if (is) return true;
            } catch (ReflectiveOperationException e) {
                Playtest.note("no isLying on " + pet.getClass());
            }
        }
        return false;
    }

    /** expect ...#effect NAME : the local player has the effect whose description id ends with NAME (e.g. well_rested). */
    public static boolean effect(Minecraft mc, String args) {
        for (var inst : mc.player.getActiveEffects()) {
            if (inst.getDescriptionId().endsWith("." + args.trim())) return true;
        }
        return false;
    }

    /** client ...#logCat : logs whether the pet cat is lying down (read only). */
    public static void logCat(Minecraft mc, String args) {
        Playtest.note("cat lying: " + catLying(mc, args));
    }

    /**
     * expect ...#lootBags TABLE ROLLS : rolls chest loot table TABLE ROLLS times (read only, nothing is placed)
     * and logs which sleeping bags came out; true if at least one did.
     */
    public static boolean lootBags(Minecraft mc, String args) {
        String[] a = args.trim().split("\\s+");
        int rolls = Integer.parseInt(a[1]);
        var server = mc.getSingleplayerServer();
        ServerPlayer sp = player(mc);
        java.util.Map<String, Integer> bags = new java.util.TreeMap<>();
        int[] totals = new int[2];
        server.submit(() -> {
            net.minecraft.server.level.ServerLevel level = (net.minecraft.server.level.ServerLevel) sp.level();
            //#if >=26.1
            var table = server.reloadableRegistries().getLootTable(net.minecraft.resources.ResourceKey.create(
                    net.minecraft.core.registries.Registries.LOOT_TABLE, net.minecraft.resources.Identifier.parse(a[0])));
            //#elif >=1.21
            //var table = server.reloadableRegistries().getLootTable(net.minecraft.resources.ResourceKey.create(
            //        net.minecraft.core.registries.Registries.LOOT_TABLE, net.minecraft.resources.ResourceLocation.parse(a[0])));
            //#else
            //var table = server.getLootData().getLootTable(new net.minecraft.resources.ResourceLocation(a[0]));
            //#endif
            var params = new net.minecraft.world.level.storage.loot.LootParams.Builder(level)
                    .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, sp.position())
                    .create(net.minecraft.world.level.storage.loot.parameters.LootContextParamSets.CHEST);
            for (int i = 0; i < rolls; i++) {
                boolean hit = false;
                for (var stack : table.getRandomItems(params)) {
                    String id = String.valueOf(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()));
                    if (id.contains("sleeping_bag")) {
                        bags.merge(id.replace("sleepcycle:sleeping_bag_", ""), stack.getCount(), Integer::sum);
                        hit = true;
                    }
                }
                if (hit) totals[0]++;
            }
            totals[1] = rolls;
        }).join();
        Playtest.note(a[0] + ": bag in " + totals[0] + "/" + totals[1] + " chests, " + bags);
        return totals[0] > 0;
    }

    /** expect ...#bagAt X Z COLOR : the villager nearest X Z offers sleepcycle:sleeping_bag_COLOR. */
    public static boolean bagAt(Minecraft mc, String args) {
        String[] a = args.trim().split("\\s+");
        double x = Double.parseDouble(a[0]), z = Double.parseDouble(a[1]);
        ServerPlayer sp = player(mc);
        Entity best = null;
        for (Entity e : sp.level().getEntities(sp, sp.getBoundingBox().inflate(16))) {
            if (!(e instanceof Merchant)) continue;
            if (best == null || e.distanceToSqr(x, e.getY(), z) < best.distanceToSqr(x, best.getY(), z)) best = e;
        }
        if (best == null) return false;
        StringBuilder all = new StringBuilder();
        boolean found = false;
        for (MerchantOffer offer : ((Merchant) best).getOffers()) {
            String result = String.valueOf(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(offer.getResult().getItem()));
            all.append(offer.getCostA().getCount()).append(' ').append(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(offer.getCostA().getItem()))
                    .append(" -> ").append(offer.getResult().getCount()).append(' ').append(result)
                    .append(" (max ").append(offer.getMaxUses()).append(", xp ").append(offer.getXp()).append("); ");
            if (result.equals("sleepcycle:sleeping_bag_" + a[2])) found = true;
        }
        Playtest.note("villager at " + best.blockPosition() + " offers " + all);
        return found;
    }

    /** expect ...#sellsBag : a villager near the player offers a sleeping bag. */
    public static boolean sellsBag(Minecraft mc, String args) {
        ServerPlayer sp = player(mc);
        for (Entity e : sp.level().getEntities(sp, sp.getBoundingBox().inflate(8))) {
            if (!(e instanceof Merchant merchant)) continue;
            for (MerchantOffer offer : merchant.getOffers()) {
                String result = String.valueOf(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(offer.getResult().getItem()));
                Playtest.note("offer: " + offer.getResult().getCount() + " " + result);
                if (result.contains("sleeping_bag")) return true;
            }
        }
        return false;
    }
}
