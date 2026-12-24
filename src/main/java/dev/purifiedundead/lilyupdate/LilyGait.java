package dev.purifiedundead.lilyupdate;

/** Blocks per tick. The running animation must never limit the movement that selects it. */
final class LilyGait {
    static final double GROUND_LIMIT = .525;
    private LilyGait() {}

    static double limit(double pace, double distance, boolean sneaking) {
        // LilyGround.step sweeps up to .55. Keep headroom even at the flight threshold.
        if (sneaking) return .145;
        return Math.min(.55, Math.max(.266, Math.min(GROUND_LIMIT, pace) + .09 + distance * .055));
    }

    static double speed(double pace, double distance, double limit) {
        return Math.min(limit, Math.min(distance, Math.min(GROUND_LIMIT, pace) * .82 + distance * .19));
    }

    static boolean run(double speed, boolean running, boolean sprinting, boolean sneaking) {
        return !sneaking && speed > (running ? .226 : sprinting ? .24 : .26);
    }
}
