package dev.purifiedundead.compat;

import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.registries.BuiltInRegistries;

/** Checks optional enchantments against registered sword and scythe items, with explicit exceptions for Malum. */
public final class GuardianEnchantments {
    private static final ThreadLocal<Boolean> PROBING = ThreadLocal.withInitial(() -> false);

    public static boolean accepts(Enchantment e) {
        if (PROBING.get()) return false;
        PROBING.set(true);
        try {
            return acceptsNative(e);
        } catch (RuntimeException | LinkageError failure) {
            dev.purifiedundead.util.FailureIsolation.report(
                    "optional guardian enchantment probe", failure);
            return false;
        } finally {
            PROBING.remove();
        }
    }

    private static boolean acceptsNative(Enchantment e) {
        if (e.isCurse()) return false;
        var id = BuiltInRegistries.ENCHANTMENT.getKey(e);
        if (id == null) return false;
        String ns = id.getNamespace();
        if ((ns.equals("apotheosis") || ns.equals("celestial_enchantments"))
                && e.canEnchant(new ItemStack(Items.NETHERITE_SWORD))) return true;
        if (ns.equals("malum")) {
            String name = id.getPath();
            if (name.equals("spirit_plunder") || name.equals("haunted")) return true;
            for (String scythe :
                    new String[] {
                        "soul_stained_steel_scythe",
                        "malignant_stronghold_scythe",
                        "edge_of_deliverance"
                    }) {
                var item =
                        BuiltInRegistries.ITEM.get(
                                ResourceLocation.fromNamespaceAndPath("malum", scythe));
                if (item == Items.AIR) continue;
                var probe = new ItemStack(item);
                if (probe.canApplyAtEnchantingTable(e)) return true;
            }
        }
        if (ns.equals("goety"))
            for (String name :
                    new String[] {"dark_scythe", "dark_metal_scythe", "death_scythe", "scythe"}) {
                var item =
                        BuiltInRegistries.ITEM.get(
                                ResourceLocation.fromNamespaceAndPath("goety", name));
                if (item != Items.AIR && new ItemStack(item).canApplyAtEnchantingTable(e))
                    return true;
            }
        return false;
    }

    private GuardianEnchantments() {}
}
