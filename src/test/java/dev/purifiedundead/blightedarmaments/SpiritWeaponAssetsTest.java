package dev.purifiedundead.blightedarmaments;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import javax.imageio.ImageIO;

class SpiritWeaponAssetsTest {
    private static final Path RESOURCES = Path.of("src/main/resources");
    private static final Path ASSETS = RESOURCES.resolve("assets/purified_undead");

    private static JsonObject json(Path path) throws IOException {
        return JsonParser.parseString(Files.readString(path)).getAsJsonObject();
    }

    @Test
    void recipesAndIcons() throws IOException {
        var specs =
                Map.of(
                        "guardian_siegrid", List.of(" SI", "S  ", "T  "),
                        "western_merchant", List.of(" C ", "MBM", " M "),
                        "castle_town_maiden", List.of("SCS", "BML", " P "),
                        "fungal_sorcerer", List.of("BCR", " T ", " T "),
                        "elder_crypt_keeper", List.of("DSD", "SES", "DSD"),
                        "fallen_archer", List.of(" WS", "T S", " WS"));
        for (var entry : specs.entrySet()) {
            String id = entry.getKey();
            var icon = ImageIO.read(ASSETS.resolve("textures/item/" + id + ".png").toFile());
            assertEquals(
                    Set.of("elder_crypt_keeper", "fallen_archer").contains(id) ? 16 : 32,
                    icon.getWidth(),
                    id);
            assertEquals(icon.getWidth(), icon.getHeight());
            for (int y = 0; y < icon.getHeight(); y++)
                for (int x = 0; x < icon.getWidth(); x++) {
                    int alpha = icon.getRGB(x, y) >>> 24;
                    assertTrue(alpha == 0 || alpha == 255, id);
                }
            var recipe = json(RESOURCES.resolve("data/purified_undead/recipes/" + id + ".json"));
            assertEquals("minecraft:crafting_shaped", recipe.get("type").getAsString());
            assertEquals(
                    "purified_undead:" + id,
                    recipe.getAsJsonObject("result").get("item").getAsString());
            var rows = recipe.getAsJsonArray("pattern");
            assertEquals(3, rows.size());
            for (int r = 0; r < 3; r++)
                assertEquals(entry.getValue().get(r), rows.get(r).getAsString());
            for (String locale : List.of("zh_cn", "en_us"))
                assertTrue(
                        json(ASSETS.resolve("lang/" + locale + ".json"))
                                .has("item.purified_undead." + id));
        }
    }

    @Test
    void petalWeaponsAndSpectralTools() throws IOException {
        var specs =
                Map.of(
                        "floral_witch", List.of("RCR", "GTG", " T "),
                        "fungi_and_flowers", List.of("M", "P", "F"),
                        "fallen_sentinel", List.of("SIS", "SIS", " T "),
                        "hidden_subject", List.of("LIL", "LDL", " L "),
                        "dark_executioner", List.of("IKI", "IWI", " W "));
        for (var entry : specs.entrySet()) {
            String id = entry.getKey();
            var icon = ImageIO.read(ASSETS.resolve("textures/item/" + id + ".png").toFile());
            assertEquals(
                    Set.of("floral_witch", "fallen_sentinel", "hidden_subject").contains(id)
                            ? 16
                            : 32,
                    icon.getWidth(),
                    id);
            assertEquals(icon.getWidth(), icon.getHeight());
            for (int y = 0; y < icon.getHeight(); y++)
                for (int x = 0; x < icon.getWidth(); x++) {
                    int alpha = icon.getRGB(x, y) >>> 24;
                    assertTrue(alpha == 0 || alpha == 255, id);
                }
            var recipe = json(RESOURCES.resolve("data/purified_undead/recipes/" + id + ".json"));
            assertEquals(
                    id.equals("fungi_and_flowers")
                            ? "purified_undead:center_column"
                            : "minecraft:crafting_shaped",
                    recipe.get("type").getAsString());
            var key = recipe.getAsJsonObject("key");
            if (id.equals("floral_witch")) {
                assertEquals(
                        "minecraft:rose_bush", key.getAsJsonObject("R").get("item").getAsString());
                assertEquals("minecraft:grass", key.getAsJsonObject("G").get("item").getAsString());
            }
            if (id.equals("fungi_and_flowers")) {
                assertEquals(
                        "purified_undead:fungal_sorcerer",
                        key.getAsJsonObject("M").get("item").getAsString());
                assertEquals(
                        "purified_undead:pure_touch",
                        key.getAsJsonObject("P").get("item").getAsString());
                assertEquals(
                        "purified_undead:floral_witch",
                        key.getAsJsonObject("F").get("item").getAsString());
            }
            assertEquals(
                    "purified_undead:" + id,
                    recipe.getAsJsonObject("result").get("item").getAsString());
            var rows = recipe.getAsJsonArray("pattern");
            assertEquals(3, rows.size());
            for (int r = 0; r < 3; r++)
                assertEquals(entry.getValue().get(r), rows.get(r).getAsString());
            for (String locale : List.of("zh_cn", "en_us"))
                assertTrue(
                        json(ASSETS.resolve("lang/" + locale + ".json"))
                                .has("item.purified_undead." + id));
        }
    }

