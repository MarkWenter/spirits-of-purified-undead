package dev.purifiedundead.blightedarmaments;

import dev.purifiedundead.blightedrain.BlightedRainData;
import dev.purifiedundead.blightedrain.RainExposure;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.saveddata.SavedData;

/** Only player-placed normal gold ore is tracked. Exposure is continuous loaded time. */
public final class PlacedGoldData extends SavedData {
    /** Historical default retained for source compatibility. */
    @Deprecated public static final int REQUIRED_TICKS = 200;

    private static final class Ores {
        final Long2IntOpenHashMap progress = new Long2IntOpenHashMap(2);
        boolean counting;
    }

    private final Long2ObjectOpenHashMap<Ores> chunks = new Long2ObjectOpenHashMap<>();

    private static long chunk(long pos) {
        return ChunkPos.asLong(BlockPos.getX(pos) >> 4, BlockPos.getZ(pos) >> 4);
    }

    private void track(long pos) {
        long key = chunk(pos);
        var ores = chunks.get(key);
        if (ores == null) {
            ores = new Ores();
            chunks.put(key, ores);
        }
        ores.progress.put(pos, 0);
    }

    public static PlacedGoldData get(ServerLevel level) {
        return level.getDataStorage()
                .computeIfAbsent(
                        PlacedGoldData::load, PlacedGoldData::new, "purified_undead_placed_gold");
    }

    public static PlacedGoldData load(CompoundTag tag) {
        var data = new PlacedGoldData();
        for (long pos : tag.getLongArray("positions")) data.track(pos);
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        var positions = new LongArrayList();
        for (var ores : chunks.values()) positions.addAll(ores.progress.keySet());
        tag.putLongArray("positions", positions.toLongArray());
        return tag;
    }

    public void placed(BlockPos pos) {
        track(pos.asLong());
        setDirty();
    }

    public void removed(BlockPos pos) {
        long key = chunk(pos.asLong());
        Ores ores = chunks.get(key);
        if (ores == null || !ores.progress.containsKey(pos.asLong())) return;
        ores.progress.remove(pos.asLong());
        if (ores.progress.isEmpty()) chunks.remove(key);
        setDirty();
    }

    public void tick(ServerLevel level) {
        if (chunks.isEmpty()) return;
        var rain = BlightedRainData.get(level);
        boolean active = rain.isActive() || rain.forestEnabled();
        var pos = new BlockPos.MutableBlockPos();
        LongArrayList ready = null;
        var sections = chunks.long2ObjectEntrySet().fastIterator();
        while (sections.hasNext()) {
            var section = sections.next();
            long key = section.getLongKey();
            Ores ores = section.getValue();
            // One non-loading presence check per chunk. On return the first exposed tick
            // starts at one, even when the old values still live in the primitive map.
            boolean resume = ores.counting;
            if (!level.hasChunk(ChunkPos.getX(key), ChunkPos.getZ(key))) {
                ores.counting = false;
                continue;
            }
            ores.counting = active;
            var it = ores.progress.long2IntEntrySet().fastIterator();
            while (it.hasNext()) {
                var entry = it.next();
                pos.set(entry.getLongKey());
                if (!level.getBlockState(pos).is(Blocks.GOLD_ORE)) {
                    it.remove();
                    setDirty();
                    continue;
                }
                if (!active) continue;
                int progress =
                        RainExposure.blightedAt(level, pos.above())
                                ? (resume ? entry.getIntValue() : 0) + 1
                                : 0;
                entry.setValue(progress);
                if (progress >= BreathgoldSettings.CONVERSION_TICKS) {
                    if (ready == null) ready = new LongArrayList();
                    ready.add(entry.getLongKey());
                }
            }
            if (ores.progress.isEmpty()) sections.remove();
        }
        // Block callbacks may place/break tracked ore synchronously. Never hold a map
        // iterator while replacing blocks, and revalidate later entries in this batch.
        if (ready != null)
            for (int i = 0; i < ready.size(); i++) {
                long packed = ready.getLong(i);
                Ores ores = chunks.get(chunk(packed));
                if (ores == null || ores.progress.get(packed) < BreathgoldSettings.CONVERSION_TICKS)
                    continue;
                BlockPos at = BlockPos.of(packed);
                ores.progress.put(packed, 0);
                if (!level.hasChunkAt(at)
                        || !level.getBlockState(at).is(Blocks.GOLD_ORE)
                        || !RainExposure.blightedAt(level, at.above())) continue;
                if (level.setBlockAndUpdate(at, BreathgoldContent.ORE.get().defaultBlockState())
                        && !level.getBlockState(at).is(Blocks.GOLD_ORE)) removed(at);
            }
    }
}
