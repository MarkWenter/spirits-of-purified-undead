package dev.purifiedundead.mixin;

import dev.purifiedundead.church.WhiteChurch;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Neighbouring decoration passes can grow crowns across a finished chunk border.
 * Only inspect references already present in the decoration region. Saplings in a
 * running ServerLevel and the template's own trees are unaffected. */
@Mixin(ConfiguredFeature.class)
abstract class ChurchVegetationMixin {
    @Inject(method = {"place", "m_224953_"}, remap = false, at = @At("HEAD"), cancellable = true)
    private void purifiedUndead$keepChurchClear(WorldGenLevel level, ChunkGenerator generator,
            RandomSource random, BlockPos pos, CallbackInfoReturnable<Boolean> result) {
        if (!(level instanceof WorldGenRegion region)) return;
        var type = ((ConfiguredFeature<?, ?>) (Object) this).feature();
        if (type != Feature.TREE && type != Feature.HUGE_RED_MUSHROOM && type != Feature.HUGE_BROWN_MUSHROOM) return;
        var chunk = region.getChunk(pos.getX() >> 4, pos.getZ() >> 4, net.minecraft.world.level.chunk.ChunkStatus.STRUCTURE_REFERENCES, false);
        if (chunk == null) return;
        for (var entry : chunk.getAllReferences().entrySet()) {
            if (!(entry.getKey() instanceof WhiteChurch)) continue;
            for (long start : entry.getValue()) {
                var center = new ChunkPos(start);
                int dx = Math.abs(center.getMiddleBlockX() - pos.getX());
                int dz = Math.abs(center.getMiddleBlockZ() - pos.getZ());
                // Include six blocks of crown clearance for both possible footprint axes.
                if (Math.max(dx,dz) <= 55 && Math.min(dx,dz) <= 43) {
                    result.setReturnValue(false);
                    return;
                }
            }
        }
    }
}
