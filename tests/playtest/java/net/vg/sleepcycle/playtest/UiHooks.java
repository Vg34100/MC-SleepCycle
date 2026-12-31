package net.vg.sleepcycle.playtest;

import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.vg.playtest.Playtest;

/** Config screen and stat checks (test only). */
public final class UiHooks {
    private UiHooks() {}

    /** client ...#openConfig : opens Sleep Cycle's settings screen (stand-in for the ModMenu / mod list button). playtest-allow: setup: opens the screen under test */
    public static void openConfig(Minecraft mc, String args) {
        Playtest.setScreen(mc, new net.vg.sleepcycle.client.gui.screen.option.MainOptionScreen(null));
    }

    /** client ...#subtitles on|off : the Subtitles accessibility option. playtest-allow: setup: show subtitles for the sound screenshots */
    public static void subtitles(Minecraft mc, String args) {
        mc.options.showSubtitles().set(args.trim().equals("on"));
    }

    /** expect ...#configHas KEY... : the config file on disk has every listed key. */
    public static boolean configHas(Minecraft mc, String args) {
        java.nio.file.Path dir = mc.gameDirectory.toPath().resolve("config");
        try (var files = java.nio.file.Files.list(dir)) {
            for (java.nio.file.Path p : (Iterable<java.nio.file.Path>) files::iterator) {
                if (!p.getFileName().toString().toLowerCase().contains("sleepcycle")) continue;
                String text = java.nio.file.Files.readString(p);
                boolean all = true;
                for (String key : args.trim().split("\\s+")) {
                    boolean has = text.contains(key + "=");
                    if (!has) Playtest.note("missing " + key + " in " + p.getFileName());
                    all &= has;
                }
                Playtest.note("config " + p.getFileName() + " checked: " + all);
                if (all) return true;
            }
        } catch (java.io.IOException e) {
            Playtest.note("config read failed: " + e);
        }
        return false;
    }

    /** expect ...#stat NAME MIN [MAX] : the sleepcycle:NAME custom stat is in MIN..MAX. */
    public static boolean stat(Minecraft mc, String args) {
        String[] a = args.trim().split("\\s+");
        ServerPlayer sp = mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());
        int value = -1;
        for (var stat : Stats.CUSTOM) {
            if (String.valueOf(stat.getValue()).equals("sleepcycle:" + a[0])) value = sp.getStats().getValue(stat);
        }
        Playtest.note("stat sleepcycle:" + a[0] + " = " + value);
        return value >= Integer.parseInt(a[1]) && (a.length < 3 || value <= Integer.parseInt(a[2]));
    }
}
