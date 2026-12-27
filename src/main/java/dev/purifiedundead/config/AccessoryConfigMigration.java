package dev.purifiedundead.config;

import java.nio.file.*;
import java.io.IOException;
import java.util.Set;

/** Copy old balance sections once before either config spec loads; never overwrite user edits. */
public final class AccessoryConfigMigration {
    private AccessoryConfigMigration() {}

    public static final Set<String> SECTIONS =
            Set.of(
                    "talisman",
                    "ferin",
                    "groth",
                    "julius",
                    "guardians",
                    "ulv",
                    "eleine",
                    "hoenir",
                    "faden",
                    "whiteWitchRelics",
                    "individual");

    public static boolean accessory(String key) {
        return SECTIONS.contains(key.split("\\.")[0]);
    }

    public static void prepare(Path directory) {
        Path old = directory.resolve("purified_undead-common.toml");
        Path next = directory.resolve("purified_undead-accessories.toml");
        Path slate = directory.resolve("purified_undead-slate.toml");
        if (Files.exists(next)) return;
        boolean hasCommon = Files.isRegularFile(old);
        if (!hasCommon && !Files.isRegularFile(slate)) return;
        try {
            var migrated = com.electronwill.nightconfig.core.CommentedConfig.inMemory();
            if (hasCommon) {
                var source =
                        new com.electronwill.nightconfig.toml.TomlParser().parse(Files.readString(old));
                for (String section : SECTIONS) {
                    if (source.contains(section)) migrated.set(section, source.get(section));
                }
            }
            if (Files.isRegularFile(slate)) {
                var previous =
                        new com.electronwill.nightconfig.toml.TomlParser()
                                .parse(Files.readString(slate));
                if (previous.contains("slate.shiningGuardianHealthBonus")) {
                    String key = "individual.shining_guardian_treasure.maxHealthBonus";
                    if (!migrated.contains(key))
                        migrated.set(key, previous.get("slate.shiningGuardianHealthBonus"));
                    Path slateBackup =
                            directory.resolve("purified_undead-slate.before-accessories.toml");
                    if (!Files.exists(slateBackup)) Files.copy(slate, slateBackup);
                }
            }
            if (migrated.isEmpty()) return;
            String out = new com.electronwill.nightconfig.toml.TomlWriter().writeToString(migrated);
            Path backup = directory.resolve("purified_undead-common.before-accessories.toml");
            if (hasCommon && !Files.exists(backup)) Files.copy(old, backup);
            Path temporary =
                    Files.createTempFile(directory, "purified-undead-accessories-", ".tmp");
            try {
                Files.writeString(temporary, out);
                Files.move(
                        temporary,
                        next); // No replacement: preserve a concurrently created user file.
            } finally {
                Files.deleteIfExists(temporary);
            }
        } catch (IOException | RuntimeException failure) {
            throw new IllegalStateException(
                    "Cannot safely migrate accessory config: " + next, failure);
        }
    }
}
