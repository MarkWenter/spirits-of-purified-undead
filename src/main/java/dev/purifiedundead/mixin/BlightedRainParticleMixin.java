package dev.purifiedundead.mixin;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.particle.WaterDropParticle;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(WaterDropParticle.class)
public abstract class BlightedRainParticleMixin extends TextureSheetParticle {
    protected BlightedRainParticleMixin(ClientLevel level, double x, double y, double z) {
        super(level, x, y, z);
    }

    @Inject(method = "<init>", at = @At("RETURN"))
    private void purifiedUndead$rainParticle(
            ClientLevel level, double x, double y, double z, CallbackInfo ci) {
        // Vanilla splash sprites contain bright blue pixels. Suppress the blue channel
        // on blighted rain without recolouring ordinary splash effects.
        if (this.getClass().equals(WaterDropParticle.class)
                && dev.purifiedundead.client.ForestRainClient.localAt(
                        net.minecraft.util.Mth.floor(x), net.minecraft.util.Mth.floor(z))) {
            setColor(rCol, gCol * .33F, bCol * .10F);
            return;
        }
        float f = dev.purifiedundead.client.BlightedRainClient.globalIntensity();
        if (f <= 0
                || !dev.purifiedundead.blightedrain.RainExposure.precipitation(
                        level, net.minecraft.core.BlockPos.containing(x, y, z))) return;
        if (this.getClass().equals(WaterDropParticle.class)) {
            setColor(rCol, gCol * (1 - .67F * f), bCol * (1 - .90F * f));
        } else {
            setColor(rCol * (1 - .35F * f), gCol * (1 - .52F * f), bCol * (1 - .53F * f));
        }
    }
}
