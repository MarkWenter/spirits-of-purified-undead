package dev.purifiedundead.validation;

import dev.purifiedundead.content.ModEntities;
import dev.purifiedundead.entity.EleineMagicOrbEntity;
import net.minecraft.client.CameraType;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;

/** Controlled flight paths, using the production client tick, particles and renderer. */
@Mod.EventBusSubscriber(modid = "purified_undead", value = Dist.CLIENT)
public final class EleineOrbClientSmoke {
    private static final boolean ENABLED = Boolean.getBoolean("purified_undead.eleineOrbs");
    private static final String[] NAMES = {"pair", "curve", "incoming", "launch", "daylight"};
    private static boolean loading, rendered;
    private static int ticks, frame, ready = 85;
    private static volatile int eleineId, ravenId;
    private static boolean synced;

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (!ENABLED || event.phase != TickEvent.Phase.END) return;
        var mc = Minecraft.getInstance();
        if (!loading && mc.screen instanceof TitleScreen && mc.getOverlay() == null) {
            loading = true;
            mc.options.pauseOnLostFocus = false;
            mc.options.cloudStatus().set(CloudStatus.OFF);
            mc.createWorldOpenFlows().loadLevel(mc.screen, "diary-validation");
            return;
        }
        if (mc.player == null || mc.level == null || mc.getOverlay() != null) return;
        if (++ticks == 20) {
            var server = mc.getSingleplayerServer();
            var id = mc.player.getUUID();
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(id);
                player.setGameMode(GameType.CREATIVE);
                player.removeAllEffects();
                player.teleportTo(server.overworld(), 0, 225, 0, 0, 0);
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
                server.overworld().setWeatherParameters(6000, 0, false, false);
                server.overworld().setDayTime(13600);
                backdrop(server.overworld(), true);
                // Track two live server projectiles behind the camera before the staged views.
                var level = server.overworld();
                var eleine = ModEntities.ELEINE_MAGIC_ORB.get().create(level);
                var raven = ModEntities.ELEINE_MAGIC_ORB.get().create(level);
                eleine.configure(player, player, 0);
                eleine.setPos(1, 226, -3);
                raven.configureRaven(player, player, new Vec3(-1, 226, -3), new ItemStack(Items.BELL));
                eleine.setDeltaMovement(Vec3.ZERO);
                raven.setDeltaMovement(Vec3.ZERO);
                level.addFreshEntity(eleine);
                level.addFreshEntity(raven);
                eleineId = eleine.getId();
                ravenId = raven.getId();
            });
        }
        if (!synced && eleineId != 0 && ravenId != 0
                && mc.level.getEntity(eleineId) instanceof EleineMagicOrbEntity eleine
                && mc.level.getEntity(ravenId) instanceof EleineMagicOrbEntity raven
                && eleine.usesEleineEffect() && !raven.usesEleineEffect()) {
            replay(eleine, false);
            replay(eleine, true);
            follow(.28, true);
            follow(4.5, false);
            synced = true;
            System.out.println("ELEINE_ORBS_TRACKING_OK");
        }
        if (ticks == 85 && !synced) throw new AssertionError("Missing tracked projectile style");
        if (ticks > 20) {
            mc.options.hideGui = true;
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.player.setPos(0, 225, 0);
            mc.player.setDeltaMovement(Vec3.ZERO);
            mc.player.getAbilities().flying = true;
            mc.player.setYRot(frame == 4 ? 180 : 0);
            mc.player.setXRot(0);
            mc.level.setRainLevel(0);
            mc.level.setThunderLevel(0);
        }
    }

    // Replay a regular stream and a one-tick phase change. Compare the old raw render
    // origin with the current one, using exactly the same tracking packets and physics.
    private static void replay(EleineMagicOrbEntity tracked, boolean jitter) {
        var orb = ModEntities.ELEINE_MAGIC_ORB.get().create(tracked.level());
        orb.getEntityData().assignValues(tracked.getEntityData().getNonDefaultValues());
        orb.setPos(-9, 235, 0);
        orb.setDeltaMovement(.55, 0, 0);
        double worstRaw = 0, worstDisplay = 0, gap = 0;
        double rawPrevious = -9, visualPrevious = -9;
        for (int tick = 0; tick < 32; tick++) {
            int delay = jitter && tick % 8 >= 5 ? 1 : 0;
            double x = -9 + (tick - delay) * .55;
            orb.lerpTo(x, 235, 0, 0, 0, 3, false);
            orb.setOldPosAndRot();
            orb.tick();
            if (Math.abs(orb.getDeltaMovement().x - .55) > .00001 || Math.abs(orb.getX() - x - .55) > .00001)
                throw new AssertionError("Straight shot accelerated or moved by the renderer");
            for (int sample = 1; sample <= 4; sample++) {
                float alpha = sample / 4f;
                double raw = x + alpha * .55;
                double shown = orb.effectPosition(alpha).x;
                worstRaw = Math.max(worstRaw, Math.abs(raw - rawPrevious - .55 / 4));
                worstDisplay = Math.max(worstDisplay, Math.abs(shown - visualPrevious - .55 / 4));
                rawPrevious = raw;
                visualPrevious = shown;
                gap = Math.max(gap, Math.abs(shown - raw));
            }
            if (orb.effectPosition(1).distanceTo(orb.position()) > .275001)
                throw new AssertionError("Excess visual lag");
        }
        if (worstDisplay > (jitter ? .08 : .00001) || (jitter && worstRaw < .54))
            throw new AssertionError("Motion discontinuity " + worstDisplay);
        orb.lerpTo(-9, 235, 0, 0, 0, 3, true);
        orb.setOldPosAndRot();
        orb.tick();
        if (orb.trailPositions().size() != 1 || Math.abs(orb.effectPosition(0).x + 9) > .00001)
            throw new AssertionError("Old trail connected through teleport");
        System.out.println("ELEINE_ORBS_REPLAY_OK jitter=" + jitter + " worstRaw=" + worstRaw
                + " worstDisplay=" + worstDisplay + " maxOffset=" + gap);
    }

    private static void follow(double speed, boolean batched) {
        var figure = dev.purifiedundead.lilyupdate.LilyUpdateContent.FIGURE.get()
                .create(Minecraft.getInstance().level);
        figure.setPos(0, 235, 0);
        double worst = 0;
        int sent = 0;
        for (int t = 1; t <= 40; t++) {
            double last = figure.getX();
            // Miss one delivery, then receive both targets before the next tick.
            if (!batched || t < 16 || t % 5 != 1) {
                while (sent < t) {
                    figure.lerpTo(++sent * speed, 235, 0, 0, 0, 3, false);
                }
            }
            figure.setOldPosAndRot();
            figure.tick();
            figure.finishClientTick();
            if (t > 12) worst = Math.max(worst, Math.abs(figure.getX() - last - speed));
        }
        figure.tick();
        if (worst > .001 || Math.abs(figure.getX() - speed * 40) > .001)
            throw new AssertionError("Follow step error=" + worst + " speed=" + speed);
        System.out.println("ELEINE_ORBS_LILY_OK speed=" + speed + " batched=" + batched
                + " worstStepError=" + worst);
    }

    private static void backdrop(ServerLevel level, boolean show) {
        for (int x = -10; x < 10; x++) {
            boolean column = x == 4 || x == -5;
            var stone = column ? Blocks.POLISHED_DEEPSLATE : Blocks.DEEPSLATE_BRICKS;
            for (int y = 220; y <= 232; y++) {
                BlockPos p = new BlockPos(x, y, column ? 5 : 6);
                if (show ? level.isEmptyBlock(p) : level.getBlockState(p).is(stone))
                    level.setBlockAndUpdate(p, (show ? stone : Blocks.AIR).defaultBlockState());
            }
            BlockPos lamp = new BlockPos(x, 226, 4);
            if (column && (show ? level.isEmptyBlock(lamp) : level.getBlockState(lamp).is(Blocks.SHROOMLIGHT)))
                level.setBlockAndUpdate(lamp, (show ? Blocks.SHROOMLIGHT : Blocks.AIR).defaultBlockState());
        }
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (!ENABLED || ticks < ready || frame >= NAMES.length
                || event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        var mc = Minecraft.getInstance();
        if (mc.screen != null || mc.getOverlay() != null) return;
        switch (frame) {
            case 0, 4 -> {
                int dir = frame == 0 ? 1 : -1;
                shoot(event, true, new Vec3(dir * .76, .57, dir * 1.96), new Vec3(dir, 0, 0), 0);
                shoot(event, false, new Vec3(dir * .76, -.54, dir * 1.96), new Vec3(dir, 0, 0), 0);
            }
            case 1 -> shoot(event, true, new Vec3(.58, -.22, 1.22), new Vec3(1, -.14, 0), .105);
            case 2 -> shoot(event, true, new Vec3(0, 0, 1.6), new Vec3(0, 0, -1), 0);
            case 3 -> shoot(event, true, new Vec3(0, -.15, .45), new Vec3(0, 0, 1), 0);
        }
        mc.renderBuffers().bufferSource().endBatch();
        rendered = true;
    }

    private static void shoot(RenderLevelStageEvent event, boolean eleine, Vec3 relative,
                              Vec3 direction, double curve) {
        var mc = Minecraft.getInstance();
        var orb = ModEntities.ELEINE_MAGIC_ORB.get().create(mc.level);
        Vec3 point = event.getCamera().getPosition().add(relative);
        if (eleine) orb.configure(mc.player, mc.player, 3);
        else orb.configureRaven(mc.player, mc.player, point, new ItemStack(Items.BELL));
        double speed = orb.getDeltaMovement().length();
        for (int i = frame == 3 ? 0 : 5; i > 0; --i) {
            Vec3 last = point.subtract(direction.scale(i * speed)).add(0, curve*i*(i-1)/2, 0);
            orb.setPos(last);
            orb.setDeltaMovement(direction.scale(speed).subtract(0, curve*(i-1), 0));
            orb.tick();
        }
        orb.setPos(point);
        orb.setDeltaMovement(direction.scale(speed));
        orb.xOld = point.x;
        orb.yOld = point.y;
        orb.zOld = point.z;
        orb.tickCount = 8 + 2 * frame;
        var renderer = mc.getEntityRenderDispatcher().getRenderer(orb);
        var texture = renderer.getTextureLocation(orb);
        String file = eleine ? "eleine_orb.png" : "ferin_slash_white.png";
        if (!texture.getPath().endsWith(file) || mc.getResourceManager().getResource(texture).isEmpty())
            throw new AssertionError("Wrong or missing orb texture " + texture);
        mc.getEntityRenderDispatcher().render(orb, relative.x, relative.y, relative.z, 0,
                1, event.getPoseStack(), mc.renderBuffers().bufferSource(), LightTexture.FULL_BRIGHT);
    }

    @SubscribeEvent
    public static void capture(TickEvent.RenderTickEvent event) {
        if (!rendered || event.phase != TickEvent.Phase.END) return;
        rendered = false;
        var mc = Minecraft.getInstance();
        var directory = mc.gameDirectory.toPath().resolve("screenshots/eleine-qa");
        try (var image = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            Files.createDirectories(directory);
            image.writeToFile(directory.resolve(NAMES[frame] + ".png"));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        ready = ticks + 22;
        if (++frame == 4) {
            var server = mc.getSingleplayerServer();
            server.execute(() -> {
                backdrop(server.overworld(), false);
                server.overworld().setDayTime(6000);
            });
        }
        if (frame == NAMES.length) {
            System.out.println("ELEINE_ORBS_OK " + frame + " client captures");
            mc.stop();
        }
    }
}
