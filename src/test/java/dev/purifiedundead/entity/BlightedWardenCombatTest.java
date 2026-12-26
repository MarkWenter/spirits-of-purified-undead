package dev.purifiedundead.entity;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class BlightedWardenCombatTest {
    @Test
    void flightReachesTheLockedPointOnTheImpactFrame() {
        var jump = BlightedWardenCombat.Jump.towards(-12, 1, 5);
        double x = 0, y = 0, z = 0, apex = 0;
        for (int age = 8; age < 22; age++) {
            x += jump.x();
            y += jump.verticalStep(age - 8);
            z += jump.z();
            apex = Math.max(apex, y);
            if (age < 21) assertTrue(y > 0);
        }
        assertEquals(-12, x, 1e-6);
        assertEquals(5, z, 1e-6);
        assertTrue(y < 1 && y > .9, "The final step should cross the target floor");
        assertTrue(apex >= 3 && apex <= 5);
    }

    @Test
    void suddenTargetDisplacementCannotProduceAnUnlimitedLaunch() {
        var jump = BlightedWardenCombat.Jump.towards(300, -80, 400);
        assertEquals(16, 14 * Math.hypot(jump.x(), jump.z()), 1e-6);
        assertTrue(Math.abs(jump.verticalStep(0)) < 1);
        assertTrue(jump.verticalStep(13) < 0);
        var near = BlightedWardenCombat.Jump.towards(0, 0, 0);
        assertEquals(0, near.x());
        assertEquals(0, near.z());
        assertTrue(near.verticalStep(0) > 0);
    }

    @Test
    void whipWindowsRespectNormalHitImmunityAndTheForwardLane() {
        assertArrayEquals(new int[] {10, 20, 30, 40},
                java.util.stream.IntStream.rangeClosed(0, 50)
                        .filter(BlightedWardenCombat::whipContact).toArray());
        assertTrue(BlightedWardenCombat.inWhip(6.9, -1.7, 1));
        assertFalse(BlightedWardenCombat.inWhip(-.1, 0, 0));
        assertFalse(BlightedWardenCombat.inWhip(7.1, 0, 0));
        assertFalse(BlightedWardenCombat.inWhip(4, 1.9, 0));
        assertFalse(BlightedWardenCombat.inWhip(3, 0, -3));
    }
}
