package dev.purifiedundead.church;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.placement.ConcentricRingsStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public final class WhiteChurch extends Structure {
    public static final Codec<WhiteChurch> CODEC =
            RecordCodecBuilder.create(
                    i ->
                            i.group(
                                            settingsCodec(i),
                                            Codec.intRange(0, 1000000)
                                                    .optionalFieldOf("spawn_clearance", 2000)
                                                    .forGetter(s -> s.clearance),
                                            Codec.intRange(0, 24)
                                                    .optionalFieldOf("avoidance_chunks", 7)
                                                    .forGetter(s -> s.avoidance),
                                            Codec.intRange(1, 64)
                                                    .optionalFieldOf("relief", 13)
                                                    .forGetter(s -> s.relief))
                                    .apply(i, WhiteChurch::new));
    private final int clearance, avoidance, relief;

    private WhiteChurch(StructureSettings settings, int clearance, int avoidance, int relief) {
        super(settings);
        this.clearance = clearance;
        this.avoidance = avoidance;
        this.relief = relief;
    }

    @Override
    public StructureType<?> type() {
        return ChurchContent.TYPE.get();
    }

    private static boolean mild(Holder<Biome> biome, BlockPos pos) {
        return biome.value().getBaseTemperature() < 1.0F
                && !biome.value().coldEnoughToSnow(pos)
                && !biome.is(BiomeTags.IS_OCEAN);
    }

    // Retain vanilla ring radii. Scout without loading chunks, then let the real surface
    // test decide between the primary and a single same-ring reserve.
    public static List<ChunkPos> pairedSites(
            List<ChunkPos> roots,
            ConcentricRingsStructurePlacement rings,
            ChunkGeneratorStructureState state,
            BiomeSource source) {
        List<ChunkPos> sites = new ArrayList<>(2 * roots.size());
        int buffer =
                state.possibleStructureSets().stream()
                        .filter(
                                h ->
                                        h.unwrapKey()
                                                .filter(k -> k.location().equals(ChurchContent.ID))
                                                .isPresent())
                        .flatMap(h -> h.value().structures().stream())
                        .map(e -> e.structure().value())
                        .filter(WhiteChurch.class::isInstance)
                        .mapToInt(s -> ((WhiteChurch) s).avoidance)
                        .findFirst()
                        .orElse(0);
        for (ChunkPos root : roots) {
            var random = RandomSource.create(state.getLevelSeed() ^ root.toLong() ^ 0x72916826L);
            double bearing = Math.atan2(root.z, root.x);
            double radius = Math.hypot(root.x, root.z);
            int sign = random.nextBoolean() ? 1 : -1;
            for (int attempt = 0; attempt < 2; ++attempt) {
                ChunkPos selected = root;
                for (int i = 0; i < 60; i++) {
                    double delta =
                            attempt == 0
                                    ? (i == 0 ? 0 : -random.nextInt(42))
                                    : 18 + random.nextInt(48);
                    double angle = bearing + sign * delta / Math.max(1, radius);
                    double r =
                            Math.max(
                                    134 + random.nextInt(25),
                                    radius + (i == 0 ? 0 : random.nextInt(33) - 16));
                    ChunkPos test =
                            new ChunkPos(
                                    (int) Math.round(Math.cos(angle) * r),
                                    (int) Math.round(Math.sin(angle) * r));
                    if (i == 0) selected = test;
                    BlockPos at = test.getMiddleBlockPosition(72);
                    var biome =
                            source.getNoiseBiome(
                                    QuartPos.fromBlock(at.getX()),
                                    18,
                                    QuartPos.fromBlock(at.getZ()),
                                    state.randomState().sampler());
                    if (rings.preferredBiomes().contains(biome)
                            && mild(biome, at)
                            && inland(state, source, at)
                            && !nearSpread(state, source, test, 72, buffer, true)) {
                        selected = test;
                        break;
                    }
                }
                sites.add(selected);
            }
        }
        return List.copyOf(sites);
    }

    private static boolean inland(
            ChunkGeneratorStructureState state, BiomeSource source, BlockPos at) {
        for (int x = -48; x <= 48; x += 96) {
            for (int z = -48; z <= 48; z += 96) {
                var biome =
                        source.getNoiseBiome(
                                QuartPos.fromBlock(at.getX() + x),
                                18,
                                QuartPos.fromBlock(at.getZ() + z),
                                state.randomState().sampler());
                if (!mild(biome, at) || biome.is(BiomeTags.IS_BEACH)) return false;
            }
        }
        return true;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext c) {
        var server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) return Optional.empty();
        ServerLevel level = server.overworld();
        if (level == null) return Optional.empty();
        var state = level.getChunkSource().getGeneratorState();
        if (c.randomState() != state.randomState()) return Optional.empty();
        var spawn = level.getSharedSpawnPos().immutable();
        Site site = null;
        boolean onRing = false;
        for (var holder : state.possibleStructureSets()) {
            if (holder.unwrapKey().filter(k -> k.location().equals(ChurchContent.ID)).isEmpty()
                    || !(holder.value().placement()
                            instanceof ConcentricRingsStructurePlacement rings)) continue;
            List<ChunkPos> sites = state.getRingPositionsFor(rings);
            if (sites == null) continue;
            int index = sites.indexOf(c.chunkPos());
            if (index < 0) continue;
            // Independent of exploration order. No writes or loads in another chunk.
            onRing = true;
            var cache = selections;
            if (cache == null || cache.state != state || !cache.spawn.equals(spawn)) {
                selections = cache = new Selections(state, spawn, new ConcurrentHashMap<>());
            }
            if ((index & 1) != 0 && cachedPick(c, cache, sites.get(index - 1)) != null)
                return Optional.empty();
            site = cachedPick(c, cache, c.chunkPos());
            break;
        }
        // Command placement and alternative data pack placements do not grow the ring cache.
        Site selected = onRing ? site : pick(c, spawn, state, c.chunkPos());
        if (selected == null) return Optional.empty();
        return Optional.of(
                new GenerationStub(
                        selected.center,
                        b ->
                                b.addPiece(
                                        new ChurchPiece(
                                                c.structureTemplateManager(),
                                                selected.center,
                                                selected.rotation,
                                                inlets(c, selected)))));
    }

    private record Site(BlockPos center, Rotation rotation) {}

    // At most two entries per ring slot. Cache neither chunks nor generation contexts.
    private record Selections(
            ChunkGeneratorStructureState state,
            BlockPos spawn,
            ConcurrentHashMap<ChunkPos, Optional<Site>> results) {}

    private volatile Selections selections;

    private Site cachedPick(GenerationContext c, Selections cache, ChunkPos pos) {
        return cache.results
                .computeIfAbsent(
                        pos, p -> Optional.ofNullable(pick(c, cache.spawn, cache.state, p)))
                .orElse(null);
    }

    private Site pick(
            GenerationContext c, BlockPos spawn, ChunkGeneratorStructureState state, ChunkPos pos) {
        int x = pos.getMiddleBlockX(), z = pos.getMiddleBlockZ();
        if (Math.hypot((double) x - spawn.getX(), (double) z - spawn.getZ()) < clearance + 63)
            return null;
        int ground = height(c, x, z, Heightmap.Types.OCEAN_FLOOR_WG);
        BlockPos center = new BlockPos(x, ground, z);
        Holder<Biome> home = biome(c, center);
        if (!biomes().contains(home) || !mild(home, center) || occupied(c, state, pos, ground))
            return null;
        var heights = new java.util.HashMap<Long, Integer>();
        int first = RandomSource.create(pos.toLong() ^ c.seed()).nextInt(4);
        for (int step = 0; step < 4; step++) {
            Rotation rotation = Rotation.values()[(first + step) & 3];
            // The middle of the template is local (49,10,37); bridge ends at local x=97.
            BlockPos end = center.offset(new BlockPos(49, 0, -3).rotate(rotation));
            int y = height(c, end.getX(), end.getZ(), Heightmap.Types.OCEAN_FLOOR_WG);
            if (Math.abs(y - ground) > relief
                    || y < c.heightAccessor().getMinBuildHeight() + 11
                    || y + 58 >= c.heightAccessor().getMaxBuildHeight()) continue;
            boolean land = true;
            for (int d : new int[] {-1, 0, 1}) {
                BlockPos p = end.offset(new BlockPos(0, 0, d).rotate(rotation));
                int h = height(c, p.getX(), p.getZ(), Heightmap.Types.OCEAN_FLOOR_WG);
                if (Math.abs(y - h) > 1
                        || h != height(c, p.getX(), p.getZ(), Heightmap.Types.WORLD_SURFACE_WG))
                    land = false;
            }
            if (!land) continue;
            BlockPos at = new BlockPos(x, y, z);
            if (suitable(c, at, rotation, heights)) return new Site(at, rotation);
        }
        return null;
    }

    private boolean suitable(
            GenerationContext c,
            BlockPos at,
            Rotation rotation,
            java.util.Map<Long, Integer> heights) {
        int wet = 0;
        if (!biomes().contains(biome(c, at))) return false;
        for (int i : new int[] {-49, -32, -16, 0, 16, 32, 48}) {
            for (int k : new int[] {-37, -19, 0, 19, 37}) {
                BlockPos p = at.offset(new BlockPos(i, 0, k).rotate(rotation));
                var b = biome(c, p);
                if (!mild(b, p) || b.is(BiomeTags.IS_BEACH)) return false;
                int floor =
                        heights.computeIfAbsent(
                                ChunkPos.asLong(p.getX(), p.getZ()),
                                key ->
                                        height(
                                                c,
                                                p.getX(),
                                                p.getZ(),
                                                Heightmap.Types.OCEAN_FLOOR_WG));
                if (Math.abs(floor - at.getY()) > relief) return false;
                if (floor < c.chunkGenerator().getSeaLevel()) {
                    int surface = height(c, p.getX(), p.getZ(), Heightmap.Types.WORLD_SURFACE_WG);
                    if (surface > floor && (++wet > 9 || surface >= at.getY())) return false;
                }
            }
        }
        return true;
    }

    private static int inlets(GenerationContext c, Site site) {
        int mask = 0;
        for (int side = 0; side < 3; side++) {
            BlockPos p =
                    site.center.offset(
                            new BlockPos(
                                            side == 0 ? -50 : 0,
                                            0,
                                            side == 0 ? -2 : side == 1 ? -38 : 38)
                                    .rotate(site.rotation));
            int y = height(c, p.getX(), p.getZ(), Heightmap.Types.WORLD_SURFACE_WG);
            if (y == site.center.getY() - 2
                    && mild(biome(c, p), p)
                    && height(c, p.getX(), p.getZ(), Heightmap.Types.OCEAN_FLOOR_WG) < y)
                mask |= 1 << side;
        }
        return mask;
    }

    private static int height(GenerationContext c, int x, int z, Heightmap.Types type) {
        return c.chunkGenerator()
                .getFirstOccupiedHeight(x, z, type, c.heightAccessor(), c.randomState());
    }

    private static Holder<Biome> biome(GenerationContext c, BlockPos p) {
        return c.biomeSource()
                .getNoiseBiome(
                        QuartPos.fromBlock(p.getX()),
                        QuartPos.fromBlock(p.getY()),
                        QuartPos.fromBlock(p.getZ()),
                        c.randomState().sampler());
    }

    // Inspect placement maths, never synchronously generate neighbours from a generation worker.
    private boolean occupied(
            GenerationContext c, ChunkGeneratorStructureState state, ChunkPos pos, int y) {
        if (avoidance == 0) return false;
        for (var holder : state.possibleStructureSets()) {
            var set = holder.value();
            if (set.structures().stream()
                    .anyMatch(e -> e.structure().value() instanceof WhiteChurch)) continue;
            if (set.placement() instanceof ConcentricRingsStructurePlacement rings) {
                var positions = state.getRingPositionsFor(rings);
                if (positions != null && positions.stream().anyMatch(p -> near(pos, p)))
                    return true;
            }
        }
        return nearSpread(state, c.biomeSource(), pos, y, avoidance, false);
    }

    // During ring construction use candidate arithmetic only. Resolving exclusion
    // zones here could wait on the very ring future being built.
    private static boolean nearSpread(
            ChunkGeneratorStructureState state,
            BiomeSource source,
            ChunkPos pos,
            int y,
            int avoidance,
            boolean scouting) {
        if (avoidance == 0) return false;
        for (var holder : state.possibleStructureSets()) {
            var set = holder.value();
            if (set.placement() instanceof RandomSpreadStructurePlacement spread) {
                int n = spread.spacing();
                if (n < 4) continue; // Per-chunk buried caches, mine networks and similar scatter.
                for (int a = pos.x - avoidance; a <= pos.x + avoidance + n - 1; a += n)
                    for (int b = pos.z - avoidance; b <= pos.z + avoidance + n - 1; b += n) {
                        ChunkPos p = spread.getPotentialStructureChunk(state.getLevelSeed(), a, b);
                        if (Math.max(Math.abs(pos.x - p.x), Math.abs(pos.z - p.z)) > avoidance)
                            continue;
                        if (!scouting && !spread.isStructureChunk(state, p.x, p.z)) continue;
                        var candidate =
                                source.getNoiseBiome(
                                        QuartPos.fromBlock(p.getMiddleBlockX()),
                                        QuartPos.fromBlock(y),
                                        QuartPos.fromBlock(p.getMiddleBlockZ()),
                                        state.randomState().sampler());
                        if (set.structures().stream()
                                .anyMatch(e -> e.structure().value().biomes().contains(candidate)))
                            return true;
                    }
            }
        }
        return false;
    }

    private boolean near(ChunkPos a, ChunkPos b) {
        return Math.max(Math.abs(a.x - b.x), Math.abs(a.z - b.z)) <= avoidance;
    }
}
