package dev.purifiedundead.validation;

import static dev.purifiedundead.validation.RespiteWoodChecks.*;

import dev.purifiedundead.blightedrain.BlightedRainData;
import dev.purifiedundead.blightedrain.RainController;
import dev.purifiedundead.content.ModCreativeTabs;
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
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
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
            if (origin == null || !mc.level.getBlockState(origin).is(block("blighted_planks"))) return;
            // The copied fixture can retain the previous client rain intensity after a server reset.
            mc.level.setRainLevel(0);
            mc.level.setThunderLevel(0);
            if (++worldTicks == 85) {
                capture(mc, "wood-world");
                var server = mc.getSingleplayerServer();
                var owner = mc.player.getUUID();
                server.execute(() -> {
                    var player = server.getPlayerList().getPlayer(owner);
                    if (player != null) player.teleportTo(player.serverLevel(),
                            origin.getX() + .5, origin.getY() + .05, origin.getZ() - 2, 180, 8);
                });
            }
            if (worldTicks == 145) {
                capture(mc, "wood-plants");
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
        System.out.println("RESPITE_WOOD_MODELS_OK animated bark, translated items and creative tab");
    }

    private static void build(ServerPlayer player) {
        var level = player.serverLevel();
        var origin = new BlockPos(player.getBlockX(), level.getMaxBuildHeight() - 28, player.getBlockZ());
        BlightedRainData.get(level).setWeatherLocked(false);
        RainController.setEnabled(level, false);
        level.setDayTime(6000);
        level.setRainLevel(0);
        level.setThunderLevel(0);
        level.setWeatherParameters(6000, 0, false, false);
        player.setGameMode(GameType.SPECTATOR);
        for (int x = -15; x <= 15; x++) {
            for (int z = -14; z <= 15; z++) {
                boolean pool = Math.abs(x) < 5 && z >= 3 && z <= 6;
                if (pool) level.setBlock(origin.offset(x, -2, z), Blocks.STONE.defaultBlockState(), 2);
                var ground = pool ? Blocks.WATER : Blocks.GRASS_BLOCK;
                level.setBlock(origin.offset(x, -1, z), ground.defaultBlockState(), 2);
            }
        }
        for (int x = -6; x <= -3; x++) {
            String log = ITEMS.get(x + 6);
            for (int h = 0; h < 3; h++) {
                var axis = h == 2 ? Direction.Axis.Z : Direction.Axis.Y;
                level.setBlockAndUpdate(origin.offset(x, h, 0),
                        block(log).defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis));
            }
        }
        for (int x = -2; x <= 2; x++) {
            for (int h = 0; h <= 2; h++) {
                level.setBlockAndUpdate(origin.offset(x, h, 0), block("blighted_planks").defaultBlockState());
            }
            level.setBlockAndUpdate(origin.offset(x, 3, 0), block("blighted_slab").defaultBlockState());
        }
        var door = block("blighted_door").defaultBlockState();
        level.setBlock(origin.west(), door, 2);
        level.setBlockAndUpdate(origin.west().above(), door.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        level.setBlockAndUpdate(origin.south().above(), block("blighted_button").defaultBlockState()
                .setValue(net.minecraft.world.level.block.ButtonBlock.FACING, Direction.SOUTH));
        level.setBlockAndUpdate(origin.west().south(), block("blighted_pressure_plate").defaultBlockState());
        level.setBlockAndUpdate(origin.offset(1, 2, 1), block("blighted_wood").defaultBlockState());
        level.setBlockAndUpdate(origin.offset(1, 1, 1), block("blighted_hanging_sign").defaultBlockState());
        level.setBlockAndUpdate(origin.offset(2, 0, 1), block("blighted_sign").defaultBlockState());
        level.setBlockAndUpdate(origin.offset(-2, 0, 1), block("blighted_stairs").defaultBlockState());
        level.setBlockAndUpdate(origin.offset(-3, 0, 1), block("blighted_trapdoor").defaultBlockState());
        for (int x = 3; x <= 6; x++) {
            level.setBlockAndUpdate(origin.offset(x, 0, 0),
                    block(x == 4 ? "blighted_fence_gate" : "blighted_fence").defaultBlockState());
            for (int h = 0; h <= 2; h++) {
                level.setBlockAndUpdate(origin.offset(x, h, -1),
                        block("blighted_leaves").defaultBlockState().setValue(LeavesBlock.PERSISTENT, true));
            }
        }
        for (int x : new int[]{-6, -5, -4, 4, 5, 6}) {
            level.setBlockAndUpdate(origin.offset(x, 0, 2), block("blighted_grass").defaultBlockState());
        }
        DoublePlantBlock.placeAt(level, block("tall_blighted_grass").defaultBlockState(), origin.offset(-5, 0, 1), 3);
        for (int x : new int[]{-3, 3}) {
            level.setBlockAndUpdate(origin.offset(x, -1, 2), Blocks.MYCELIUM.defaultBlockState());
            level.setBlockAndUpdate(origin.offset(x, 0, 2), block("blighted_mushroom").defaultBlockState());
            String name = x < 0 ? "blighted_boat" : "blighted_chest_boat";
            var boat = BuiltInRegistries.ENTITY_TYPE.getOptional(id(name)).orElseThrow().create(level);
            boat.moveTo(origin.getX() + .5 + x * .8, origin.getY() - .2, origin.getZ() + 4.5, 65, 0);
            check(level.addFreshEntity(boat), "spawn " + name);
        }
        player.teleportTo(level, origin.getX() + .5, origin.getY() + 1.5, origin.getZ() + 9.5, 180, 16);
        var sample = origin.north(7);
        var leaf = block("blighted_leaves").defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (int y = 0; y < 3; y++) {
            level.setBlockAndUpdate(sample.west().above(y), block("blighted_log").defaultBlockState());
            level.setBlockAndUpdate(sample.west(2).above(y), block("blighted_wood").defaultBlockState());
            for (int x = 0; x <= 2; x++) level.setBlockAndUpdate(sample.east(x).above(y), leaf);
        }
        level.setBlockAndUpdate(sample.west(3), block("blighted_log").defaultBlockState()
                .setValue(RotatedPillarBlock.AXIS, Direction.Axis.Z));
        level.setBlockAndUpdate(sample.west(3).above(), leaf);
        level.setBlockAndUpdate(sample.west(2).south(), block("blighted_grass").defaultBlockState());
        level.setBlockAndUpdate(sample.south().below(), Blocks.MYCELIUM.defaultBlockState());
        level.setBlockAndUpdate(sample.south(), block("blighted_mushroom").defaultBlockState());
        DoublePlantBlock.placeAt(level, block("tall_blighted_grass").defaultBlockState(),
                sample.south().east(2), 3);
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
        int pitch = Math.min(width / 7, height / 3);
        int scale = Math.max(1, (pitch - 42) / 16);
        float labelScale = Math.min(2, (pitch - 12) / 80f);
        for (int i = 0; i < ITEMS.size(); i++) {
            var stack = new ItemStack(item(ITEMS.get(i)));
            int x = (width - pitch * 7) / 2 + i % 7 * pitch;
            int y = (height - pitch * 3) / 2 + i / 7 * pitch;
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
