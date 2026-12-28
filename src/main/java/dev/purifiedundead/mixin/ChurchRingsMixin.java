package dev.purifiedundead.mixin;

import dev.purifiedundead.church.ChurchContent;
import dev.purifiedundead.church.WhiteChurch;

import net.minecraft.core.Holder;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.ConcentricRingsStructurePlacement;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Keep both sites visible to the vanilla structure check, /locate and map searches. Only the church
 * set receives alternatives. Never wait on a ring future here.
 */
@Mixin(ChunkGeneratorStructureState.class)
abstract class ChurchRingsMixin {
    @Shadow(
            aliases = {"f_254681_"},
            remap = false)
    @Final
    private BiomeSource biomeSource;

    @Inject(
            method = {"generateRingPositions", "m_255294_"},
            remap = false,
            at = @At("RETURN"),
            cancellable = true)
    private void purifiedUndead$churchSites(
            Holder<StructureSet> set,
            ConcentricRingsStructurePlacement placement,
            CallbackInfoReturnable<CompletableFuture<List<ChunkPos>>> result) {
        if (set.unwrapKey().filter(k -> k.location().equals(ChurchContent.ID)).isEmpty()) return;
        var state = (ChunkGeneratorStructureState) (Object) this;
        BiomeSource source = biomeSource;
        result.setReturnValue(
                result.getReturnValue()
                        .thenApply(
                                sites -> WhiteChurch.pairedSites(sites, placement, state, source)));
    }
}
