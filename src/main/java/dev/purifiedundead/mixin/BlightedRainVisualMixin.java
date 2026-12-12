package dev.purifiedundead.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.*;

import net.minecraft.client.renderer.LevelRenderer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Preserve vanilla rain/snow geometry and every other wrapper, tinting only weather vertices. */
@Mixin(LevelRenderer.class)
public abstract class BlightedRainVisualMixin {
    @org.spongepowered.asm.mixin.Unique private float purifiedUndead$weatherTint;

    @org.spongepowered.asm.mixin.injection.Inject(method = "renderSnowAndRain", at = @At("HEAD"))
    private void purifiedUndead$begin(
            net.minecraft.client.renderer.LightTexture light,
            float partial,
            double x,
            double y,
            double z,
            org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        float f = dev.purifiedundead.client.BlightedRainClient.intensity();
        purifiedUndead$weatherTint = 1 - f + .62F * f;
    }

    @WrapOperation(
            method = "renderSnowAndRain",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lcom/mojang/blaze3d/systems/RenderSystem;setShader(Ljava/util/function/Supplier;)V",
                            remap = false))
    private void purifiedUndead$weatherShader(
            java.util.function.Supplier<net.minecraft.client.renderer.ShaderInstance> vanilla,
            Operation<Void> original) {
        original.call(dev.purifiedundead.client.BlightedRainShaders.weather(vanilla));
    }

    // Primitive argument modifiers keep the original call (and other mods' wrappers)
    // without allocating an Operation varargs array and four boxed floats for every vertex.
    @ModifyArg(
            method = "renderSnowAndRain",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lcom/mojang/blaze3d/vertex/VertexConsumer;color(FFFF)Lcom/mojang/blaze3d/vertex/VertexConsumer;"),
            index = 0)
    private float purifiedUndead$rainRed(float component) {
        return component * purifiedUndead$weatherTint;
    }

    @ModifyArg(
            method = "renderSnowAndRain",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lcom/mojang/blaze3d/vertex/VertexConsumer;color(FFFF)Lcom/mojang/blaze3d/vertex/VertexConsumer;"),
            index = 1)
    private float purifiedUndead$rainGreen(float component) {
        return component * purifiedUndead$weatherTint;
    }

    @ModifyArg(
            method = "renderSnowAndRain",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lcom/mojang/blaze3d/vertex/VertexConsumer;color(FFFF)Lcom/mojang/blaze3d/vertex/VertexConsumer;"),
            index = 2)
    private float purifiedUndead$rainBlue(float component) {
        return component * purifiedUndead$weatherTint;
    }
}
