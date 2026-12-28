package dev.purifiedundead;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LilyItemsTest {
    private static final Path RESOURCES = Path.of("src/main/resources");
    private static final String ASSETS = "assets/purified_undead/";
    private static final String DATA = "data/purified_undead/";

    private static JsonObject read(String path) throws IOException {
        return JsonParser.parseString(Files.readString(RESOURCES.resolve(path + ".json"))).getAsJsonObject();
    }

    @Test void itemsHaveModelsTexturesAndTranslations() throws IOException {
        for (String name : List.of("eye_of_purification", "forbidden_experiment_log",
                "lost_keepsake", "white_priestess_vessel")) {
            var model = read(ASSETS + "models/item/" + name);
            assertEquals("purified_undead:item/" + name, model.getAsJsonObject("textures").get("layer0").getAsString());
            var image = ImageIO.read(RESOURCES.resolve(ASSETS + "textures/item/" + name + ".png").toFile());
            assertEquals(name.equals("eye_of_purification") ? 16 : 32, image.getWidth(), name);
            assertEquals(image.getWidth(), image.getHeight(), name);
            for (String lang : List.of("zh_cn", "en_us"))
                assertTrue(read(ASSETS + "lang/" + lang).has("item.purified_undead." + name));
        }
        var tags = read("data/curios/tags/items/white_witch_relic").getAsJsonArray("values");
        assertTrue(java.util.stream.StreamSupport.stream(tags.spliterator(), false).anyMatch(e -> e.getAsString().equals("purified_undead:lost_keepsake")));
    }

    @Test void eyeUsesProgressGatedSerializerAndOnlyTargetsChurch() throws IOException {
        var recipe = read(DATA + "recipes/eye_of_purification");
        assertEquals("purified_undead:eye_of_purification", recipe.get("type").getAsString());
        assertEquals("purified_undead:eye_of_purification", recipe.getAsJsonObject("result").get("item").getAsString());
        var ingredients = recipe.getAsJsonArray("ingredients");
        assertEquals(List.of("minecraft:ender_pearl", "purified_undead:blight_fragment"),
                java.util.stream.StreamSupport.stream(ingredients.spliterator(), false).map(e -> e.getAsJsonObject().get("item").getAsString()).sorted().toList());
        var targets = read(DATA + "tags/worldgen/structure/purification_eye_located").getAsJsonArray("values");
        assertEquals(1, targets.size());
        assertEquals("purified_undead:white_church_ruins", targets.get(0).getAsString());
        assertTrue(read(DATA + "worldgen/structure/white_church_ruins").has("type"));
    }
}
