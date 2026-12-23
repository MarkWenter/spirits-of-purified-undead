package dev.purifiedundead.lilyupdate;

import net.minecraft.world.phys.Vec3;

/** A short committed movement. No level or chunk references survive the planning call. */
final class LilyJump {
    private static final double[] SPANS = {.9, 1.45, 2.05, 2.65, 3.2, 3.85, 4.5, 5.2, 6, 6.8, 7.6, 8.4};
    private static final int KICK = 10, DASH = 19;
    private final Vec3 start, end;
    private final boolean drop, twice, rush;
    private final int apex, descend, duration, lift;
    private final double height;
    private int tick;
    private LilyMove move;

    private LilyJump(Vec3 start, Vec3 end, boolean drop, boolean twice, boolean rush) {
        this.start = start;
        this.end = end;
        this.drop = drop;
        this.twice = twice;
        this.rush = rush;
        height = drop ? 0 : twice ? 2.45 : 1.25;
        apex = drop ? 3 : twice ? 18 : 7;
        descend = rush ? 28 : apex;
        double rise = end.y - start.y;
        duration = descend + Math.max(4, (int)Math.ceil(7 * Math.sqrt((height - rise) / 1.25)));
        // A follower already touching a riser must clear its top before translating.
        int vertical = 0;
        if (!drop && rise > .60) {
            while (vertical < apex && altitude(vertical) < rise) vertical++;
        }
        lift = vertical;
        move = drop ? LilyMove.FALL : LilyMove.JUMP;
    }

    static LilyJump plan(LilyGround g, Vec3 from, Vec3 goal, boolean sisters) {
        double dx = goal.x - from.x, dz = goal.z - from.z;
        double distance = Math.hypot(dx, dz);
        if (!(distance > .28 && Double.isFinite(distance)) || !g.clear(from)
                || g.floor(from, .12, .12) == null) return null;
        int attempts = 0;
        for (double probe : SPANS) {
            double d = Math.min(distance, probe);
            if (d > 3.2 && !sisters) break;
            Vec3 here = from.add(dx * (d / distance), 0, dz * (d / distance));
            Vec3 dest = g.floor(here, sisters ? 2.30 : 1.22, 2.5);
            if (dest != null) {
                double rise = dest.y - from.y;
                boolean drop = rise < -.68 && d <= 1.45;
                boolean twice = d > 3.2 || rise > 1.22;
                if (twice && !sisters) return null;
                // Allow a full step where possible, and never target a toe hanging off a ledge.
                if (Math.abs(rise) <= .68 && d <= 1.45 && g.direct(from, dest)) return null;
                Vec3 rear = dest.add(-.28 * Math.signum(dx), 0, -.28 * Math.signum(dz));
                if (g.floor(rear, .12, .12) != null) {
                    LilyJump arc = new LilyJump(from, dest, drop, twice, d > 5.2);
                    if (arc.fits(g)) return arc;
                    if (++attempts >= 4) break;
                }
            }
            if (d >= distance) break;
        }
        return null;
    }

    private boolean fits(LilyGround g) {
        Vec3 at = start;
        for (int i = 1; i <= duration; i++) {
            Vec3 next = point(i);
            if (!g.sweep(at, next)) return false;
            at = next;
        }
        return true;
    }

    private static double riseAt(double t) { return t * (2 - t); }

    private double altitude(int i) {
        if (i > descend) {
            double t = (double)(i - descend) / (duration - descend);
            return height + (end.y - start.y - height) * t * t;
        }
        if (drop || i >= apex) return height;
        if (twice && i >= KICK) return 1.20 + 1.25 * riseAt((i - KICK + 1) / 9.0);
        return twice ? 1.20 * riseAt(i / 9.0) : height * riseAt(i / 7.0);
    }

    private Vec3 point(int i) {
        if (i >= duration) return end;
        double f;
        if (drop) f = i <= apex ? .90 * i / apex : .90 + .10 * (i - apex) / (duration - apex);
        else if (rush && i >= DASH) {
            f = i <= descend ? .30 + .56 * (i - DASH + 1) / (descend - DASH + 1)
                    : .86 + .14 * (i - descend) / (duration - descend);
        } else {
            int until = rush ? DASH - 1 : duration;
            f = Math.max(0, i - lift) / (double)(until - lift) * (rush ? .30 : 1);
        }
        return new Vec3(start.x + (end.x - start.x) * f, start.y + altitude(i),
                start.z + (end.z - start.z) * f);
    }

    boolean needsSisters() {
        return (twice && tick + 1 == KICK) || (rush && tick + 1 == DASH);
    }

    Vec3 advance(LilyGround g, Vec3 from) {
        if (finished()) return null;
        int i = tick + 1;
        Vec3 next = point(i);
        if (!g.sweep(from, next)) return null;
        if (i == duration) {
            Vec3 floor = g.floor(end, .03, .03);
            if (floor == null || Math.abs(floor.y - end.y) > .001) return null;
        }
        tick = i;
        move = finished() ? LilyMove.LAND
                : drop || i > descend ? LilyMove.FALL
                : rush && i >= DASH ? LilyMove.DASH
                : twice && i >= KICK ? LilyMove.DOUBLE_JUMP : LilyMove.JUMP;
        return next;
    }

    LilyMove move() { return move; }
    boolean finished() { return tick >= duration; }
}
