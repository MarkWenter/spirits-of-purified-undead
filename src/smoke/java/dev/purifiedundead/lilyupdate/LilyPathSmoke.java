package dev.purifiedundead.lilyupdate;

import com.mojang.authlib.GameProfile;
import java.io.File;
import java.lang.management.ManagementFactory;
import java.util.Arrays;
import java.util.Locale;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Dedicated, disposable development world only. Timings exclude player movement and world setup. */
@Mod.EventBusSubscriber(modid = "purified_undead")
public final class LilyPathSmoke {
    private static final int Y = 160;
    private static final int WARMUP = 1800;
    private static final int COUNT = 6400;
    private static final com.sun.management.ThreadMXBean BEAN =
            (com.sun.management.ThreadMXBean) ManagementFactory.getThreadMXBean();

    @SubscribeEvent
    public static void start(ServerStartedEvent event) throws Exception {
        if (!Boolean.getBoolean("purified_undead.lilyProbe")) return;
        var expected = new File(System.getProperty("purified_undead.lilyDirectory"));
        check(expected.getCanonicalFile().equals(new File(".").getCanonicalFile()), "test directory");
        try {
            ServerLevel level = event.getServer().overworld();
            var owner = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "PathProbe"));
            var spawn = level.getSharedSpawnPos();
            int x = (spawn.getX() & ~15) + 8, z = (spawn.getZ() & ~15) + 8;
            for (int u = -6; u < 7; u++)
                for (int v = -15; v < 53; v++)
                    level.setBlock(new BlockPos(x + u, Y - 1, z + v), Blocks.STONE.defaultBlockState(), 2);
            var ground = new LilyGround(level);
            var start = new Vec3(x + .5, Y, z + .5);
            check(ground.floor(start, .1, .1) != null, "standing surface");
            follow(owner, ground, start, 0, "idle");
            follow(owner, ground, start, .28, "sprint");
            follow(owner, ground, start.add(0, 4, 0), 1.1, "flight");
            follow(owner, ground, start, .16, "walk");
            for (int dy = 0; dy < 3; dy++) for (int u = -1; u <= 1; u++)
                level.setBlock(new BlockPos(x + u, Y + dy, z + 2), Blocks.STONE.defaultBlockState(), 2);
            route(ground, start);
            supportChanges(level, ground, start);
            unevenSprint(owner, ground, start.add(0, 0, 5));
            System.out.println("LILY_PATH_OK");
        } finally {
            event.getServer().halt(false);
        }
    }

    private static void follow(FakePlayer owner, LilyGround ground, Vec3 start, double speed, String label) {
        var level = owner.serverLevel();
        var actor = LilyUpdateContent.FIGURE.get().create(level);
        owner.getAbilities().flying = speed > 1;
        owner.setSprinting(speed == .28);
        owner.setYRot(0);
        owner.yBodyRot = 0;
        var times = new long[COUNT];
        int ticks = speed > 1 ? 44 : 144;
        long bytes = 0;
        int samples = 0;
        double min = Double.POSITIVE_INFINITY, max = 0, sum = 0;
        LilyBrain brain = null;
        for (int i = -WARMUP; i < COUNT; i++) {
            int step = Math.floorMod(i, ticks);
            if (brain == null || step == 0) {
                owner.setPos(start);
                var pos = LilyBrain.arrival(ground, owner);
                check(pos != null, "arrival");
                actor.setPos(pos);
                brain = new LilyBrain(ground, owner, pos, false, player -> false);
            }
            owner.setPos(start.add(0, 0, speed * step));
            double prev = actor.getZ();
            long allocated = BEAN.getCurrentThreadAllocatedBytes();
            long t0 = System.nanoTime();
            boolean ok = brain.tick(owner, actor);
            long ns = System.nanoTime() - t0;
            long delta = BEAN.getCurrentThreadAllocatedBytes() - allocated;
            check(ok && ground.loaded(actor.position()), "lost follower");
            if (i < 0) continue;
            times[i] = ns;
            bytes += delta;
            if (step >= (speed > 1 ? 28 : 75)) {
                double actual = actor.getZ() - prev;
                min = Math.min(min, actual);
                max = Math.max(max, actual);
                sum += actual;
                samples++;
                check(actual >= speed * .90 && actual <= speed * 1.10, "steady speed " + actual);
            }
        }
        report(label, times, bytes);
        System.out.printf(Locale.ROOT, "LILY_STEADY %s min=%.7f mean=%.7f max=%.7f%n",
                label, min, sum/samples, max);
        actor.discard();
    }

    private static void supportChanges(ServerLevel level, LilyGround ground, Vec3 start) {
        BlockPos under = BlockPos.containing(start).below();
        check(start.equals(ground.floorAtDryPoint(start, .02, .04)), "flat support");
        level.setBlock(under, Blocks.AIR.defaultBlockState(), 2);
        check(ground.floorAtDryPoint(start, .02, .04) == null, "removed support");
        level.setBlock(under, Blocks.STONE_SLAB.defaultBlockState(), 2);
        check(start.add(0, -.5, 0).equals(ground.floorAtDryPoint(start, .02, .68)), "slab");
        level.setBlock(under, Blocks.STONE.defaultBlockState(), 2);
        Vec3 edge = start.add(.4, 0, 0);
        check(edge.equals(ground.step(start, edge)), "flat step");
        level.setBlock(under.east().above(2), Blocks.STONE.defaultBlockState(), 2);
        check(ground.step(start, edge) == null, "cardinal overhang");
        level.setBlock(under.east().above(2), Blocks.AIR.defaultBlockState(), 2);
        level.setBlock(under.above(), Blocks.WATER.defaultBlockState(), 2);
        check(ground.step(start, edge) == null, "wet landing");
    }

    /** A one-wide lane with a repeated position and short rollbacks during a sprint. */
    private static void unevenSprint(FakePlayer owner, LilyGround ground, Vec3 start) {
        var level = owner.serverLevel();
        var actor = LilyUpdateContent.FIGURE.get().create(level);
        for (int side : new int[]{-1, 1}) for (int i = -4; i <= 52; ++i)
            for (int y = 0; y < 3; ++y)
                level.setBlock(BlockPos.containing(start.add(side, y, i)), Blocks.STONE.defaultBlockState(), 2);
        owner.setPos(start);
        owner.setOnGround(true);
        owner.getAbilities().flying = false;
        owner.setSprinting(true);
        Vec3 pos = LilyBrain.arrival(ground, owner);
        check(pos != null, "lane arrival");
        actor.setPos(pos);
        var brain = new LilyBrain(ground, owner, pos, false, p -> false);
        int walkTicks = 0;
        double min = 1, maxGap = 0;
        for (int t = 1; t <= 100; ++t) {
            // +.95 followed by -.475, then ordinary updates. Simulate the catch-up too.
            int sample = switch (t < 52 ? 0 : t % 23) {
                case 11 -> t + 1;
                case 12, 13, 14 -> t - 1;
                default -> t;
            };
            if (t >= 74 && t < 90) sample = t | 1; // Eight two-step/zero-step pairs.
            owner.setPos(start.add(0, 0, .28 * Math.min(36, sample) + .475 * Math.max(0, sample - 36)));
            double before = actor.getZ();
            check(brain.tick(owner, actor), "sprint tracking");
            if (t >= 52) {
                if (actor.move() != LilyMove.RUN) walkTicks++;
                min = Math.min(min, actor.getZ() - before);
                maxGap = Math.max(maxGap, owner.getZ() - actor.getZ());
                check(owner.getZ() - actor.getZ() > .65, "sprint spacing");
            }
        }
        double turn = actor.getZ();
        for (int i = 1; i <= 24; ++i) {
            owner.setYRot(180);
            owner.yBodyRot = 180;
            owner.setPos(start.add(0, 0, .28 * 36 + .475 * (64 - i)));
            check(brain.tick(owner, actor), "turn tracking");
        }
        System.out.printf(Locale.ROOT, "LILY_UNEVEN walk=%d min=%.4f maxGap=%.4f turn=%.4f%n",
                walkTicks, min, maxGap, actor.getZ() - turn);
        check(walkTicks == 0 && min > .25 && maxGap < 3, "uneven sprint pace");
        check(actor.getZ() < turn - 1, "genuine reversal");
        actor.discard();
        for (int side : new int[]{-1, 1}) for (int i = -4; i <= 52; ++i)
            for (int y = 0; y < 3; ++y)
                level.setBlock(BlockPos.containing(start.add(side, y, i)), Blocks.AIR.defaultBlockState(), 2);
    }

    private static void route(LilyGround ground, Vec3 start) {
        var path = new LilyPath();
        var goal = start.add(0, 0, 5);
        check(!ground.direct(start, goal), "detour setup");
        long[] times = new long[400];
        long bytes = 0;
        int found = 0, totalSlices = 0;
        for (int i = -80; i < times.length; i++) {
            path.begin(start, goal);
            long allocated = BEAN.getCurrentThreadAllocatedBytes();
            long t0 = System.nanoTime();
            LilyPath.Status status;
            int slices = 0;
            do {
                status = path.advance(ground, 350000);
                check(++slices < 150, "search did not terminate");
            } while (status == LilyPath.Status.SEARCHING);
            long ns = System.nanoTime() - t0;
            long delta = BEAN.getCurrentThreadAllocatedBytes() - allocated;
            if (i < 0) continue;
            times[i] = ns;
            bytes += delta;
            totalSlices += slices;
            if (status == LilyPath.Status.FOUND) {
                found++;
                Vec3 at = start, next;
                while ((next = path.next(at)) != null) {
                    check(ground.direct(at, next), "obstructed segment");
                    at = next;
                }
                check(ground.direct(at, goal), "obstructed goal");
            } else check(status == LilyPath.Status.EXHAUSTED, "missing route");
        }
        report("detour", times, bytes);
        System.out.println("LILY_DETOUR found=" + found + "/" + times.length
                + " meanSlices=" + (double) totalSlices / times.length);
        check(found > 0, "never completed detour");
    }

    private static void report(String label, long[] times, long bytes) {
        Arrays.sort(times);
        int n = times.length;
        System.out.printf(Locale.ROOT, "LILY_PERF %s n=%d median=%.2fus p95=%.2fus p99=%.2fus max=%.2fus meanBytes=%d%n",
                label, n, times[n/2]/1e3, times[n*95/100]/1e3, times[n*99/100]/1e3, times[n-1]/1e3, bytes/n);
    }

    private static void check(boolean ok, String name) {
        if (!ok) throw new AssertionError(name);
    }
}
