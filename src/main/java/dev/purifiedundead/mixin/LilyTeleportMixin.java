package dev.purifiedundead.mixin;

import dev.purifiedundead.lilyupdate.LilyUpdateContent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Observe completed player API calls, not movement-packet corrections or cancellable pre-events.
@Mixin(ServerPlayer.class)
abstract class LilyTeleportMixin {
    @Inject(method = {"teleportTo(DDD)V", "m_6021_(DDD)V",
            "teleportRelative(DDD)V", "m_246847_(DDD)V"}, at = @At("RETURN"), remap = false)
    private void purifiedUndead$lily$move(CallbackInfo ci) {
        LilyUpdateContent.afterTeleport((ServerPlayer)(Object)this);
    }

    @Inject(method = {"teleportTo(Lnet/minecraft/server/level/ServerLevel;DDDFF)V", "m_8999_(Lnet/minecraft/server/level/ServerLevel;DDDFF)V"}, at = @At("RETURN"), remap = false)
    private void purifiedUndead$lily$world(ServerLevel to, double x, double y, double z, float yaw, float pitch, CallbackInfo ci) {
        ServerPlayer self = (ServerPlayer)(Object)this;
        if (self.level() == to) LilyUpdateContent.afterTeleport(self);
    }

    @Inject(method = {"teleportTo(Lnet/minecraft/server/level/ServerLevel;DDDLjava/util/Set;FF)Z", "m_264318_(Lnet/minecraft/server/level/ServerLevel;DDDLjava/util/Set;FF)Z"}, at = @At("RETURN"), remap = false)
    private void purifiedUndead$lily$command(ServerLevel to, double x, double y, double z, java.util.Set<?> flags,
                                     float yaw, float pitch, CallbackInfoReturnable<Boolean> ci) {
        ServerPlayer self = (ServerPlayer)(Object)this;
        if (ci.getReturnValueZ() && self.level() == to) LilyUpdateContent.afterTeleport(self);
    }
}
