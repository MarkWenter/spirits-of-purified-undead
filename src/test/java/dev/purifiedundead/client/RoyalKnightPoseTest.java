package dev.purifiedundead.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.purifiedundead.blightedrain.mob.KnightAction;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertTrue;

class RoyalKnightPoseTest {
    private static JsonObject clip(String name) throws IOException {
        Path path = Path.of("src/main/resources/assets/purified_undead/animations/royal_knight_zombie.animation.json");
        try (var reader = Files.newBufferedReader(path)) {
            return JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("animations")
                    .getAsJsonObject("animation.royal_knight." + name).getAsJsonObject("bones");
        }
    }

    private static Vector3f vector(JsonElement value) {
        JsonArray v = value.getAsJsonArray();
        return new Vector3f(v.get(0).getAsFloat(), v.get(1).getAsFloat(), v.get(2).getAsFloat());
    }

    private static Vector3f sample(JsonElement channel, float seconds) {
        if (channel.isJsonArray()) return vector(channel);
        var keys = new TreeMap<Float, Vector3f>();
        channel.getAsJsonObject().entrySet().forEach(k -> keys.put(Float.parseFloat(k.getKey()), vector(k.getValue())));
        var earlier = keys.floorEntry(seconds);
        var later = keys.ceilingEntry(seconds);
        if (earlier == null) return keys.firstEntry().getValue();
        if (later == null || earlier.getKey().equals(later.getKey())) return earlier.getValue();
        float progress = (seconds - earlier.getKey()) / (later.getKey() - earlier.getKey());
        return earlier.getValue().lerp(later.getValue(), progress);
    }

    private static Quaternionf orientation(JsonObject bones, float seconds, String... chain) {
        var orientation = new Quaternionf();
        for (var joint : chain) {
            var r = sample(bones.getAsJsonObject(joint).get("rotation"), seconds);
            // GeckoLib converts Bedrock rotation signs, then applies the local Z, Y and X rotations.
            float rad = (float)(Math.PI / 180);
            orientation.rotateZ(r.z * rad).rotateY(-r.y * rad).rotateX(-r.x * rad);
        }
        return orientation;
    }

    private static Quaternionf swordGrip(JsonObject bones, float seconds) {
        return orientation(bones, seconds, "hips", "chest", "right_shoulder", "right_elbow", "right_wrist", "sword_grip");
    }

    @Test void relaxedArmHangsAndPatrolLetsTheTipSwingWithoutRollingTheBlade() throws IOException {
        for (var state : new String[]{"relaxed", "patrol"}) {
            var bones = clip(state);
            int duration = state.equals("relaxed") ? 34 : 24;
            float lowestTip = 1, highestTip = -1;
            for (int tick = 0; tick <= duration; tick++) {
                float seconds = tick / 20f;
                var upperArm = orientation(bones, seconds, "hips", "chest", "right_shoulder")
                        .transform(new Vector3f(0, -1, 0));
                var grip = swordGrip(bones, seconds);
                var tip = grip.transform(new Vector3f(0, 1, 0));
                var face = grip.transform(new Vector3f(1, 0, 0));
                assertTrue(upperArm.y < -.9f && tip.y < -.1f && tip.z < -.6f, state + " at " + tick);
                assertTrue(face.x > .99f, state + " blade face at " + tick + " = " + face);
                lowestTip = Math.min(lowestTip, tip.y);
                highestTip = Math.max(highestTip, tip.y);
            }
            if (state.equals("patrol")) assertTrue(highestTip - lowestTip > .45f, "Sword swings with the walking arm");
        }
    }

    private static void assertRaisedGuard(Quaternionf grip, String pose) {
        var tip = grip.transform(new Vector3f(0, 1, 0));
        var face = grip.transform(new Vector3f(1, 0, 0));
        assertTrue(tip.y > .66f && tip.y < .77f && tip.z < -.64f, pose + " tip = " + tip);
        assertTrue(face.x > .99f, pose + " blade face = " + face);
    }

    @Test void knightCarriesTheBladeDiagonallyUpWhenEngaged() throws IOException {
        for (var state : new String[]{"ready", "walk"}) {
            var bones = clip(state);
            int duration = state.equals("walk") ? 24 : 34;
            for (int tick = 0; tick <= duration; tick++) {
                assertRaisedGuard(swordGrip(bones, tick / 20f), state + " at tick " + tick);
            }
        }
    }

    @Test void attacksJoinTheRaisedGuardAndTheThrustLevelsAtContact() throws IOException {
        for (var action : new KnightAction[]{KnightAction.SWEEP, KnightAction.THRUST, KnightAction.CLEAVE}) {
            var bones = clip(action.id);
            assertRaisedGuard(swordGrip(bones, 0), action.id + " start");
            assertRaisedGuard(swordGrip(bones, action.duration / 20f), action.id + " recovery");
        }
        var contact = swordGrip(clip("thrust"), KnightAction.THRUST.contact / 20f);
        assertTrue(contact.transform(new Vector3f(0, 1, 0)).z < -.99f);
        assertTrue(contact.transform(new Vector3f(1, 0, 0)).x > .99f);
    }

    @Test void cleaveTransfersWeightForwardAndCutsDownAtContact() throws IOException {
        var bones = clip("cleave");
        float contact = KnightAction.CLEAVE.contact / 20f;
        var chest = orientation(bones, contact, "hips", "chest").transform(new Vector3f(0, 1, 0));
        var blade = swordGrip(bones, contact).transform(new Vector3f(0, 1, 0));
        assertTrue(chest.z < -.3f, "Torso leans over the leading foot");
        assertTrue(blade.z < -.7f && blade.y < -.1f, "Blade reaches forward and down");
        var lead = sample(bones.getAsJsonObject("right_hip").get("rotation"), contact);
        var rear = sample(bones.getAsJsonObject("left_hip").get("rotation"), contact);
        assertTrue(Math.abs(lead.x - rear.x) > 15, "Legs form a staggered stance");
    }
}
