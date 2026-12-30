package dev.purifiedundead.validation;

import com.mojang.authlib.GameProfile;

import dev.purifiedundead.blightedrain.BlightedRainData;
import dev.purifiedundead.blightedrain.RainController;
import dev.purifiedundead.respiteupdate.mob.BlightedShroom;
import dev.purifiedundead.respiteupdate.mob.BlightedTreant;
import dev.purifiedundead.respiteupdate.mob.ForestMobs;
import dev.purifiedundead.respiteupdate.mob.ShroomOrb;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.io.IOException;
import java.nio.file.Files;
import java.util.UUID;

/** Opt-in front view in a disposable flat fixture. All visible motions come from the real AI. */
@Mod.EventBusSubscriber(modid = "purified_undead", value = Dist.CLIENT)
public final class GroveClientChecks {
    private static final String WORLD = "grove-validation";
    private static final double X = 40.5, Y = -60, Z = 40.5;
    private static final double TREE_X = X - 1.56, CAP_X = X + 1.65;
    private static final String[] SHOTS = {
        "grove-pair",
        "grove-disguise",
        "grove-cast",
        "grove-orb",
        "grove-left",
        "grove-right",
        "grove-night",
        "grove-back"
    };
    private static boolean loading, done;
    private static int step = -1, ticks, stable;
    private static volatile boolean ready;
    private static volatile Throwable failure;
    private static volatile int treeId, capId;

    // Server thread only. The camera is a spectator and the targets are untracked test doubles.
    private static BlightedShroom caster;
    private static BlightedTreant treant;
    private static FakePlayer lookout, bait;