    @Test
    void spiritClipsAndStatusIcon() throws IOException {
        var icon = ImageIO.read(ASSETS.resolve("textures/mob_effect/distant_longing.png").toFile());
        assertEquals(18, icon.getWidth());
        assertEquals(18, icon.getHeight());
        var clips =
                Map.of(
                        "rose_wind",
                        61,
                        "fused_mist",
                        61,
                        "distant_garden",
                        61,
                        "spiral_sword",
                        13,
                        "shade_axe",
                        19,
                        "vat_wave",
                        16);
        for (var entry : clips.entrySet()) {
            var clip = ASSETS.resolve("spirit_effects/" + entry.getKey() + ".gz");
            try (var input =
                    new java.io.DataInputStream(
                            new java.util.zip.GZIPInputStream(Files.newInputStream(clip)))) {
                int count = input.readInt(), frames = input.readInt();
                assertTrue(count >= 3 && count <= 5);
                assertEquals(entry.getValue(), frames);
                for (int j = 0; j < count; j++) {
                    assertEquals(0, input.readUnsignedByte());
                    int vertices = input.readInt(), indices = input.readInt();
                    assertTrue(
                            vertices > 0 && vertices <= 65535 && indices > 0 && indices % 3 == 0);
                    for (int i = 0; i < vertices * 5; i++)
                        assertTrue(Float.isFinite(input.readFloat()));
                    for (int i = 0; i < indices; i++)
                        assertTrue(input.readUnsignedShort() < vertices);
                    for (int i = 0; i < frames * 16; i++)
                        assertTrue(Float.isFinite(input.readFloat()));
                }
                assertEquals(-1, input.read());
            }
        }
    }

