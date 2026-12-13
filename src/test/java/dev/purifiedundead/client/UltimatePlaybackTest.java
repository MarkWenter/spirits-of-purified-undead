package dev.purifiedundead.client;

import static org.junit.jupiter.api.Assertions.*;

import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.util.zip.GZIPInputStream;

/** Sample the same meshes and matrices as the client, without starting a render context. */
class UltimatePlaybackTest {
    private static UltimateMesh mesh(String id) throws IOException {
        var stream =
                UltimatePlaybackTest.class.getResourceAsStream(
                        "/assets/purified_undead/ultimates/" + id + ".gz");
        assertNotNull(stream, id);
        try (var in = new DataInputStream(new BufferedInputStream(new GZIPInputStream(stream)))) {
            var data = UltimateMesh.read(in);
            assertEquals(-1, in.read());
            return data;
        }
    }

    private record Box(Vector3f lo, Vector3f hi) {
        float height() {
            return hi.y - lo.y;
        }

        float depth() {
            return hi.x - lo.x;
        }
    }

    private static Box box(UltimateMesh mesh, int index, int frame) {
        var part = mesh.parts().get(index);
        var pose = part.frames()[frame];
        var points = part.vertices();
        var lo = new Vector3f(Float.POSITIVE_INFINITY);
        var hi = new Vector3f(Float.NEGATIVE_INFINITY);
        var v = new Vector3f();
        for (int j = 0; j < points.length; j += 5) {
            v.set(points[j], points[j + 1], points[j + 2]).mulPosition(pose);
            lo.min(v);
            hi.max(v);
        }
        return new Box(lo, hi);
    }

    @Test
    void bladesMakeContactBeforeTheGroundBursts() throws IOException {
        var thorn = mesh("thorn_cleave");
        var wolf = mesh("wolf_slam");
        int slash = Math.round(30 * UltimatePlayback.THORN_CONTACT);
        int slam = Math.round(30 * UltimatePlayback.WOLF_CONTACT);
        assertTrue(box(thorn, 0, slash - 1).lo.y > 0);
        assertEquals(0, box(thorn, 0, slash).lo.y, .01);
        for (int i = 1; i <= 13; i++) assertTrue(box(thorn, i, slash).height() < .01);
        assertTrue(box(thorn, 1, slash + 2).height() > 1);
        for (int i = 0; i < 3; i++) {
            assertTrue(box(wolf, i, slam - 1).lo.y > 0);
            assertEquals(0, box(wolf, i, slam).lo.y, .01);
        }
        assertTrue(box(wolf, 3, slam).height() < .01);
        assertTrue(box(wolf, 3, slam + 3).height() > 1);
    }

    @Test
    void extraHitsExtendOnlyTheSustainedWolfImpact() {
        for (int rank : new int[] {5, 7, 10, 12, 110}) {
            int last = (rank - 1) * 3;
            assertEquals(
                    UltimatePlayback.WOLF_CONTACT, UltimatePlayback.wolfSeconds(3, rank), .00001);
            assertEquals(.42, UltimatePlayback.wolfSeconds(last, rank), .00001);
            assertEquals(1.2, UltimatePlayback.wolfSeconds(last + 12, rank), .00001);
            float previous = 0;
            for (float tick = 0; tick <= last + 12; tick += .25F) {
                float t = UltimatePlayback.wolfSeconds(tick, rank);
                assertTrue(t >= previous && t <= 1.2F);
                previous = t;
            }
        }
    }

    @Test
    void fourOutwardDomesFadeAtFullRadius() throws IOException {
        var wave = mesh("lions_blood_roar");
        assertEquals(8, wave.parts().size());
        for (int i = 0; i < 4; i++) {
            int tick = 6 * (i + 1);
            assertEquals(0, UltimatePlayback.roarOpacity(tick - .01F, i));
            assertEquals(1, UltimatePlayback.roarOpacity(tick, i));
            assertEquals(0, UltimatePlayback.roarOpacity(tick + 12, i));
            assertEquals(1, wave.parts().get(i * 2).surface());
            int frame = tick * 3 / 2;
            assertTrue(box(wave, i * 2, frame - 1).depth() < .01);
            assertEquals(
                    2 * UltimatePlayback.ROAR_RADIUS, box(wave, i * 2, frame + 12).depth(), .01);
        }
    }

