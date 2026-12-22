package net.vg.sleepcycle.playtest;

import net.minecraft.client.Minecraft;
import net.vg.playtest.Playtest;

/** Sleep Cycle checks (test only): read state, never act. */
public final class SleepHooks {
    private SleepHooks() {}

    /** expect ...#time MIN MAX : the overworld time of day (0..23999) as the client sees it. */
    public static boolean time(Minecraft mc, String args) {
        String[] a = args.trim().split("\\s+");
        long t = dayTime(mc) % 24000;
        Playtest.note("time of day " + t);
        return t >= Long.parseLong(a[0]) && t <= Long.parseLong(a[1]);
    }

    private static long dayTime(Minecraft mc) {
        //#if >=26.3
        var clock = mc.level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.WORLD_CLOCK).getOrThrow(net.minecraft.world.clock.WorldClocks.OVERWORLD);
        return mc.level.clockManager().getInstance(clock).totalTicks();
        //#elif >=26.1
        //var clock = mc.level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.WORLD_CLOCK).getOrThrow(net.minecraft.world.clock.WorldClocks.OVERWORLD);
        //return mc.level.clockManager().getTotalTicks(clock);
        //#else
        //return mc.level.getDayTime();
        //#endif
    }
}
