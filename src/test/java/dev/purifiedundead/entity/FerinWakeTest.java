package dev.purifiedundead.entity;

import static org.junit.jupiter.api.Assertions.*;

import dev.purifiedundead.client.FerinSlashEffects;
import dev.purifiedundead.combat.FerinBladeTrajectory;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

class FerinWakeTest {
    @Test
    void bothPalettesAnimateWithIdenticalCoverageAndAnIsolatedWhiteRow() throws Exception {
        var image = ImageIO.read(Path.of("src/main/resources/assets/purified_undead",
                "textures/entity/ferin_slash_dynamic.png").toFile());
        int frames = FerinSlashEffects.FRAMES;
        assertEquals(256, image.getWidth());
        assertEquals(2 * 64 * frames, image.getHeight());
        for (int i = 0; i < frames; i++) {
            double time = (i + .1) / 1.5;
            int warm = FerinSlashEffects.frame(time, false);
            int cool = FerinSlashEffects.frame(time, true);
            assertEquals(i, warm);
            assertEquals(i + frames, cool);
            assertEquals(i, FerinSlashEffects.frame(time + 8, false));
            int changed = 0;
            for (int x = 0; x < 256; x++) {
                for (int y = 0; y < 64; y++) {
                    float v = (y + .5f) / 64;
                    int row = (int)(FerinSlashEffects.atlasV(v, warm) * image.getHeight());
                    int row2 = (int)(FerinSlashEffects.atlasV(v, cool) * image.getHeight());
                    assertEquals(64 * i + y, row);
                    assertEquals(row + frames * 64, row2);
                    int a = image.getRGB(x, row), b = image.getRGB(x, row2);
                    assertEquals(a >>> 24, b >>> 24);
                    if (y == 63) {
                        assertEquals(-1, a);
                        assertEquals(-1, b);
                    }
                    if (y == 57) {
                        assertEquals(255, a >>> 24);
                        assertTrue((a & 255) < (b & 255));
                    }
                    if (image.getRGB(x, (i + 1) % frames * 64 + y) != a) changed++;
                }
            }
            assertTrue(changed > 512, "Frozen atlas tile " + i);
        }
    }

    @Test
    void closingTheRingsDoesNotLeaveAnExposedEnd() {
        for (int stage : new int[] {4, 5}) {
            var mesh = FerinSlashMesh.flight(stage, 7.5, 12);
            var ridge = mesh.stream().filter(q -> q.b().texV() == 57.5f / 64).toList();
            var first = ridge.get(0).a();
            var last = ridge.get(ridge.size() - 1).b();
            if (stage == 4) {
                assertEquals(first.alpha(), last.alpha());
                assertEquals(2, last.texU() - first.texU(), 1e-6);
            } else {
                // The extra quarter-turn must blend into the first turn.
                assertEquals(0, first.alpha());
                assertEquals(0, last.alpha());
                assertTrue(ridge.get(28).b().alpha() >= 250);
                assertEquals(2.5, last.texU() - first.texU(), 1e-6);
            }
        }
    }

    @Test
    void theLitRidgeStaysOnTheServerSweepWithinTheQuadBudget() {
        for (int stage = 1; stage <= 5; stage++) {
            int steps = stage <= 3 ? 80 : 144;
            var mesh = FerinSlashMesh.flight(stage, 9, 24);
            assertTrue(mesh.size() <= steps * 6 + 12);
            int points = 0;
            for (var quad : mesh) {
                var v = quad.b();
                if (v.texV() != 57.5f / 64) continue;
                var tip = FerinBladeTrajectory.blade(stage, ++points / (double)steps, 0).tip();
                assertEquals(tip.right(), v.right(), 1e-7);
                assertEquals(tip.up(), v.up(), 1e-7);
                assertEquals(tip.forward(), v.forward(), 1e-7);
            }
            assertEquals(steps, points);
        }
    }
}
