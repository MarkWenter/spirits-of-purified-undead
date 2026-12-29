package dev.purifiedundead.mixin;

import dev.purifiedundead.content.item.PurificationEyeItem;
import net.minecraft.world.entity.projectile.EyeOfEnder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EyeOfEnder.class)
abstract class PurificationEyeMixin {
    // Resolve the mapped field even when another mod widens its visibility.
    @Accessor("surviveAfterDeath")
    protected abstract boolean purifiedUndead$getSurviveAfterDeath();

    @Accessor("surviveAfterDeath")
    protected abstract void purifiedUndead$setSurviveAfterDeath(boolean survive);

    // Vanilla does not persist the random break flag. Also protect a reloaded flight.
    @Inject(method = {"tick", "m_8119_"}, at = @At("HEAD"), remap = false)
    private void purifiedUndead$keepEye(CallbackInfo ci) {
        EyeOfEnder eye = (EyeOfEnder) (Object) this;
        if (!purifiedUndead$getSurviveAfterDeath() && eye.getItem().getItem() instanceof PurificationEyeItem)
            purifiedUndead$setSurviveAfterDeath(true);
    }
}
