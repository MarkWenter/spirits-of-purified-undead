package dev.purifiedundead.validation;

import dev.purifiedundead.client.BlightedWardenRenderer;
import dev.purifiedundead.content.ModEntities;
import net.minecraft.network.syncher.EntityDataAccessor;
import dev.purifiedundead.entity.BlightedWarden;
import net.minecraft.client.CameraType;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.renderer.LightTexture;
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

/** Development-only paired captures. Run with scripts/warden-poses.gradle and diary-validation. */
@Mod.EventBusSubscriber(modid = "purified_undead", value = Dist.CLIENT)
public final class WardenClientSmoke {
    private static final boolean ENABLED = Boolean.getBoolean("purified_undead.wardenPoses");
    private static final String[] NAMES = {"front", "angle", "back", "roar", "melee", "boom",
            "crouch", "lift", "dive", "impact", "wind", "right", "left", "last", "recover", "reset"};
    private static final int[] AGE = {0,0,0,0,0,0,6,10,19,24,7,10,20,40,47,0};
    private static final int COUNT = NAMES.length;
    private static boolean loading, rendered;
    private static int ticks, frame;
    private static volatile int syncedId = -1;

    @SuppressWarnings("unchecked")
    private static void pose(BlightedWarden mob, int state, int age) {
        try {
            var field = BlightedWarden.class.getDeclaredField("MOTION");
            field.setAccessible(true);
            int elapsed = state == 3 ? age - 22 : age;
            long value = ((mob.level().getGameTime() - elapsed) << 2) | state;
            mob.getEntityData().set((EntityDataAccessor<Long>)field.get(null), value);
        } catch (ReflectiveOperationException ex) {
            throw new AssertionError(ex);
        }
    }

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
                player.teleportTo(server.overworld(), 0, 225, 0, 0, 16);
                player.getAbilities().flying = true;
                player.onUpdateAbilities();
                server.overworld().setWeatherParameters(6000, 0, false, false);
                server.overworld().setDayTime(12400);
                // Real server spawn, off camera. Both the base and current health
                // must reach the client without either being clamped to 1024.
                var mob = ModEntities.BLIGHTED_WARDEN.get().create(server.overworld());
                if (mob.getMaxHealth() != 2000 || mob.getHealth() != 2000)
                    throw new AssertionError("wrong server Warden health");
                mob.setPos(1, 225, -6);
                mob.setNoAi(true);
                mob.setNoGravity(true);
                mob.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH)
                        .setBaseValue(2200);
                mob.setHealth(1725);
                if (!server.overworld().addFreshEntity(mob)) throw new AssertionError("Warden spawn");
                syncedId = mob.getId();
            });
        }
        if (ticks == 70) {
            int tracked = syncedId;
            if (!(mc.level.getEntity(tracked) instanceof BlightedWarden mob)
                    || mob.getMaxHealth() != 2200 || mob.getHealth() != 1725)
                throw new AssertionError("Warden health sync failed");
            var server = mc.getSingleplayerServer();
            server.execute(() -> {
                if (server.overworld().getEntity(tracked) instanceof BlightedWarden warden)
                    warden.discard();
            });
            System.out.println("WARDEN_HEALTH_CLIENT_OK: synced 1725/2200");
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
        var mc = Minecraft.getInstance();
        var mob = new BlightedWarden(ModEntities.BLIGHTED_WARDEN.get(), mc.level);
        mob.tickCount = 120;
        float yaw = switch (frame) {
            case 0, 15 -> 180;
            case 2 -> 12;
            case 10, 11 -> 114;
            case 12, 13 -> -114;
            default -> 157;
        };
        mob.setYRot(yaw);
        mob.yRotO = mob.yBodyRot = mob.yBodyRotO = mob.yHeadRot = mob.yHeadRotO = yaw;
        if (frame == 3) mob.roarAnimationState.start(107);
        if (frame == 4) mob.attackAnimationState.start(115);
        if (frame == 5) mob.sonicBoomAnimationState.start(104);
        int age = AGE[frame];
        if (age > 0) pose(mob, age == 24 ? 3 : frame <= 9 ? BlightedWarden.LEAP : BlightedWarden.WHIP, age);
        if (mob.actionAge(0) != age) throw new AssertionError("Bad motion clock " + age);
        double distance = frame >= 10 && frame < 15 ? 7.9 : frame == 2 || frame == 6 ? 8.8 : frame >= 7 ? 7.3 : 5.1;
        double center = frame == 11 ? 1.55 : frame == 12 || frame == 13 ? -1.55 : 0;
        var position = new Vec3(center, 226.62 - distance * .286 - 2.2, distance);
        mob.setPos(position);
        mob.xOld = position.x;
        mob.yOld = position.y;
        mob.zOld = position.z;
        var relative = position.subtract(event.getCamera().getPosition());
        mc.getEntityRenderDispatcher().render(mob, relative.x, relative.y, relative.z, yaw,
                0, event.getPoseStack(), mc.renderBuffers().bufferSource(), LightTexture.FULL_BRIGHT);
        mc.renderBuffers().bufferSource().endBatch();
        var renderer = (BlightedWardenRenderer) mc.getEntityRenderDispatcher().getRenderer(mob);
        var body = ((net.minecraft.client.model.WardenModel<?>)renderer.getModel()).root()
                .getChild("bone").getChild("body");
        for (String side : new String[]{"left","right"}) {
            var whip = body.getChild(side+"_arm").getChild(side+"_lash");
            boolean out = (age == 10 && frame == 11 && side.equals("right"))
                    || ((age == 20 || age == 40) && side.equals("left"));
            if (out && (!whip.visible || whip.yScale < .97F)) throw new AssertionError("Strike missing");
            if (frame == 15 && whip.visible) throw new AssertionError("Stale strike");
        }
        var shock = ((net.minecraft.client.model.WardenModel<?>)renderer.getModel())
                .root().getChild("bone").getChild("impact_crown");
        if (shock.visible != (frame == 9)) throw new AssertionError("Impact timing");
        rendered = true;
    }

    @SubscribeEvent
    public static void capture(TickEvent.RenderTickEvent event) {
        if (!rendered || event.phase != TickEvent.Phase.END) return;
        rendered = false;
        var mc = Minecraft.getInstance();
        if (mc.getOverlay() != null || mc.screen != null) return;
        var directory = mc.gameDirectory.toPath().resolve("screenshots/warden-poses");
        String name = NAMES[frame] + ".png";
        try (var image = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            Files.createDirectories(directory);
            image.writeToFile(directory.resolve(name));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        if (++frame == COUNT) {
            System.out.println("WARDEN_POSES_OK: " + frame + " poses, both whips and reset");
            mc.stop();
        }
    }
}
