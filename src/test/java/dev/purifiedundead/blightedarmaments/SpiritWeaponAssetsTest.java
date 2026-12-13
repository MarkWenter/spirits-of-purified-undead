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
}
