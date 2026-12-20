package dev.purifiedundead.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.purifiedundead.blightedarmaments.ArsenalCast;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Cosmetic only. Vanilla auto-spin also attacks on touch and would double the blade hit. */
@Mixin(PlayerRenderer.class)
abstract class FinSurgePoseMixin {
    @Inject(
            method =
                    "setupRotations(Lnet/minecraft/client/player/AbstractClientPlayer;Lcom/mojang/blaze3d/vertex/PoseStack;FFF)V",
            at = @At("TAIL"),
            require = 0)
    private void purifiedUndead$surge(
            AbstractClientPlayer player,
            PoseStack pose,
            float age,
            float bodyYaw,
            float partial,
            CallbackInfo ci) {
        ArsenalCast effect = ArsenalCast.clientSpin(player);
        if (effect == null
                || player.isAutoSpinAttack()
                || player.isFallFlying()
                || player.isSleeping()
                || player.isPassenger()
                || !player.isAlive()) return;
        float t = Math.min(1, (effect.tickCount + partial) / Math.max(1, effect.life()));
        float weight = Math.min(1, Math.min(5 * t, 4 * (1 - t)));
        float center = player.getBbHeight() * .5F;
        pose.translate(0, center, 0);
        pose.mulPose(
                Axis.YP.rotationDegrees(
                        net.minecraft.util.Mth.wrapDegrees(bodyYaw - effect.getYRot()) * weight));
        pose.mulPose(Axis.XP.rotationDegrees((-90 - effect.getXRot()) * weight));
        pose.mulPose(Axis.YP.rotationDegrees(-360 * t));
        pose.translate(0, -center, 0);
    }
}
