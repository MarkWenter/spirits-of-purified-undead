package dev.purifiedundead.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import dev.purifiedundead.respiteupdate.forest.ForestClimate;

import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(MultiNoiseBiomeSource.class)
abstract class ForestClimateMixin implements ForestClimate.Source {
    @Unique private volatile ForestClimate purifiedUndead$mask;

    @Override
    public ForestClimate purifiedUndead$forestClimate() {
        return purifiedUndead$mask;
    }

    @Override
    public void purifiedUndead$forestClimate(ForestClimate climate) {
        purifiedUndead$mask = climate;
    }

    // A RETURN injection would miss early returns from cancellable regional biome selectors.
    // Forward the complete positional query once, including any third-party hooks.
    @WrapMethod(
            method = {
                "getNoiseBiome(IIILnet/minecraft/world/level/biome/Climate$Sampler;)Lnet/minecraft/core/Holder;",
                "m_203407_(IIILnet/minecraft/world/level/biome/Climate$Sampler;)Lnet/minecraft/core/Holder;"
            },
            remap = false)
    private Holder<Biome> purifiedUndead$afterClimate(
            int x, int y, int z, Climate.Sampler sampler, Operation<Holder<Biome>> original) {
        Holder<Biome> selected = original.call(x, y, z, sampler);
        var mask = purifiedUndead$mask;
        return mask == null ? selected : mask.resolve(selected, x, z);
    }
}
