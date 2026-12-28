package dev.purifiedundead.lilyupdate;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class LilyGaitTest {
    @Test void aWalkCanAccelerateAndCloseTheGapAtEveryGroundPace() {
        for (double sprint : new double[]{.28, .36, .465, .475, .50, LilyGait.GROUND_LIMIT}) {
            boolean running = false;
            double speed = .215, gap = .215;
            for (int tick = 0; tick < 160; tick++) {
                double pace = tick < 25 ? .215 : sprint;
                double max = LilyGait.limit(pace, gap, false);
                double desired = LilyGait.speed(pace, gap, max);
                speed += Math.max(-.067, Math.min(.067, desired - speed));
                gap += pace - speed;
                running = LilyGait.run(speed, running, tick >= 25, false);
                if (tick == 24) assertFalse(running);
                assertTrue(speed <= .55);
            }
            assertTrue(running);
            assertEquals(sprint, speed, .001);
            assertTrue(gap < .6, "still falling behind at " + sprint);
        }
    }

    @Test void submergedTravelUsesSwimSpeedEvenWithFlightEnabled() {
        for (boolean gliding : new boolean[]{false, true}) {
            assertFalse(LilyGait.fast(.23, .23 * .23, gliding, true));
            assertTrue(LilyGait.slow(.23, gliding, true));
            assertFalse(LilyGait.fast(LilyGait.SWIM_LIMIT, .25, gliding, true));
            assertTrue(LilyGait.fast(.46, .46 * .46, gliding, true));
            assertFalse(LilyGait.slow(.46, gliding, true));
        }
        // The same movement on land still uses the ground and creative-flight rules.
        assertFalse(LilyGait.fast(.46, .46 * .46, false, false));
        assertTrue(LilyGait.fast(.23, .23 * .23, true, false));
    }

    @Test void submergedFlightClosesTheGapBeforeSwimmingResumes() {
        assertFalse(LilyGait.chaseInWater(false, 9, false, true));
        assertTrue(LilyGait.chaseInWater(false, 9, true, false));
        assertTrue(LilyGait.chaseInWater(true, 9, false, false));
        assertTrue(LilyGait.chaseInWater(false, 81, false, true));
        assertTrue(LilyGait.chaseInWater(true, 25, false, true));
        assertFalse(LilyGait.chaseInWater(true, 16, false, true));
        assertFalse(LilyGait.chaseInWater(false, 25, false, true));
    }

    @Test void crouchBrakesAndWalkRunThresholdsDoNotFlicker() {
        assertFalse(LilyGait.run(.245, false, false, false));
        assertTrue(LilyGait.run(.245, false, true, false));
        assertTrue(LilyGait.run(.235, true, false, false));
        assertFalse(LilyGait.run(.235, true, false, true));
        assertEquals(.145, LilyGait.limit(.35, 1, true));
        assertEquals(.03, LilyGait.speed(.35, .03, .55));
    }
}
