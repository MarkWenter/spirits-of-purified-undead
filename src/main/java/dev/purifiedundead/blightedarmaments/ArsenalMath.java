package dev.purifiedundead.blightedarmaments;

/** Pure calculations. All distances and velocities are sampled on the server. */
public final class ArsenalMath {
    private ArsenalMath() {}

    static float radius(float base, float max, float height) {
        return Math.max(base, Math.min(max, base + (float) Math.sqrt(Math.max(0, height))));
    }

    static float impact(float base, float bonus, float height, float speed) {
        return base + bonus * (float) Math.sqrt(Math.max(0, height)) * Math.max(0, speed);
    }

    public static float corrode(float raw, float defended, int level, float step) {
        if (!Float.isFinite(raw)
                || raw <= 0
                || !Float.isFinite(defended)
                || defended < 0
                || level < 1
                || defended >= raw * 2) return defended;
        return Math.min(raw * 2, defended + raw * Math.min(2, step * level));
    }

    static boolean sweep(
            double x, double z, double radius, double end, double step, double padding) {
        double d2 = x * x + z * z;
        if (d2 > (radius + padding) * (radius + padding)) return false;
        if (d2 <= padding * padding) return true;
        double mid = end - step / 2;
        return (x * Math.sin(mid) + z * Math.cos(mid))
                >= Math.sqrt(d2) * Math.cos(step / 2 + Math.asin(padding / Math.sqrt(d2)));
    }

    // Keep the teleport guard. A larger downward step must be supported by
    // both the elapsed time and the server's tracked fall before contact.
    static boolean validDescent(double drop, int elapsed, float fall) {
        return Math.abs(drop) <= 8
                || (drop > 8 && drop <= 4 * Math.min(5, elapsed) && fall >= drop - 4);
    }
}
