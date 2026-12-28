package dev.purifiedundead.entity;

/** Server contact windows and block-space geometry shared with the Warden's animation clock. */
final class BlightedWardenCombat {
    static final int TAKEOFF = 8;
    static final int LANDING = 22;
    static final int LEAP_END = 32;
    static final int WHIP_END = 50;
    static final double JUMP_RANGE = 16;
    static final double WHIP_RANGE = 7;
    static final double SLAM_RADIUS = 3.5;
    private static final int FLIGHT = LANDING - TAKEOFF;

    private BlightedWardenCombat() {}

    static boolean whipContact(int age) {
        return age >= 10 && age <= 40 && age % 10 == 0;
    }

    static boolean inWhip(double forward, double side, double footHeight) {
        return forward >= 0 && forward <= WHIP_RANGE && Math.abs(side) <= 1.8
                && Math.abs(footHeight) <= 2;
    }

    /** Discrete arc derivatives, not absolute coordinates. A wall always wins over the impulse. */
    record Jump(double x, double y, double z, double lift) {
        static Jump towards(double dx, double dy, double dz) {
            double distance = Math.hypot(dx, dz);
            double scale = JUMP_RANGE / Math.max(JUMP_RANGE, distance);
            double rise = Math.max(-2, Math.min(2, dy)) - .08;
            return new Jump(dx * scale / FLIGHT, rise / FLIGHT, dz * scale / FLIGHT,
                    2 + Math.min(JUMP_RANGE, distance) / 10);
        }

        double verticalStep(int step) {
            return y + 4 * lift * (FLIGHT - 1 - 2 * step) / (FLIGHT * FLIGHT);
        }
    }
}
