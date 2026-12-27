package dev.purifiedundead.blightedrain;

import com.google.gson.JsonParser;
import dev.purifiedundead.content.ModEntities;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.resources.ResourceLocation;
import java.util.Set;
import java.util.HashSet;
import java.nio.file.Files;

/** Small optional immunity file, independent of the deferred future full weather settings UI. */
public final class RainImmunity {
    private static final String LEGACY_DEFAULT = "{\"immuneEntityTypes\": []}\n";
    private static final String DEFAULTS =
            """
            {
              "formatVersion": 2,
              "immuneEntityTypes": [
                "purified_undead:blighted_king",
                "purified_undead:blighted_golem"
              ]
            }
            """;
    private static Set<ResourceLocation> immune = Set.of();

    private RainImmunity() {}

    public static boolean contains(EntityType<?> type) {
        return immune.contains(BuiltInRegistries.ENTITY_TYPE.getKey(type));
    }

    public static void load() {
        var path =
                net.minecraftforge.fml.loading.FMLPaths.CONFIGDIR
                        .get()
                        .resolve("purified_undead-blighted-rain-immunity.json");
        load(path);
    }

    static void load(Path path) {
        try {
            if (Files.notExists(path)) Files.writeString(path, DEFAULTS, StandardOpenOption.CREATE_NEW);
            if (Files.size(path) > 65536)
                throw new IllegalArgumentException("Immunity file exceeds 64 KiB");
            String json = Files.readString(path);
            // Migrate only the exact bytes our previous release generated. An empty versioned
            // list is an explicit opt-out, and custom files keep their original contents.
            if (LEGACY_DEFAULT.equals(json)) {
                Files.writeString(path, DEFAULTS);
                json = DEFAULTS;
            }
            var array = JsonParser.parseString(json).getAsJsonObject().getAsJsonArray("immuneEntityTypes");
            if (array == null || array.size() > 1024)
                throw new IllegalArgumentException("Expected at most 1024 immuneEntityTypes");
            var next = new HashSet<ResourceLocation>();
            for (var value : array) {
                if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString())
                    throw new IllegalArgumentException("Expected entity ID string");
                String name = value.getAsString();
                var id = name.length() <= 256 ? ResourceLocation.tryParse(name) : null;
                if (id == null || !BuiltInRegistries.ENTITY_TYPE.containsKey(id))
                    throw new IllegalArgumentException("Unknown entity ID: " + name);
                next.add(id);
            }
            // Rain checks the source before conversion. Expand only the two vanilla sources,
            // leaving manual spirit use, other mods' subclasses and unrelated bosses unchanged.
            var types = BuiltInRegistries.ENTITY_TYPE;
            if (next.contains(types.getKey(ModEntities.BLIGHTED_KING.get())))
                next.add(types.getKey(EntityType.EVOKER));
            if (next.contains(types.getKey(ModEntities.BLIGHTED_GOLEM.get())))
                next.add(types.getKey(EntityType.IRON_GOLEM));
            immune = Set.copyOf(next);
        } catch (java.io.IOException | RuntimeException failure) {
            com.mojang.logging.LogUtils.getLogger()
                    .warn(
                            "Rain immunity configuration rejected; previous values retained",
                            failure);
        }
    }

    public static void clear() {
        immune = Set.of();
    }
}
