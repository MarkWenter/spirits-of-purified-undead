package dev.purifiedundead.respiteupdate.kitchen;

import dev.purifiedundead.PurifiedUndead;
import dev.purifiedundead.blightedrain.content.BlightedMeatItem;
import dev.purifiedundead.content.ModEffects;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.food.Foods;
import net.minecraft.world.item.BowlFoodItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;
import java.util.function.Supplier;

/** The grove's food chain remains usable without the cutting board integration. */
public final class RespiteFoods {
    private static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(Registries.ITEM, PurifiedUndead.MOD_ID);
    private static final DeferredRegister<Item> CUTS =
            DeferredRegister.create(Registries.ITEM, PurifiedUndead.MOD_ID);

    public static final Supplier<Item> APPLE =
            ITEMS.register("blighted_apple", () -> new Fruit(Foods.APPLE));
    public static final Supplier<Item> MUDDY_TREE_CORE =
            ITEMS.register("muddy_tree_core", () -> new Item(new Item.Properties()));
    public static final Supplier<Item> PROFANE_FEAST =
            ITEMS.register("profane_feast", RespiteFoods::feast);

    public static final Supplier<Item> APPLE_DICE =
            CUTS.register("blighted_apple_dice", () -> new Fruit(piece(1)));
    public static final Supplier<Item> MUSHROOM_SLICE =
            CUTS.register(
                    "blighted_mushroom_slice", () -> new Item(new Item.Properties().food(piece(2))));

    private RespiteFoods() {}

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
        if (KitchenContent.enabled()) CUTS.register(bus);
    }

    public static void creative(Consumer<ItemLike> out) {
        ITEMS.getEntries().forEach(entry -> out.accept(entry.get()));
        if (KitchenContent.enabled()) CUTS.getEntries().forEach(entry -> out.accept(entry.get()));
    }

    private static FoodProperties piece(int nutrition) {
        return new FoodProperties.Builder().nutrition(nutrition).saturationMod(.3F).build();
    }

    private static Item feast() {
        FoodProperties food =
                new FoodProperties.Builder()
                        .nutrition(8)
                        .saturationMod(6.5F / (2 * 8))
                        .effect(
                                () -> new MobEffectInstance(
                                        ModEffects.BLIGHTED_TRANSFORMATION.get(), 20 * 60 * 20),
                                1.0F)
                        .build();
        return new BowlFoodItem(new Item.Properties().stacksTo(1).food(food));
    }

    private static final class Fruit extends Item {
        private Fruit(FoodProperties food) {
            super(new Properties().food(food));
        }

        @Override
        public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity eater) {
            ItemStack result = super.finishUsingItem(stack, level, eater);
            // Roll once per serving so the meat's two effects always travel together.
            if (!level.isClientSide && eater.getRandom().nextInt(4) == 0)
                BlightedMeatItem.applySideEffects(eater);
            return result;
        }
    }
}
