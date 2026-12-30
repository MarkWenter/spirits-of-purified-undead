package dev.purifiedundead.validation;

import static dev.purifiedundead.validation.RespiteWoodChecks.*;

import dev.purifiedundead.blightedrain.BlightedRainData;
import dev.purifiedundead.blightedrain.RainController;
import dev.purifiedundead.content.ModCreativeTabs;
import dev.purifiedundead.respiteupdate.BlightedTreeFeature;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** The test runs in a disposable copy of diary-validation only. */
@Mod.EventBusSubscriber(modid = "purified_undead", value = Dist.CLIENT)
public final class RespiteWoodClientSmoke extends Screen {
    private static boolean loading;
    private static int ticks, frames, worldTicks;
    private static volatile BlockPos stage;
    private static volatile Throwable failed;

    private RespiteWoodClientSmoke() {
        super(Component.literal("Wood set"));
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !System.getProperties().containsKey("purified_undead.woodClient")) return;
        var mc = Minecraft.getInstance();
        if (!loading && mc.screen instanceof TitleScreen && mc.getOverlay() == null) {
            check(enabled("woodClient"), "client fixture");
            mc.options.pauseOnLostFocus = false;
            org.lwjgl.glfw.GLFW.glfwSetWindowSize(mc.getWindow().getWindow(), 1400, 788);
            loading = true;
            mc.createWorldOpenFlows().loadLevel(mc.screen, "diary-validation");
            return;
        }
        if (mc.player == null || mc.level == null || mc.getOverlay() != null) return;
        try {
            if (++ticks == 70) {
                audit(mc);
                mc.options.hideGui = true;
                var server = mc.getSingleplayerServer();
                var owner = mc.player.getUUID();
                server.execute(() -> {
                    try {
                        build(server.getPlayerList().getPlayer(owner));
                    } catch (Throwable problem) {
                        failed = problem;
                    }
                });
            }
            if (failed != null) throw new IllegalStateException("preview setup", failed);
            if (ticks > 650) throw new AssertionError("preview timeout");
            var origin = stage;
            if (origin == null || !mc.level.getBlockState(origin.below()).is(block("ashen_soil"))) return;
            mc.level.setRainLevel(0);
            mc.level.setThunderLevel(0);
            if (++worldTicks == 90) {
                capture(mc, "forest-day");
                var server = mc.getSingleplayerServer();
                var owner = mc.player.getUUID();
                server.execute(() -> {
                    var player = server.getPlayerList().getPlayer(owner);
                    if (player != null) player.teleportTo(player.serverLevel(),
                            origin.getX() + 1.6, origin.getY() + .9, origin.getZ() + 10.4, 159, 21);
                });
            }
            if (worldTicks == 145) {
                capture(mc, "forest-plants");
                var server = mc.getSingleplayerServer();
                var owner = mc.player.getUUID();
                server.execute(() -> {
                    var player = server.getPlayerList().getPlayer(owner);
                    if (player == null) return;
                    player.serverLevel().setDayTime(13600);
                    player.teleportTo(player.serverLevel(), origin.getX() + .5, origin.getY() + 1.3,
                            origin.getZ() + 13.5, 180, -6);
                });
            }
            if (worldTicks == 215) {
                capture(mc, "forest-night");
                var server = mc.getSingleplayerServer();
                var owner = mc.player.getUUID();
                server.execute(() -> {
                    var player = server.getPlayerList().getPlayer(owner);
                    if (player != null) player.teleportTo(player.serverLevel(),
                            origin.getX() - 6, origin.getY() + 1.8, origin.getZ() + 8.4, 153, -12);
                });
            }
            if (worldTicks == 260) {
                capture(mc, "forest-lantern");
                mc.options.hideGui = false;
                mc.setScreen(new RespiteWoodClientSmoke());
            }
            if (frames >= 6 && mc.screen instanceof RespiteWoodClientSmoke) {
                capture(mc, "wood-items");
                System.out.println("RESPITE_WOOD_CLIENT_OK items=" + ITEMS.size());
                frames = -10000;
                mc.stop();
            }
        } catch (RuntimeException | AssertionError error) {
            System.err.println("RESPITE_WOOD_CLIENT_FAILED " + error);
            error.printStackTrace();
            mc.stop();
        }
    }

    private static void audit(Minecraft mc) {
        CreativeModeTabs.tryRebuildTabContents(mc.level.enabledFeatures(), true, mc.level.registryAccess());
        var tab = ModCreativeTabs.MAIN.get().getDisplayItems();
        var missing = mc.getModelManager().getMissingModel();
        for (String name : ITEMS) {
            var stack = new ItemStack(item(name));
            check(tab.stream().filter(entry -> entry.is(stack.getItem())).count() == 1, "creative tab " + name);
            check(mc.getItemRenderer().getModel(stack, mc.level, mc.player, 0) != missing, "model " + name);
            check(!stack.getHoverName().getString().equals(stack.getDescriptionId()), "translation " + name);
        }
        var bark = mc.getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(id("block/blighted_log")).contents();
        check(bark.width() == 16 && bark.height() == 16 && bark.getUniqueFrames().count() > 1,
                "log sprite not animated");
        var soil = mc.getTextureAtlas(TextureAtlas.LOCATION_BLOCKS).apply(id("block/ashen_soil_top")).contents();
        check(soil.width() == 16 && soil.height() == 16 && soil.getUniqueFrames().count() > 1,
                "soil sprite not animated");
        System.out.println("RESPITE_WOOD_MODELS_OK animated bark and soil, translated items and creative tab");
    }

    private static void build(ServerPlayer player) {
        var level = player.serverLevel();
        var origin = new BlockPos(player.getBlockX(), level.getMaxBuildHeight() - 28, player.getBlockZ());
        BlightedRainData.get(level).setWeatherLocked(false);
        RainController.setEnabled(level, false);
        level.setDayTime(5500);
        level.setRainLevel(0);
        level.setThunderLevel(0);
        level.setWeatherParameters(6000, 0, false, false);
        player.setGameMode(GameType.SPECTATOR);
        var random = RandomSource.create(832);
        var ashen = block("ashen_soil").defaultBlockState();
        for (int x = -29; x <= 29; x++) {
            for (int z = -30; z <= 21; z++) {
                var p = origin.offset(x, -1, z);
                double stain = Math.sin(x * .45 - z * .2) + Math.cos(z * .56) + random.nextDouble();
                level.setBlock(p, stain > .6 ? ashen : Blocks.GRASS_BLOCK.defaultBlockState(), 2);
            }
        }
        check(BlightedTreeFeature.placeVariant(level, origin.west(7), RandomSource.create(4096), true, 7, true),
                "preview tall tree");
        check(BlightedTreeFeature.placeVariant(level, origin.east(7).south(2), RandomSource.create(4097),
                false, 4, true), "preview shorter tree");
        check(BlightedTreeFeature.placeVariant(level, origin.north(14), RandomSource.create(81),
                true, 3, false), "preview backdrop");
        for (int x = -22; x <= 22; x++) {
            for (int z = -24; z <= 13; z++) {
                var p = origin.offset(x, 0, z);
                if (!level.isEmptyBlock(p) || random.nextInt(6) != 0) continue;
                var plant = block(random.nextInt(10) == 0 ? "blighted_mushroom" : "blighted_grass");
                if (plant.defaultBlockState().canSurvive(level, p)) level.setBlock(p, plant.defaultBlockState(), 2);
            }
        }
        level.setBlock(origin.below(), ashen, 2);
        var sample = origin.south(7);
        for (int x = -3; x <= 3; x++) {
            for (int z = -2; z <= 4; z++) {
                var p = sample.offset(x, 0, z);
                level.setBlock(p.below(), ashen, 2);
                boolean raised = z <= 0 && x * x + z * z < 8;
                level.setBlock(p, raised ? ashen : Blocks.AIR.defaultBlockState(), 2);
            }
        }
        level.setBlockAndUpdate(sample.above(), block("blighted_sapling").defaultBlockState());
        level.setBlockAndUpdate(sample.east().north().above(), block("blighted_grass").defaultBlockState());
        level.setBlockAndUpdate(sample.west(2).above(), block("blighted_grass").defaultBlockState());
        level.setBlockAndUpdate(sample.east(2).south(), block("blighted_sapling").defaultBlockState());
        player.teleportTo(level, origin.getX() + .5, origin.getY() + 3.9, origin.getZ() + 15.5, 180, 4);
        stage = origin;
    }

    private static void capture(Minecraft mc, String file) {
        var path = mc.gameDirectory.toPath().resolve("screenshots");
        try (var image = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            Files.createDirectories(path);
            image.writeToFile(path.resolve(file + ".png"));
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fill(0, 0, width, height, 0xff19161d);
        int pitch = Math.min(width / 8, height / 3);
        int scale = Math.max(1, (pitch - 42) / 16);
        float labelScale = Math.min(2, (pitch - 12) / 80f);
        for (int i = 0; i < ITEMS.size(); i++) {
            var stack = new ItemStack(item(ITEMS.get(i)));
            int x = (width - pitch * (i < 16 ? 8 : 7)) / 2 + i % 8 * pitch;
            int y = (height - pitch * 3) / 2 + i / 8 * pitch;
            g.fill(x + 3, y + 3, x + pitch - 3, y + pitch - 3, 0xff534951);
            g.pose().pushPose();
            g.pose().translate(x + pitch / 2 - 8 * scale, y + pitch / 2 - 8 * scale - 14, 0);
            g.pose().scale(scale, scale, 1);
            g.renderItem(stack, 0, 0);
            g.pose().popPose();
            g.pose().pushPose();
            g.pose().translate(x + pitch / 2, y + pitch - 30, 0);
            g.pose().scale(labelScale, labelScale, 1);
            g.drawCenteredString(font, stack.getHoverName(), 0, 0, 0xfff7ede6);
            g.pose().popPose();
        }
        frames++;
    }
}
