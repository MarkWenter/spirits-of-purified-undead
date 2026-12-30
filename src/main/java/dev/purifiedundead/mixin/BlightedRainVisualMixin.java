package dev.purifiedundead.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.*;

import net.minecraft.client.renderer.LevelRenderer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Preserve vanilla rain/snow geometry and every other wrapper, tinting only weather vertices. */
@Mixin(LevelRenderer.class)
public abstract class BlightedRainVisualMixin {
    @org.spongepowered.asm.mixin.Unique private float purifiedUndead$red;
    @org.spongepowered.asm.mixin.Unique private float purifiedUndead$green;
    @org.spongepowered.asm.mixin.Unique private float purifiedUndead$blue;
    @org.spongepowered.asm.mixin.Unique private boolean purifiedUndead$local;

    @org.spongepowered.asm.mixin.injection.Inject(method = "renderSnowAndRain", at = @At("HEAD"))
    private void purifiedUndead$begin(
            net.minecraft.client.renderer.LightTexture light,
            float partial,
            double x,
            double y,
            double z,
            org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        var level = net.minecraft.client.Minecraft.getInstance().level;
        dev.purifiedundead.client.ForestRainClient.prepare(
                level,
                net.minecraft.util.Mth.floor(x),
                net.minecraft.util.Mth.floor(y),
                net.minecraft.util.Mth.floor(z));
        purifiedUndead$local = false;
        float f = dev.purifiedundead.client.BlightedRainClient.globalIntensity();
        boolean vertices = f > 0 && dev.purifiedundead.client.BlightedRainShaders.useVertexTint();
        float normal = 1 - .38F * f;
        purifiedUndead$red = vertices ? 1 : normal;
        // Weather shaders can compress colour contrast before mixing with ambient light.
        // Counter the blue rain sprite before that pass without changing the pack or opacity.
        purifiedUndead$green = vertices ? 1 - .85F * f : normal;
        purifiedUndead$blue = vertices ? 1 - .96F * f : normal;
    }

    // Mark just the column the original renderer is about to draw. Keep the position,
    // precipitation type, textures and other mods' calls untouched.
    @ModifyArg(
            method = "renderSnowAndRain",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/world/level/biome/Biome;getPrecipitationAt(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/biome/Biome$Precipitation;"),
            index = 0,
            require = 0)
    private net.minecraft.core.BlockPos purifiedUndead$column(net.minecraft.core.BlockPos pos) {
        purifiedUndead$local =
                dev.purifiedundead.client.ForestRainClient.localAt(pos.getX(), pos.getZ());
        return pos;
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
        return component * (purifiedUndead$local ? 1F : purifiedUndead$red);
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
        return component * (purifiedUndead$local ? .40F : purifiedUndead$green);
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
        return component * (purifiedUndead$local ? .18F : purifiedUndead$blue);
    }
}
