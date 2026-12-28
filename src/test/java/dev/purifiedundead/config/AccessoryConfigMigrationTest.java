package dev.purifiedundead.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.*;
import static org.junit.jupiter.api.Assertions.*;

class AccessoryConfigMigrationTest {
    @TempDir Path dir;

    @Test
    void preservesCustomizedValuesAndExistingDestination() throws Exception {
        String old =
                "balanceRevision = 2\n[ferin] # custom section comment\nlifestealRatio = 0.73\n[compatibility]\ncurios = true\n[whiteWitchRelics]\nglobalEffectScale = 1.7\n";
        Files.writeString(dir.resolve("purified_undead-common.toml"), old);
        AccessoryConfigMigration.prepare(dir);
        Path dest = dir.resolve("purified_undead-accessories.toml");
        String copied = Files.readString(dest);
        assertTrue(copied.contains("lifestealRatio = 0.73"));
        assertTrue(copied.contains("globalEffectScale = 1.7"));
        assertFalse(copied.contains("curios"));
        assertEquals(
                old,
                Files.readString(dir.resolve("purified_undead-common.before-accessories.toml")));
        Files.writeString(dest, "# customized independently\n");
        AccessoryConfigMigration.prepare(dir);
        assertEquals("# customized independently\n", Files.readString(dest));
    }

    @Test
    void migratesStandaloneSlateAndPreservesTheOriginal() throws Exception {
        var slate = dir.resolve("purified_undead-slate.toml");
        String original = "[slate]\nshiningGuardianHealthBonus = 0.42\njuliusSprintDamage = 0.7\n";
        Files.writeString(slate, original);
        AccessoryConfigMigration.prepare(dir);
        assertEquals(original, Files.readString(slate));
        assertEquals(original,
                Files.readString(dir.resolve("purified_undead-slate.before-accessories.toml")));
        assertFalse(Files.exists(dir.resolve("purified_undead-common.before-accessories.toml")));
        var config = new com.electronwill.nightconfig.toml.TomlParser()
                .parse(Files.readString(dir.resolve("purified_undead-accessories.toml")));
        assertEquals(0.42, config.<Double>get("individual.shining_guardian_treasure.maxHealthBonus"));
        assertFalse(config.contains("slate"));
    }

    @Test
    void newerIndividualSettingWinsOverTheLegacySlateKey() throws Exception {
        Files.writeString(dir.resolve("purified_undead-common.toml"),
                "[individual.shining_guardian_treasure]\nmaxHealthBonus = 0.78\n");
        Files.writeString(dir.resolve("purified_undead-slate.toml"),
                "[slate]\nshiningGuardianHealthBonus = 0.13\n");
        AccessoryConfigMigration.prepare(dir);
        var config = new com.electronwill.nightconfig.toml.TomlParser()
                .parse(Files.readString(dir.resolve("purified_undead-accessories.toml")));
        assertEquals(0.78, config.<Double>get("individual.shining_guardian_treasure.maxHealthBonus"));
    }

    @Test
    void administrativeLookupIncludesPrivateAndStaticSettingsButNoClientValues() {
        assertEquals(28, ConfigCatalog.values("accessories").keySet().stream()
                .filter(k -> k.startsWith("lostKeepsake.")).count());
        assertEquals(3, ConfigCatalog.value("accessories", "lostKeepsake.prayerCapacity"));
        assertEquals(40, ConfigCatalog.value("accessories", "knightNocturne.sampleTicks"));
        assertEquals(false, ConfigCatalog.value("accessories", "knightNocturne.maidDamage"));
        for (String file : java.util.List.of("common", "slate", "accessories")) {
            assertFalse(ConfigCatalog.values(file).containsKey("knightNocturne.showEcho"));
        }
        assertThrows(IllegalArgumentException.class, () -> ConfigCatalog.values("client"));
        assertThrows(UnsupportedOperationException.class, () -> ConfigCatalog.values("common").clear());
    }

    @Test
    void catalogsSeparateBalanceFromGeneralSettings() {
        assertTrue(ConfigCatalog.values("accessories").containsKey("ferin.lifestealRatio"));
        assertTrue(
                ConfigCatalog.values("accessories")
                        .containsKey("individual.lily_diary.luckPerUndeadType"));
        assertFalse(ConfigCatalog.values("common").containsKey("ferin.lifestealRatio"));
        assertTrue(ConfigCatalog.values("common").containsKey("contract.warriorSlots"));
    }

    @Test
    void malformedLegacyFileCannotPublishPartialDefaults() throws Exception {
        var legacy = dir.resolve("purified_undead-common.toml");
        String broken = "[ferin\nnot valid toml";
        Files.writeString(legacy, broken);
        var error =
                assertThrows(
                        IllegalStateException.class, () -> AccessoryConfigMigration.prepare(dir));
        assertTrue(error.getMessage().contains("Cannot safely migrate"));
        assertEquals(broken, Files.readString(legacy));
        assertFalse(Files.exists(dir.resolve("purified_undead-accessories.toml")));
        try (var files = Files.list(dir)) {
            assertFalse(files.anyMatch(p -> p.toString().endsWith(".tmp")));
        }
    }
}
