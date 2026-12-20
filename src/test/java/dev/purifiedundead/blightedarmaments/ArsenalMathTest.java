package dev.purifiedundead.blightedarmaments;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

final class ArsenalMathTest {
    @Test
    void defenseUsesPercentagePoints() {
        assertEquals(7, ArsenalMath.corrode(10, 6, 1, .1F), .0001);
        assertEquals(11, ArsenalMath.corrode(10, 6, 5, .1F), .0001);
        assertEquals(2, ArsenalMath.corrode(1, 1, 10, .1F), .0001);
        assertEquals(20, ArsenalMath.corrode(10, 1, 99, .1F), .0001);
        assertEquals(4, ArsenalMath.corrode(0, 4, 5, .1F), .0001);
    }

    @Test
    void diveHasBaseAndBoundedGrowth() {
        assertEquals(14, ArsenalMath.impact(14, 1, 0, 3));
        assertEquals(3, ArsenalMath.radius(3, 14, 0));
        assertEquals(14, ArsenalMath.radius(3, 14, 200));
        assertTrue(ArsenalMath.impact(14, 1, 8, 3) > ArsenalMath.impact(14, 1, 8, 2));
        assertTrue(ArsenalMath.impact(14, 1, 8, 2) > ArsenalMath.impact(14, 1, 4, 2));
    }

    @Test
    void arcIsARadiusAndHasNoHoles() {
        double step = Math.PI / 3;
        assertTrue(ArsenalMath.sweep(5, 8, 11, step, step, .4));
        assertFalse(ArsenalMath.sweep(-5, -8, 11, step, step, .4));
        assertFalse(ArsenalMath.sweep(0, 12, 11, step, step, .4));
        for (int j = 0; j < 360; j++) {
            double a = Math.toRadians(j);
            boolean found = false;
            for (int k = 1; k <= 6; k++)
                found |=
                        ArsenalMath.sweep(
                                11 * Math.sin(a), 11 * Math.cos(a), 11, k * step, step, .1);
            assertTrue(found);
        }
    }

    @Test
    void batchedLandingRequiresTimeAndRecordedFall() {
        assertTrue(ArsenalMath.validDescent(9.92, 3, 7.8F));
        assertTrue(ArsenalMath.validDescent(2, 1, 0));
        assertFalse(ArsenalMath.validDescent(9.92, 1, 7.8F));
        assertFalse(ArsenalMath.validDescent(9.92, 4, 0));
        assertFalse(ArsenalMath.validDescent(25, 40, 24));
        assertFalse(ArsenalMath.validDescent(-12, 4, 12));
    }
}
