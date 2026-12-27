package dev.purifiedundead.slate;

import dev.purifiedundead.progress.WarriorRewardService;
import net.minecraft.server.level.ServerPlayer;
import top.theillusivec4.curios.api.CuriosApi;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import dev.purifiedundead.content.ModItems;

/** Historical collection mask; delivery is retried while alive and never duplicates on clone/login. */
public final class MemoryRewards {
    private static final String MASK = "purified_undead:memories_collected",
            GIFT = "purified_undead:ferin_memory_received";

    private static final int REQUIRED = 0x7f;
    private static final int RESCAN_INTERVAL = 20;

    private static int identities(ItemStack stack) {
        if (stack.isEmpty()) return 0;
        if (stack.is(ModItems.LILY_DIARY.get())) return MemoryStorage.mask(stack);
        return MemoryStorage.bit(SlateContent.memoryKey(stack));
    }

    private static void remember(CompoundTag data, int bits) {
        int old = data.getInt(MASK);
        int updated = old | (bits & REQUIRED);
        if (updated != old) data.putInt(MASK, updated);
    }

    /** Called by pickup, crafting, Curios and only the two relevant inventory item types. */
    public static void record(ServerPlayer p, ItemStack stack) {
        if (!p.isAlive() || p.isSpectator() || stack.isEmpty()) return;
        var data = p.getPersistentData();
        if (data.getBoolean(GIFT) || data.getInt(MASK) == REQUIRED) return;
        remember(data, identities(stack));
    }

    /** Some containers tick their nested items with the player as the owner. The item must
     * actually occupy a player slot. Forge may pass the index within the equipment compartment. */
    public static void inventoryTick(ServerPlayer p, ItemStack stack, int slot) {
        var inventory = p.getInventory();
        if (slot < 0 || slot >= inventory.getContainerSize()) return;
        if (inventory.getItem(slot) == stack
                || (slot == 0 && p.getOffhandItem() == stack)
                || (slot < inventory.armor.size() && inventory.armor.get(slot) == stack))
            record(p, stack);
    }

    /** Explicit reconciliation remains available to callers which modify slots directly. */
    public static void scan(ServerPlayer p) {
        collect(p, 0, true);
    }

    static void tick(ServerPlayer p, int equipped) {
        // Vanilla invokes inventoryTick on occupied slots. Periodically catch integrations
        // that bypass normal slot events, staggered so players do not all scan together.
        boolean rescan = p.tickCount <= 1 || (p.tickCount + p.getId()) % RESCAN_INTERVAL == 0;
        collect(p, equipped, rescan);
    }

    private static void collect(ServerPlayer p, int equipped, boolean rescan) {
        var data = p.getPersistentData();
        if (!p.isAlive() || p.isSpectator() || data.getBoolean(GIFT)) return;
        if (data.getInt(MASK) != REQUIRED) {
            // Cursor stacks do not get inventoryTick and may change without a slot notification.
            int found = equipped | identities(p.containerMenu.getCarried());
            if (rescan) {
                var inventory = p.getInventory();
                for (int i = 0; i < inventory.getContainerSize(); i++)
                    found |= identities(inventory.getItem(i));
                found |= CuriosApi.getCuriosInventory(p)
                        .map(handler -> {
                            int bits = 0;
                            for (var slot : handler.getCurios().values()) {
                                var stacks = slot.getStacks();
                                for (int i = 0; i < stacks.getSlots(); i++)
                                    bits |= identities(stacks.getStackInSlot(i));
                            }
                            return bits;
                        }).orElse(0);
            }
            if (found != 0) remember(data, found);
        }
        // Retry every live tick, even with no inventory change notification. Commit only on
        // successful insertion, so a full inventory or failed transfer never consumes the gift.
        // The reward is unstackable. A full survival inventory needs no temporary reward stack.
        if (data.getInt(MASK) == REQUIRED && !data.getBoolean(GIFT)
                && (p.getAbilities().instabuild || p.getInventory().getFreeSlot() >= 0)
                && WarriorRewardService.insert(p, SlateContent.MEMORIES.get("ferin").get()))
            data.putBoolean(GIFT, true);
    }

    public static void copy(CompoundTag a, CompoundTag b) {
        b.putInt(MASK, a.getInt(MASK));
        b.putBoolean(GIFT, a.getBoolean(GIFT));
    }
}
