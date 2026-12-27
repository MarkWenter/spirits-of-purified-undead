package dev.purifiedundead.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The request may succeed even when stamina, an event or an empty moveset prevents the attack. */
@Pseudo
@Mixin(targets = "yesman.epicfight.skill.BasicAttack", remap = false)
abstract class EpicGuardianCastMixin {
    @Inject(method = "executeOnServer", require = 0,
            at = @At(value = "INVOKE", shift = At.Shift.AFTER,
                    target = "Lyesman/epicfight/api/animation/Animator;playAnimation("
                            + "Lyesman/epicfight/api/asset/AssetAccessor;F)V"))
    private void purifiedUndead$cast(CallbackInfo ci, @Local ServerPlayer player) {
        dev.purifiedundead.compat.EpicGuardianCast.accepted(player);
    }
}
