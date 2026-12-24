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

    @Test void crouchBrakesAndWalkRunThresholdsDoNotFlicker() {
        assertFalse(LilyGait.run(.245, false, false, false));
        assertTrue(LilyGait.run(.245, false, true, false));
        assertTrue(LilyGait.run(.235, true, false, false));
        assertFalse(LilyGait.run(.235, true, false, true));
        assertEquals(.145, LilyGait.limit(.35, 1, true));
        assertEquals(.03, LilyGait.speed(.35, .03, .55));
    }
}
