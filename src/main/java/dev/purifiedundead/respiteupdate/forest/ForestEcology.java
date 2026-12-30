package dev.purifiedundead.respiteupdate.forest;

import com.mojang.serialization.Codec;

import dev.purifiedundead.PurifiedUndead;
import dev.purifiedundead.blightedrain.mob.BlightedMobConversions;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings.SpawnerData;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.world.BiomeModifier;
import net.minecraftforge.common.world.ModifiableBiomeInfo;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.event.entity.living.MobSpawnEvent.FinalizeSpawn;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;

public final class ForestEcology implements BiomeModifier {
    private static final Codec<ForestEcology> CODEC = Codec.unit(ForestEcology::new);

    private ForestEcology() {}

    public static void register(IEventBus bus) {
        DeferredRegister<Feature<?>> features =
                DeferredRegister.create(Registries.FEATURE, PurifiedUndead.MOD_ID);
        features.register("forest_wetlands", () -> new ForestDecoration(true));
        features.register("forest_groves", () -> new ForestDecoration(false));
        features.register(bus);
        DeferredRegister<Codec<? extends BiomeModifier>> modifiers =
                DeferredRegister.create(
                        ForgeRegistries.Keys.BIOME_MODIFIER_SERIALIZERS, PurifiedUndead.MOD_ID);
        modifiers.register("forest_spawns", () -> CODEC);
        modifiers.register(bus);
        bus.addListener(ForestEcology::placements);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, ForestEcology::specialSpawn);
    }

    @Override
    public Codec<? extends BiomeModifier> codec() {
        return CODEC;
    }

    @Override
    public void modify(
            Holder<Biome> biome, Phase phase, ModifiableBiomeInfo.BiomeInfo.Builder builder) {
        if (phase != Phase.AFTER_EVERYTHING || !biome.is(ForestApi.KEY)) return;
        // The forest's own list already contains variants. Also handle vanilla entries added
        // by datapacks or other biome modifiers. Foreign namespaces remain untouched.
        for (var category : MobCategory.values()) {
            var rows = builder.getMobSpawnSettings().getSpawner(category).listIterator();
            while (rows.hasNext()) {
                var row = rows.next();
                var id = BuiltInRegistries.ENTITY_TYPE.getKey(row.type);
                if (id.getNamespace().equals("minecraft")) {
                    var target = ForestApi.mapped(row.type);
                    if (!ForestConfig.spawns()
                            || target == null
                            || category == MobCategory.MISC
                            || target.getCategory() != category) rows.remove();
                    else
                        rows.set(
                                new SpawnerData(
                                        target, row.getWeight(), row.minCount, row.maxCount));
                } else if (!ForestConfig.spawns()
                        && id.getNamespace().equals(PurifiedUndead.MOD_ID)
                        && (row.type == dev.purifiedundead.respiteupdate.mob.ForestMobs.SHROOM.get()
                                || row.type == dev.purifiedundead.respiteupdate.mob.ForestMobs.TREANT.get()
                                || BlightedMobConversions.nativeType(row.type) != row.type
                                || row.type
                                        == dev.purifiedundead.content.ModEntities.BLIGHTED_KING
                                                .get()
                                || row.type
                                        == dev.purifiedundead.content.ModEntities.BLIGHTED_GOLEM
                                                .get())) rows.remove();
            }
        }
    }

    private static void placements(SpawnPlacementRegisterEvent event) {
        // A pack can add a mapped species which isn't in the default table. Preserve its
        // original ground/water requirement, brightness check and custom spawn predicates.
        for (var source : BuiltInRegistries.ENTITY_TYPE) {
            if (source.getCategory() == MobCategory.MISC) continue;
            var target = ForestApi.mapped(source);
            if (target == null || target.getCategory() != source.getCategory()) continue;
            event.register(
                    target,
                    SpawnPlacements.getPlacementType(source),
                    SpawnPlacements.getHeightmapType(source),
                    (type, level, reason, pos, random) ->
                            SpawnPlacements.checkSpawnRules(source, level, reason, pos, random),
                    SpawnPlacementRegisterEvent.Operation.OR);
        }
    }

    // Structure overrides and special natural spawners can bypass the biome's normal table.
    // Never remove existing creatures or affect commands, breeding, eggs, spawners or raids.
    private static void specialSpawn(FinalizeSpawn event) {
        if (event.isSpawnCancelled()
                || event.getLevel().getLevel().dimension()
                        != net.minecraft.world.level.Level.OVERWORLD) return;
        var reason = event.getSpawnType();
        if (reason != MobSpawnType.NATURAL
                && reason != MobSpawnType.CHUNK_GENERATION
                && reason != MobSpawnType.PATROL
                && reason != MobSpawnType.JOCKEY
                && reason != MobSpawnType.REINFORCEMENT) return;
        Mob old = event.getEntity();
        if (!"minecraft".equals(BuiltInRegistries.ENTITY_TYPE.getKey(old.getType()).getNamespace()))
            return;
        var pos = old.blockPosition();
        var level = event.getLevel();
        if (!level.getBiome(pos).is(ForestApi.KEY)) return;
        // Suppress both the add and the vanilla initialization (which can create jockeys).
        event.setSpawnCancelled(true);
        event.setCanceled(true);
        var target = ForestApi.mapped(old.getType());
        if (target == null || !ForestConfig.spawns()) return;
        if (target.create(level.getLevel()) instanceof Mob mob) {
            mob.moveTo(old.getX(), old.getY(), old.getZ(), old.getYRot(), old.getXRot());
            if (!level.noCollision(mob)) return;
            net.minecraftforge.event.ForgeEventFactory.onFinalizeSpawn(
                    mob, level, level.getCurrentDifficultyAt(pos), reason, null, null);
            if (!mob.isSpawnCancelled()) level.addFreshEntityWithPassengers(mob);
        }
    }
}
