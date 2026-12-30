package dev.purifiedundead.blightedarmaments;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class BlightedMobSettingsTest {
    @TempDir Path directory;

    @Test
    void coversEveryVariantIncludingHorseRollsAndExistingKnightConfig() throws Exception {
        Path config = directory.resolve(BlightedMobSettings.FILE);
        var settings = new BlightedMobSettings(new ArmamentProperties(config));
        var defaults = new Properties();
        try (var reader = Files.newBufferedReader(config)) {
            defaults.load(reader);
        }
        var ids = JsonParser.parseString(Files.readString(Path.of(
                "src/main/resources/data/purified_undead/tags/entity_types/blighted_creatures.json")))
                .getAsJsonObject().getAsJsonArray("values");
        for (var id : ids) {
            String key = id.getAsString().split(":")[1];
            if (key.equals("royal_knight_zombie")) {
                assertTrue(Files.exists(Path.of(
                        "src/main/resources/defaults/purified_undead-royal-knight.properties")));
                continue;
            }
            var profile = settings.profile(key);
            assertNotNull(profile, key);
            boolean equine = key.equals("blighted_horse") || key.equals("blighted_donkey");
            String suffix = equine ? ".healthMultiplier" : ".maxHealth";
            assertEquals(equine ? profile.conversionFactor() : profile.maxHealth(),
                    Double.parseDouble(defaults.getProperty(key + suffix)), key);
        }
        assertEquals(38, defaults.size());
        assertEquals(12, settings.profile("blighted_shroom").maxHealth());
        assertEquals(40, settings.profile("blighted_treant").maxHealth());
        assertEquals(1, settings.profile("blighted_shroom").damageMultiplier());
        assertEquals(1, settings.profile("blighted_treant").damageMultiplier());
        assertEquals(4, settings.profile("blighted_warden").conversionFactor());
        assertEquals(2000, settings.profile("blighted_warden").maxHealth());
    }

    @Test
    void customEntriesAndBadNumbersAreIndependent() throws Exception {
        Path file = directory.resolve(BlightedMobSettings.FILE);
        String text = """
                blighted_warden.maxHealth=3500
                blighted_warden.damageMultiplier=1.25
                blighted_zombie.maxHealth=50
                blighted_shroom.damageMultiplier=0.75
                blighted_treant.maxHealth=80
                blighted_cow.maxHealth=NaN
                blighted_golem.maxHealth=2000
                blighted_horse.healthMultiplier=3
                blighted_king.damageMultiplier=Infinity
                """;
        Files.writeString(file, text);
        var settings = new BlightedMobSettings(new ArmamentProperties(file));
        assertEquals(3500, settings.profile("blighted_warden").maxHealth());
        assertEquals(7, settings.profile("blighted_warden").conversionFactor());
        assertEquals(1.25, settings.profile("blighted_warden").damageMultiplier());
        assertEquals(2.5, settings.profile("blighted_zombie").conversionFactor());
        assertEquals(20, settings.profile("blighted_cow").maxHealth());
        assertEquals(200, settings.profile("blighted_golem").maxHealth());
        assertEquals(3, settings.profile("blighted_horse").conversionFactor());
        assertEquals(1, settings.profile("blighted_king").damageMultiplier());
        assertEquals(12, settings.profile("blighted_shroom").maxHealth());
        assertEquals(.75, settings.profile("blighted_shroom").damageMultiplier());
        assertEquals(80, settings.profile("blighted_treant").maxHealth());
        assertEquals(1, settings.profile("blighted_treant").damageMultiplier());
        assertEquals(text, Files.readString(file));
    }
}
