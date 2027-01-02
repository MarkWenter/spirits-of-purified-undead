package dev.purifiedundead.respiteupdate.kitchen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class WitchCauldronBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
    public static final int MEAL = 6, CONTAINER = 7, OUTPUT = 8, SIZE = 9;
    private static final int[] TOP = {0, 1, 2, 3, 4, 5};
    private static final int[] SIDE = {CONTAINER, OUTPUT};
    private static final String PACKED = "PurifiedUndeadMeal";
    private NonNullList<ItemStack> items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    private ItemStack vessel = ItemStack.EMPTY;
    // A single valid recipe can return a whole stack (or one non-stackable dish).
    // Keep any extra servings within an ordinary stack, never an overstacked slot.
    private ItemStack spare = ItemStack.EMPTY;
    private WitchCooking cooking;
    private ResourceLocation recipe;
    private int progress, duration, retry;
    private float experience;

    private final ContainerData data = new ContainerData() {
        @Override public int getCount() { return 2; }
        @Override public void set(int index, int value) {}
        @Override public int get(int index) {
            if (index == 1) return isHeated() ? 1 : 0;
            return duration == 0 ? 0 : (int) (10000L * progress / duration);
        }
    };

    public WitchCauldronBlockEntity(BlockPos pos, BlockState state) {
        super(KitchenContent.CAULDRON_ENTITY.get(), pos, state);
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("block.purified_undead.witch_cauldron");
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new WitchCauldronMenu(id, inventory, this, data);
    }

    public boolean isHeated() {
        return level != null && level.getBlockState(worldPosition.below()).is(KitchenContent.STOVE.get());
    }

    public ItemStack getMeal() {
        return items.get(MEAL);
    }

    public ItemStack getContainer() {
        return vessel;
    }

    public boolean acceptsContainer(ItemStack stack) {
        return !getMeal().isEmpty() && !vessel.isEmpty() && stack.is(vessel.getItem());
    }

    public static void tick(Level world, BlockPos pos, BlockState state, WitchCauldronBlockEntity pot) {
        if (world.isClientSide) return;
        pot.serve();
        if (!pot.isHeated() || !pot.hasInput()) {
            pot.reset();
            return;
        }
        if (!pot.spare.isEmpty() || (!pot.getMeal().isEmpty()
                && pot.getMeal().getCount() >= pot.getMeal().getMaxStackSize())) return;
        if (pot.retry > 0) {
            --pot.retry;
            return;
        }
        if (pot.cooking == null) pot.cooking = new WitchCooking(pot);
        if (!pot.cooking.cook(world, pot)) {
            pot.reset();
            // Recheck for data-pack reloads even if none of the ingredients changed.
            pot.retry = 19;
        }
    }

    private boolean hasInput() {
        for (int i = 0; i < MEAL; ++i) if (!items.get(i).isEmpty()) return true;
        return false;
    }

    private void reset() {
        if (recipe == null) return;
        recipe = null;
        progress = duration = 0;
        setChanged();
    }

    boolean advance(ResourceLocation id, int ticks) {
        // Normal speed is 5/5. At 9/5 speed an unfinished fraction takes one more tick.
        int time = (int) Math.max(1, (5L * ticks + 8) / 9);
        if (!id.equals(recipe) || duration != time) {
            recipe = id;
            duration = time;
            progress = 0;
        }
        if (progress < duration) {
            ++progress;
            if (progress == 1 || progress % 20 == 0) setChanged();
        }
        return progress >= duration;
    }

    private static boolean same(ItemStack first, ItemStack second) {
        return first.isEmpty() ? second.isEmpty() : ItemStack.isSameItemSameTags(first, second);
    }

    void finish(ItemStack result, ItemStack required, float xp) {
        int max = Math.min(getMaxStackSize(), result.getMaxStackSize());
        if (result.getCount() > max) return;
        int amount = result.getCount() * 2;
        ItemStack meal = getMeal();
        if (!meal.isEmpty() && (!same(meal, result) || !same(vessel, required)
                || amount > max - meal.getCount())) return;
        // Resolve all ingredient remainders before consuming anything, exactly once per slot.
        ItemStack[] remainders = new ItemStack[MEAL];
        for (int i = 0; i < MEAL; ++i) remainders[i] = WitchCooking.remainder(items.get(i));
        if (meal.isEmpty()) {
            items.set(MEAL, result.copyWithCount(Math.min(max, amount)));
            if (amount > max) spare = result.copyWithCount(amount - max);
            vessel = required.copy();
        } else {
            meal.grow(amount);
        }
        for (int i = 0; i < MEAL; ++i) {
            ItemStack stack = items.get(i);
            if (!stack.isEmpty()) stack.shrink(1);
        }
        if (xp > 0 && Float.isFinite(xp)) experience = Math.min(1000000.0F, experience + xp);
        reset();
        serve();
        Direction front = getBlockState().getValue(WitchCauldronBlock.FACING);
        for (ItemStack item : remainders) {
            if (!item.isEmpty()) Block.popResourceFromFace(level, worldPosition, front, item);
        }
    }

    /** A cooked batch can still be served cold. Every plated unit costs one vessel. */
    private void serve() {
        ItemStack meal = getMeal();
        if (meal.isEmpty()) return;
        ItemStack output = items.get(OUTPUT);
        if (!output.isEmpty() && !same(meal, output)) return;
        int amount = Math.min(meal.getCount(), Math.min(getMaxStackSize(), meal.getMaxStackSize())
                - output.getCount());
        if (amount <= 0) return;
        if (!vessel.isEmpty()) {
            ItemStack containers = items.get(CONTAINER);
            if (!acceptsContainer(containers)) return;
            amount = Math.min(amount, containers.getCount());
            containers.shrink(amount);
        }
        if (output.isEmpty()) items.set(OUTPUT, meal.split(amount));
        else {
            output.grow(amount);
            meal.shrink(amount);
        }
        refill();
    }

    ItemStack takeServing() {
        ItemStack serving = getMeal().split(1);
        refill();
        return serving;
    }

    private void refill() {
        if (getMeal().isEmpty()) {
            items.set(MEAL, spare);
            spare = ItemStack.EMPTY;
            if (getMeal().isEmpty()) vessel = ItemStack.EMPTY;
        }
        setChanged();
    }

    void awardExperience() {
        if (!(level instanceof ServerLevel server) || experience <= 0) return;
        int whole = (int) experience;
        if (server.random.nextFloat() < experience - whole) ++whole;
        experience = 0;
        setChanged();
        if (whole > 0) ExperienceOrb.award(server, Vec3.atCenterOf(worldPosition), whole);
    }

    void dropLooseItems(Level world, BlockPos pos) {
        // playerDestroy can query the removed entity later to obtain its unserved meal.
        for (int i = 0; i < SIZE; ++i) {
            if (i != MEAL) Containers.dropItemStack(world, pos.getX(), pos.getY(), pos.getZ(), items.get(i));
        }
        awardExperience();
    }

    @Override public int getContainerSize() { return SIZE; }
    @Override public boolean isEmpty() { return items.stream().allMatch(ItemStack::isEmpty); }
    @Override public ItemStack getItem(int slot) { return items.get(slot); }

    @Override
    public boolean stillValid(Player player) {
        return level != null && level.getBlockEntity(worldPosition) == this
                && player.distanceToSqr(Vec3.atCenterOf(worldPosition)) <= 64;
    }

    @Override
    public ItemStack removeItem(int slot, int count) {
        ItemStack stack = ContainerHelper.removeItem(items, slot, count);
        if (!stack.isEmpty()) setChanged();
        return stack;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(items, slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        items.set(slot, stack);
        if (stack.getCount() > getMaxStackSize()) stack.setCount(getMaxStackSize());
        setChanged();
    }

    @Override
    public void setChanged() {
        retry = 0;
        super.setChanged();
    }

    @Override
    public void clearContent() {
        items.clear();
        spare = vessel = ItemStack.EMPTY;
        experience = 0;
        reset();
        setChanged();
    }

    @Override public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot >= 0 && slot < MEAL || slot == CONTAINER;
    }

    @Override public int[] getSlotsForFace(Direction face) {
        return face == Direction.UP ? TOP : SIDE;
    }

    @Override public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction face) {
        return face == Direction.UP ? slot >= 0 && slot < MEAL : slot == CONTAINER;
    }

    @Override public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction face) {
        return face == Direction.UP ? slot >= 0 && slot < MEAL : slot == OUTPUT;
    }

    private net.minecraftforge.common.util.LazyOptional<net.minecraftforge.items.IItemHandler>
            top = handler(Direction.UP), side = handler(Direction.DOWN);

    private net.minecraftforge.common.util.LazyOptional<net.minecraftforge.items.IItemHandler>
            handler(Direction face) {
        return net.minecraftforge.common.util.LazyOptional.of(
                () -> new net.minecraftforge.items.wrapper.SidedInvWrapper(this, face));
    }

    @Override
    public <T> net.minecraftforge.common.util.LazyOptional<T> getCapability(
            net.minecraftforge.common.capabilities.Capability<T> type, Direction face) {
        if (type != net.minecraftforge.common.capabilities.ForgeCapabilities.ITEM_HANDLER)
            return super.getCapability(type, face);
        if (isRemoved()) return net.minecraftforge.common.util.LazyOptional.empty();
        return (face == null || face == Direction.UP ? top : side).cast();
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        top.invalidate();
        side.invalidate();
    }

    @Override
    public void reviveCaps() {
        super.reviveCaps();
        top = handler(Direction.UP);
        side = handler(Direction.DOWN);
    }

    private NonNullList<ItemStack> stored() {
        NonNullList<ItemStack> list = NonNullList.withSize(SIZE + 2, ItemStack.EMPTY);
        for (int i = 0; i < SIZE; ++i) list.set(i, items.get(i));
        list.set(SIZE, vessel);
        list.set(SIZE + 1, spare);
        return list;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ContainerHelper.saveAllItems(tag, stored());
        tag.putFloat("CookingExperience", experience);
        if (recipe != null) {
            tag.putString("CookingRecipe", recipe.toString());
            tag.putInt("CookingTime", duration);
            tag.putInt("CookingProgress", progress);
        }
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        NonNullList<ItemStack> list = NonNullList.withSize(SIZE + 2, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, list);
        for (int i = 0; i < SIZE; ++i) items.set(i, list.get(i));
        vessel = list.get(SIZE);
        spare = list.get(SIZE + 1);
        experience = tag.getFloat("CookingExperience");
        if (!Float.isFinite(experience) || experience < 0 || experience > 1000000) experience = 0;
        recipe = ResourceLocation.tryParse(tag.getString("CookingRecipe"));
        duration = Math.max(0, tag.getInt("CookingTime"));
        progress = Math.max(0, Math.min(duration, tag.getInt("CookingProgress")));
        retry = 0;
    }

    void packMeal(ItemStack item, Level world) {
        if (getMeal().isEmpty()) return;
        NonNullList<ItemStack> list = NonNullList.withSize(3, ItemStack.EMPTY);
        list.set(0, getMeal());
        list.set(1, vessel);
        list.set(2, spare);
        CompoundTag tag = new CompoundTag();
        ContainerHelper.saveAllItems(tag, list);
        item.getOrCreateTag().put(PACKED, tag);
    }

    void unpackMeal(ItemStack item, Level world) {
        CompoundTag tag = item.getTagElement(PACKED);
        if (tag == null || !getMeal().isEmpty()) return;
        // Only accept the three food fields; never deserialize block data supplied by an item.
        NonNullList<ItemStack> list = NonNullList.withSize(3, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, list);
        for (ItemStack stack : list) if (stack.getCount() > stack.getMaxStackSize()) return;
        if (list.get(0).isEmpty() || (!list.get(2).isEmpty() && !same(list.get(0), list.get(2)))) return;
        items.set(MEAL, list.get(0));
        vessel = list.get(1);
        spare = list.get(2);
        setChanged();
    }
}
