package dev.purifiedundead.content;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.electronwill.nightconfig.core.UnmodifiableConfig;
import com.electronwill.nightconfig.toml.TomlParser;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.apache.maven.artifact.versioning.DefaultArtifactVersion;
import org.apache.maven.artifact.versioning.VersionRange;
import org.junit.jupiter.api.Test;

/** Use the loader's version comparator, including the MC suffix on real Curios builds. */
class RuntimeDependencyTest {
    @Test
    void supportedVersionsAndExclusions() throws Exception {
        var path = Path.of("src/main/resources/META-INF/mods.toml");
        var file = new TomlParser().parse(Files.readString(path));
        List<UnmodifiableConfig> mods = file.get("dependencies.purified_undead");
        check(mods, "geckolib", true, "4.8.2", "4.8.3", "4.8.4");
        check(mods, "geckolib", false, "4.8.1", "5.0.0");
        check(mods, "curios", true, "5.12.1+1.20.1", "5.14.1+1.20.1");
        check(mods, "curios", false, "5.12.0+1.20.1", "6.0.0");
        check(mods, "patchouli", true, "1.20.1-84-FORGE", "1.20.1-84.1-FORGE", "1.20.1-85-FORGE");
        check(mods, "patchouli", false, "1.20.1-83-FORGE");
        check(mods, "forge", true, "47.3.22", "47.4.23");
        check(mods, "forge", false, "47.3.21", "48.0.0");
    }

    private static void check(
            List<UnmodifiableConfig> mods, String id, boolean expected, String... versions)
            throws Exception {
        var dependency =
                mods.stream().filter(m -> id.equals(m.get("modId"))).findFirst().orElseThrow();
        var range = VersionRange.createFromVersionSpec(dependency.get("versionRange"));
        for (String version : versions)
            assertEquals(
                    expected,
                    range.containsVersion(new DefaultArtifactVersion(version)),
                    id + " " + version + " in " + range);
    }
}
