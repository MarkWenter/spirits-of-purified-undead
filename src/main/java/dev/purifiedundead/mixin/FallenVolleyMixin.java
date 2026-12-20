package dev.purifiedundead.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import dev.purifiedundead.blightedarmaments.FallenVolley;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.AbstractArrow;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(AbstractArrow.class)
public abstract class FallenVolleyMixin implements FallenVolley.Carrier {
    @Unique private FallenVolley purifiedUndead$volley;

    @Override
    public void purifiedUndead$joinVolley(FallenVolley volley) {
        purifiedUndead$volley = volley;
    }

    @org.spongepowered.asm.mixin.injection.Inject(
            method = "canHitEntity",
            at = @At("HEAD"),
            cancellable = true)
    private void purifiedUndead$skipFriends(
            Entity entity,
            org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> cir) {
        if (!(entity instanceof net.minecraft.world.entity.LivingEntity target)) return;
        AbstractArrow self = (AbstractArrow) (Object) this;
        if (self.level().isClientSide()
                || (purifiedUndead$volley == null
                        && !self.getPersistentData().getBoolean("purified_undead:fallen_arrow")))
            return;
        if (!(self.getOwner() instanceof net.minecraft.world.entity.player.Player player)
                || !dev.purifiedundead.blightedarmaments.SpiritCombat.canHit(player, target))
            cir.setReturnValue(false);
    }

    @WrapOperation(
            method = "onHitEntity",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/entity/Entity;hurt(Lnet/minecraft/world/damagesource/DamageSource;F)Z"))
    private boolean purifiedUndead$arrowHit(
            Entity target, DamageSource source, float amount, Operation<Boolean> original) {
        if (purifiedUndead$volley == null) return original.call(target, source, amount);
        return purifiedUndead$volley.hit(target, () -> original.call(target, source, amount));
    }
}
