package dev.purifiedundead.validation;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import dev.purifiedundead.content.ModItems;
import dev.purifiedundead.entity.GuardianWaveEntity;
import dev.purifiedundead.combat.GuardianWaveCombat;
import dev.purifiedundead.content.ModEntities;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;

@net.minecraftforge.fml.common.Mod.EventBusSubscriber(
        modid = "purified_undead",
        value = net.minecraftforge.api.distmarker.Dist.CLIENT)
public final class GuardianWaveClientSmoke {
    private static net.minecraft.world.item.ItemStack tooltipBook;
    private static boolean loading, seen, confirmed, lateConfirmed;
    private static int delayedShot;
    private static final int OBSERVER_SHOT = Integer.MAX_VALUE;
    private static boolean sawLateObserver;
    private static int ticks, frames;
    private static final java.util.Set<Integer> heldShots = new java.util.HashSet<>();

    @net.minecraftforge.eventbus.api.SubscribeEvent
    public static void tick(net.minecraftforge.event.TickEvent.ClientTickEvent e) {
        if (e.phase != net.minecraftforge.event.TickEvent.Phase.END
                || !Boolean.getBoolean("purified_undead.guardianClient")) return;
        var mc = Minecraft.getInstance();
        try {
            if (!loading && mc.screen instanceof TitleScreen && mc.getOverlay() == null) {
                loading = true;
                mc.createWorldOpenFlows().loadLevel(mc.screen, "diary-validation");
                return;
            }
            if (mc.level == null || mc.player == null || mc.getOverlay() != null) return;
            ticks++;
            if (ticks == 40)
                mc.getSingleplayerServer()
                        .execute(
                                () -> {
                                    var p =
                                            mc.getSingleplayerServer()
                                                    .getPlayerList()
                                                    .getPlayer(mc.player.getUUID());
                                    p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                                    p.getAbilities().flying = true;
                                    p.onUpdateAbilities();
                                    p.teleportTo(
                                            mc.getSingleplayerServer().overworld(),
                                            5,
                                            100,
                                            1,
                                            0,
                                            0);
                                    p.getInventory().selected = 0;
                                    p.getInventory()
                                            .setItem(
                                                    0,
                                                    new net.minecraft.world.item.ItemStack(
                                                            ModItems.BLIGHTED_GUARDIAN.get()));
                                });
            if (ticks == 65) {
                verifyLegacyPairing(mc);
                var server = mc.getSingleplayerServer();
                server.execute(() -> spawnLateTrackedWave(server.overworld()));
                mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT);
                mc.options.hideGui = true;
            }
            if (ticks == 80 || ticks == 140) {
                dev.purifiedundead.client.GuardianWaveInput.input(
                        new net.minecraftforge.client.event.InputEvent
                                .InteractionKeyMappingTriggered(
                                0,
                                mc.options.keyAttack,
                                net.minecraft.world.InteractionHand.MAIN_HAND));
                mc.player.swing(net.minecraft.world.InteractionHand.MAIN_HAND);
            }
            if (ticks == 80 || ticks == 140) {
                if (mc.level
                        .getEntitiesOfClass(
                                GuardianWaveEntity.class,
                                mc.player.getBoundingBox().inflate(2),
                                GuardianWaveEntity::predicted)
                        .isEmpty()) throw new IllegalStateException("no same-input prediction");
            }
            if (ticks == 100) {
                delayedShot = dev.purifiedundead.client.GuardianWavePrediction.start();
                if (delayedShot <= 0) throw new IllegalStateException("prediction failed");
            }
            if (ticks == 120) {
                if (!mc.level
                        .getEntitiesOfClass(
                                GuardianWaveEntity.class,
                                mc.player.getBoundingBox().inflate(20),
                                GuardianWaveEntity::predicted)
                        .isEmpty()) throw new IllegalStateException("prediction waits for server");
                dev.purifiedundead.network.ModNetwork.CHANNEL.sendToServer(
                        new dev.purifiedundead.network.GuardianWavePacket(delayedShot));
            }
            for (var w :
                    mc.level.getEntitiesOfClass(
                            GuardianWaveEntity.class, mc.player.getBoundingBox().inflate(20))) {
                if (w.ownerId() < 0) continue;
                if (w.shotId() == OBSERVER_SHOT) {
                    double travelled = w.getZ() - 1;
                    if (w.launchArm() != HumanoidArm.LEFT || travelled < 7.98
                            || Math.abs(w.visualTravel(1) - travelled) > .03 || w.visualAge(0) < 7.98F)
                        throw new IllegalStateException("late tracking lost launch position, hand or animation phase");
                    sawLateObserver = true;
                    continue;
                }
                if (w.roll() < 0 || w.roll() > 180) throw new IllegalStateException("invalid roll");
                seen = true;
                if (!w.predicted()) {
                    confirmed = true;
                    if (!dev.purifiedundead.client.GuardianWavePrediction.suppress(w))
                        throw new IllegalStateException("duplicate server visual");
                    if (w.shotId() == delayedShot) lateConfirmed = true;
                }
                if (w.predicted() && (++frames == 2 || frames == 5 || frames == 8))
                    net.minecraft.client.Screenshot.grab(
                            mc.gameDirectory,
                            "slate052-wave-" + ticks + ".png",
                            mc.getMainRenderTarget(),
                            m -> {});
            }
            if (ticks == 180) {
                if (!sawLateObserver) throw new IllegalStateException("missing late-tracked left-hand wave");
                System.out.println("GUARDIAN_WAVE_PAIRING_OK: late left-hand launch, legacy payload and animation phase");
                if (!confirmed || !lateConfirmed)
                    throw new IllegalStateException("missing actual/late server confirmation");
                if (!seen) throw new IllegalStateException("no network wave rendered");
                if (!mc.level
                        .getEntitiesOfClass(
                                GuardianWaveEntity.class, mc.player.getBoundingBox().inflate(20))
                        .isEmpty()) throw new IllegalStateException("orphan wave");
                mc.options.hideGui = false;
                mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
                System.out.println(
                        "GUARDIAN_CLIENT_OK: immediate prediction, delayed confirmation without duplicate, real packets, synced entity, random roll, renderer and expiry");
            }
            if (ticks == 190)
                mc.getSingleplayerServer()
                        .execute(
                                () -> {
                                    var p =
                                            mc.getSingleplayerServer()
                                                    .getPlayerList()
                                                    .getPlayer(mc.player.getUUID());
                                    dev.purifiedundead.purification.PurificationProgress.unlock(p);
                                    var book =
                                            new net.minecraft.world.item.ItemStack(
                                                    ModItems.LILY_DIARY.get());
                                    var memories =
                                            net.minecraft.core.NonNullList.withSize(
                                                    8, net.minecraft.world.item.ItemStack.EMPTY);
                                    memories.set(
                                            0,
                                            new net.minecraft.world.item.ItemStack(
                                                    dev.purifiedundead.slate.SlateContent.MEMORIES
                                                            .get("ulv")
                                                            .get()));
                                    memories.set(
                                            1,
                                            new net.minecraft.world.item.ItemStack(
                                                    dev.purifiedundead.slate.SlateContent.MEMORIES
                                                            .get("guardians")
                                                            .get()));
                                    dev.purifiedundead.slate.MemoryStorage.write(book, memories);
                                    top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(p)
                                            .ifPresent(
                                                    h -> {
                                                        h.getCurios()
                                                                .get("wanderer_log")
                                                                .getStacks()
                                                                .setStackInSlot(0, book);
                                                        h.getCurios()
                                                                .get("ancient_contract")
                                                                .getStacks()
                                                                .setStackInSlot(
                                                                        0,
                                                                        new net.minecraft.world.item
                                                                                .ItemStack(
                                                                                ModItems
                                                                                        .ANCIENT_CONTRACT
                                                                                        .get()));
                                                    });
                                    var types = new net.minecraft.nbt.ListTag();
                                    types.add(
                                            net.minecraft.nbt.StringTag.valueOf(
                                                    "minecraft:zombie"));
                                    types.add(
                                            net.minecraft.nbt.StringTag.valueOf(
                                                    "minecraft:skeleton"));
                                    p.getPersistentData()
                                            .put(
                                                    dev.purifiedundead.purification
                                                            .LilyDiaryProgress.KILLS,
                                                    types);
                                    dev.purifiedundead.purification.LilyDiaryProgress.apply(p, 2);
                                    for (int y = 90; y < 110; y++)
                                        p.serverLevel()
                                                .setBlockAndUpdate(
                                                        new net.minecraft.core.BlockPos(6, y, 1),
                                                        net.minecraft.world.level.block.Blocks.STONE
                                                                .defaultBlockState());
                                });
            if (ticks == 220) verifyDiaryTooltip(mc, "6", "1");
            if (ticks == 225)
                mc.getSingleplayerServer()
                        .execute(
                                () -> {
                                    var p =
                                            mc.getSingleplayerServer()
                                                    .getPlayerList()
                                                    .getPlayer(mc.player.getUUID());
                                    var slot =
                                            top.theillusivec4.curios.api.CuriosApi
                                                    .getCuriosInventory(p)
                                                    .orElseThrow(
                                                            () ->
                                                                    new IllegalStateException(
                                                                            "Curios missing"))
                                                    .getCurios()
                                                    .get("wanderer_log")
                                                    .getStacks();
                                    tooltipBook = slot.getStackInSlot(0).copy();
                                    slot.setStackInSlot(
                                            0, net.minecraft.world.item.ItemStack.EMPTY);
                                    dev.purifiedundead.purification.LilyDiaryProgress.apply(p, 0);
                                });
            if (ticks == 245) {
                verifyDiaryTooltip(mc, "0", "0");
                mc.getSingleplayerServer()
                        .execute(
                                () -> {
                                    var p =
                                            mc.getSingleplayerServer()
                                                    .getPlayerList()
                                                    .getPlayer(mc.player.getUUID());
                                    top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(p)
                                            .orElseThrow(
                                                    () ->
                                                            new IllegalStateException(
                                                                    "Curios missing"))
                                            .getCurios()
                                            .get("wanderer_log")
                                            .getStacks()
                                            .setStackInSlot(0, tooltipBook);
                                    dev.purifiedundead.purification.LilyDiaryProgress.apply(p, 2);
                                });
            }
            if (ticks == 260) {
                verifyDiaryTooltip(mc, "6", "1");
                System.out.println(
                        "ITEM_TEXT_CLIENT_OK: actual synced diary 6/1, unequip 0/0, re-equip, aqua last lore, guardian description removed");
            }
            if (ticks == 230) {
                mc.options.keyJump.setDown(true);
                mc.getSingleplayerServer()
                        .execute(
                                () -> {
                                    var p =
                                            mc.getSingleplayerServer()
                                                    .getPlayerList()
                                                    .getPlayer(mc.player.getUUID());
                                    p.getAbilities().flying = false;
                                    p.onUpdateAbilities();
                                    p.teleportTo(p.serverLevel(), 5.69, 104, 1.5, 0, 0);
                                    p.setDeltaMovement(0, -.1, 0);
                                });
            }
            if (ticks == 270) {
                if (!dev.purifiedundead.slate.WallGrip.eligible(mc.player))
                    throw new IllegalStateException("client wall setup " + mc.player.position());
                mc.options.keyJump.setDown(false);
            }
            if (ticks == 272) {
                mc.options.keyJump.setDown(true);
                dev.purifiedundead.client.GuardianInputEvents.onClientTick(
                        new net.minecraftforge.event.TickEvent.ClientTickEvent(
                                net.minecraftforge.event.TickEvent.Phase.END));
                if (mc.player.getDeltaMovement().y < .51)
                    throw new IllegalStateException("wall jump not immediate");
                System.out.println(
                        "SLATE_CLIENT_JUMP_OK: synchronized diary and same-input wall jump");
            }
            if (ticks == 280) {
                System.out.println(
                        "SLATE_CLIENT_OK: real synchronized diary and wall jump prediction");
                mc.options.keyJump.setDown(false);
                var server = mc.getSingleplayerServer();
                server.execute(() -> {
                    var p = server.getPlayerList().getPlayer(mc.player.getUUID());
                    p.setGameMode(net.minecraft.world.level.GameType.CREATIVE);
                    p.getAbilities().flying = true;
                    p.onUpdateAbilities();
                    p.teleportTo(server.overworld(), 5, 160, 1, 0, -10);
                    p.getInventory().selected = 0;
                    p.getInventory().setItem(0, new net.minecraft.world.item.ItemStack(ModItems.BLIGHTED_GUARDIAN.get()));
                });
            }
            if (ticks == 310) {
                mc.setWindowActive(true);
                mc.player.resetAttackStrengthTicker();
                if (dev.purifiedundead.client.GuardianWavePrediction.start() != 0)
                    throw new IllegalStateException("uncharged local prediction");
                mc.options.keyAttack.setDown(true);
            }
            if (ticks == 359) mc.options.keyAttack.setDown(false);
            if (ticks >= 310) {
                for (var wave : mc.level.getEntitiesOfClass(GuardianWaveEntity.class,
                        mc.player.getBoundingBox().inflate(24))) {
                    if (!wave.predicted() && wave.ownerId() == mc.player.getId()
                            && wave.shotId() > 0 && heldShots.add(wave.shotId()) && ticks > 370)
                        throw new IllegalStateException("auto attack continued after release");
                }
            }
            if (ticks == 390) {
                if (heldShots.size() < 2 || heldShots.size() > 6)
                    throw new IllegalStateException("unexpected confirmed held shots " + heldShots);
                System.out.println("GUARDIAN_HELD_OK shots=" + heldShots);
                mc.stop();
            }
        } catch (Throwable t) {
            t.printStackTrace();
            System.out.println("GUARDIAN_CLIENT_FAILED");
            mc.options.hideGui = false;
            mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON);
            mc.stop();
        }
    }

    private static void spawnLateTrackedWave(net.minecraft.server.level.ServerLevel level) {
        var shooter = new net.minecraftforge.common.util.FakePlayer(level,
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "WaveObserver"));
        shooter.setPos(5, 108, 1);
        shooter.setYRot(0);
        shooter.setXRot(0);
        shooter.setMainArm(HumanoidArm.LEFT);
        var wave = ModEntities.GUARDIAN_WAVE.get().create(level);
        wave.launch(new GuardianWaveCombat.State(shooter, false, false, 1, 1, 1),
                new ItemStack(ModItems.BLIGHTED_GUARDIAN.get()), OBSERVER_SHOT);
        // The client starts tracking an in-flight wave and never sees the shooter.
        wave.tickCount = 8;
        wave.setPos(wave.position().add(wave.getDeltaMovement().scale(8)));
        shooter.setMainArm(HumanoidArm.RIGHT);
        level.addFreshEntity(wave);
    }

    private static void verifyLegacyPairing(Minecraft mc) {
        var wave = ModEntities.GUARDIAN_WAVE.get().create(mc.level);
        wave.moveTo(5, 108, 9, 0, 0);
        wave.onAddedToWorld();
        var data = new FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        try {
            wave.readSpawnData(data); // A ferin.25 server sends no extra data.
            data.writeDouble(Double.NaN).writeDouble(108).writeDouble(1).writeByte(1);
            wave.readSpawnData(data);
            if (wave.visualTravel(1) != 0 || wave.visualAge(.5F) != .5F || wave.launchArm() != HumanoidArm.RIGHT)
                throw new IllegalStateException("invalid or absent pairing data changed the legacy fallback");
        } finally {
            data.release();
            wave.onRemovedFromWorld();
        }
    }

    private static void verifyDiaryTooltip(Minecraft mc, String crit, String luck) {
        var book = new net.minecraft.world.item.ItemStack(ModItems.LILY_DIARY.get());
        var lines = book.getTooltipLines(mc.player, net.minecraft.world.item.TooltipFlag.NORMAL);
        int dynamic = -1, lore = -1;
        for (int i = 0; i < lines.size(); i++)
            if (lines.get(i).getContents()
                    instanceof net.minecraft.network.chat.contents.TranslatableContents t) {
                if (t.getKey().equals("item.purified_undead.lily_diary.current")) {
                    dynamic = i;
                    if (!crit.equals(t.getArgs()[0]) || !luck.equals(t.getArgs()[1]))
                        throw new IllegalStateException("wrong diary current bonus " + lines);
                }
                if (t.getKey().equals("item.purified_undead.lily_diary.lore")) {
                    lore = i;
                    if (lines.get(i).getStyle().getColor() == null
                            || lines.get(i).getStyle().getColor().getValue()
                                    != net.minecraft.ChatFormatting.AQUA.getColor())
                        throw new IllegalStateException("lore not aqua");
                }
            }
        if (dynamic < 0 || lore != lines.size() - 1 || dynamic >= lore)
            throw new IllegalStateException("diary order " + lines);
        var sword = new net.minecraft.world.item.ItemStack(ModItems.BLIGHTED_GUARDIAN.get());
        for (var c : sword.getTooltipLines(mc.player, net.minecraft.world.item.TooltipFlag.NORMAL))
            if (c.getContents()
                            instanceof net.minecraft.network.chat.contents.TranslatableContents t
                    && t.getKey().equals("tooltip.purified_undead.guardian_wave"))
                throw new IllegalStateException("removed sword description still present");
    }
}
