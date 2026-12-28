package dev.purifiedundead.lilyupdate.client;

import java.util.Map;

/**
 * Bind once per baked model. Angles are absolute local XYZ in Gecko's mirrored rig.
 * No mount state is stored here: each LilyMotion owns its own weight and stride.
 */
final class LilySeat {
    private static final float RAD = (float)(Math.PI / 180);
    private final int hips, chest, head, dress;
    private final int[] thighs = new int[2], knees = new int[2], feet = new int[2];
    private final int[] arms = new int[2], elbows = new int[2], hands = new int[2];
    private final int[] skirts = new int[16], folds = new int[16];

    LilySeat(Map<String, Integer> ids, int stride) {
        hips = ids.get("Body") * stride;
        chest = ids.get("Chest") * stride;
        head = ids.get("Head") * stride;
        dress = ids.getOrDefault("Dress", -1) * stride;
        for (int i = 0; i < 2; i++) {
            String side = i == 0 ? "R" : "L";
            thighs[i] = ids.getOrDefault("Thigh" + side, -1) * stride;
            knees[i] = ids.getOrDefault("Knee" + side, -1) * stride;
            feet[i] = ids.getOrDefault("Foot" + side, -1) * stride;
            arms[i] = ids.getOrDefault("Arm" + side, -1) * stride;
            elbows[i] = ids.getOrDefault("Elbow" + side, -1) * stride;
            hands[i] = ids.getOrDefault("Hand" + side, -1) * stride;
        }
        for (int i = 0; i < skirts.length; i++) {
            String panel = i < 10 ? "0" + i : Integer.toString(i);
            skirts[i] = ids.getOrDefault("Skirt" + panel, -1) * stride;
            folds[i] = ids.getOrDefault("Fold" + panel, -1) * stride;
        }
    }

    private static void mix(float[] p, int j, float w, float x, float y, float z) {
        if (j < 0) return;
        p[j] += w * (x - p[j]);
        p[j+1] += w * (y - p[j+1]);
        p[j+2] += w * (z - p[j+2]);
    }

    private static void turn(float[] p, int j, float w, float x, float y, float z) {
        mix(p, j, w, x * RAD, y * RAD, z * RAD);
    }

    // Radial panels lift over the knees in front, then fall over the flanks.
    private static final float[] LIFT = {27, 26, 21, 13, 4, -3, -9, -13, -14};
    private static final float[] FLARE = {0, 4, 8, 11, 10, 7, 5, 3, 0};

    void apply(float[] p, float w, float phase, boolean run) {
        if (w <= 0 || thighs[0] < 0 || thighs[1] < 0 || knees[0] < 0 || knees[1] < 0) return;
        float sway = (float)Math.sin(phase);
        float bob = (float)Math.cos(2 * phase + 1.04f);
        float follow = (float)Math.cos(2 * phase + .32f);
        // Hound back 13.8 px, rider hip 17.58 px. Both origins remain at ground level.
        float seat = (13.8f + (run ? .38f : .16f)) * LilyRide.HOUND_SCALE / .61f + 3.15f - 17.58f;
        mix(p, hips + 3, w, -.11f * sway, seat + (run ? .46f : .2f) * bob
                + 9.2f * (1 - w), 1.96f + .13f * follow);
        turn(p, hips, w, (run ? -3 : -1) * sway, -1.5f * sway, 1.8f * sway);
        turn(p, chest, w, (run ? -18 : -12) + 2.2f * follow, 1.6f * sway, -2.4f * sway);
        turn(p, head, w, (run ? 13 : 9) - 1.5f * bob, -.8f * sway, 1.0f * sway);
        for (int i = 0; i < 2; i++) {
            int side = i == 0 ? 1 : -1;
            // Fold each shin down and slightly back after opening the thighs around the rib cage.
            turn(p, thighs[i], w, 23 + bob, -20 * side, (43 + follow) * side);
            turn(p, knees[i], w, -39 - 2 * follow, 0, -44 * side);
            turn(p, feet[i], w, 7 + 1.8f * follow, side, -3 * side);
            turn(p, arms[i], w, (run ? 31 : 33) + 2 * bob, -8 * side, 32 * side);
            turn(p, elbows[i], w, 25 - 3 * follow, -12 * side, side);
            turn(p, hands[i], w, -19, -6 * side, -3 * side);
        }
        if (dress < 0) return;
        turn(p, dress, w, 0, 0, -.8f * sway);
        mix(p, dress + 6, w, 1.46f, .82f, 1.23f);
        for (int i = 0; i < skirts.length; i++) {
            int k = Math.min(i, 16 - i);
            int side = i <= 8 ? 1 : -1;
            turn(p, skirts[i], w, LIFT[k] + follow, 0, FLARE[k] * side);
            turn(p, folds[i], w, -LIFT[k] * .36f + 1.8f * sway, 0, -FLARE[k] * side * .6f);
        }
    }
}
