package dev.purifiedundead.respiteupdate.kitchen;

import dev.purifiedundead.PurifiedUndead;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.DeferredRegister;

public final class KitchenContent {
    private static final String MOD = PurifiedUndead.MOD_ID;
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registries.BLOCK, MOD);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(Registries.ITEM, MOD);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MOD);
    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, MOD);

    public static final Supplier<Block> STOVE = BLOCKS.register("blighted_stove", BlightedStoveBlock::new);
    public static final Supplier<Block> CAULDRON = BLOCKS.register("witch_cauldron", WitchCauldronBlock::new);
    public static final Supplier<BlockEntityType<WitchCauldronBlockEntity>> CAULDRON_ENTITY =
            ENTITIES.register("witch_cauldron", () -> BlockEntityType.Builder.of(
                    WitchCauldronBlockEntity::new, CAULDRON.get()).build(null));
    public static final Supplier<MenuType<WitchCauldronMenu>> CAULDRON_MENU =
            MENUS.register("witch_cauldron", () ->
                    new MenuType<>(WitchCauldronMenu::new, FeatureFlags.DEFAULT_FLAGS));

    public static boolean enabled() {
        return ModList.get().isLoaded("farmersdelight");
    }

    public static void register(IEventBus bus) {
        if (!enabled()) return;
        ITEMS.register("blighted_stove", () -> new BlockItem(STOVE.get(), new Item.Properties()));
        ITEMS.register("witch_cauldron", () -> new BlockItem(CAULDRON.get(), new Item.Properties()));
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        MENUS.register(bus);
    }

    public static void creative(Consumer<ItemLike> out) {
        if (!enabled()) return;
        out.accept(STOVE.get());
        out.accept(CAULDRON.get());
    }

    private KitchenContent() {}
}
