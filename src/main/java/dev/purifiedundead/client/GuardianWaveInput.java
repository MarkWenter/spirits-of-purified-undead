package dev.purifiedundead.client;

@net.minecraftforge.fml.common.Mod.EventBusSubscriber(
        modid = "purified_undead",
        value = net.minecraftforge.api.distmarker.Dist.CLIENT)
public final class GuardianWaveInput {
    @net.minecraftforge.eventbus.api.SubscribeEvent(
            priority = net.minecraftforge.eventbus.api.EventPriority.LOWEST)
    public static void input(
            net.minecraftforge.client.event.InputEvent.InteractionKeyMappingTriggered e) {
        var mc = net.minecraft.client.Minecraft.getInstance();
        if (!e.isCanceled() && e.isAttack() && !mining(mc)) requestSwing(false);
    }

    private static boolean mining(net.minecraft.client.Minecraft mc) {
        return mc.hitResult == null || mc.hitResult.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK;
    }

    private static final boolean BETTER = net.minecraftforge.fml.ModList.get().isLoaded("bettercombat");
    private static final boolean EPIC = net.minecraftforge.fml.ModList.get().isLoaded("epicfight");

    @net.minecraftforge.eventbus.api.SubscribeEvent
    public static void held(net.minecraftforge.event.TickEvent.ClientTickEvent e) {
        if (e.phase != net.minecraftforge.event.TickEvent.Phase.END) return;
        var mc = net.minecraft.client.Minecraft.getInstance();
        if (mc.player == null || mc.gameMode == null || mc.screen != null || mc.getOverlay() != null
                || !mc.isWindowActive() || mc.isPaused() || mc.player.isHandsBusy()) return;
        if (BETTER && BetterCombatGuardianInput.inUpswing(mc)) return;
        // Only the actual sword repeats. Socketed tools retain normal mining and attack controls.
        if (!mc.player.getMainHandItem().is(dev.purifiedundead.content.ModItems.BLIGHTED_GUARDIAN.get())
                || !GuardianWavePrediction.ready(false)) return;
        if (EPIC && EpicGuardianInput.handled()) return;
        if (!mc.options.keyAttack.isDown() || mining(mc) || mc.gameMode.isDestroying()) return;
        // Re-enter the normal attack (including other mods' cancellation / upswing hooks).
        // The click callback, not this tick handler, owns the wave.
        ((dev.purifiedundead.mixin.GuardianAttackInvoker) (Object) mc).purifiedUndead$startAttack();
        if (BETTER) BetterCombatGuardianInput.inUpswing(mc);
    }

    static void requestSwing(boolean chargedAtContact) {
        int shot = GuardianWavePrediction.start(chargedAtContact);
        if (shot == 0) return;
        dev.purifiedundead.network.ModNetwork.CHANNEL.sendToServer(
                new dev.purifiedundead.network.GuardianWavePacket(shot));
    }
}
