package dev.purifiedundead.lilyupdate.client;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class LilyBoundaryTest {
    private static final Path JAVA = Path.of("src/main/java/dev/purifiedundead");
    private static final Path MODULE = JAVA.resolve("lilyupdate");
    private static final Path ASSETS = Path.of("src/main/resources/assets/purified_undead");

    @Test void mainModUsesOnlyTheBootstrapAndTeleportNotification() throws IOException {
        try (var files = Files.walk(JAVA)) {
            for (Path file : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                if (file.startsWith(MODULE)) continue;
                String code = Files.readString(file);
                if (!code.contains("dev.purifiedundead.lilyupdate")) continue;
                assertTrue(file.equals(JAVA.resolve("PurifiedUndead.java"))
                        || file.equals(JAVA.resolve("mixin/LilyTeleportMixin.java")), file.toString());
                assertFalse(code.replace("dev.purifiedundead.lilyupdate.LilyUpdateContent", "")
                        .contains("dev.purifiedundead.lilyupdate"), file.toString());
            }
        }
    }

    @Test void gameplayAdaptersAndRendererStayOutOfNavigation() throws IOException {
        try (var files = Files.walk(MODULE)) {
            for (Path file : files.filter(p -> p.toString().endsWith(".java")).toList()) {
                String source = Files.readString(file);
                String name = file.getFileName().toString();
                if (!name.equals("LilyConnections.java")) {
                    for (String dependency : List.of("dev.purifiedundead.content.", "dev.purifiedundead.entity.",
                            "dev.purifiedundead.combat.", "dev.purifiedundead.keepsake.", "top.theillusivec4.curios.")) {
                        assertFalse(source.contains(dependency), name + " imports " + dependency);
                    }
                }
                if (file.startsWith(MODULE.resolve("client"))) continue;
                assertFalse(source.contains("net.minecraft.client."), name);
                if (!name.equals("LilyUpdateContent.java")) {
                    assertFalse(source.contains("lilyupdate.client."), name);
                }
                if (!name.equals("LilyFigure.java")) assertFalse(source.contains("software.bernie.geckolib"), name);
            }
        }
    }

    @Test void everyAppearanceSuppliesTheRigAndTimingUsedByThePlayer() throws IOException {
        assertEquals(LilyClips.NAMES.length, LilyClips.SECONDS.length);
        assertEquals(LilyClips.NAMES.length, LilyClips.LOOP.length);
        assertEquals(LilyClips.NAMES.length, Set.of(LilyClips.NAMES).size());
        for (String id : List.of("lily", "lily_blighted", "lily_corrupted")) {
            JsonObject geometry = json("geo/lily/" + id + ".geo.json")
                    .getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
            Set<String> bones = new HashSet<>();
            for (var bone : geometry.getAsJsonArray("bones")) {
                String name = bone.getAsJsonObject().get("name").getAsString();
                assertTrue(bones.add(name), name);
            }
            assertTrue(bones.containsAll(List.of("Root", "Body", "Head", "Chest", "IrisL", "IrisR",
                    "HairInertia", "Pendant")), id);
            assertTrue(Files.isRegularFile(ASSETS.resolve("textures/entity/lily/" + id + ".png")));
            var animations = json("animations/lily/" + id + ".animation.json").getAsJsonObject("animations");
            for (int i = 0; i < LilyClips.NAMES.length; i++) {
                String name = "animation.lily." + LilyClips.NAMES[i];
                var clip = animations.getAsJsonObject(name);
                assertNotNull(clip, id + " " + name);
                assertEquals(LilyClips.SECONDS[i], clip.get("animation_length").getAsFloat(), 0.0001f, name);
                assertEquals(LilyClips.LOOP[i], clip.has("loop") && clip.get("loop").getAsBoolean(), name);
                var animated = clip.getAsJsonObject("bones").keySet();
                assertTrue(bones.containsAll(animated), id + " " + name);
                if (LilyClips.NAMES[i].startsWith("pray_") && !LilyClips.NAMES[i].equals("pray_hold")) {
                    assertTrue(animated.containsAll(List.of("Chest", "Head", "ArmR", "ArmL", "ElbowR", "ElbowL")), name);
                    assertTrue(java.util.Collections.disjoint(animated, List.of("Root", "Body", "FootR", "FootL")), name);
                }
                for (String bone : bones) {
                    if (bone.startsWith("Blight")) assertTrue(animated.contains(bone), name + " " + bone);
                }
            }
        }
    }

    private static JsonObject json(String path) throws IOException {
        return JsonParser.parseString(Files.readString(ASSETS.resolve(path))).getAsJsonObject();
    }
}
