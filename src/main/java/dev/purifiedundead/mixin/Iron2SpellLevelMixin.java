package dev.purifiedundead.mixin;

import dev.purifiedundead.blightedarmaments.IronUltimates;

import net.minecraft.world.entity.LivingEntity;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "io.redspace.ironsspellbooks.api.spells.AbstractSpell", remap = false)
abstract class Iron2SpellLevelMixin {
    // 2.x computes affinity directly. Preserve that result when adding the worn-book bonus.
    @Inject(
            method = "getLevel(ILnet/minecraft/world/entity/LivingEntity;)I",
            at = @At("RETURN"),
            cancellable = true,
            require = 0)
    private void purifiedUndead$bookAffinity(
            int rank, LivingEntity entity, CallbackInfoReturnable<Integer> cir) {
        if ((Object) this instanceof IronUltimates.ArtSpell)
            cir.setReturnValue(cir.getReturnValueI() + IronUltimates.bookBonus(entity));
    }
}
