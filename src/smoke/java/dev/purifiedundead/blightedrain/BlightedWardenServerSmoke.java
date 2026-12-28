package dev.purifiedundead.blightedrain;

import com.mojang.authlib.GameProfile;
import dev.purifiedundead.blightedrain.mob.BlightedMobConversions;
import dev.purifiedundead.blightedrain.mob.BlightedMobRules;
import dev.purifiedundead.content.ModEntities;
import dev.purifiedundead.content.ModItems;
import dev.purifiedundead.entity.BlightedWarden;
import java.io.File;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import top.theillusivec4.curios.api.CuriosApi;

/** Real-tick, opt-in checks. Run only via scripts/warden-server.gradle in a disposable world. */
@Mod.EventBusSubscriber(modid = "purified_undead")
public final class BlightedWardenServerSmoke {
    private static BlightedWardenServerSmoke pending;
    private final ServerLevel level;
    private int frame = -30;
    private static final int Y = 150;
    private Warden wet, dry;
    private BlightedWarden listener, jumper, spinner, melee, ranged;
    private Cow sound, landing, front, behind, close, blocked;
    private boolean airborne, impact, spinning, punched, boomed;
    private int hits;
    private double apex;
    private float lastHealth;

    private BlightedWardenServerSmoke(ServerLevel level) {
        this.level = level;
    }

