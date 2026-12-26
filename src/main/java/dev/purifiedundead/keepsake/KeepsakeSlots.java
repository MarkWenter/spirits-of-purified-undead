package dev.purifiedundead.keepsake;

import dev.purifiedundead.content.ModItems;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.ContainerHelper;

/** Permanent slot identities and effect bits. Append new entries, never reorder existing ones. */
public final class KeepsakeSlots {
    private static final String[] IDS = {
        "cliff_village_youth", "headless_knight", "western_merchant", "castle_town_maiden",
        "fallen_archer", "elder_crypt_keeper", "fungi_and_flowers", "fallen_sentinel",
        "hidden_subject", "dark_executioner", "half_blighted_criminal", "forbidden_warrior",
        "cliff_village_chief", "guardian_chief", "one_eyed_kings_shield", "rot_dragon_orphan"
    };
    public static final int SIZE = IDS.length;
    private static final ResourceLocation[] KEYS = java.util.Arrays.stream(IDS)
            .map(id -> ResourceLocation.fromNamespaceAndPath("purified_undead", id))
            .toArray(ResourceLocation[]::new);

    private KeepsakeSlots() {}

    public static String id(int slot) {
        return slot >= 0 && slot < SIZE ? IDS[slot] : "";
    }

    public static Item required(int slot) {
        return BuiltInRegistries.ITEM.get(KEYS[slot]);
    }

    static boolean accepts(int slot, ItemStack item) {
        return slot >= 0 && slot < SIZE && !item.isEmpty() && item.is(required(slot));
    }

    private static boolean keepsake(ItemStack stack) {
        return stack != null && stack.getCount() == 1 && stack.is(ModItems.LOST_KEEPSAKE.get());
    }

    /** Return a detached stack. Script callers cannot edit the underlying container. */
    public static ItemStack get(ItemStack stack, int slot) {
        if (slot < 0 || slot >= SIZE || (mask(stack) & (1 << slot)) == 0) return ItemStack.EMPTY;
        // Forge takes ownership of the supplied tag and ForgeCaps. Detach before invoking
        // any load hooks, and only construct the requested spirit for scripts and pets.
        var entries = stack.getTag().getCompound(KEY).getList("Items", Tag.TAG_COMPOUND);
        for (int i = 0; i < entries.size(); i++) {
            var entry = entries.getCompound(i);
            if (entry.getByte("Slot") != slot) continue;
            ItemStack item = ItemStack.of(entry.copy());
            return item.getCount() == 1 && accepts(slot, item) ? item : ItemStack.EMPTY;
        }
        return ItemStack.EMPTY;
    }

    private static final String KEY = "KeepsakeSpirits";
    private static final String[] FULL_IDS = java.util.Arrays.stream(KEYS)
            .map(ResourceLocation::toString).toArray(String[]::new);

    // Check identity directly in the serialized list, without reconstructing item
    // capabilities on each tick. A malformed or future container stays untouched.
    private static int inspect(ItemStack stack) {
        CompoundTag root = stack.getTag();
        if (root == null || !root.contains(KEY)) return 0;
        if (!root.contains(KEY, Tag.TAG_COMPOUND)) return -1;
        if (!(root.getCompound(KEY).get("Items") instanceof ListTag items)
                || items.size() > SIZE) return -1;
        int mask = 0;
        for (int n = 0; n < items.size(); n++) {
            CompoundTag entry = items.getCompound(n);
            int slot = entry.getByte("Slot") & 255;
            if (!entry.contains("Slot", Tag.TAG_BYTE) || slot >= SIZE
                    || (mask & (1 << slot)) != 0 || entry.getInt("Count") != 1
                    || !FULL_IDS[slot].equals(entry.getString("id"))) return -1;
            mask |= 1 << slot;
        }
        return mask;
    }

    public static int mask(ItemStack stack) {
        return keepsake(stack) ? Math.max(0, inspect(stack)) : 0;
    }

    public static boolean valid(ItemStack stack) {
        return keepsake(stack) && inspect(stack) >= 0;
    }

    static NonNullList<ItemStack> read(ItemStack stack) {
        var items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
        if (valid(stack) && stack.hasTag()) {
            ContainerHelper.loadAllItems(stack.getTag().getCompound(KEY).copy(), items);
        }
        return items;
    }

    static void write(ItemStack stack, NonNullList<ItemStack> items) {
        if (items.stream().allMatch(ItemStack::isEmpty)) stack.removeTagKey(KEY);
        else stack.getOrCreateTag().put(KEY, ContainerHelper.saveAllItems(new CompoundTag(), items));
    }
}
