package dev.purifiedundead.respiteupdate;

import dev.purifiedundead.PurifiedUndead;

import net.minecraft.core.BlockSource;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.stats.Stats;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.entity.vehicle.ChestBoat;
import net.minecraft.world.item.BoatItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.registries.DeferredRegister;

import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Dedicated entity types keep the hull identity across saves without extending the vanilla variant
 * enum.
 */
final class BlightedBoats {
    private static final String MOD = PurifiedUndead.MOD_ID;
    private static final String PLAIN = "blighted_boat";
    private static final String CARGO = "blighted_chest_boat";
    private static final DeferredRegister<EntityType<?>> TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, MOD);
    private static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(Registries.ITEM, MOD);
    static final Supplier<EntityType<Hull>> BOAT =
            TYPES.register(
                    PLAIN,
                    () ->
                            EntityType.Builder.<Hull>of(Hull::new, MobCategory.MISC)
                                    .sized(1.375f, .5625f)
                                    .clientTrackingRange(10)
                                    .build(MOD + ":" + PLAIN));
    static final Supplier<EntityType<CargoHull>> CHEST =
            TYPES.register(
                    CARGO,
                    () ->
                            EntityType.Builder.<CargoHull>of(CargoHull::new, MobCategory.MISC)
                                    .sized(1.375f, .5625f)
                                    .clientTrackingRange(10)
                                    .build(MOD + ":" + CARGO));
    private static final Supplier<Item> BOAT_ITEM = ITEMS.register(PLAIN, () -> new Launch(false));
    private static final Supplier<Item> CHEST_ITEM = ITEMS.register(CARGO, () -> new Launch(true));

    private BlightedBoats() {}

    static void register(IEventBus bus) {
        TYPES.register(bus);
        ITEMS.register(bus);
        bus.addListener(BlightedBoats::setup);
        if (FMLEnvironment.dist.isClient()) BlightedBoatRenderer.register(bus);
    }

    static void creative(Consumer<ItemLike> add) {
        add.accept(BOAT_ITEM.get());
        add.accept(CHEST_ITEM.get());
    }

    private static void setup(FMLCommonSetupEvent event) {
        event.enqueueWork(
                () -> {
                    DispenserBlock.registerBehavior(BOAT_ITEM.get(), new Dispense(false));
                    DispenserBlock.registerBehavior(CHEST_ITEM.get(), new Dispense(true));
                });
    }

    // Boat.checkFallDamage uses the built-in variant's plank block. Keep vanilla
    // break conditions and drops, substituting only the broken hull's material.
    static final class Hull extends Boat {
        Hull(EntityType<? extends Boat> type, Level level) {
            super(type, level);
        }

        @Override
        public Item getDropItem() {
            return BOAT_ITEM.get();
        }

        @Override
        public ItemEntity spawnAtLocation(ItemLike item) {
            return super.spawnAtLocation(
                    item == Blocks.OAK_PLANKS ? RespiteUpdateContent.PLANKS.get() : item);
        }
    }

    static final class CargoHull extends ChestBoat {
        CargoHull(EntityType<? extends Boat> type, Level level) {
            super(type, level);
        }

        @Override
        public Item getDropItem() {
            return CHEST_ITEM.get();
        }

        @Override
        public ItemEntity spawnAtLocation(ItemLike item) {
            return super.spawnAtLocation(
                    item == Blocks.OAK_PLANKS ? RespiteUpdateContent.PLANKS.get() : item);
        }
    }

    private static boolean launch(
            ServerLevel level, Vec3 pos, float yaw, boolean chest, ItemStack stack, Player player) {
        Boat boat = (chest ? CHEST.get() : BOAT.get()).create(level);
        if (boat == null) return false;
        boat.moveTo(pos.x, pos.y, pos.z, yaw, 0);
        EntityType.<Boat>createDefaultStackConfig(level, stack, player).accept(boat);
        // Only the dispenser needs clearance from its own front face.
        var bounds = boat.getBoundingBox();
        if (!level.noCollision(boat, player == null ? bounds.deflate(.1) : bounds)
                || !level.addFreshEntity(boat)) return false;
        level.gameEvent(player, GameEvent.ENTITY_PLACE, pos);
        if (player == null || !player.getAbilities().instabuild) stack.shrink(1);
        return true;
    }

    private static final class Launch extends BoatItem {
        private final boolean chest;

        Launch(boolean chest) {
            super(chest, Boat.Type.OAK, new Item.Properties().stacksTo(1));
            this.chest = chest;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(
                Level level, Player player, InteractionHand hand) {
            ItemStack held = player.getItemInHand(hand);
            var hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.ANY);
            if (hit.getType() != HitResult.Type.BLOCK) return InteractionResultHolder.pass(held);
            Vec3 eye = player.getEyePosition();
            for (var target :
                    level.getEntities(
                            player,
                            player.getBoundingBox().inflate(1),
                            e -> !e.isSpectator() && e.isPickable())) {
                if (target.getBoundingBox().inflate(target.getPickRadius()).contains(eye))
                    return InteractionResultHolder.pass(held);
            }
            if (level instanceof ServerLevel server) {
                if (!launch(server, hit.getLocation(), player.getYRot(), chest, held, player))
                    return InteractionResultHolder.fail(held);
                player.awardStat(Stats.ITEM_USED.get(this));
            }
            return InteractionResultHolder.sidedSuccess(held, level.isClientSide);
        }
    }

    private static final class Dispense extends DefaultDispenseItemBehavior {
        private final boolean chest;

        Dispense(boolean chest) {
            this.chest = chest;
        }

        @Override
        protected ItemStack execute(BlockSource source, ItemStack stack) {
            var level = source.getLevel();
            var facing = source.getBlockState().getValue(DispenserBlock.FACING);
            var dest = source.getPos().relative(facing);
            boolean water = level.getFluidState(dest).is(FluidTags.WATER);
            if (!water
                    && (!level.isEmptyBlock(dest)
                            || !level.getFluidState(dest.below()).is(FluidTags.WATER))) {
                return super.execute(source, stack);
            }
            var pos =
                    Vec3.atCenterOf(source.getPos())
                            .relative(facing, 1.125)
                            .add(0, water ? 1 : 0, 0);
            launch(level, pos, facing.toYRot(), chest, stack, null);
            return stack;
        }
    }
}
