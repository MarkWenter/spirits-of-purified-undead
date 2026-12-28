package dev.purifiedundead.lilyupdate.client;

import com.google.gson.JsonParser;
import dev.purifiedundead.lilyupdate.LilyMove;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LilySeatTest {
    @Test void groundTravelOnly() {
        for (LilyMove move : LilyMove.values()) {
            assertEquals(move == LilyMove.WALK || move == LilyMove.RUN, LilyRide.groundGait(move));
        }
    }

    @Test void threeRigsClearTheHoundAndLoopWithoutDrift() throws IOException {
        for (String variant : new String[]{"lily", "lily_blighted", "lily_corrupted"}) {
            Path source = Path.of("src/main/resources/assets/purified_undead/geo/lily", variant + ".geo.json");
            var bones = JsonParser.parseString(Files.readString(source)).getAsJsonObject()
                    .getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject().getAsJsonArray("bones");
            Map<String, Integer> ids = new LinkedHashMap<>();
            Map<String, Vector3f> pivots = new LinkedHashMap<>();
            for (var entry : bones) {
                var bone = entry.getAsJsonObject();
                String name = bone.get("name").getAsString();
                var pivot = bone.getAsJsonArray("pivot");
                ids.put(name, ids.size());
                if (pivot == null) continue;
                pivots.put(name, new Vector3f(-pivot.get(0).getAsFloat(),
                        pivot.get(1).getAsFloat(), pivot.get(2).getAsFloat()));
            }
            LilySeat seat = new LilySeat(ids, 9);
            for (boolean run : new boolean[]{true, false}) {
                var first = new float[9 * ids.size()];
                seat.apply(first, 0, .3f, run);
                assertArrayEquals(new float[first.length], first);
                seat.apply(first, 1, 0, run);
                for (int i = 1; i <= 32; i++) {
                    float[] pose = new float[first.length];
                    seat.apply(pose, 1, (float)(i * Math.PI / 16), run);
                    if (i == 32) assertArrayEquals(first, pose, .0001f);
                    float hipHeight = (pivots.get("ThighR").y + pose[ids.get("Body") * 9 + 4]) * .61f;
                    float seatHeight = 13.8f * LilyRide.HOUND_SCALE;
                    assertTrue(hipHeight > seatHeight && hipHeight < seatHeight + 2.8f);
                    for (String side : new String[]{"R", "L"}) {
                        Vector3f hip = pivots.get("Thigh" + side);
                        Vector3f knee = new Vector3f(pivots.get("Knee" + side)).sub(hip);
                        int offset = ids.get("Thigh" + side) * 9;
                        knee.rotateX(pose[offset]).rotateY(pose[offset+1]).rotateZ(pose[offset+2]);
                        knee.add(hip).mul(.61f);
                        assertTrue(Math.abs(knee.x) > 4.5f * LilyRide.HOUND_SCALE, variant);
                        assertEquals(Math.signum(hip.x), Math.signum(knee.x));
                        assertTrue(knee.z < -1.5f);
                    }
                }
            }
        }
    }
}
