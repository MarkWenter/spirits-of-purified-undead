package dev.purifiedundead.validation;

import dev.purifiedundead.client.WitchCauldronScreen;
import dev.purifiedundead.respiteupdate.kitchen.KitchenContent;
import dev.purifiedundead.respiteupdate.kitchen.WitchCauldronBlockEntity;
import dev.purifiedundead.respiteupdate.kitchen.WitchCauldronMenu;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

import java.io.IOException;
import java.nio.file.Files;

/** Isolated client fixture. Uses the real pot ticker and synchronized menu, including the serving slot. */
@Mod.EventBusSubscriber(modid = "purified_undead", value = Dist.CLIENT)
public final class KitchenClientChecks {
    private static final String WORLD = "kitchen-validation";
    private static final BlockPos STOVE = new BlockPos(40, -60, 40);
    private static final String[] ITEMS = {
        "blighted_apple", "muddy_tree_core", "profane_feast", "blighted_apple_dice",
        "blighted_mushroom_slice", "witch_cauldron", "blighted_stove"
    };
    private static final float YAW = 160F, PITCH = 30F;
    private static boolean loading, done, opening;
    private static int ticks, stable;
    private static volatile boolean ready;
    private static volatile Throwable failure;

    private KitchenClientChecks() {}

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END
                || done || !Boolean.getBoolean("purified_undead.kitchenClient")) return;
        var mc = Minecraft.getInstance();
        try {
            if (!loading && mc.screen instanceof TitleScreen && mc.getOverlay() == null) {
                var dir = mc.gameDirectory.toPath().toRealPath();
                check(dir.getFileName().toString().equals("client")
                                && dir.getParent().getParent().endsWith("build/kitchen-smoke")
                                && dir.resolve("saves").resolve(WORLD).resolve("level.dat")
                                        .toRealPath().startsWith(dir),
                        "Expected an isolated kitchen fixture");
                org.lwjgl.glfw.GLFW.glfwSetWindowSize(mc.getWindow().getWindow(), 1360, 780);
                mc.options.guiScale().set(3);
                mc.options.pauseOnLostFocus = false;
                mc.options.setCameraType(CameraType.FIRST_PERSON);
                mc.options.fov().set(46);
                loading = true;
                mc.createWorldOpenFlows().loadLevel(mc.screen, WORLD);
                return;
            }
            if (!loading || mc.level == null || mc.player == null || mc.getOverlay() != null) return;
            if (failure != null) throw new IllegalStateException("Kitchen setup", failure);
            if (++ticks > 900)
                throw new AssertionError("Timeout ready=" + ready + " opening=" + opening
                        + " screen=" + mc.screen + " stable=" + stable);
            if (ticks == 40) {
                boolean loaded = ModList.get().isLoaded("farmersdelight");
                verifyModels(mc, loaded);
                if (!loaded) {
                    success(mc, false);
                    return;
                }
                mc.options.hideGui = true;
                serverAction(mc, false);
            }
            mc.getToasts().clear();
            if (!ready) return;
            if (!opening) {
                if (mc.screen != null || !mc.level.getBlockState(STOVE).is(KitchenContent.STOVE.get())
                        || !mc.level.getBlockState(STOVE.above()).is(KitchenContent.CAULDRON.get())) return;
                mc.player.setYRot(YAW);
                mc.player.setXRot(PITCH);
                if (++stable < 145) return;
                for (int i = 0; i < ITEMS.length; i++)
                    check(mc.player.getInventory().getItem(i + 1).is(BuiltInRegistries.ITEM.get(id(ITEMS[i]))),
                            "hotbar " + ITEMS[i]);
                for (var pos : new BlockPos[] {STOVE, STOVE.above()}) {
                    var state = mc.level.getBlockState(pos);
                    check(state.getValue(BlockStateProperties.HORIZONTAL_FACING) == Direction.SOUTH
                                    && mc.getBlockRenderer().getBlockModel(state)
                                            != mc.getModelManager().getMissingModel(),
                            "display model " + state);
                }
                capture(mc, "kitchen-world");
                mc.options.hideGui = false;
                opening = true;
                stable = 0;
                serverAction(mc, true);
                return;
            }
            if (!(mc.screen instanceof WitchCauldronScreen)
                    || !(mc.player.containerMenu instanceof WitchCauldronMenu menu)) return;
            int progress = menu.progressPixels(52);
            if (!menu.isHeated() || ++stable < 12 || progress < 23 || progress > 35) return;
            var result = menu.getSlot(WitchCauldronBlockEntity.OUTPUT).getItem();
            if (result.isEmpty()) return;
            check(BuiltInRegistries.ITEM.getKey(result.getItem()).toString().equals("farmersdelight:beef_stew")
                            && result.getCount() >= 2
                            && menu.getSlot(WitchCauldronBlockEntity.CONTAINER).getItem().is(Items.BOWL),
                    "served stew and bowls");
            capture(mc, "kitchen-gui");
            success(mc, true);
        } catch (IOException | RuntimeException | AssertionError problem) {
            done = true;
            System.err.println("KITCHEN_CLIENT_FAILED " + problem);
            problem.printStackTrace();
            mc.stop();
        }
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("purified_undead", path);
    }

    private static void verifyModels(Minecraft mc, boolean loaded) {
        for (int i = 0; i < ITEMS.length; i++) {
            var key = id(ITEMS[i]);
            boolean expected = i < 3 || loaded;
            check(BuiltInRegistries.ITEM.containsKey(key) == expected, "availability " + key);
            if (!expected) continue;
            var item = BuiltInRegistries.ITEM.get(key);
            check(I18n.exists(item.getDescriptionId()), "translation " + key);
            check(mc.getItemRenderer().getModel(item.getDefaultInstance(), mc.level, mc.player, 0)
                            != mc.getModelManager().getMissingModel(),
                    "item model " + key);
        }
        check(BuiltInRegistries.BLOCK.containsKey(id("witch_cauldron")) == loaded
                        && BuiltInRegistries.BLOCK.containsKey(id("blighted_stove")) == loaded
                        && BuiltInRegistries.BLOCK_ENTITY_TYPE.containsKey(id("witch_cauldron")) == loaded
                        && BuiltInRegistries.MENU.containsKey(id("witch_cauldron")) == loaded,
                "optional kitchen registrations");
        if (loaded)
            check(mc.getResourceManager().getResource(id("textures/gui/witch_cauldron.png")).isPresent(),
                    "kitchen GUI texture");
    }

    private static void serverAction(Minecraft mc, boolean open) {
        ready = false;
        var server = mc.getSingleplayerServer();
        var uuid = mc.player.getUUID();
        server.execute(() -> {
            try {
                var player = server.getPlayerList().getPlayer(uuid);
                var level = server.overworld();
                if (open) {
                    var pot = (WitchCauldronBlockEntity) level.getBlockEntity(STOVE.above());
                    check(player.openMenu(pot).isPresent(), "open kitchen menu");
                } else {
                    setup(level, player);
                }
                ready = true;
            } catch (Throwable problem) {
                failure = problem;
            }
        });
    }

    private static void setup(ServerLevel level, ServerPlayer player) {
        check(level.getBlockState(STOVE.below()).is(Blocks.GRASS_BLOCK), "flat fixture");
        level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, level.getServer());
        dev.purifiedundead.blightedrain.BlightedRainData.get(level).setWeatherLocked(false);
        level.setWeatherParameters(24000, 0, false, false);
        level.setDayTime(5300);
        player.setGameMode(GameType.CREATIVE);
        for (int x = -6; x <= 6; x++) {
            for (int z = -2; z <= 5; z++)
                put(level, x, -1, z, Blocks.SPRUCE_PLANKS);
            for (int y = 0; y <= 4; y++)
                put(level, x, y, -2, Math.abs(x) == 3 ? Blocks.STRIPPED_DARK_OAK_LOG
                        : x == 0 ? Blocks.POLISHED_BLACKSTONE_BRICKS : Blocks.STRIPPED_SPRUCE_LOG);
            put(level, x, 0, -1, Blocks.DARK_OAK_PLANKS);
        }
        for (int side : new int[] {-1, 1}) {
            level.setBlock(STOVE.offset(2 * side, 0, 0), Blocks.BARREL.defaultBlockState()
                    .setValue(BlockStateProperties.FACING, Direction.SOUTH), 2);
            put(level, 2 * side, 1, 0, side < 0 ? Blocks.POTTED_RED_MUSHROOM : Blocks.POTTED_BROWN_MUSHROOM);
            put(level, 2 * side, 1, -1, Blocks.BOOKSHELF);
            put(level, side, 1, -1, side < 0 ? Blocks.LANTERN : Blocks.POTTED_FERN);
        }
        put(level, 3, 1, -1, Blocks.LANTERN);
        put(level, 1, 0, 3, Blocks.SPRUCE_PLANKS);
        player.teleportTo(level, 41.55, -59, 43.40, YAW, PITCH);
        for (int i = 0; i < ITEMS.length; i++)
            player.getInventory().setItem(i + 1, new ItemStack(BuiltInRegistries.ITEM.get(id(ITEMS[i]))));
        player.inventoryMenu.broadcastChanges();

        level.setBlock(STOVE, KitchenContent.STOVE.get().defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH), 3);
        level.setBlock(STOVE.above(), KitchenContent.CAULDRON.get().defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH), 3);
        var pot = (WitchCauldronBlockEntity) level.getBlockEntity(STOVE.above());
        pot.setItem(0, new ItemStack(Items.BEEF, 16));
        pot.setItem(1, new ItemStack(Items.CARROT, 16));
        pot.setItem(2, new ItemStack(Items.POTATO, 16));
        pot.setItem(WitchCauldronBlockEntity.CONTAINER, new ItemStack(Items.BOWL, 32));
    }

    private static void put(ServerLevel level, int x, int y, int z, Block block) {
        level.setBlock(STOVE.offset(x, y, z), block.defaultBlockState(), 2);
    }

    private static void capture(Minecraft mc, String name) throws IOException {
        var folder = Files.createDirectories(mc.gameDirectory.toPath().resolve("screenshots"));
        try (var image = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
            image.writeToFile(folder.resolve(name + ".png"));
        }
        System.out.println("KITCHEN_CLIENT_SHOT " + name);
    }

    private static void success(Minecraft mc, boolean loaded) {
        done = true;
        System.out.println("KITCHEN_CLIENT_OK farmersdelight=" + loaded);
        mc.stop();
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
