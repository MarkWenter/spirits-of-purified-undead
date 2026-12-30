package dev.purifiedundead.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;

import dev.purifiedundead.respiteupdate.forest.ForestClimate;

import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Set;

/** Expose the additional candidate to /locate, feature ordering and structure selection. */
@Mixin(BiomeSource.class)
abstract class ForestCandidatesMixin {
    @ModifyReturnValue(
            method = {"possibleBiomes", "m_207840_"},
            at = @At("RETURN"),
            remap = false)
    private Set<Holder<Biome>> purifiedUndead$includeForest(Set<Holder<Biome>> original) {
        if ((Object) this instanceof ForestClimate.Source source) {
            var mask = source.purifiedUndead$forestClimate();
            if (mask != null) return mask.include(original);
        }
        return original;
    }
}
