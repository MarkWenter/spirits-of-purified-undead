package dev.purifiedundead.respiteupdate.forest;

import com.google.common.collect.Sets;
import com.mojang.logging.LogUtils;

import dev.purifiedundead.PurifiedUndead;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

import org.slf4j.Logger;

import java.util.Arrays;
import java.util.Set;

/**
 * A session-local overlay on the resolved vanilla climate, not on the registry or the climate
 * parameter list. In particular, TerraBlender owns its positional route through the original list.
 */
@EventBusSubscriber(modid = PurifiedUndead.MOD_ID)
public final class ForestClimate {
    private static final Logger LOG = LogUtils.getLogger();
    private static final ResourceKey<Biome> FOREST =
            ResourceKey.create(
                    Registries.BIOME,
                    ResourceLocation.fromNamespaceAndPath(
                            PurifiedUndead.MOD_ID, "blighted_forest"));
    private static final int BASIS = 10_000;
    // Climate coordinates are already quart positions. Use one broad mask across all host biomes.
    private static final double REGION_QUARTS = 384.0;
    private final SimplexNoise regions;
    private final double threshold;
    private final Holder<Biome> forest;
    private final Set<Holder<Biome>> extra;

    private ForestClimate(long seed, int coverage, Holder<Biome> forest) {
        this.forest = forest;
        this.extra = Set.of(forest);
        regions = new SimplexNoise(RandomSource.create(seed ^ 0x645ae19341569f2dL));
        // Choose the requested quantile once. Noise amplitude is not a uniform probability.
        // This does not sample world data or load chunks and never advances the world's RNG.
        double[] sample = new double[BASIS];
        for (int i = 0; i < BASIS; i++) {
            sample[i] =
                    regions.getValue(regions.xo + (i % 100) * 2.56, regions.zo + (i / 100) * 2.56);
        }
        Arrays.sort(sample);
        threshold = coverage >= BASIS ? Double.NEGATIVE_INFINITY : sample[BASIS - coverage];
    }

    public interface Source {
        ForestClimate purifiedUndead$forestClimate();

        void purifiedUndead$forestClimate(ForestClimate climate);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void install(ServerAboutToStartEvent event) {
        var server = event.getServer();
        var access = server.registryAccess();
        var stems = access.registryOrThrow(Registries.LEVEL_STEM);
        LevelStem overworld = stems.get(LevelStem.OVERWORLD);
        if (overworld == null || !(overworld.generator() instanceof NoiseBasedChunkGenerator))
            return;
        var source = overworld.generator().getBiomeSource();
        if (source.getClass() != MultiNoiseBiomeSource.class
                || !(source instanceof Source scoped)) {
            LOG.info(
                    "Blighted forest: preserving unsupported biome source {}",
                    source.getClass().getName());
            return;
        }
        // A custom dimension may share a preset (safe) or the very same object (unsafe).
        for (var stem : stems.entrySet()) {
            if (!stem.getKey().equals(LevelStem.OVERWORLD)
                    && stem.getValue().generator().getBiomeSource() == source) {
                LOG.warn(
                        "Blighted forest: skipping shared biome source for {}",
                        stem.getKey().location());
                return;
            }
        }
        int coverage = ForestConfig.coverage();
        if (!ForestConfig.enabled() || coverage <= 0) return;
        var target = access.registryOrThrow(Registries.BIOME).getHolder(FOREST).orElse(null);
        if (target == null) {
            LOG.warn("Blighted forest: no biome registered for {}", FOREST.location());
            return;
        }
        var candidates = source.possibleBiomes();
        if (candidates.contains(target) || candidates.stream().noneMatch(ForestClimate::eligible)) {
            LOG.info("Blighted forest: leaving explicit biome selection unchanged");
            return;
        }
        var mask =
                new ForestClimate(server.getWorldData().worldGenOptions().seed(), coverage, target);
        scoped.purifiedUndead$forestClimate(mask);
        LOG.info(
                "Blighted forest: active on overworld, {} existing candidates, host coverage {}/{}",
                candidates.size(),
                coverage,
                BASIS);
    }

    private static boolean eligible(Holder<Biome> biome) {
        return biome.is(Biomes.FOREST)
                || biome.is(Biomes.DARK_FOREST)
                || biome.is(Biomes.TAIGA)
                || biome.is(Biomes.OLD_GROWTH_PINE_TAIGA)
                || biome.is(Biomes.OLD_GROWTH_SPRUCE_TAIGA)
                || biome.is(Biomes.SWAMP);
    }

    public Holder<Biome> resolve(Holder<Biome> selected, int quartX, int quartZ) {
        if (!eligible(selected)) return selected;
        // Independent of height; cave biomes and snowy taigas fail the whitelist above.
        return regions.getValue(
                                regions.xo + quartX / REGION_QUARTS,
                                regions.zo + quartZ / REGION_QUARTS)
                        >= threshold
                ? forest
                : selected;
    }

    public Set<Holder<Biome>> include(Set<Holder<Biome>> actual) {
        // Preserve any additions to the original supplier, even when it is replaced later.
        return actual.contains(forest) ? actual : Sets.union(actual, extra);
    }
}
