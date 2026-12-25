package dev.purifiedundead.entity;

import dev.purifiedundead.combat.FerinBladeTrajectory;

import java.util.ArrayList;
import java.util.List;

/** Continuous fan/ring: shared collision curve, emissive blade, colored wake and fine filaments. */
public final class FerinSlashMesh {
    // Four broad UV strips replace the old per-colour geometry. The centre
    // of the hot edge (row 57) is exactly on the authoritative swept tip.
    private static final int[] ROW = {0, 24, 44, 57, 62};
    private static final int STRIDE = ROW.length + 3;

    public static double faceTiltDegrees(int stage) {
        return stage == 2 ? -8 : 8;
    }

    /** Tail remains faint after release, so opposite sweeps cannot become the same solid arc. */
    public static double directionalWeight(double u) {
        return 0.12 + 0.88 * u * u;
    }

    private FerinSlashMesh() {}

    public static List<Quad> sample(int stage, double age) {
        return sample(stage, age, false, 0);
    }

    public static List<Quad> flight(int stage, double age, int lifetime) {
        if (stage < 1
                || stage > 5
                || lifetime <= 0
                || !Double.isFinite(age)
                || age < 0
                || age >= lifetime + 1) return List.of();
        double forming = Math.min(lifetime, FerinBladeTrajectory.sweepEnd(stage) - 1);
        double visualAge =
                1 + Math.min(age, forming) * (FerinBladeTrajectory.sweepEnd(stage) - 1) / forming;
        return sample(
                stage,
                visualAge,
                true,
                Math.min(1, (lifetime + 1 - age) / Math.min(3.0, lifetime)),
                age);
    }

    public static final double OVERHEAD_LIFT_TICKS = 1.2;

    /** Time on the existing third arc for the two-handed apparition. The blade
     * lifts from the previous guard, then lands 35 degrees below horizontal. */
    public static double overheadArcAge(double age) {
        double duration = FerinBladeTrajectory.sweepEnd(3) - 1;
        double t = Math.max(0, Math.min(1, (age - OVERHEAD_LIFT_TICKS) / (duration - OVERHEAD_LIFT_TICKS)));
        double progress = (82 + 35) / 172.0 * t * (2 - t);
        return duration * (1 - Math.sqrt(1 - progress));
    }

    public static List<Quad> overheadLaunch(double age) {
        if (!Double.isFinite(age) || age < OVERHEAD_LIFT_TICKS || age >= FerinBladeTrajectory.sweepEnd(3) + 2)
            return List.of();
        return sample(3, 1 + overheadArcAge(age), true,
                Math.min(1, (FerinBladeTrajectory.sweepEnd(3) + 2 - age) / 2), age);
    }

    public static final double SPIN_HANDOFF = .45;
    public static final double SPIN_START = 1;
    public static final double SPIN_END = 4;
    public static final double SPIN_SETTLE = 1.4;

    public static double smoothPhase(double age, double start, double end) {
        double t = Math.max(0, Math.min(1, (age - start) / (end - start)));
        return t * t * (3 - 2 * t);
    }

    public static double spinProgress(double age) {
        return smoothPhase(age, SPIN_START, SPIN_END);
    }

    /** Match the stationary ring to the turning hips, including the short grip transfer. */
    public static List<Quad> spinLaunch(double age) {
        return timedLaunch(4, age, spinProgress(age));
    }

    public static final double FLIP_GATHER = .94;
    public static final double FLIP_TAKEOFF = 1.1;
    public static final double FLIP_LANDING = 5.9;

    public static double flipProgress(double age) {
        return smoothPhase(age, FLIP_TAKEOFF, FLIP_LANDING);
    }

    public static List<Quad> flipLaunch(double age) {
        return timedLaunch(5, age, flipProgress(age));
    }

    private static List<Quad> timedLaunch(int stage, double age, double progress) {
        int end = FerinBladeTrajectory.sweepEnd(stage);
        if (!Double.isFinite(age) || progress <= 0 || age >= end + 2) return List.of();
        double arcAge = (end - 1) * (1 - Math.sqrt(1 - progress));
        return sample(stage, 1 + arcAge, true, Math.min(1, (end + 2 - age) / 2), age);
    }

    /** Short stationary sweep at the server-confirmed release pose. */
    public static List<Quad> launch(int stage, double age) {
        if (stage < 1 || stage > 5 || !Double.isFinite(age) || age < 0) return List.of();
        double end = FerinBladeTrajectory.sweepEnd(stage);
        if (age >= end + 2) return List.of();
        return sample(stage, Math.min(1 + age, end), true, Math.min(1, (end + 2 - age) / 2), age);
    }

