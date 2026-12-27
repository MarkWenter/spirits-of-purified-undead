package dev.purifiedundead.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.purifiedundead.content.ModItems;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** On the default shared binding only this sword gets hold-to-attack priority.
 * A separately bound innate skill remains entirely under Epic Fight's control. */
@Pseudo
@Mixin(targets = "yesman.epicfight.client.events.engine.ControlEngine", remap = false)
abstract class EpicGuardianInputMixin {
    @ModifyExpressionValue(method = "maybeAttack", require = 0, at = @At(value = "INVOKE",
            target = "Lyesman/epicfight/api/client/input/InputManager;isBoundToSamePhysicalInput("
                    + "Lyesman/epicfight/api/client/input/action/InputAction;"
                    + "Lyesman/epicfight/api/client/input/action/InputAction;)Z"))
    private boolean purifiedUndead$preferNormalAttack(boolean shared) {
        var player = Minecraft.getInstance().player;
        return shared && (player == null || !player.getMainHandItem().is(ModItems.BLIGHTED_GUARDIAN.get()));
    }
}
