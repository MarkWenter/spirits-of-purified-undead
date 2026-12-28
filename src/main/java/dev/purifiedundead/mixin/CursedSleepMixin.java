package dev.purifiedundead.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import dev.purifiedundead.progress.SnowFlowerTea;
import net.minecraft.world.entity.player.Player;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** Only skip the curse's 90-tick cap. Do not advance time, force sleep or cancel other curses. */
@Pseudo
@Mixin(targets = "com.aizistral.enigmaticlegacy.handlers.EnigmaticEventHandler", remap = false)
abstract class CursedSleepMixin {
    @WrapWithCondition(
            method = "onPlayerTick",
            at = {
                @At(value = "FIELD", opcode = Opcodes.PUTFIELD,
                        target = "Lnet/minecraft/world/entity/player/Player;sleepCounter:I"),
                @At(value = "FIELD", opcode = Opcodes.PUTFIELD,
                        target = "Lnet/minecraft/world/entity/player/Player;f_36110_:I")
            },
            require = 0)
    private boolean purifiedUndead$allowSleep(Player player, int timer) {
        return timer != 90 || !SnowFlowerTea.soothed(player);
    }
}