    @Test
    void beamHasSixteenBlocksOfReachOnAllEightDamageTicks() throws IOException {
        var beam = mesh("blasphemous_lance");
        assertTrue(box(beam, 11, 44).depth() < .01);
        for (int tick = 30; tick < 110; tick += 10) {
            var axis = box(beam, 11, tick * 3 / 2);
            assertEquals(5, axis.lo.x, .001);
            assertEquals(16, axis.depth() * UltimatePlayback.LANCE_SCALE, .001);
        }
        assertTrue(box(beam, 11, beam.frames() - 1).depth() < .01);
    }

    @Test
    void allNineVolleysLeaveTheFourPortsOnTheServerAxes() throws IOException {
        var rain = mesh("cleansing_needle_rain");
        for (int batch = 0; batch < 9; batch++) {
            int frame = Math.round(batch * 4.5F);
            for (int i = 0; i < 4; i++) {
                int part = 1 + 4 * batch + i;
                var flying = box(rain, part, frame + 3);
                double a = batch * 1.7 + i * Math.PI / 2;
                assertEquals(
                        .65 * Math.sin(a), ((flying.lo.y + flying.hi.y) / 2 - 11) * .195, .003);
                assertEquals(-.65 * Math.cos(a), (flying.lo.z + flying.hi.z) / 2 * .195, .003);
                assertTrue(flying.lo.x > 9 && flying.hi.x < 9 + 10 / .195);
                assertTrue(box(rain, part, frame + 9).depth() < .01);
            }
        }
    }

    @Test
    void fireRisesAtTheEdgeOnAllThreePulses() throws IOException {
        var howl = mesh("blighted_howl");
        assertTrue(box(howl, 1, 10).height() < .01);
        for (int frame : new int[] {15, 30, 45}) {
            var fire = box(howl, 1, frame);
            assertTrue(fire.height() > 5);
            assertTrue(fire.lo.x * .36 < 4.5 && fire.hi.x * .36 > 4.5);
        }
    }

    @Test
    void orbIsOneLocalShellPerMovingEntity() throws IOException {
        var orb = mesh("blighted_orbs");
        assertEquals(1, orb.parts().size());
        for (var pose : orb.parts().get(0).frames())
            assertTrue(pose.equals(new org.joml.Matrix4f()));
        var shell = box(orb, 0, 0);
        assertEquals(0, shell.lo.x + shell.hi.x, .001);
        assertTrue(shell.depth() * .083 < .65);
    }

    @Test
    void fiveFingertipsBreakThroughAtAlternatingOffsets() throws IOException {
        var claws = mesh("wraith_talons");
        for (int i = 0; i < 5; i++) {
            int f = 12 + 3 * i, part = i * 4 + 1;
            assertTrue(box(claws, part, f - 2).height() < .01);
            var tip = box(claws, part, f);
            assertTrue(tip.height() * UltimatePlayback.TALON_SCALE > 1);
            assertTrue(
                    tip.lo.x < UltimatePlayback.talonX(i) && tip.hi.x > UltimatePlayback.talonX(i));
            assertTrue(
                    tip.lo.z < UltimatePlayback.talonZ(i) && tip.hi.z > UltimatePlayback.talonZ(i));
            assertEquals(i + 1, UltimatePlayback.talonX(i) * UltimatePlayback.TALON_SCALE, .001);
            assertEquals(
                    i % 2 == 0 ? .35 : -.45,
                    UltimatePlayback.talonZ(i) * UltimatePlayback.TALON_SCALE,
                    .001);
        }
    }
}
