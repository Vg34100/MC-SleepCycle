package net.vg.sleepcycle.playtest;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.vg.playtest.Playtest;
import net.vg.sleepcycle.config.ModConfigs;

/** Round-4 checks: camp, campfire comfort, phantom timer, absorption, cat gifts, sleeping villagers (test only). */
public final class CampHooks {
    private CampHooks() {}

    private static int restMark;

    private static ServerPlayer player(Minecraft mc) {
        return mc.getSingleplayerServer().getPlayerList().getPlayer(mc.player.getUUID());
    }

    private static int rest(ServerPlayer player) {
        return player.getStats().getValue(Stats.CUSTOM.get(Stats.TIME_SINCE_REST));
    }

    /** server ...#placeCamp X Y Z : place an abandoned camp with its campfire at X Y Z. playtest-allow: setup: worldgen camps are rare, place one where the camera is */
    public static void placeCamp(ServerPlayer player, String args) {
        String[] a = args.trim().split("\\s+");
        BlockPos pos = new BlockPos(Integer.parseInt(a[0]), Integer.parseInt(a[1]), Integer.parseInt(a[2]));
        ServerLevel level = (ServerLevel) player.level();
        boolean placed = net.vg.sleepcycle.world.AbandonedCamp.place(level, pos, net.minecraft.util.RandomSource.create(42L));
        Playtest.note("camp placed at " + pos + ": " + placed + (placed ? "" : " (" + net.vg.sleepcycle.world.AbandonedCamp.lastReject + ")"));
    }

