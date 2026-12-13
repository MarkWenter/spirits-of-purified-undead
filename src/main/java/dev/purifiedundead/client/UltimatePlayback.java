package dev.purifiedundead.client;

/** Visual clock only. Server casts and hit tests never sample the animation. */
final class UltimatePlayback {
    private UltimatePlayback() {}

    static final float ROAR_RADIUS = 23.1F;
    static final float TALON_SCALE = .205F;
    static final float LANCE_SCALE = .355F;
    static final float THORN_CONTACT = 2F / 20;
    static final float WOLF_CONTACT = 5F / 30;

    // Keep the first three ticks and the twelve-tick recovery at normal speed.
    // Only stretch the sustained claw marks to cover the extra rank-dependent hits.
    static float wolfSeconds(float age, int rank) {
        if (age <= 3) return WOLF_CONTACT * age / 3;
        int last = (rank - 1) * 3;
        if (age <= 6) return WOLF_CONTACT + (age - 3) * (0.30F - WOLF_CONTACT) / 3;
        if (age < last) return .30F + (age - 6) * .12F / (last - 6);
        return Math.min(1.2F, .42F + (age - last) * .78F / 12);
    }

    // A pressure front dissipates at its maximum radius. Scaling it back to zero
    // would draw a second, inward-moving wave for a hit that already happened.
    static float roarOpacity(float age, int wave) {
        float ticks = age - 6 * (wave + 1);
        if (ticks < 0 || ticks >= 12) return 0;
        return Math.min(1, (12 - ticks) * .25F);
    }

    static float talonX(int finger) {
        return (finger + 1) / TALON_SCALE;
    }

    // The model's +X points forward. The server's lateral axis is local -Z.
    static float talonZ(int finger) {
        return (finger % 2 == 0 ? .35F : -.45F) / TALON_SCALE;
    }
}
