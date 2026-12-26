package dev.purifiedundead.lilyupdate;

import java.util.Arrays;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * One resumable search per follower. The caller schedules slices against the shared
 * server tick budget. All terrain reads happen inside advance, on the server thread.
 */
final class LilyPath {
    enum Status { SEARCHING, FOUND, FAILED, EXHAUSTED }

    private static final int LIMIT = 512, RADIUS = 16, WIDTH = 2 * RADIUS + 1, VERTICAL = 4;
    private static final long TOTAL_NS = 2_000_000L, SLICE_NS = 350_000L;
    private static final int[] DX = {1, -1, 0, 0}, DZ = {0, 0, 1, -1};

    // Allocated only after direct movement and owner trail reuse have both failed.
    private static final class Workspace {
        final short[] cell = new short[WIDTH * WIDTH * (2 * VERTICAL + 1)];
        final Vec3[] point = new Vec3[LIMIT];
        final short[] previous = new short[LIMIT];
        final double[] distance = new double[LIMIT], score = new double[LIMIT];
        final short[] heap = new short[LIMIT], rank = new short[LIMIT];
    }

    private Workspace w;
    private Status status = Status.FAILED;
    private int x0, y0, z0, size, count, expanded, active = -1, edge;
    private long used;
    private Vec3 goal;

    void begin(Vec3 from, Vec3 goal) {
        reset();
        if (!(Math.abs(from.x) <= 30_000_000 && Math.abs(from.z) <= 30_000_000
                && Math.abs(from.y) <= 30_000_000 && from.distanceToSqr(goal) <= 20 * 20)) return;
        if (w == null) w = new Workspace();
        x0 = Mth.floor(from.x);
        y0 = Mth.floor(from.y);
        z0 = Mth.floor(from.z);
        this.goal = goal;
        status = Status.SEARCHING;
        offer(from, -1, 0);
    }

    void reset() {
        if (w != null) {
            Arrays.fill(w.cell, (short)0);
            Arrays.fill(w.point, 0, count, null);
        }
        active = -1;
        size = count = expanded = 0;
        used = 0;
        goal = null;
        status = Status.FAILED;
    }

    int expanded() { return expanded; }

    Status advance(LilyGround ground, long allowanceNanos) {
        if (status != Status.SEARCHING || allowanceNanos <= 0) return status;
        long start = System.nanoTime();
        long slice = Math.min(Math.min(allowanceNanos, SLICE_NS), TOTAL_NS - used);
        // Retain both the open set and the current neighbour index when a slice ends.
        // Complete small detours without imposing extra idle ticks on a fast server.
        // Both the per-follower slice and the shared server budget still apply.
        for (int work = 0; work < 64 && System.nanoTime() - start < slice; work++) {
            if (active < 0) {
                if (size == 0) {
                    status = Status.FAILED;
                    break;
                }
                active = pop();
                expanded++;
                edge = 0;
                Vec3 p = w.point[active];
                if (p.distanceToSqr(goal) < 1.10 && ground.direct(p, goal)) {
                    // Reuse the heap for the reversed chain, omitting the start.
                    size = 0;
                    for (int i = active; i > 0; i = w.previous[i]) w.heap[size++] = (short)i;
                    status = Status.FOUND;
                    break;
                }
                continue;
            }
            visit(ground, DX[edge], DZ[edge]);
            if (status != Status.SEARCHING) break;
            if (++edge == 4) active = -1;
        }
        used += System.nanoTime() - start;
        if (used >= TOTAL_NS) status = Status.EXHAUSTED;
        if (status == Status.EXHAUSTED || status == Status.FAILED) {
            active = -1;
            goal = null;
            size = 0;
            Arrays.fill(w.point, 0, count, null);
        }
        return status;
    }

    Vec3 next(Vec3 from) {
        if (status != Status.FOUND) return null;
        while (size > 0) {
            Vec3 p = w.point[w.heap[size - 1]];
            if (p.distanceToSqr(from) > .045) return p;
            size--;
        }
        return null;
    }

    private void visit(LilyGround ground, int dx, int dz) {
        Vec3 p = w.point[active];
        int x = Mth.floor(p.x) + dx, z = Mth.floor(p.z) + dz;
        if (Math.abs(x - x0) > RADIUS || Math.abs(z - z0) > RADIUS) return;
        // Cardinal edges prevent diagonal corner cutting. A cell can have several floors.
        Vec3 end = ground.support(new Vec3(x + .5, p.y, z + .5), 1.22, .68);
        if (end == null || Math.abs(Mth.floor(end.y) - y0) > VERTICAL) return;
        double dy = end.y - p.y;
        boolean jump = dy > .60001;
        double g = w.distance[active] + Math.hypot(end.x - p.x, end.z - p.z)
                + Math.abs(dy) * .25 + (jump ? 1.5 : 0);
        int prior = w.cell[key(end)] - 1;
        if (prior >= 0 && (w.rank[prior] < 0 || g >= w.distance[prior])) return;
        // Only a candidate that can improve the route needs a full body collision test.
        if (!ground.standable(end)) return;
        if (jump) {
            // Reserve headroom throughout the single jump. Actual motion rechecks each tick.
            Vec3 up = p.add(0, 1.22, 0), across = new Vec3(end.x, up.y, end.z);
            if (!ground.sweep(p, up) || !ground.sweep(up, across) || !ground.sweep(across, end)) return;
        } else if (!ground.direct(p, end)) return;
        offer(end, active, g);
    }

    private int key(Vec3 p) {
        int x = Mth.floor(p.x) - x0 + RADIUS, z = Mth.floor(p.z) - z0 + RADIUS;
        int y = Mth.floor(p.y) - y0 + VERTICAL;
        return x + WIDTH * (z + WIDTH * y);
    }

    private void offer(Vec3 p, int parent, double g) {
        int cell = key(p), id = w.cell[cell] - 1;
        if (id < 0) {
            if (count == LIMIT) {
                status = Status.EXHAUSTED;
                return;
            }
            id = count++;
            w.cell[cell] = (short)(id + 1);
            w.point[id] = p;
            w.rank[id] = (short)size++;
        }
        w.previous[id] = (short)parent;
        w.distance[id] = g;
        // Slightly favour progress over optimality on short-lived moving targets.
        w.score[id] = g + 1.05 * (Math.abs(p.x - goal.x) + Math.abs(p.z - goal.z));
        int at = w.rank[id];
        while (at > 0) {
            int above = (at - 1) / 2;
            if (w.score[w.heap[above]] <= w.score[id]) break;
            put(at, w.heap[above]);
            at = above;
        }
        put(at, id);
    }

    private void put(int slot, int id) {
        w.rank[id] = (short)slot;
        w.heap[slot] = (short)id;
    }

    private int pop() {
        int best = w.heap[0], tail = w.heap[--size], slot = 0;
        while (slot * 2 + 1 < size) {
            int child = slot * 2 + 1;
            if (child + 1 < size && w.score[w.heap[child + 1]] < w.score[w.heap[child]]) child++;
            if (w.score[tail] <= w.score[w.heap[child]]) break;
            put(slot, w.heap[child]);
            slot = child;
        }
        if (size > 0) put(slot, tail);
        w.rank[best] = -1;
        return best;
    }
}