    private static List<Quad> sample(int stage, double age, boolean flying, double flightFade) {
        return sample(stage, age, flying, flightFade, 0);
    }

    private static List<Quad> sample(
            int stage, double age, boolean flying, double flightFade, double effectAge) {
        if (stage < 1
                || stage > 5
                || !Double.isFinite(age)
                || age <= 1
                || age >= FerinBladeTrajectory.activeEnd(stage) + 1) return List.of();
        double progress = FerinBladeTrajectory.progress(stage, age);
        double travel = flying ? 0 : FerinBladeTrajectory.travel(stage, age);
        double fade =
                Math.min(1, (age - 1) * 3)
                        * Math.min(1, FerinBladeTrajectory.activeEnd(stage) + 1 - age);
        if (flying) fade *= flightFade;
        int segments = Math.max(4, (int) Math.ceil(progress * (stage >= 4 ? 144 : 80)));
        List<Quad> result = new ArrayList<>(segments * (STRIDE - 2) + 12);
        double time = flying ? effectAge : 0;
        Vertex[] left = new Vertex[STRIDE], right = new Vertex[STRIDE];
        strip(left, stage, progress, 0, time, fade, section(stage, 0, travel));
        for (int i = 1; i <= segments; i++) {
            double u = i / (double) segments;
            strip(right, stage, progress, u, time, fade, section(stage, progress * u, travel));
            for (int k = 0; k < ROW.length - 1; k++)
                result.add(new Quad(left[k], right[k], right[k + 1], left[k + 1]));
            // Two narrow bevels share the same hot ridge, even seen edge-on.
            for (int k = ROW.length; k < STRIDE - 1; k++)
                result.add(new Quad(left[STRIDE - 1], right[STRIDE - 1], right[k], left[k]));
            Vertex[] swap = left;
            left = right;
            right = swap;
        }
        // Flecks peel away along the tangent only after the blade has passed.
        for (int i = 0; i < 12; i++) {
            double p = .04 + .92 * ((i * .618034 + stage * .17) % 1);
            if (p > progress) continue;
            double passed = (1 - Math.sqrt(1 - p)) * (FerinBladeTrajectory.sweepEnd(stage) - 1);
            double t = ((flying ? time : age - 1) - passed) / 3.2;
            if (t <= 0 || t >= 1) continue;
            Section s = section(stage, p, travel);
            double dx = s.dx / s.bladeLength, dy = s.dy / s.bladeLength, dz = s.dz / s.bladeLength;
            double inv = 1 / Math.max(1e-9, s.normalLength);
            double tx = (s.ny * dz - s.nz * dy) * inv;
            double ty = (s.nz * dx - s.nx * dz) * inv;
            double tz = (s.nx * dy - s.ny * dx) * inv;
            double f = t * (.24 + (i % 4) * .16), r = t * (.13 + (i % 3) * .16);
            double x = s.tip.right() + tx*f + dx*r;
            double y = s.tip.up() + ty*f + dy*r - .16*t*t;
            double z = s.tip.forward() + tz*f + dz*r;
            double h = (.15 + .04*(i%3)) * (1-t), w = .059 * (1-t);
            int a = (int) (225 * fade * (1-t*t));
            result.add(new Quad(
                    new Vertex(x-tx*h, y-ty*h, z-tz*h, 215, 89, 240, 0),
                    new Vertex(x+dx*w, y+dy*w, z+dz*w, 255, 188, 167, a),
                    new Vertex(x+tx*h, y+ty*h, z+tz*h, 255, 244, 208, a),
                    new Vertex(x-dx*w, y-dy*w, z-dz*w, 255, 133, 164, a)));
        }
        return result;
    }

