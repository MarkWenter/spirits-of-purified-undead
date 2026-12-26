package dev.purifiedundead.keepsake;

import dev.purifiedundead.slate.SlateContent;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import static dev.purifiedundead.keepsake.KeepsakeSlots.SIZE;

/** Held inventory with one fixed spirit per slot. Never drops a second copy on close. */
public final class KeepsakeMenu extends AbstractContainerMenu {
    // Golden logarithmic spiral sampled at native slot spacing (22 px clearance).
    // Radius increases by phi every quarter turn. Values denote item origins.
    private static final int[][] POS = {
        {64, 87}, {86, 94}, {77, 116}, {54, 120}, {32, 105}, {24, 83},
        {28, 60}, {44, 38}, {66, 25}, {89, 21}, {112, 23}, {134, 33},
        {156, 50}, {172, 72}, {181, 94}, {185, 117}
    };

    private final Inventory inventory;
    private final ItemStack relic;
    private final int locked;
    private final boolean loadedAll;
    private final SimpleContainer spirits = new SimpleContainer(SIZE);

    public static void open(ServerPlayer player, InteractionHand hand) {
        boolean offHand = hand == InteractionHand.OFF_HAND;
        var provider = new SimpleMenuProvider(
                (id, inv, owner) -> new KeepsakeMenu(id, inv, offHand),
                Component.translatable("item.purified_undead.lost_keepsake"));
        net.minecraftforge.network.NetworkHooks.openScreen(player, provider, data -> data.writeBoolean(offHand));
    }

    public KeepsakeMenu(int id, Inventory inventory, boolean offHand) {
        super(SlateContent.KEEPSAKE.get(), id);
        this.inventory = inventory;
        locked = offHand ? Inventory.SLOT_OFFHAND : inventory.selected;
        relic = inventory.getItem(locked);
        int expected = KeepsakeSlots.mask(relic);
        var loaded = KeepsakeSlots.read(relic);
        // A failed load hook can return EMPTY. Never overwrite an unreadable spirit
        // with an apparently vacant slot when the player edits another entry.
        int decoded = 0;
        for (int i = 0; i < SIZE; i++) {
            ItemStack item = loaded.get(i);
            if (item.getCount() == 1 && KeepsakeSlots.accepts(i, item)) decoded |= 1 << i;
        }
        loadedAll = decoded == expected;
        for (int i = 0; i < SIZE; i++) {
            final int index = i;
            spirits.setItem(i, loaded.get(i));
            addSlot(new Slot(spirits, i, POS[i][0], POS[i][1]) {
                @Override public boolean mayPlace(ItemStack stack) {
                    return KeepsakeSlots.accepts(index, stack);
                }

                @Override public int getMaxStackSize() { return 1; }
            });
        }
        if (!inventory.player.level().isClientSide) spirits.addListener(c -> save());
        for (int row = 0; row < 3; row++)
            for (int col = 0; col < 9; col++) addPlayerSlot(9 + row * 9 + col, 32 + col * 18, 152 + row * 18);
        for (int col = 0; col < 9; col++) addPlayerSlot(col, 32 + col * 18, 210);
    }

    private void save() {
        if (!stillValid(inventory.player)) return;
        var items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
        for (int i = 0; i < SIZE; i++) items.set(i, spirits.getItem(i));
        KeepsakeSlots.write(relic, items);
        inventory.setChanged();
    }

    private void addPlayerSlot(int index, int x, int y) {
        addSlot(new Slot(inventory, index, x, y) {
            @Override public boolean mayPickup(Player player) { return index != locked; }
            @Override public boolean mayPlace(ItemStack stack) { return index != locked; }
        });
    }

    @Override
    public boolean stillValid(Player player) {
        return loadedAll && player == inventory.player && player.isAlive() && !player.isSpectator()
                && (locked == Inventory.SLOT_OFFHAND || inventory.selected == locked)
                && inventory.getItem(locked) == relic && KeepsakeSlots.valid(relic);
    }

    @Override
    public void clicked(int slot, int button, ClickType type, Player player) {
        if (!player.level().isClientSide && !stillValid(player)) return;
        if (type == ClickType.SWAP && button == locked) return;
        if (locked != Inventory.SLOT_OFFHAND && slot == SIZE + 27 + locked) return;
        super.clicked(slot, button, type, player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (!player.level().isClientSide && !stillValid(player)) return ItemStack.EMPTY;
        if (index < 0 || index >= slots.size()) return ItemStack.EMPTY;
        Slot source = slots.get(index);
        if (!source.hasItem() || !source.mayPickup(player)) return ItemStack.EMPTY;
        ItemStack stack = source.getItem();
        ItemStack copy = stack.copy();
        if (index < SIZE) {
            if (!moveItemStackTo(stack, SIZE, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            // Avoid the vanilla merge pass, which tests the item limit before mayPlace.
            Slot target = null;
            for (int i = 0; i < SIZE; i++) {
                Slot candidate = slots.get(i);
                if (!candidate.hasItem() && candidate.mayPlace(stack)) {
                    target = candidate;
                    break;
                }
            }
            if (target == null) return ItemStack.EMPTY;
            target.set(stack.split(1));
        }
        if (stack.isEmpty()) source.set(ItemStack.EMPTY);
        else source.setChanged();
        source.onTake(player, stack);
        return copy;
    }
}
