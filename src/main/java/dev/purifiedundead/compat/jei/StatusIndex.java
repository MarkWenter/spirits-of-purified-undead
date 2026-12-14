package dev.purifiedundead.compat.jei;

import java.util.List;
import mezz.jei.api.ingredients.*;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.registration.IModIngredientRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.core.registries.BuiltInRegistries;

/** Searchable effects for standalone JEI. JEED reads the same description translations. */
final class StatusIndex
        implements IIngredientHelper<StatusIndex.Entry>, IIngredientRenderer<StatusIndex.Entry> {
    record Entry(ResourceLocation id) {
        Component title() {
            return Component.translatable(id.toLanguageKey("effect"));
        }

        Component description() {
            return Component.translatable(id.toLanguageKey("effect") + ".description");
        }
    }

    private static final IIngredientType<Entry> TYPE = () -> Entry.class;

    private static List<Entry> entries() {
        return BuiltInRegistries.MOB_EFFECT.keySet().stream()
                .filter(k -> k.getNamespace().equals("purified_undead"))
                .sorted()
                .map(Entry::new)
                .toList();
    }

    static void register(IModIngredientRegistration r) {
        var index = new StatusIndex();
        r.register(TYPE, entries(), index, index);
    }

    static void descriptions(IRecipeRegistration r) {
        for (var entry : entries()) r.addIngredientInfo(entry, TYPE, entry.description());
    }

    @Override
    public IIngredientType<Entry> getIngredientType() {
        return TYPE;
    }

    @Override
    public String getDisplayName(Entry e) {
        return e.title().getString();
    }

    @Override
    public String getUniqueId(Entry e, UidContext context) {
        return e.id.toString();
    }

    @Override
    public ResourceLocation getResourceLocation(Entry e) {
        return e.id;
    }

    @Override
    public Entry copyIngredient(Entry e) {
        return e;
    }

    @Override
    public String getErrorInfo(Entry e) {
        return String.valueOf(e);
    }

    @Override
    public List<Component> getTooltip(Entry e, TooltipFlag flag) {
        return List.of(e.title(), e.description());
    }

    @Override
    public void render(GuiGraphics gui, Entry e) {
        gui.blit(
                ResourceLocation.fromNamespaceAndPath(
                        e.id.getNamespace(), "textures/mob_effect/" + e.id.getPath() + ".png"),
                0,
                0,
                0,
                0,
                16,
                16,
                16,
                16);
    }
}
