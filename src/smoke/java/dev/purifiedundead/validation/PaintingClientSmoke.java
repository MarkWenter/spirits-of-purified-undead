package dev.purifiedundead.validation;

import dev.purifiedundead.content.ModItems;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "purified_undead", value = Dist.CLIENT)
public final class PaintingClientSmoke extends Screen {
    private static boolean loading;
    private static int ticks, frames;

    private PaintingClientSmoke() {
        super(Component.literal("Item preview"));
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (!Boolean.getBoolean("purified_undead.paintingClient") || event.phase != TickEvent.Phase.END) return;
        var mc = Minecraft.getInstance();
        if (!loading && mc.screen instanceof TitleScreen && mc.getOverlay() == null) {
            loading = true;
            mc.options.pauseOnLostFocus = false;
            mc.createWorldOpenFlows().loadLevel(mc.screen, "diary-validation");
            return;
        }
        if (mc.player == null || mc.level == null || mc.getOverlay() != null) return;
        if (++ticks == 90) {
            TooltipSmoke.run(mc);
            mc.setScreen(new PaintingClientSmoke());
        }
        if (frames >= 5 && mc.screen instanceof PaintingClientSmoke) {
            var directory = mc.gameDirectory.toPath().resolve("screenshots/picture-qa");
            try (var image = Screenshot.takeScreenshot(mc.getMainRenderTarget())) {
                Files.createDirectories(directory);
                image.writeToFile(directory.resolve("items.png"));
            } catch (IOException error) {
                throw new UncheckedIOException(error);
            }
            System.out.println("PAINTING_CLIENT_OK");
            frames = -10000;
            mc.stop();
        }
    }

    @Override
    public void render(GuiGraphics gui, int mouseX, int mouseY, float partialTick) {
        gui.fill(0, 0, width, height, 0xff181621);
        int slot = -1;
        for (var item : java.util.List.of(ModItems.CELESTIAL_SOOTHING_CHA.get(),
                ModItems.UNGIFTED_PAINTING.get(), ModItems.TIRED_HEART.get())) {
            var stack = new ItemStack(item);
            int x = width / 2 + slot * 98;
            int y = height / 2 - 8;
            gui.fill(x - 43, y - 48, x + 43, y + 58, 0xff312d41);
            gui.pose().pushPose();
            gui.pose().translate(x - 32, y - 38, 0);
            gui.pose().scale(4, 4, 1);
            gui.renderItem(stack, 0, 0);
            gui.pose().popPose();
            gui.renderItem(stack, x - 8, y + 32);
            gui.drawCenteredString(font, stack.getHoverName(), x, y + 65, 0xfff0e3cc);
            slot++;
        }
        frames++;
    }
}
