package dev.purifiedundead.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import dev.purifiedundead.combat.LilyAssistSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Adjust the armor operand only. Leave toughness, protection, corrosion and the entity intact.
 * Run before combat library redirects so they too see the reduced operand. */
@Mixin(value = LivingEntity.class, priority = 1100)
abstract class LilyArmorMixin {
    @ModifyArg(
            method = "getDamageAfterArmorAbsorb(Lnet/minecraft/world/damagesource/DamageSource;F)F",
            at = @At(value = "INVOKE", target =
                    "Lnet/minecraft/world/damagesource/CombatRules;getDamageAfterAbsorb(FFF)F"),
            index = 1)
    private float purifiedUndead$lilyArmor(float armor, @Local(argsOnly = true) DamageSource source) {
        return source instanceof LilyAssistSource cut ? cut.effectiveArmor(armor) : armor;
    }
}
