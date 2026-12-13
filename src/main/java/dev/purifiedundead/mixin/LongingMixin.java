package dev.purifiedundead.mixin;

import dev.purifiedundead.blightedarmaments.SpiritEvents;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The first active effect lookup follows the loader's immunity check on both versions. */
@Mixin(LivingEntity.class)
public abstract class LongingMixin {
    @Inject(
            method =
                    "addEffect(Lnet/minecraft/world/effect/MobEffectInstance;Lnet/minecraft/world/entity/Entity;)Z",
            at =
                    @At(
                            value = "INVOKE",
                            ordinal = 0,
                            remap = false,
                            target = "Ljava/util/Map;get(Ljava/lang/Object;)Ljava/lang/Object;"),
            cancellable = true)
    private void purifiedUndead$protect(
            MobEffectInstance effect, Entity source, CallbackInfoReturnable<Boolean> cir) {
        if (effect.getEffect().getCategory() == MobEffectCategory.HARMFUL
                && SpiritEvents.spendWard((LivingEntity) (Object) this)) cir.setReturnValue(false);
    }
}
