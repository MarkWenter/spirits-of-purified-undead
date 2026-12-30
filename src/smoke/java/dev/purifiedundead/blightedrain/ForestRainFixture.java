package dev.purifiedundead.blightedrain;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;

/** Give smoke commands an isolated saved-data object, keeping the actual world ledger untouched. */
public final class ForestRainFixture implements AutoCloseable {
    private static final String KEY = "purified_undead_blighted_rain";
    private final ServerLevel level;
    private final BlightedRainData original;
    private final float originalRain;

    public ForestRainFixture(ServerLevel level) {
        this.level = level;
        original = BlightedRainData.get(level);
        originalRain = level.getRainLevel(1);
        level.getDataStorage().set(KEY, BlightedRainData.load(new CompoundTag()));
        level.setRainLevel(0);
    }

    public CompoundTag reload() {
        var snapshot = BlightedRainData.get(level).save(new CompoundTag());
        level.getDataStorage().set(KEY, BlightedRainData.load(snapshot));
        return snapshot;
    }

    public void activateEvent() {
        var model = BlightedRainData.get(level).model;
        long now = level.getGameTime();
        level.setRainLevel(1);
        model.start(now, BlightedRainModel.MIN_DURATION);
        model.advance(now + BlightedRainModel.WARNING_TICKS);
    }

    @Override
    public void close() {
        level.setRainLevel(originalRain);
        level.getDataStorage().set(KEY, original);
        RainController.syncAll(level);
    }
}
