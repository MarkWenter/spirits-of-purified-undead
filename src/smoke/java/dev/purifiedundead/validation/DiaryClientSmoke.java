package dev.purifiedundead.validation;

import java.util.*;
import java.lang.reflect.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = "purified_undead", value = Dist.CLIENT)
public final class DiaryClientSmoke {
    private static int ticks, step, delay;
    private static boolean loading, ready;
    private static Object book;
    private static int gateStage;
    private static final boolean TEST_GATE = Boolean.getBoolean("purified_undead.diaryEyeGate");
    private static final int PAGE_TICKS = Math.max(2, Integer.getInteger("purified_undead.diaryPageTicks", 8));
    private static final List<Object[]> spreads = new ArrayList<>();

    @SubscribeEvent
    public static void tick(net.minecraftforge.event.TickEvent.ClientTickEvent event) {
        if (event.phase != net.minecraftforge.event.TickEvent.Phase.END) return;
        if (!Boolean.getBoolean("purified_undead.diaryClientSmoke")) return;
        var mc = Minecraft.getInstance();
        try {
            if (!loading
                    && mc.screen instanceof TitleScreen
                    && mc.getOverlay() == null
                    && ++ticks > 40) {
                loading = true;
                mc.createWorldOpenFlows().loadLevel(mc.screen, "diary-validation");
                return;
            }
            if (mc.level == null || mc.player == null || mc.getOverlay() != null) return;
            if (!ready) {
                if (++delay < 80) return;
                if (TEST_GATE && gateStage == 0) {
                    setEyeProgress(mc, false);
                    gateStage++;
                    delay = 45;
                    return;
                }
                var cls = Class.forName("vazkii.patchouli.common.book.BookRegistry");
                book =
                        ((Map<?, ?>) cls.getField("books").get(cls.getField("INSTANCE").get(null)))
                                .get(
                                        ResourceLocation.fromNamespaceAndPath(
                                                "purified_undead", "white_witch_diary"));
                if (book == null) throw new IllegalStateException("missing book");
                // Inspect the live book after each server advancement packet.
                // reloadContents alone replaces entries before Patchouli rebuilds their locks.
                if (!TEST_GATE) {
                    book.getClass()
                            .getMethod(
                                    "reloadContents",
                                    net.minecraft.world.level.Level.class,
                                    boolean.class)
                            .invoke(book, mc.level, false);
                }
                Object contents = book.getClass().getMethod("getContents").invoke(book);
                if ((boolean) contents.getClass().getMethod("isErrored").invoke(contents))
                    throw new IllegalStateException(
                            "book content error: "
                                    + contents.getClass()
                                            .getMethod("getException")
                                            .invoke(contents));
                Map<?, ?> entries =
                        (Map<?, ?>) contents.getClass().getField("entries").get(contents);
                if (Boolean.getBoolean("purified_undead.guardianRecipePage")) {
                    Object guardian = entries.get(ResourceLocation.fromNamespaceAndPath("purified_undead", "blighted_guardian"));
                    List<?> pages = (List<?>) guardian.getClass().getMethod("getPages").invoke(guardian);
                    spreads.add(new Object[]{guardian, (pages.size() - 1) / 2});
                    ready = true;
                    delay = 0;
                    show(mc);
                    return;
                }
                if (TEST_GATE) {
                    var eye = entries.get(ResourceLocation.fromNamespaceAndPath(
                            "purified_undead", "eye_of_purification"));
                    if (eye == null || !(boolean) eye.getClass().getMethod("isSecret").invoke(eye))
                        throw new IllegalStateException("eye must be a secret entry");
                    boolean locked = (boolean) eye.getClass().getMethod("isLocked").invoke(eye);
                    if (locked != (gateStage == 1))
                        throw new IllegalStateException("wrong eye lock at stage " + gateStage);
                    if (gateStage++ == 1) {
                        setEyeProgress(mc, true);
                        delay = 45;
                        return;
                    }
                    System.out.println("DIARY_EYE_GATE_OK: locked below max, open at max; "
                            + mc.getLanguageManager().getSelected());
                }
                if (entries.size() != 121)
                    throw new IllegalStateException("entry count=" + entries.size());
                Map<?, ?> categories =
                        (Map<?, ?>) contents.getClass().getField("categories").get(contents);
                if (categories.size() != 8)
                    throw new IllegalStateException("category count=" + categories.size());
                List ordered = new ArrayList(categories.values());
                Collections.sort(ordered);
                Object last = ordered.get(ordered.size() - 1);
                if (!last.getClass()
                        .getMethod("getId")
                        .invoke(last)
                        .toString()
                        .equals("purified_undead:future"))
                    throw new IllegalStateException("Other content must be last");
                System.out.println("DIARY_CATEGORY_ORDER_OK: eight categories, Other content last");
                var stack =
                        (net.minecraft.world.item.ItemStack)
                                book.getClass().getMethod("getBookItem").invoke(book);
                if (!stack.getHoverName().getString().equals(
                        net.minecraft.client.resources.language.I18n.get("book.purified_undead.white_witch_diary.name")))
                    throw new IllegalStateException("book name");
                if (mc.getItemRenderer().getModel(stack, mc.level, mc.player, 0)
                        == mc.getModelManager().getMissingModel())
                    throw new IllegalStateException("missing item model");
                mc.player.getInventory().setItem(0, stack);
                var recipePage = Class.forName("vazkii.patchouli.client.book.page.abstr.PageDoubleRecipe");
                Field recipe = recipePage.getDeclaredField("recipe1");
                Field id = recipePage.getDeclaredField("recipeId");
                recipe.setAccessible(true);
                id.setAccessible(true);
                List<String> bookRecipes = new ArrayList<>();
                int pages = 0;
                for (Object entry : entries.values()) {
                    List<?> list = (List<?>) entry.getClass().getMethod("getPages").invoke(entry);
                    pages += list.size();
                    for (Object page : list) {
                        if (!recipePage.isInstance(page)) continue;
                        String key = String.valueOf(id.get(page));
                        if (recipe.get(page) == null)
                            throw new IllegalStateException("missing diary recipe " + key);
                        if (key.startsWith("purified_undead:blighted_witch_book"))
                            bookRecipes.add(key);
                    }
                    for (int i = 0; i < list.size(); i += 2)
                        spreads.add(new Object[] {entry, i / 2});
                }
                System.out.println(
                        "DIARY_CONTENTS_OK: entries=" + entries.size() + " pages=" + pages);
                String expected = "purified_undead:blighted_witch_book";
                if (dev.purifiedundead.blightedarmaments.UltimateContent.IRON)
                    expected += net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(
                            ResourceLocation.fromNamespaceAndPath("irons_spellbooks", "bloody_vellum"))
                            ? "_iron" : "_iron_paper";
                if (!bookRecipes.equals(List.of(expected)))
                    throw new IllegalStateException("wrong grimoire recipes " + bookRecipes);
                System.out.println("DIARY_RECIPES_OK: " + expected);
                if (Boolean.getBoolean("purified_undead.checkDependencies"))
                    DependencyClientChecks.verify(mc, entries);
                if (net.minecraftforge.fml.ModList.get().isLoaded("jei"))
                    RainSixClientChecks.check(mc);
                ready = true;
                delay = 0;
                show(mc);
                return;
            }
            if (++delay < PAGE_TICKS) return;
            delay = 0;
            Object[] pair = spreads.get(step);
            Object entry = pair[0];
            List<?> pages = (List<?>) entry.getClass().getMethod("getPages").invoke(entry);
            int first = (int) pair[1] * 2;
            for (int i = first; i < Math.min(first + 2, pages.size()); i++) {
                try {
                    checkPage(pages.get(i));
                } catch (IllegalStateException ex) {
                    throw new IllegalStateException(entry.getClass().getMethod("getId").invoke(entry)
                            + " page " + (i + 1) + " " + ex.getMessage(), ex);
                }
            }
            String name =
                    entry.getClass()
                            .getMethod("getId")
                            .invoke(entry)
                            .toString()
                            .replace(':', '-')
                            .replace('/', '-');
            net.minecraft.client.Screenshot.grab(
                    mc.gameDirectory,
                    "diary-armaments-" + name + "-" + pair[1] + ".png",
                    mc.getMainRenderTarget(),
                    m -> {});
            if (++step == spreads.size()) {
                System.out.println(Boolean.getBoolean("purified_undead.guardianRecipePage")
                        ? "GUARDIAN_RECIPE_PAGE_OK"
                        : "PURIFIED_UNDEAD_DIARY_CLIENT_OK: all spreads rendered, text bounds checked");
                mc.stop();
                return;
            }
            show(mc);
        } catch (Exception e) {
            e.printStackTrace();
            System.out.println("DIARY_CLIENT_FAILED: " + e);
            mc.stop();
        }
    }