    @Test
    void companionRigBindings() throws IOException {
        for (String name : List.of("castle_hound", "merchant_raven")) {
            var model =
                    json(ASSETS.resolve("geo/" + name + ".geo.json"))
                            .getAsJsonArray("minecraft:geometry")
                            .get(0)
                            .getAsJsonObject();
            var bones = new HashSet<String>();
            for (var b : model.getAsJsonArray("bones"))
                assertTrue(bones.add(b.getAsJsonObject().get("name").getAsString()));
            var clips =
                    json(ASSETS.resolve("animations/" + name + ".animation.json"))
                            .getAsJsonObject("animations");
            Set<String> expected =
                    name.equals("castle_hound")
                            ? Set.of("idle", "walk", "run", "bite")
                            : Set.of("idle", "flight", "attack");
            var active = new HashSet<String>();
            for (String state : expected) {
                var clip = clips.getAsJsonObject("animation." + name + "." + state);
                assertNotNull(clip, state);
                boolean attack = state.equals("bite") || state.equals("attack");
                var loop = clip.getAsJsonPrimitive("loop");
                assertTrue(loop.isBoolean(), state);
                assertEquals(!attack, loop.getAsBoolean(), state);
                var tracks = clip.getAsJsonObject("bones").keySet();
                assertTrue(bones.containsAll(tracks));
                active.addAll(tracks);
            }
            if (name.equals("castle_hound"))
                assertTrue(
                        active.containsAll(
                                Set.of("maiden", "lumbar", "pelvis", "paw_right", "heel_left")));
            else
                assertTrue(
                        active.containsAll(
                                Set.of("elbow_left", "primary_right", "outer_left", "tail_right")));
        }
        assertNotEquals(
                -1L,
                Files.mismatch(
                        ASSETS.resolve("textures/entity/castle_hound.png"),
                        ASSETS.resolve("textures/entity/merchant_raven.png")));
    }

    @Test
    void bowAtlasAndJavaRotations() throws IOException {
        for (int i = 0; i < 4; i++) {
            var model = json(ASSETS.resolve("models/item/fallen_archer_" + i + ".json"));
            Set<String> samples = new HashSet<>();
            for (var part : model.getAsJsonArray("elements")) {
                var obj = part.getAsJsonObject();
                if (obj.has("rotation"))
                    assertTrue(
                            Set.of(22.5, 45.0)
                                    .contains(
                                            Math.abs(
                                                    obj.getAsJsonObject("rotation")
                                                            .get("angle")
                                                            .getAsDouble())));
                samples.add(
                        obj.getAsJsonObject("faces").getAsJsonObject("north").get("uv").toString());
            }
            assertTrue(samples.size() > 10);
        }
    }

    @Test
    void companionTracksEndOnTimeAndLoopsJoin() throws IOException {
        for (String name : List.of("castle_hound", "merchant_raven")) {
            var clips =
                    json(ASSETS.resolve("animations/" + name + ".animation.json"))
                            .getAsJsonObject("animations");
            for (String id : clips.keySet()) {
                var clip = clips.getAsJsonObject(id);
                double end = clip.get("animation_length").getAsDouble();
                var bones = clip.getAsJsonObject("bones");
                for (String bone : bones.keySet()) {
                    var tracks = bones.getAsJsonObject(bone);
                    for (String channel : tracks.keySet()) {
                        String label = id + "/" + bone + "/" + channel;
                        var track = tracks.getAsJsonObject(channel);
                        var times =
                                track.keySet().stream()
                                        .sorted(
                                                java.util.Comparator.comparingDouble(
                                                        Double::parseDouble))
                                        .toList();
                        int last = times.size() - 1;
                        assertTrue(last > 0, label);
                        assertEquals(0, Double.parseDouble(times.get(0)), 1e-5, label);
                        assertEquals(end, Double.parseDouble(times.get(last)), 1e-5, label);
                        for (String time : times) {
                            var point = track.getAsJsonArray(time);
                            for (int i = 0; i < 3; i++) {
                                double value = point.get(i).getAsDouble();
                                assertTrue(Double.isFinite(value), label);
                                if ("maiden".equals(bone)) {
                                    // Keep the face anchored in the chest mane throughout every
                                    // clip.
                                    assertEquals("rotation", channel);
                                    assertTrue(Math.abs(value) <= 1, label);
                                }
                            }
                        }
                        if (clip.get("loop").getAsBoolean()) {
                            assertEquals(
                                    track.get(times.get(0)), track.get(times.get(last)), label);
                        }
                    }
                }
            }
        }
    }

