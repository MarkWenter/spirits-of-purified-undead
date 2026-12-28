package dev.purifiedundead.blightedarmaments;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.Properties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.*;

class ArmamentPropertiesTest {
    @TempDir Path directory;

    @Test
    void startupCopiesEveryBundledTemplateOnlyWhenMissing() throws Exception {
        var sizes = Map.of("breathgold", 27, "immaculate-tools", 8, "royal-knight", 9,
                "ultimates", 28, "spirit-weapons", 31, "spirit-armory", 28, "spirit-arsenal", 39);
        for (var entry : sizes.entrySet()) {
            String file = "purified_undead-" + entry.getKey() + ".properties";
            Path path = directory.resolve(file);
            new ArmamentProperties(path);
            try (var template = getClass().getResourceAsStream("/defaults/" + file)) {
                assertNotNull(template, file);
                assertArrayEquals(template.readAllBytes(), Files.readAllBytes(path), file);
            }
            var values = new Properties();
            try (var reader = Files.newBufferedReader(path)) {
                values.load(reader);
            }
            assertEquals(entry.getValue(), values.size(), file);
            String custom = "# Existing settings\ncustom.key=abc\n";
            Files.writeString(path, custom);
            new ArmamentProperties(path);
            assertEquals(custom, Files.readString(path), file);
        }
    }

    @Test
    void readsBomAndFallsBackPerInvalidNumberWithoutMutatingTheFile() throws Exception {
        Path file = directory.resolve("custom.properties");
        String custom = "\uFEFFrepairTicks=321\nflailDamage=0.0\nbowSpread=90.0\n"
                + "large=71\nempty=\ninvalid=NaN\ninfinite=Infinity\nnegative=-1.5\n";
        Files.writeString(file, custom);
        var settings = new ArmamentProperties(file);
        assertEquals(321, settings.integer("repairTicks", 600, 1, 72000));
        assertEquals(0F, settings.decimal("flailDamage", 5, 0, 1024));
        assertEquals(90F, settings.decimal("bowSpread", 18, 0, 90));
        for (String key : new String[]{"large", "empty", "missing"})
            assertEquals(3, settings.integer(key, 3, 1, 70));
        for (String key : new String[]{"invalid", "infinite", "negative", "missing"})
            assertEquals(.25F, settings.decimal(key, .25F, 0, 1));
        assertEquals(custom, Files.readString(file));
    }

    @Test
    void malformedEscapesDoNotPublishAPartialConfiguration() throws Exception {
        Path file = directory.resolve("bad.properties");
        String custom = "repairTicks=123\nmalformed=\\uZZZZ\n";
        Files.writeString(file, custom);
        assertEquals(600, new ArmamentProperties(file).integer("repairTicks", 600, 1, 72000));
        assertEquals(custom, Files.readString(file));
        assertThrows(IllegalStateException.class,
                () -> new ArmamentProperties(directory.resolve("missing.properties")));
        assertFalse(Files.exists(directory.resolve("missing.properties")));
    }
}