    /** Opt in only on a disposable copy of diary-validation. */
    private static void setEyeProgress(Minecraft mc, boolean full) {
        var server = Objects.requireNonNull(mc.getSingleplayerServer());
        var id = mc.player.getUUID();
        server.execute(() -> {
            var player = Objects.requireNonNull(server.getPlayerList().getPlayer(id));
            int max = dev.purifiedundead.progress.WhiteWitchTalisman.maxLevel();
            dev.purifiedundead.progress.ProgressManagement.setLevel(player, full ? max : max - 1);
            if (!full) {
                var advancement = server.getAdvancements().getAdvancement(
                        ResourceLocation.fromNamespaceAndPath("purified_undead", "journey/dawn_prayer"));
                player.getAdvancements().revoke(Objects.requireNonNull(advancement), "history");
            }
        });
    }

    private static void show(Minecraft mc) throws Exception {
        Object[] p = spreads.get(step);
        Screen screen =
                (Screen)
                        Class.forName("vazkii.patchouli.client.book.gui.GuiBookEntry")
                                .getConstructor(book.getClass(), p[0].getClass(), int.class)
                                .newInstance(book, p[0], p[1]);
        mc.setScreen(screen);
    }

    private static void checkPage(Object page) throws Exception {
        Class<?> c = Class.forName("vazkii.patchouli.client.book.page.abstr.PageWithText");
        if (!c.isInstance(page)) return;
        Field f = c.getDeclaredField("textRender");
        f.setAccessible(true);
        Object render = f.get(page);
        Field words = render.getClass().getDeclaredField("words");
        words.setAccessible(true);
        for (Object word : (List<?>) words.get(render)) {
            int y = word.getClass().getField("y").getInt(word);
            if (y + 9 > 156) throw new IllegalStateException("text overflows page at y=" + y);
        }
    }
}
