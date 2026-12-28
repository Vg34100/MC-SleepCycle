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