    @SubscribeEvent
    public static void start(ServerStartedEvent event) throws Exception {
        if (!Boolean.getBoolean("purified_undead.wardenServer")) return;
        var expected = new File(System.getProperty("purified_undead.wardenDirectory"));
        check(expected.getCanonicalFile().equals(new File(".").getCanonicalFile()),
                "refusing to alter any other server directory");
        var level = event.getServer().overworld();
        level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false, event.getServer());
        for (int x = 2; x <= 3; x++)
            for (int z = 2; z <= 3; z++) level.setChunkForced(x, z, true);
        pending = new BlightedWardenServerSmoke(level);
    }

    @SubscribeEvent
    public static void serverTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var run = pending;
        if (run == null || ++run.frame < 0) return;
        try {
            if (!run.tick()) return;
            System.out.println("WARDEN_SERVER_OK: completed at tick " + run.frame);
        } catch (RuntimeException | AssertionError failure) {
            System.err.println("WARDEN_SERVER_FAILED at tick " + run.frame);
            failure.printStackTrace();
        }
        pending = null;
        run.level.getServer().halt(false);
    }

    private static void check(boolean condition, String issue) {
        if (!condition) throw new IllegalStateException("WARDEN_FAILED: " + issue);
    }

    private Warden original(int z) {
        var original = EntityType.WARDEN.create(level);
        original.setNoAi(true);
        original.moveTo(37.5, Y, z + .5, 0, 0);
        check(level.addFreshEntity(original), "vanilla spawn");
        return original;
    }

    private BlightedWarden replacement(Warden old) {
        var entities = level.getEntitiesOfClass(BlightedWarden.class, old.getBoundingBox().inflate(.25));
        check(old.isRemoved() && entities.size() == 1, "one replacement");
        var mob = entities.get(0);
        check(mob.getMaxHealth() == 2000, "2000 HP on conversion");
        check(mob.getType().is(BlightedMobRules.BLIGHTED)
                && BlightedMobConversions.nativeType(mob.getType()) == EntityType.WARDEN
                && RainEffects.damageImmune(mob), "blighted tags and immunity");
        check(mob.getBbHeight() > old.getBbHeight() && mob.getBbWidth() > old.getBbWidth(),
                "larger collision bounds");
        return mob;
    }

    private static boolean click(ServerPlayer player, Warden mob) {
        var event = new PlayerInteractEvent.EntityInteract(player, InteractionHand.MAIN_HAND, mob);
        MinecraftForge.EVENT_BUS.post(event);
        return event.isCanceled() && event.getCancellationResult() == InteractionResult.SUCCESS;
    }

    private void spiritAndLoot() {
        var player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "WardenLoot"));
        player.setPos(37.5, Y, 53);
        var original = original(51);
        original.setCustomName(Component.literal("before"));
        original.setHealth(original.getMaxHealth() / 2);
        var stack = new ItemStack(ModItems.BLIGHTED_SPIRIT.get(), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        check(!click(player, original) && stack.getCount() == 2 && original.isAlive(), "contract gate");
        var contract = CuriosApi.getCuriosInventory(player).orElseThrow(IllegalStateException::new)
                .getCurios().get("ancient_contract").getStacks();
        contract.setStackInSlot(0, new ItemStack(ModItems.ANCIENT_CONTRACT.get()));
        check(click(player, original) && stack.getCount() == 1, "single spirit cost");
        var changed = replacement(original);
        check(changed.getHealth() == changed.getMaxHealth() / 2 && changed.hasCustomName()
                && changed.getCustomName().getString().equals("before"), "conversion health and name");
        check(!click(player, changed) && stack.getCount() == 1 && changed.isAlive(), "no repeat conversion");
        System.out.println("WARDEN_SPIRIT_OK: contract, single cost, metadata, tags, bounds, repeat");
        death(changed, player, 0, 1);
        for (int i = 0; i < 8; i++) death(fighter(51), player, 3, 1);
        death(fighter(51), player, -1, 1);
        death(original(51), player, 3, 0);
        System.out.println("WARDEN_LOOT_OK: catalyst + 1 log, Looting 0, 8x Looting III, environment, vanilla control");
    }

    private void death(Warden victim, ServerPlayer player, int looting, int logs) {
        var sword = new ItemStack(Items.IRON_SWORD);
        if (looting > 0) sword.enchant(Enchantments.MOB_LOOTING, looting);
        player.setItemInHand(InteractionHand.MAIN_HAND, sword);
        var area = victim.getBoundingBox().inflate(3);
        victim.hurt(looting < 0 ? level.damageSources().generic()
                : level.damageSources().playerAttack(player), Float.MAX_VALUE);
        check(!victim.isAlive(), "lethal hit");
        var items = level.getEntitiesOfClass(ItemEntity.class, area);
        check(quantity(items, Items.SCULK_CATALYST) == 1
                && quantity(items, ModItems.FORBIDDEN_EXPERIMENT_LOG.get()) == logs,
                "wrong drops with looting " + looting + ": " + items.stream().map(ItemEntity::getItem).toList());
        items.forEach(ItemEntity::discard);
        victim.discard();
    }

    private static int quantity(List<ItemEntity> items, Item what) {
        return items.stream().map(ItemEntity::getItem).filter(s -> s.is(what)).mapToInt(ItemStack::getCount).sum();
    }

    private BlightedWarden fighter(int z) {
        var mob = ModEntities.BLIGHTED_WARDEN.get().create(level);
        mob.moveTo(37.5, Y, z + .5, -90, 0);
        mob.setOnGround(true);
        check(level.addFreshEntity(mob), "blighted spawn");
        return mob;
    }

    private Cow dummy(double x, int z) {
        var mob = EntityType.COW.create(level);
        mob.moveTo(x, Y, z + .5, 0, 0);
        mob.setNoAi(true);
        mob.setSilent(true);
        mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        mob.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
        mob.setHealth(1000);
        check(level.addFreshEntity(mob), "silent dummy");
        return mob;
    }

    private boolean tick() {
        if (frame == 0) {
            for (int x = 32; x < 64; x++)
                for (int z = 32; z < 64; z++)
                    level.setBlock(new BlockPos(x, Y - 1, z), Blocks.STONE.defaultBlockState(), 2);
            listener = fighter(39);
            listener.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
            listener.getBrain().eraseMemory(MemoryModuleType.DIG_COOLDOWN);
        }
        if (frame == 45) {
            check(listener.isAlive() && listener.tickCount >= 40 && listener.getPose() != Pose.DIGGING
                    && !listener.removeWhenFarAway(100000), "idle warden cannot despawn or dig");
            check(listener.getVibrationUser().getListenerRadius() > 16, "extended listener");
            sound = dummy(57.5, 39);
            check(listener.distanceTo(sound) > 16, "source outside vanilla range");
            level.gameEvent(sound, GameEvent.STEP, sound.blockPosition());
        }
        if (frame == 78) {
            int anger = listener.getAngerManagement().getActiveAnger(sound);
            check(anger > 0, "did not hear a distant footstep");
            System.out.println("WARDEN_SENSE_OK: idle, missing dig memory, distant step anger=" + anger);
            sound.discard();
            listener.discard();
            spiritAndLoot();
            var rain = BlightedRainData.get(level).model;
            long now = level.getGameTime();
            rain.reset();
            rain.start(now - 301, 1200);
            rain.advance(now);
            level.setWeatherParameters(0, 12000, true, false);
            level.setRainLevel(1);
            level.setBlock(new BlockPos(37, Y + 5, 48), Blocks.STONE.defaultBlockState(), 3);
            wet = original(39);
            dry = original(48);
            check(RainExposure.exposed(wet) && !RainExposure.exposed(dry), "exposure control");
        }
        if (frame == 277) {
            check(wet.isAlive() && wet.getPersistentData().getInt("purified_undead:rain_conversion") == 199,
                    "premature or missing conversion after 199 ticks");
        }
        if (frame == 278) {
            var result = replacement(wet);
            check(dry.isAlive() && dry.getType() == EntityType.WARDEN, "shelter control");
            result.discard();
            dry.discard();
            BlightedRainData.get(level).model.reset();
            level.setWeatherParameters(12000, 0, false, false);
            level.setRainLevel(0);
            System.out.println("WARDEN_RAIN_OK: real tick 199/200, shelter control");
            jumper = fighter(39);
            landing = dummy(49.5, 39);
            // The first sensor sweep has a random phase. Start both special-attack
            // controls outside the vanilla sniff window; we force targets before
            // the first brain tick instead of waiting for a natural acquisition.
            jumper.getBrain().setMemoryWithExpiry(
                    MemoryModuleType.SNIFF_COOLDOWN, net.minecraft.util.Unit.INSTANCE, 60L);
            jumper.setAttackTarget(landing);
            spinner = fighter(55);
            front = dummy(42.5, 55);
            behind = dummy(33.5, 55);
            lastHealth = front.getHealth();
            spinner.getBrain().setMemoryWithExpiry(
                    MemoryModuleType.SNIFF_COOLDOWN, net.minecraft.util.Unit.INSTANCE, 60L);
            spinner.setAttackTarget(front);
        }
        if (frame > 278 && frame <= 338) {
            if (jumper.attackAction() == BlightedWarden.LEAP) {
                apex = Math.max(apex, jumper.getY() - Y);
                airborne |= !jumper.onGround() && apex > 1;
                impact |= airborne && jumper.onGround() && landing.getHealth() < 1000
                        && jumper.distanceTo(landing) < 5;
            }
            if (spinner.attackAction() == BlightedWarden.WHIP) {
                spinning = true;
                if (front.getHealth() < lastHealth) {
                    hits++;
                    System.out.println("WARDEN_WHIP_HIT: tick " + spinner.actionAge(0));
                }
                check(behind.getHealth() == 1000, "whip hit behind the attacker");
            }
            lastHealth = front.getHealth();
        }
        if (frame == 338) {
            check(airborne && impact, "jump or landing damage missing, apex " + apex
                    + ", remaining health " + landing.getHealth());
            check(spinning && hits == 4, "expected four forward lashes, actual " + hits);
            System.out.println("WARDEN_SPECIAL_OK: leap height=" + apex + ", impact, whip hits=" + hits);
            jumper.discard();
            landing.discard();
            spinner.discard();
            front.discard();
            behind.discard();
            melee = fighter(39);
            close = dummy(39.1, 39);
            melee.setAttackTarget(close);
            // A freestanding wall is not enough: pathfinding can route around either end.
            for (int x = 34; x <= 42; x++)
                for (int z = 51; z <= 59; z++)
                    if (x == 34 || x == 42 || z == 51 || z == 59)
                        for (int y = Y; y <= Y + 6; y++)
                            level.setBlock(new BlockPos(x, y, z), Blocks.STONE.defaultBlockState(), 3);
            ranged = fighter(55);
            blocked = dummy(47.5, 55);
            ranged.setAttackTarget(blocked);
        }
        if (frame > 338) {
            var hit = close.getLastDamageSource();
            punched |= melee.attackAction() == BlightedWarden.IDLE && hit != null && hit.is(DamageTypes.MOB_ATTACK)
                    && hit.getEntity() == melee;
            var boom = blocked.getLastDamageSource();
            boomed |= boom != null && boom.is(DamageTypes.SONIC_BOOM) && boom.getEntity() == ranged;
            if (frame == 355) {
                var saved = ranged.saveWithoutId(new net.minecraft.nbt.CompoundTag());
                ranged.discard();
                ranged = ModEntities.BLIGHTED_WARDEN.get().create(level);
                ranged.load(saved);
                check(level.addFreshEntity(ranged), "reload with saved target");
                return false;
            }
            if (frame == 380) ranged.getAngerManagement().clearAnger(blocked);
            if (frame == 390) {
                check(ranged.getAngerManagement().getActiveAnger(blocked) > 0, "quiet lock not maintained");
                System.out.println("WARDEN_RELOAD_OK: target restored and maintained after anger decay");
            }
            // The first sonic boom waits 200 ticks after acquisition, then charges for 34.
            if (frame <= 635) {
                check(ranged.isAlive() && ranged.getTarget() == blocked, "lost quiet target behind wall");
                check(ranged.getX() < 42, "passed through a solid wall " + ranged.position());
            }
            if (frame == 635) {
                check(punched && boomed, "vanilla melee=" + punched + " sonic=" + boomed);
                blocked.discard();
            }
            if (frame == 639) {
                check(ranged.getTarget() != blocked, "stale target after removal");
                System.out.println("WARDEN_VANILLA_OK: melee, sonic boom, quiet lock 280 ticks after reload, release");
                return true;
            }
        }
        return false;
    }
}
