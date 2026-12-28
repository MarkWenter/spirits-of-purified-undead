package dev.purifiedundead.validation;

import dev.purifiedundead.client.echo.EchoAnimations;
import dev.purifiedundead.content.ModEntities;
import dev.purifiedundead.content.ModItems;
import dev.purifiedundead.entity.FerinEntity;
import net.minecraft.client.CameraType;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;

/** Development-only paired captures. Run with scripts/ferin-pair.gradle and diary-validation. */
@Mod.EventBusSubscriber(modid = "purified_undead", value = Dist.CLIENT)
public final class FerinPairClientSmoke {
    private static final boolean ENABLED = Boolean.getBoolean("purified_undead.ferinPair");
    private static final float[][] AGES = {
        {.75F, 1.8F, 3.2F, 7.5F, 11.4F},
        {.75F, 1.8F, 3.2F, 7.5F, 11.4F},
        {1.1F, 2.2F, 3.5F, 7.5F, 11.4F},
        {1.2F, 2.4F, 3.9F, 7.5F, 11.4F},
        {1.4F, 2.6F, 4.2F, 7.5F, 11.4F}
    };
    private static final int COUNT = AGES.length * AGES[0].length;
    private static boolean loading, rendered, drawingLily;
    private static int ticks, frame, echoes;
    private static final EchoAnimations.Motion ECHO = new EchoAnimations.Motion() {
        public boolean matches(EchoAnimations.Skeleton rig) {
            return EchoAnimations.wineFoxGecko(rig);
        }

        public boolean sample(int stage, float age, EchoAnimations.Rotations pose) {
            if (drawingLily) throw new AssertionError("Maid echo on Lily assist");
            echoes |= 1 << stage;
            return false; // Observe only. Leave authored pose untouched.
        }
    };

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (!ENABLED || event.phase != TickEvent.Phase.END) return;
        var mc = Minecraft.getInstance();
        if (!loading && mc.screen instanceof TitleScreen && mc.getOverlay() == null) {
            loading = true;
            mc.options.pauseOnLostFocus = false;
            mc.options.cloudStatus().set(CloudStatus.OFF);
            EchoAnimations.register(ECHO);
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
                player.teleportTo(server.overworld(), 0, 225, 0, 0, 16);
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
                server.overworld().setWeatherParameters(6000, 0, false, false);
                server.overworld().setDayTime(14200);
            });
        }
        if (ticks > 20) {
            mc.options.hideGui = true;
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.player.setPos(0, 225, 0);
            mc.player.setDeltaMovement(Vec3.ZERO);
            mc.player.getAbilities().flying = true;
            mc.player.setYRot(0);
            mc.player.setXRot(16);
            mc.level.setRainLevel(0);
            mc.level.setThunderLevel(0);
        }
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (!ENABLED || ticks < 75 || frame >= COUNT
                || event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        int stage = frame / AGES[0].length + 1;
        float age = AGES[stage - 1][frame % AGES[0].length];
        draw(event, stage, age, false);
        draw(event, stage, age, true);
        Minecraft.getInstance().renderBuffers().bufferSource().endBatch();
        rendered = true;
    }

    // Deterministic sub-tick samples of the production entity renderer, with no server-side hits.
    private static void draw(RenderLevelStageEvent event, int stage, float age, boolean lily) {
        var mc = Minecraft.getInstance();
        var slash = new FerinEntity(ModEntities.FERIN.get(), mc.level);
        if (lily) {
            slash.setLilyAssist(stage == 2 || stage == 4);
        } else if (ModItems.KNIGHT_NOCTURNE != null) {
            var appearance = new CompoundTag();
            appearance.putString("model", "geckolib:winefox");
            slash.setEchoAppearance(appearance);
        }
        int whole = (int) age;
        slash.syncStage(stage, mc.level.getGameTime() - whole);
        var heading = switch (stage) {
            case 1, 2 -> new Vec3(-.12, .08, -.99).normalize();
            case 4 -> new Vec3(-.92, -.04, .38).normalize();
            default -> new Vec3(-.99, 0, .14).normalize();
        };
        // Follow the camera framing as the two cuts advance. Each release stays fixed in its shot.
        double distance = stage <= 2 ? 12 : stage == 4 ? 10 : 15;
        double separation = stage <= 2 ? 5.8 : stage == 4 ? 4.7 : 7.5;
        var center = new Vec3(lily ? -separation : separation, 226.62 - distance * .285, distance);
        var origin = center.subtract(heading.scale(age - (stage <= 2 ? -2.8 : 0)));
        var position = origin.add(heading.scale(whole));
        slash.syncFlight(origin, heading, 12, 0, 1);
        if (whole > 0) slash.syncFlight(position, heading, 12, whole, 1);
        slash.xOld = position.x;
        slash.yOld = position.y;
        slash.zOld = position.z;
        var relative = position.subtract(event.getCamera().getPosition());
        drawingLily = lily;
        mc.getEntityRenderDispatcher().render(slash, relative.x, relative.y, relative.z, 0,
                age - whole, event.getPoseStack(), mc.renderBuffers().bufferSource(),
                LightTexture.FULL_BRIGHT);
        drawingLily = false;
    }

    @SubscribeEvent
    public static void capture(TickEvent.RenderTickEvent event) {
        if (!rendered || event.phase != TickEvent.Phase.END) return;
        rendered = false;
        var mc = Minecraft.getInstance();
        if (mc.getOverlay() != null || mc.screen != null) return;
        var directory = mc.gameDirectory.toPath().resolve("screenshots/ferin-pair");
        String name = "stage-" + (1 + frame / AGES[0].length) + "-" + (frame % AGES[0].length) + ".png";
        try (var image = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            Files.createDirectories(directory);
            image.writeToFile(directory.resolve(name));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        if (++frame == COUNT) {
            EchoAnimations.unregister(ECHO);
            if (ModItems.KNIGHT_NOCTURNE != null || Boolean.getBoolean("purified_undead.requireMaid")) {
                if (echoes != 62) throw new AssertionError("Unexpected maid stage mask " + echoes);
                System.out.println("FERIN_PAIR_ECHO_OK: player-only Wine Fox on all five releases");
            }
            System.out.println("FERIN_PAIR_CLIENT_OK: " + frame + " paired captures in " + directory);
            mc.stop();
        }
    }
}