    @Test
    void drawnBowStringMeetsTheNock() throws IOException {
        double previous = 0;
        for (int stage = 1; stage <= 3; stage++) {
            var elements =
                    json(ASSETS.resolve("models/item/fallen_archer_" + stage + ".json"))
                            .getAsJsonArray("elements");
            var parts = new java.util.ArrayList<JsonObject>();
            for (var element : elements) parts.add(element.getAsJsonObject());
            var nock = parts.stream().filter(p -> named(p, "Nock")).findFirst().orElseThrow();
            double centerX = (coordinate(nock, "from", 0) + coordinate(nock, "to", 0)) / 2;
            double centerY = (coordinate(nock, "from", 1) + coordinate(nock, "to", 1)) / 2;
            assertTrue(centerX > previous);
            previous = centerX;
            var strings = parts.stream().filter(p -> named(p, "String")).toList();
            assertEquals(2, strings.size());
            var halves = new HashSet<Boolean>();
            for (var string : strings) {
                var rotation = string.getAsJsonObject("rotation");
                assertEquals("z", rotation.get("axis").getAsString());
                double angle = Math.toRadians(rotation.get("angle").getAsDouble());
                double x = coordinate(rotation, "origin", 0);
                double y = coordinate(rotation, "origin", 1);
                double z = coordinate(rotation, "origin", 2);
                halves.add(y > centerY);
                // Intersect the rotated string with the horizontal plane through the arrow.
                assertEquals(centerX, x + (y - centerY) * Math.tan(angle), .002);
                double length = (coordinate(string, "to", 1) - coordinate(string, "from", 1)) / 2;
                assertTrue(length * Math.cos(angle) >= Math.abs(y - centerY));
                assertTrue(z >= coordinate(nock, "from", 2) && z <= coordinate(nock, "to", 2));
            }
            assertEquals(2, halves.size());
        }
    }

    private static boolean named(JsonObject element, String name) {
        return element.has("name") && name.equals(element.get("name").getAsString());
    }

    private static double coordinate(JsonObject part, String field, int axis) {
        return part.getAsJsonArray(field).get(axis).getAsDouble();
    }

    @Test
    void chiefPounceAndLandingUseTheSameSkeleton() throws IOException {
        var skeleton =
                json(ASSETS.resolve("geo/cliff_chief.geo.json"))
                        .getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
        var names = new HashSet<String>();
        for (var bone : skeleton.getAsJsonArray("bones"))
            assertTrue(names.add(bone.getAsJsonObject().get("name").getAsString()));
        var clips =
                json(ASSETS.resolve("animations/cliff_chief.animation.json"))
                        .getAsJsonObject("animations");
        for (var action : List.of("leap", "slam")) {
            var clip = clips.getAsJsonObject("animation.cliff_chief." + action);
            assertTrue(clip.get("animation_length").getAsDouble() > 0);
            var animated = clip.getAsJsonObject("bones").keySet();
            assertTrue(names.containsAll(animated));
            assertTrue(animated.containsAll(List.of("head", "chest", "left_hand", "right_hand")));
        }
        assertTrue(clips.getAsJsonObject("animation.cliff_chief.slam")
                .get("animation_length").getAsDouble() <= 0.5);
    }

    @Test
    void fogPetalsAndEruptionHaveCompleteHorizontalFrames() throws IOException {
        for (var strip : Map.of("wither_petals", 9, "spore_veil", 3, "chief_eruption", 2).entrySet()) {
            var image = ImageIO.read(ASSETS.resolve("textures/effect/" + strip.getKey() + ".png").toFile());
            int count = strip.getValue();
            assertEquals(0, image.getWidth() % count);
            int w = image.getWidth() / count;
            for (int frame = 0; frame < count; frame++) {
                int visible = 0;
                for (int x = frame * w; x < (frame + 1) * w; x++)
                    for (int y = 0; y < image.getHeight(); y++)
                        if ((image.getRGB(x, y) >>> 24) > 32) visible++;
                assertTrue(visible > 0 && visible < w * image.getHeight(), strip.getKey());
            }
        }
    }
}