    /** server ...#sleepVillager : the nearest villager lies down in the bed it stands on. playtest-allow: setup: villagers only sleep on their own schedule */
    public static void sleepVillager(ServerPlayer player, String args) {
        for (net.minecraft.world.entity.LivingEntity v : player.level().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, player.getBoundingBox().inflate(10))) {
            if (!String.valueOf(BuiltInRegistries.ENTITY_TYPE.getKey(v.getType())).equals("minecraft:villager")) continue;
            v.startSleeping(v.blockPosition());
            Playtest.note("villager sleeping at " + v.blockPosition() + ": " + v.isSleeping());
        }
    }

    /** expect ...#barrelLoot X Y Z : a barrel within 4 blocks of X Y Z still has its loot table (unopened camp barrel). */
    public static boolean barrelLoot(Minecraft mc, String args) {
        // Block entities can only be read on the server thread.
        return mc.getSingleplayerServer().submit(() -> barrelLootOnServer(mc, args)).join();
    }

    private static boolean barrelLootOnServer(Minecraft mc, String args) {
        String[] a = args.trim().split("\\s+");
        BlockPos center = new BlockPos(Integer.parseInt(a[0]), Integer.parseInt(a[1]), Integer.parseInt(a[2]));
        var level = player(mc).level();
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-4, -1, -4), center.offset(4, 1, 4))) {
            BlockEntity be = level.getBlockEntity(pos);
            if (!(be instanceof net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity c)) continue;
            //#if >=1.21
            Playtest.note("container at " + pos.immutable() + " " + level.getBlockState(pos) + " loot " + c.getLootTable());
            return c.getLootTable() != null;
            //#else
            //var tag = c.saveWithoutMetadata();
            //Playtest.note("container at " + pos.immutable() + " " + level.getBlockState(pos) + " loot " + tag.getString("LootTable"));
            //return tag.contains("LootTable");
            //#endif
        }
        Playtest.note("no container near " + center);
        return false;
    }

    /** expect ...#absorption MIN : the local player's absorption hearts (in half hearts) are at least MIN. */
    public static boolean absorption(Minecraft mc, String args) {
        float a = player(mc).getAbsorptionAmount();
        Playtest.note("absorption " + a);
        return a >= Float.parseFloat(args.trim());
    }

    /** expect ...#wellRestedLonger yes|no : Well Rested lasts longer than the configured length (campfire comfort). */
    public static boolean wellRestedLonger(Minecraft mc, String args) {
        int length = ModConfigs.WELL_RESTED_LENGTH;
        int duration = -1;
        for (var inst : player(mc).getActiveEffects()) {
            if (inst.getDescriptionId().endsWith(".well_rested")) duration = inst.getDuration();
        }
        Playtest.note("well rested duration " + duration + " (config length " + length + ")");
        return (duration > length) == args.trim().equals("yes");
    }

    /** client ...#restMark : remember the time since rest (read only). */
    public static void restMark(Minecraft mc, String args) {
        restMark = rest(player(mc));
        Playtest.note("time since rest mark " + restMark);
    }

    /** expect ...#restGrew MIN MAX : time since rest grew by MIN..MAX since the mark. */
    public static boolean restGrew(Minecraft mc, String args) {
        String[] a = args.trim().split("\\s+");
        int grew = rest(player(mc)) - restMark;
        Playtest.note("time since rest grew " + grew + " (now " + rest(player(mc)) + ")");
        return grew >= Integer.parseInt(a[0]) && grew <= Integer.parseInt(a[1]);
    }

    /** expect ...#giftNear X Y Z : logs item entities within 4 blocks of X Y Z; true if any. */
    public static boolean giftNear(Minecraft mc, String args) {
        String[] a = args.trim().split("\\s+");
        double x = Double.parseDouble(a[0]), y = Double.parseDouble(a[1]), z = Double.parseDouble(a[2]);
        StringBuilder all = new StringBuilder();
        var items = player(mc).level().getEntitiesOfClass(ItemEntity.class, new AABB(x - 4, y - 2, z - 4, x + 4, y + 3, z + 4));
        for (ItemEntity item : items) {
            all.append(item.getItem().getCount()).append(' ').append(BuiltInRegistries.ITEM.getKey(item.getItem().getItem())).append("; ");
        }
        Playtest.note("items near " + args.trim() + ": " + all);
        return !items.isEmpty();
    }

    /** client ...#logGifts X Y Z : logs item entities near X Y Z (read only; the cat gift is a chance, so this never fails). */
    public static void logGifts(Minecraft mc, String args) {
        giftNear(mc, args);
    }

    /** expect ...#noEffect NAME : the local player does not have the effect whose description id ends with NAME. */
    public static boolean noEffect(Minecraft mc, String args) {
        for (var inst : mc.player.getActiveEffects()) {
            if (inst.getDescriptionId().endsWith("." + args.trim())) return false;
        }
        return true;
    }

    /** expect ...#campBiomes MIN : the hidden camp_biomes advancement has at least MIN biomes ticked. */
    public static boolean campBiomes(Minecraft mc, String args) {
        ServerPlayer sp = player(mc);
        var server = mc.getSingleplayerServer();
        //#if >=26.1
        var holder = server.getAdvancements().get(net.minecraft.resources.Identifier.parse("sleepcycle:camp_biomes"));
        //#elif >=1.21
        //var holder = server.getAdvancements().get(net.minecraft.resources.ResourceLocation.parse("sleepcycle:camp_biomes"));
        //#else
        //var holder = server.getAdvancements().getAdvancement(new net.minecraft.resources.ResourceLocation("sleepcycle:camp_biomes"));
        //#endif
        if (holder == null) { Playtest.note("no camp_biomes advancement"); return false; }
        StringBuilder done = new StringBuilder();
        int n = 0;
        for (String c : sp.getAdvancements().getOrStartProgress(holder).getCompletedCriteria()) { done.append(c).append(' '); n++; }
        Playtest.note("camp biomes " + n + ": " + done);
        return n >= Integer.parseInt(args.trim());
    }

    /** client ...#logSleepers : logs which entities the client sees as sleeping, and the particle setting (read only). */
    public static void logSleepers(Minecraft mc, String args) {
        StringBuilder all = new StringBuilder();
        for (net.minecraft.world.entity.Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof net.minecraft.world.entity.LivingEntity l) {
                all.append(BuiltInRegistries.ENTITY_TYPE.getKey(e.getType())).append(" sleeping=").append(l.isSleeping())
                        .append(" pose=").append(l.getPose()).append("; ");
            }
        }
        Playtest.note("particles option " + ModConfigs.SLEEP_PARTICLES + ", living: " + all);
        // Diagnostic: can the engine make a sleep_z particle at all (made but not added to the world)?
        var made = mc.particleEngine.createParticle(net.vg.sleepcycle.particle.ModParticles.SLEEP_Z.get(), mc.player.getX(), mc.player.getY() + 3, mc.player.getZ(), 0, 0, 0);
        var heart = mc.particleEngine.createParticle(net.minecraft.core.particles.ParticleTypes.HEART, mc.player.getX(), mc.player.getY() + 3, mc.player.getZ(), 0, 0, 0);
        Playtest.note("sleep_z particle made: " + made + ", vanilla heart made: " + heart + ", engine " + mc.particleEngine.countParticles()
                + ", sleep_z id " + BuiltInRegistries.PARTICLE_TYPE.getKey(net.vg.sleepcycle.particle.ModParticles.SLEEP_Z.get()));
    }

    /** client ...#providers : logs which particle providers the engine holds for sleepcycle types (read only, reflection). */
    public static void providers(Minecraft mc, String args) {
        try {
            Object holder = mc.particleEngine;
            java.util.Map<?, ?> map = null;
            for (int depth = 0; depth < 2 && map == null; depth++) {
                Object next = null;
                for (java.lang.reflect.Field f : holder.getClass().getDeclaredFields()) {
                    if (java.lang.reflect.Modifier.isStatic(f.getModifiers())) continue;
                    f.setAccessible(true);
                    Object v = f.get(holder);
                    if (v instanceof java.util.Map<?, ?> m && f.getName().toLowerCase().contains("provider")) map = m;
                    else if (v != null && v.getClass().getSimpleName().contains("ParticleResources")) next = v;
                }
                if (map == null) {
                    // obfuscation-free dev names: fall back to any map whose values are providers
                    for (java.lang.reflect.Field f : holder.getClass().getDeclaredFields()) {
                        if (java.lang.reflect.Modifier.isStatic(f.getModifiers())) continue;
                        f.setAccessible(true);
                        Object v = f.get(holder);
                        if (v instanceof java.util.Map<?, ?> m && !m.isEmpty() && m.values().iterator().next() instanceof net.minecraft.client.particle.ParticleProvider) map = m;
                    }
                }
                if (next != null && map == null) holder = next;
            }
            if (map == null) { Playtest.note("no provider map found"); return; }
            var type = net.vg.sleepcycle.particle.ModParticles.SLEEP_Z.get();
            int id = BuiltInRegistries.PARTICLE_TYPE.getId(type);
            StringBuilder keys = new StringBuilder();
            for (Object k : map.keySet()) {
                String ks = String.valueOf(k);
                if (ks.contains("sleepcycle") || (k instanceof Integer i && i >= id - 2)) keys.append(ks).append("=").append(map.get(k).getClass().getSimpleName()).append(' ');
            }
            Playtest.note("providers: " + map.size() + ", sleep_z id " + id + " key " + BuiltInRegistries.PARTICLE_TYPE.getKey(type) + ", nearby keys: " + keys);
        } catch (ReflectiveOperationException e) {
            Playtest.note("providers reflection failed: " + e);
        }
    }

    /** server ...#toBiome ID : move the player high above the nearest biome ID. playtest-allow: setup: go to a camp biome in a normal world */
    public static void toBiome(ServerPlayer player, String args) {
        ServerLevel level = (ServerLevel) player.level();
        String id = args.trim();
        var found = level.findClosestBiome3d(h -> h.unwrapKey().map(k -> k.toString().contains(id + "]")).orElse(false),
                player.blockPosition(), 6400, 32, 64);
        if (found == null) { Playtest.note("no " + id + " found"); return; }
        BlockPos pos = found.getFirst();
        player.teleportTo(pos.getX() + 0.5, 200, pos.getZ() + 0.5);
        Playtest.note("moved to " + id + " at " + pos);
    }

    private static BlockPos lastCamp;

    /** expect ...#findCamp R : an unlit campfire with a sleeping bag within 3 blocks exists within R blocks (generated chunks only). */
    public static boolean findCamp(Minecraft mc, String args) {
        int r = Integer.parseInt(args.trim());
        return mc.getSingleplayerServer().submit(() -> {
            ServerPlayer sp = player(mc);
            ServerLevel level = (ServerLevel) sp.level();
            BlockPos at = sp.blockPosition();
            int camps = 0;
            for (int x = at.getX() - r; x <= at.getX() + r; x++) {
                for (int z = at.getZ() - r; z <= at.getZ() + r; z++) {
                    if (!level.hasChunk(x >> 4, z >> 4)) continue;
                    int top = level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                    for (int y = top - 2; y <= top + 1; y++) {
                        BlockPos p = new BlockPos(x, y, z);
                        var state = level.getBlockState(p);
                        if (!state.is(net.minecraft.world.level.block.Blocks.CAMPFIRE) || state.getValue(net.minecraft.world.level.block.CampfireBlock.LIT)) continue;
                        for (BlockPos q : BlockPos.betweenClosed(p.offset(-3, -1, -3), p.offset(3, 1, 3))) {
                            if (level.getBlockState(q).getBlock() instanceof net.vg.sleepcycle.block.SleepingBagBlock) {
                                camps++;
                                lastCamp = p.immutable();
                                Playtest.note("camp at " + lastCamp + " biome " + level.getBiome(p).unwrapKey().map(Object::toString).orElse("?"));
                                break;
                            }
                        }
                    }
                }
            }
            Playtest.note(camps + " camps within " + r + " of " + at + "; worldgen so far: chunks " + net.vg.sleepcycle.world.AbandonedCamp.chunksSeen
                    + ", rolls won " + net.vg.sleepcycle.world.AbandonedCamp.rollsWon + ", placed " + net.vg.sleepcycle.world.AbandonedCamp.campsPlaced
                    + " (last refusal: " + net.vg.sleepcycle.world.AbandonedCamp.lastReject + ")");
            return camps > 0;
        }).join();
    }

    /** server ...#toCamp : stand 4 blocks from the last camp found, looking at it. playtest-allow: setup: frame the found camp */
    public static void toCamp(ServerPlayer player, String args) {
        if (lastCamp == null) return;
        player.teleportTo(lastCamp.getX() + 4.5, lastCamp.getY() + 3, lastCamp.getZ() + 4.5);
        Playtest.note("standing near camp " + lastCamp);
    }

    /** aim @...#campAim : the last camp found, for aiming. */
    public static double[] campAim(Minecraft mc, String args) {
        return lastCamp == null ? null : new double[]{lastCamp.getX() + 0.5, lastCamp.getY() + 0.3, lastCamp.getZ() + 0.5};
    }

    /** expect ...#blockIs X Y Z ID : the block at X Y Z is ID (e.g. minecraft:air). */
    public static boolean blockIs(Minecraft mc, String args) {
        String[] a = args.trim().split("\\s+");
        BlockPos pos = new BlockPos(Integer.parseInt(a[0]), Integer.parseInt(a[1]), Integer.parseInt(a[2]));
        String id = String.valueOf(BuiltInRegistries.BLOCK.getKey(player(mc).level().getBlockState(pos).getBlock()));
        Playtest.note("block at " + pos + " is " + id);
        return id.equals(a[3]);
    }
}
