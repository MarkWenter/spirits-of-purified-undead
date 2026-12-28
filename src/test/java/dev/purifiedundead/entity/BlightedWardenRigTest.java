package dev.purifiedundead.entity;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.Set;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

class BlightedWardenRigTest {
    private static final Path ASSETS = Path.of("src/main/resources/assets/purified_undead");

    @Test
    void theRigFitsBothAtlasesAndEveryTrackIsBound() throws Exception {
        var rig = JsonParser.parseString(Files.readString(ASSETS.resolve(
                "models/entity/blighted_warden.json"))).getAsJsonObject();
        int size = rig.get("size").getAsInt();
        for (String suffix : new String[]{"", "_glow"}) {
            var image = ImageIO.read(ASSETS.resolve(
                    "textures/entity/blighted_warden" + suffix + ".png").toFile());
            assertEquals(size, image.getWidth());
            assertEquals(size, image.getHeight());
        }
        Set<String> names = new HashSet<>();
        for (var node : rig.getAsJsonArray("bones")) {
            var bone = node.getAsJsonObject();
            if (bone.has("parent")) assertTrue(names.contains(bone.get("parent").getAsString()));
            assertTrue(names.add(bone.get("name").getAsString()));
            for (var value : bone.getAsJsonArray("boxes")) {
                var box = value.getAsJsonArray();
                assertEquals(8, box.size());
                int w = box.get(3).getAsInt(), h = box.get(4).getAsInt(), d = box.get(5).getAsInt();
                int u = box.get(6).getAsInt(), v = box.get(7).getAsInt();
                assertTrue(w > 0 && h > 0 && d > 0 && u >= 0 && v >= 0);
                assertTrue(u + 2 * (w + d) <= size && v + h + d <= size);
            }
        }
        for (var node : rig.getAsJsonArray("clips")) {
            var clip = node.getAsJsonObject();
            int duration = clip.get("duration").getAsInt();
            for (var item : clip.getAsJsonArray("tracks")) {
                var track = item.getAsJsonObject();
                assertTrue(names.contains(track.get("bone").getAsString()));
                float previous = -1;
                for (var frame : track.getAsJsonArray("frames")) {
                    float tick = frame.getAsJsonArray().get(0).getAsFloat();
                    assertTrue(tick > previous && tick <= duration);
                    previous = tick;
                }
            }
            switch (clip.get("name").getAsString()) {
                case "leap" -> {
                    assertEquals(BlightedWardenCombat.LEAP_END, duration);
                    var shock = scale(clip, "impact_crown");
                    assertTrue(shock.get(1).getAsJsonArray().get(0).getAsFloat() < BlightedWardenCombat.LANDING);
                    assertEquals(BlightedWardenCombat.LANDING, shock.get(2).getAsJsonArray().get(0).getAsInt());
                }
                case "wheel_whip" -> {
                    assertEquals(BlightedWardenCombat.WHIP_END, duration);
                    Set<Integer> strikes = new HashSet<>();
                    for (String arm : new String[]{"right_lash", "left_lash"}) {
                        for (var value : scale(clip, arm)) {
                            var frame = value.getAsJsonArray();
                            if (frame.get(2).getAsFloat() == 1) assertTrue(strikes.add(frame.get(0).getAsInt()));
                        }
                    }
                    for (int t = 0; t <= duration; t++)
                        assertEquals(BlightedWardenCombat.whipContact(t), strikes.contains(t));
                }
                default -> assertEquals("pulse", clip.get("name").getAsString());
            }
        }
    }

    private static JsonArray scale(JsonObject clip, String bone) {
        for (var value : clip.getAsJsonArray("tracks")) {
            var track = value.getAsJsonObject();
            if (bone.equals(track.get("bone").getAsString()) && "scale".equals(track.get("channel").getAsString()))
                return track.getAsJsonArray("frames");
        }
        throw new AssertionError(bone);
    }
}
