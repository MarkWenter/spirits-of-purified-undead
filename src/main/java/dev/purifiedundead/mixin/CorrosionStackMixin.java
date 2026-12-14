package dev.purifiedundead.mixin;

import dev.purifiedundead.content.ModEffects;
import dev.purifiedundead.blightedarmaments.ArsenalConfig;
import dev.purifiedundead.blightedarmaments.ArsenalMath;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.damagesource.DamageSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MobEffectInstance.class)
abstract class CorrosionStackMixin {
    // Never mutate the incoming instance. Area sources can share it across victims.
    @org.spongepowered.asm.mixin.injection.ModifyVariable(
            method = "update(Lnet/minecraft/world/effect/MobEffectInstance;)Z",
            at = @At("HEAD"),
            argsOnly = true)
    private MobEffectInstance purified_undead$stack(MobEffectInstance incoming) {
        var current = (MobEffectInstance) (Object) this;
        if (current.getEffect() != ModEffects.CORROSION.get()
                || incoming.getEffect() != current.getEffect()) return incoming;
        int cap = (int) Math.ceil(2.0F / ArsenalConfig.CORROSION_STEP) - 1;
        int next = Math.max(current.getAmplifier(), Math.min(cap, current.getAmplifier() + 1));
        int duration =
                (current.isInfiniteDuration() || incoming.isInfiniteDuration())
                        ? -1
                        : Math.max(current.getDuration(), incoming.getDuration());
        return new MobEffectInstance(
                incoming.getEffect(),
                duration,
                Math.max(incoming.getAmplifier(), next),
                incoming.isAmbient(),
                incoming.isVisible(),
                incoming.showIcon());
    }
}
