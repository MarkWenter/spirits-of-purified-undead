package dev.purifiedundead.foundry;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class FoundryConfigTest {
    private final Gson gson = new Gson();

    @Test
    void migrationRespectsCustomInputsAndLeavesInvalidRowsForStartupValidation() {
        var root = JsonParser.parseString("""
                {"recipes":[null,{"top":"purified_undead:shining_guardian_treasure",
                "bottom":"beacon","output":"example:custom_beacon"},
                {"output":"purified_undead:lost_keepsake"}],"custom":42}
                """).getAsJsonObject();
        var original = root.getAsJsonArray("recipes").deepCopy();
        assertTrue(FoundryRecipes.migrate(root, gson));
        assertEquals(original, root.getAsJsonArray("recipes"));
        assertEquals(42, root.get("custom").getAsInt());
        assertFalse(FoundryRecipes.migrate(root, gson));
    }

    @Test
    void fullFileDefersMissingRecipesInsteadOfInvalidatingTheWholeList() {
        var root = new JsonObject();
        var recipes = new JsonArray();
        root.add("recipes", recipes);
        for (int i = 0; i < 4096; i++) recipes.add(JsonNull.INSTANCE);
        assertFalse(FoundryRecipes.migrate(root, gson));
        assertEquals(4096, recipes.size());
        assertFalse(root.has("blightedRainPart3"));
        assertFalse(root.has("lostKeepsake"));
        recipes.remove(0);
        assertTrue(FoundryRecipes.migrate(root, gson));
        assertEquals(4096, recipes.size());
        assertEquals("purified_undead:still_rain_beacon",
                recipes.get(4095).getAsJsonObject().get("output").getAsString());
        assertFalse(root.has("lostKeepsake"));
        recipes.remove(0);
        assertTrue(FoundryRecipes.migrate(root, gson));
        assertEquals("purified_undead:lost_keepsake",
                recipes.get(4095).getAsJsonObject().get("output").getAsString());
        assertFalse(FoundryRecipes.migrate(root, gson));
    }

    @Test
    void implicitMinecraftIdsMatchRegistryKeysWithoutRewritingInput() {
        var input = JsonParser.parseString("""
                {"top":"coal","bottom":"minecraft:coal","output":"diamond","consumeTop":true}
                """).getAsJsonObject();
        var recipe = FoundryRecipes.decodeRecipe(input, gson);
        assertEquals("minecraft:coal", recipe.top());
        assertEquals("minecraft:coal", recipe.bottom());
        assertEquals("minecraft:diamond", recipe.output());
        assertEquals("coal", input.get("top").getAsString());
        input.addProperty("consumeTop", "false");
        assertThrows(IllegalArgumentException.class, () -> FoundryRecipes.decodeRecipe(input, gson));
    }
}
