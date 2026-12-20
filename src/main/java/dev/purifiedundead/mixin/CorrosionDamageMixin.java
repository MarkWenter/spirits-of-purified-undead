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

/** Forge 47 fires LivingDamage after absorption. Adjust only the defense stage, before absorption. */
@Mixin(LivingEntity.class)
abstract class CorrosionDamageMixin {
    @Unique private float purified_undead$armorInput;

    @Inject(
            method = "getDamageAfterArmorAbsorb(Lnet/minecraft/world/damagesource/DamageSource;F)F",
            at = @At("HEAD"))
    private void purified_undead$armor(
            DamageSource source, float raw, CallbackInfoReturnable<Float> result) {
        purified_undead$armorInput = raw;
    }

    @Inject(
            method = "getDamageAfterMagicAbsorb(Lnet/minecraft/world/damagesource/DamageSource;F)F",
            at = @At("RETURN"),
            cancellable = true)
    private void purified_undead$defense(
            DamageSource source, float amount, CallbackInfoReturnable<Float> result) {
        float raw = purified_undead$armorInput;
        purified_undead$armorInput = 0;
        var effect = ((LivingEntity) (Object) this).getEffect(ModEffects.CORROSION.get());
        if (effect == null || source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY))
            return;
        result.setReturnValue(
                ArsenalMath.corrode(
                        raw,
                        result.getReturnValueF(),
                        effect.getAmplifier() + 1,
                        ArsenalConfig.CORROSION_STEP));
    }
}
