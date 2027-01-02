package dev.purifiedundead.respiteupdate.kitchen;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import static dev.purifiedundead.respiteupdate.kitchen.WitchCauldronBlockEntity.*;

public final class WitchCauldronMenu extends AbstractContainerMenu {
    private final Container pot;
    private final ContainerData data;

    public WitchCauldronMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(SIZE), new SimpleContainerData(2));
    }

    WitchCauldronMenu(int id, Inventory inventory, Container pot, ContainerData data) {
        super(KitchenContent.CAULDRON_MENU.get(), id);
        this.pot = pot;
        this.data = data;
        pot.startOpen(inventory.player);
        for (int i = 0; i < MEAL; ++i) {
            addSlot(new Slot(pot, i, 30 + i % 3 * 18, 17 + i / 3 * 18));
        }
        addSlot(new Slot(pot, MEAL, 89, 26) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
            @Override public boolean mayPickup(Player player) { return false; }
        });
        addSlot(new Slot(pot, CONTAINER, 119, 53));
        addSlot(new Slot(pot, OUTPUT, 143, 26) {
            @Override public boolean mayPlace(ItemStack stack) { return false; }
            @Override public void onTake(Player player, ItemStack stack) {
                if (pot instanceof WitchCauldronBlockEntity entity) entity.awardExperience();
                super.onTake(player, stack);
            }
        });
        for (int i = 0; i < 27; ++i) {
            addSlot(new Slot(inventory, 9 + i, 8 + i % 9 * 18, 84 + i / 9 * 18));
        }
        for (int i = 0; i < 9; ++i) addSlot(new Slot(inventory, i, 8 + i * 18, 142));
        addDataSlots(data);
    }

    public int progressPixels(int width) {
        return (int) ((long) data.get(0) * width / 10000);
    }

    public boolean isHeated() {
        return data.get(1) != 0;
    }

    @Override
    public boolean stillValid(Player player) {
        return pot.stillValid(player);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        pot.stopOpen(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index < 0 || index >= slots.size() || index == MEAL) return ItemStack.EMPTY;
        Slot from = slots.get(index);
        if (!from.hasItem() || !from.mayPickup(player)) return ItemStack.EMPTY;
        ItemStack stack = from.getItem();
        ItemStack original = stack.copy();
        if (index < SIZE) {
            if (!moveItemStackTo(stack, SIZE, slots.size(), true)) return ItemStack.EMPTY;
        } else {
            boolean vessel = stack.is(Items.BOWL) || stack.is(Items.GLASS_BOTTLE)
                    || stack.is(Items.BUCKET)
                    || (pot instanceof WitchCauldronBlockEntity entity && entity.acceptsContainer(stack));
            boolean moved = vessel
                    ? moveItemStackTo(stack, CONTAINER, CONTAINER + 1, false)
                    : moveItemStackTo(stack, 0, MEAL, false);
            if (!moved) return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) from.set(ItemStack.EMPTY);
        else from.setChanged();
        from.onTake(player, stack);
        return original;
    }
}
