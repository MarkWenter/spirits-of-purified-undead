package dev.purifiedundead.validation;

import java.io.File;
import java.io.IOException;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/** Shared fixture for the isolated Respite wood development runs. */
final class RespiteWoodChecks {
    static final List<String> ITEMS = List.of(
            "blighted_log", "blighted_wood", "stripped_blighted_log", "stripped_blighted_wood",
            "blighted_planks", "blighted_stairs", "blighted_slab", "blighted_fence",
            "blighted_fence_gate", "blighted_door", "blighted_trapdoor", "blighted_button",
            "blighted_pressure_plate", "blighted_sign", "blighted_hanging_sign", "blighted_leaves",
            "blighted_grass", "tall_blighted_grass", "blighted_mushroom", "blighted_boat",
            "blighted_chest_boat", "ashen_soil", "blighted_sapling");

    static boolean enabled(String key) {
        String path = System.getProperty("purified_undead." + key);
        if (path == null) return false;
        try {
            check(new File(".").getCanonicalFile().equals(new File(path).getCanonicalFile()),
                    "unexpected game directory");
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        return true;
    }

    static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("purified_undead", path);
    }

    static Item item(String path) {
        return BuiltInRegistries.ITEM.getOptional(id(path)).orElseThrow(() -> new AssertionError(path));
    }

    static Block block(String path) {
        return BuiltInRegistries.BLOCK.getOptional(id(path)).orElseThrow(() -> new AssertionError(path));
    }
}
