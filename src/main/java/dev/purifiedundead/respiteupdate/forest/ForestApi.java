package dev.purifiedundead.respiteupdate.forest;

import dev.purifiedundead.PurifiedUndead;
import dev.purifiedundead.blightedrain.mob.BlightedMobConversions;
import dev.purifiedundead.content.ModEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

import java.util.Map;

/** Read-only view for pack scripts. Does not generate or load terrain. */
public final class ForestApi {
    public static final ResourceKey<Biome> KEY =
            ResourceKey.create(
                    Registries.BIOME,
                    ResourceLocation.fromNamespaceAndPath(
                            PurifiedUndead.MOD_ID, "blighted_forest"));

    private ForestApi() {}

    public static boolean isForest(Level level, BlockPos pos) {
        return level != null
                && pos != null
                && level.dimension() == Level.OVERWORLD
                && !level.isOutsideBuildHeight(pos)
                && level.hasChunkAt(pos)
                && level.getBiome(pos).is(KEY);
    }

    public static Map<String, Object> settings() {
        return Map.of(
                "enabled",
                ForestConfig.enabled(),
                "coverage",
                ForestConfig.coverage(),
                "shallowWaterPercent",
                ForestConfig.water(),
                "treeAttempts",
                ForestConfig.trees(),
                "plantAttempts",
                ForestConfig.plants(),
                "lanternOneIn",
                ForestConfig.lantern(),
                "variantSpawns",
                ForestConfig.spawns(),
                "rainDefault",
                ForestConfig.rainDefault());
    }

    static EntityType<?> mapped(EntityType<?> source) {
        if (source == EntityType.IRON_GOLEM) return ModEntities.BLIGHTED_GOLEM.get();
        if (source == EntityType.EVOKER) return ModEntities.BLIGHTED_KING.get();
        return BlightedMobConversions.targetType(source);
    }

    /** The mapping is independent of weather and of the live spawn toggle. */
    public static String variant(String vanillaId) {
        var id = vanillaId == null ? null : ResourceLocation.tryParse(vanillaId);
        if (id == null || !"minecraft".equals(id.getNamespace())) return "";
        var source = BuiltInRegistries.ENTITY_TYPE.getOptional(id).orElse(null);
        var out = source == null ? null : mapped(source);
        return out == null ? "" : BuiltInRegistries.ENTITY_TYPE.getKey(out).toString();
    }

    public static boolean canSpawn(String vanillaId) {
        return ForestConfig.spawns() && !variant(vanillaId).isEmpty();
    }
}