    private GroveClientChecks() {}

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END
                || done
                || !Boolean.getBoolean("purified_undead.groveClient")) return;
        var mc = Minecraft.getInstance();
        try {
            if (!loading && mc.screen instanceof TitleScreen && mc.getOverlay() == null) {
                var root = mc.gameDirectory.toPath().toRealPath();
                check(
                        root.getFileName().toString().equals("client")
                                && root.getParent().getParent().endsWith("build/grove-smoke")
                                && root.resolve("saves")
                                        .resolve(WORLD)
                                        .resolve("level.dat")
                                        .toRealPath()
                                        .startsWith(root),
                        "Expected an isolated grove fixture");
                mc.options.pauseOnLostFocus = false;
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                mc.options.fov().set(56);
                org.lwjgl.glfw.GLFW.glfwSetWindowSize(mc.getWindow().getWindow(), 1400, 788);
                loading = true;
                mc.createWorldOpenFlows().loadLevel(mc.screen, WORLD);
                return;
            }
            if (!loading || mc.level == null || mc.player == null || mc.getOverlay() != null)
                return;
            if (failure != null) throw new IllegalStateException("Server setup", failure);
            if (++ticks > 1000)
                throw new AssertionError(
                        "Client timeout step=" + step + " stable=" + stable + " ready=" + ready);
            if (step < 0) {
                if (ticks == 40) {
                    mc.options.hideGui = true;
                    advance(mc);
                }
                return;
            }
            if (!ready || mc.screen != null) return;
            if (step == SHOTS.length) {
                done = true;
                System.out.println("GROVE_CLIENT_OK");
                mc.stop();
                return;
            }
            if (!(mc.level.getEntity(treeId) instanceof BlightedTreant tree)
                    || !(mc.level.getEntity(capId) instanceof BlightedShroom cap)) return;
            mc.player.setYRot(180F);
            mc.player.setXRot(0F);
            var eye = mc.gameRenderer.getMainCamera().getPosition();
            if (Math.abs(eye.x - X) > .1
                    || Math.abs(eye.z - Z - 4.25) > .1
                    || Math.abs(eye.y - Y - 1.92) > .15) return;
            switch (step) {
                case 0 -> {
                    if (++stable < 120) return;
                    verifyResources(mc, tree);
                    verifyResources(mc, cap);
                    check(
                            !tree.isDisguised() && !tree.isAwake() && !cap.isCasting(),
                            "neutral pair");
                    check(
                            tree.getMaxHealth() == 40 && cap.getMaxHealth() == 12,
                            "synchronized health");
                }
                case 1 -> {
                    if (!tree.isDisguised() || ++stable < 35) return;
                }
                case 2 -> {
                    if (!cap.isCasting()) {
                        stable = 0;
                        return;
                    }
                    if (++stable < 14) return;
                }
                case 3 -> {
                    var orbs =
                            mc.level.getEntitiesOfClass(
                                    ShroomOrb.class,
                                    cap.getBoundingBox().inflate(4),
                                    orb ->
                                            orb.getZ() > Z + .4
                                                    && orb.getZ() < Z + 3
                                                    && orb.trailPositions().size() >= 2);
                    if (orbs.isEmpty()) return;
                    check(
                            mc.getEntityRenderDispatcher().getRenderer(orbs.get(0)) != null,
                            "orb renderer");
                }
                case 4, 5 -> {
                    if (!tree.isAwake()
                            || tree.attackingLeft() != (step == 4)
                            || tree.attackTicks() < 8
                            || tree.attackTicks() > 10) return;
                }
                case 6 -> {
                    long time = mc.level.getDayTime() % 24000;
                    if (++stable < 75 || time < 17500 || time > 20500) return;
                    System.out.println("GROVE_NIGHT_TIME " + time);
                }
                case 7 -> {
                    long time = mc.level.getDayTime() % 24000;
                    if (++stable < 80 || time < 5000 || time > 6800) return;
                }
                default -> throw new AssertionError("Unexpected scene");
            }
            var path = mc.gameDirectory.toPath().resolve("screenshots");
            Files.createDirectories(path);
            try (var image = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
                image.writeToFile(path.resolve(SHOTS[step] + ".png"));
            }
            System.out.println(
                    "GROVE_CLIENT_SHOT "
                            + SHOTS[step]
                            + " disguise="
                            + tree.isDisguised()
                            + " swing="
                            + tree.attackTicks()
                            + " left="
                            + tree.attackingLeft()
                            + " cast="
                            + cap.isCasting());
            advance(mc);
        } catch (IOException | RuntimeException | AssertionError error) {
            done = true;
            System.err.println("GROVE_CLIENT_FAILED " + error);
            error.printStackTrace();
            mc.stop();
        }
    }

    private static void verifyResources(Minecraft mc, Mob mob) {
        var type = mob.getType();
        var key = BuiltInRegistries.ENTITY_TYPE.getKey(type);
        var egg = net.minecraftforge.common.ForgeSpawnEggItem.fromEntityType(type);
        check(
                egg != null
                        && BuiltInRegistries.ITEM
                                .getKey(egg)
                                .getPath()
                                .equals(key.getPath() + "_spawn_egg"),
                "egg " + key);
        check(
                I18n.exists(egg.getDescriptionId()) && I18n.exists(type.getDescriptionId()),
                "translations " + key);
        check(
                mc.getItemRenderer().getModel(egg.getDefaultInstance(), mc.level, mc.player, 0)
                        != mc.getModelManager().getMissingModel(),
                "egg model " + key);
        var texture = mc.getEntityRenderDispatcher().getRenderer(mob).getTextureLocation(mob);
        check(mc.getResourceManager().getResource(texture).isPresent(), "missing skin " + texture);
        for (var path :
                new String[] {
                    "geo/" + key.getPath() + ".geo.json",
                    "animations/" + key.getPath() + ".animation.json"
                }) {
            check(
                    mc.getResourceManager()
                            .getResource(
                                    ResourceLocation.fromNamespaceAndPath(key.getNamespace(), path))
                            .isPresent(),
                    path);
        }
        System.out.println(
                "GROVE_CLIENT_ENTITY "
                        + key
                        + " skin="
                        + texture
                        + " egg="
                        + egg.getDescriptionId());
    }

    private static void check(boolean ok, String detail) {
        if (!ok) throw new AssertionError(detail);
    }

    private static void advance(Minecraft mc) {
        stable = 0;
        ready = false;
        int next = ++step;
        var server = mc.getSingleplayerServer();
        UUID observer = mc.player.getUUID();
        server.execute(
                () -> {
                    try {
                        scene(server.getPlayerList().getPlayer(observer), next);
                        ready = true;
                    } catch (Throwable problem) {
                        failure = problem;
                    }
                });
    }

    private static void scene(ServerPlayer player, int next) {
        var level = player.serverLevel().getServer().overworld();
        switch (next) {
            case 0 -> {
                player.setGameMode(GameType.SPECTATOR);
                level.getGameRules()
                        .getRule(GameRules.RULE_DOMOBSPAWNING)
                        .set(false, level.getServer());
                BlightedRainData.get(level).setWeatherLocked(false);
                RainController.setEnabled(level, false);
                level.setWeatherParameters(24000, 0, false, false);
                level.setDayTime(5300);
                player.teleportTo(level, X, Y + .30, Z + 4.25, 180, 0);
                backdrop(level);
                treant = ForestMobs.TREANT.get().create(level);
                caster = ForestMobs.SHROOM.get().create(level);
                spawn(level, treant, TREE_X, Y, -12);
                spawn(level, caster, CAP_X, Y + 1.40, 12);
                treeId = treant.getId();
                capId = caster.getId();
                lookout = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "GroveLookout"));
                bait = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "GroveBait"));
                lookout.setPos(TREE_X + 1, Y, Z + 8);
                bait.setPos(CAP_X - 1.4, Y, Z + 8);
            }
            case 1 -> {
                treant.setNoAi(false);
                treant.setTarget(lookout);
            }
            case 2 -> {
                caster.setTarget(bait);
                caster.setNoAi(false);
            }
            case 4 -> lookout.setPos(TREE_X + .55, Y, Z + 1.8);
            case 6 -> {
                treant.setTarget(null);
                treant.setNoAi(true);
                caster.setNoAi(true);
                level.setDayTime(18000);
            }
            case 7 -> {
                level.setDayTime(5300);
                treant.moveTo(TREE_X, Y, Z, 178, 0);
                treant.setYBodyRot(178);
                treant.setYHeadRot(178);
            }
            case 8 -> {
                for (var orb :
                        level.getEntitiesOfClass(
                                ShroomOrb.class,
                                caster.getBoundingBox().inflate(36),
                                e -> e.getOwner() == caster)) orb.discard();
                caster.discard();
                treant.discard();
                lookout.discard();
                bait.discard();
            }
        }
    }

    private static void spawn(ServerLevel level, Mob mob, double x, double y, float yaw) {
        mob.setNoAi(true);
        mob.moveTo(x, y, Z, yaw, 0);
        mob.setYBodyRot(yaw);
        mob.setYHeadRot(yaw);
        check(level.addFreshEntity(mob), "display entity spawn");
    }

    private static void backdrop(ServerLevel level) {
        // No lights or landscape behind the silhouettes. Retain full skylight on both models.
        check(
                level.getBlockState(BlockPos.containing(X, Y - 1, Z)).is(Blocks.GRASS_BLOCK),
                "flat test floor");
        for (int x = 30; x <= 50; x++) {
            for (int z = 35; z <= 46; z++)
                level.setBlock(
                        new BlockPos(x, -61, z), Blocks.CYAN_TERRACOTTA.defaultBlockState(), 2);
            for (int y = -60; y <= -52; y++)
                level.setBlock(
                        new BlockPos(x, y, 35), Blocks.CYAN_TERRACOTTA.defaultBlockState(), 2);
        }
    }
}