    private static void strip(Vertex[] dst, int stage, double progress, double u,
            double time, double fade, Section s) {
        double p = progress * u;
        double head = smoothPhase(u, 0, .58);
        double taper = Math.sqrt(head * (1 - smoothPhase(u, .84, 1)));
        double weight = stage <= 2 ? .42 + .58 * directionalWeight(u) : .31 + .69 * head;
        double turns = stage == 5 ? 1.25 : 1;
        if (stage >= 4) {
            // Wrap the leading edge smoothly when a ring closes. The final
            // quarter turn of the finisher runs over its first quarter.
            double close = smoothPhase(progress, stage == 4 ? .87 : .71, stage == 4 ? 1 : .80);
            taper += (.78 - taper) * close;
            double leading = .70 + .30 * Math.cos(2 * Math.PI * (p - progress) * turns);
            weight += (leading - weight) * close;
            if (stage == 5 && progress > .80) {
                // The same angle is swept twice, at p and p + 360/450.
                // Crossfade over the last 36 degrees of overlap. Square-root
                // coverage limits the dip from compositing translucent faces.
                double overlap = progress - .80;
                double span = Math.min(.08, overlap);
                weight *= Math.sqrt(smoothPhase(p, overlap - span, overlap)
                        * (1 - smoothPhase(p, progress - span, progress)));
            }
        }
        double angleAlongCut = 2 * Math.PI * turns * p;
        double wave = Math.sin(6 * angleAlongCut - time * 1.3) * Math.cos(3 * angleAlongCut + time * .46);
        double width = taper * (stage < 4 ? .46 : .32);
        double shine = Math.min(1, fade * weight * Math.min(1, taper * 3));
        double inv = 1 / Math.max(1e-9, s.normalLength);
        double angle = Math.toRadians(faceTiltDegrees(stage));
        double bevel = (stage == 2 ? -1 : 1) * s.bladeLength * Math.sin(angle) * inv;
        double cos = Math.cos(angle);
        float texU = (float)(p * turns * (stage >= 4 ? 2 : 1));
        for (int k = 0; k < ROW.length; k++) {
            double depth = (57 - ROW[k]) / 57.0;
            double inset = width * depth * (1 + .23 * Math.max(0, depth) * wave);
            double normal = bevel * inset;
            int alpha = (int)(shine * (k == 0 ? 0 : k == 1 ? 194 : k == 2 ? 239 : 255));
            dst[k] = new Vertex(
                    s.tip.right() - s.dx * inset * cos + s.nx * normal,
                    s.tip.up() - s.dy * inset * cos + s.ny * normal,
                    s.tip.forward() - s.dz * inset * cos + s.nz * normal,
                    255, 255, 255, alpha, texU, (ROW[k] + .5f) / 64);
        }
        dst[STRIDE - 1] = new Vertex(s.tip.right(), s.tip.up(), s.tip.forward(),
                255, 212, 183, (int)(220 * shine));
        for (int side = 0; side < 2; side++) {
            double h = (side == 0 ? -.159 : .159) * taper * inv;
            dst[ROW.length + side] = new Vertex(s.tip.right()+s.nx*h,
                    s.tip.up()+s.ny*h, s.tip.forward()+s.nz*h, 245, 128, 184, 0);
        }
    }

    // The pose and its two tangent samples are common to every vertex at this angle.
    private record Section(FerinBladeTrajectory.Point root, FerinBladeTrajectory.Point tip,
                           double dx, double dy, double dz, double nx, double ny, double nz,
                           double normalLength, double bladeLength) {}

    private static Section section(int stage, double p, double travel) {
        var pose = FerinBladeTrajectory.blade(stage, p, travel);
        var before = FerinBladeTrajectory.blade(stage, Math.max(0, p - 0.001), travel).tip();
        var after = FerinBladeTrajectory.blade(stage, Math.min(1, p + 0.001), travel).tip();
        var root = pose.root();
        var tip = pose.tip();
        double dx = tip.right() - root.right(),
                dy = tip.up() - root.up(),
                dz = tip.forward() - root.forward();
        double tx = after.right() - before.right(),
                ty = after.up() - before.up(),
                tz = after.forward() - before.forward();
        double nx = dy * tz - dz * ty, ny = dz * tx - dx * tz, nz = dx * ty - dy * tx;
        return new Section(root, tip, dx, dy, dz, nx, ny, nz,
                Math.sqrt(nx * nx + ny * ny + nz * nz), Math.sqrt(dx * dx + dy * dy + dz * dz));
    }

    private static final float SOLID_V = 63.5F / 64;

    public record Vertex(
            double right,
            double up,
            double forward,
            int red,
            int green,
            int blue,
            int alpha,
            float texU,
            float texV) {
        public Vertex(
                double right, double up, double forward, int red, int green, int blue, int alpha) {
            this(right, up, forward, red, green, blue, alpha, 0.5F, SOLID_V);
        }

        public boolean texturedFace() {
            return texV < SOLID_V;
        }
    }

    public record Quad(Vertex a, Vertex b, Vertex c, Vertex d) {}
}
