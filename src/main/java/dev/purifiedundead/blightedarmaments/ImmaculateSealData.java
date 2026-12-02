package dev.purifiedundead.blightedarmaments;

import net.minecraft.resources.ResourceLocation;

/** Per-instance server state. A new status always starts with an empty table. */
public interface ImmaculateSealData {
    boolean immaculate$contains(ResourceLocation id);

    boolean immaculate$add(ResourceLocation id);

    void immaculate$remove(ResourceLocation id);

    boolean immaculate$isEmpty();
}
