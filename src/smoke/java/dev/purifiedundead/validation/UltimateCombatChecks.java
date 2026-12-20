package dev.purifiedundead.validation;

import dev.purifiedundead.blightedarmaments.*;
import dev.purifiedundead.content.*;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.*;

import top.theillusivec4.curios.api.CuriosApi;

import java.util.List;

/**
 * Isolated in-world test. Advance only the cast visual clock to exercise exact settlement ticks.
 */
public final class UltimateCombatChecks {
    private static void check(boolean result, String label) {
        if (!result) throw new AssertionError(label);
    }

    private static List<UltimateCast> start(ServerPlayer p, UltimateArt art, Item warrior) {
        CuriosApi.getCuriosInventory(p)
                .orElseThrow(IllegalStateException::new)
                .getCurios()
                .get("undead_warrior")
                .getStacks()
                .setStackInSlot(0, new ItemStack(warrior));
        String key = "purified_undead:ultimate/" + art.id;
        p.getPersistentData().remove(key);
        check(UltimateCast.cast(p, art), "start " + art);
        return p.level()
                .getEntitiesOfClass(
                        UltimateCast.class, p.getBoundingBox().inflate(12), e -> e.art() == art);
    }

    @SuppressWarnings("unchecked")
    private static void at(ServerPlayer p, List<UltimateCast> casts, int tick) throws Exception {
        var f = UltimateCast.class.getDeclaredField("START");
        f.setAccessible(true);
        var clock = (EntityDataAccessor<Long>) f.get(null);
        for (var cast : casts)
            if (!((Entity) cast).isRemoved()) {
                ((Entity) cast).getEntityData().set(clock, p.level().getGameTime() - tick);
                ((Entity) cast).tick();
            }
    }

    private static Cow cow(ServerPlayer p, double x, double z) {
        var v = EntityType.COW.create(p.level());
        v.moveTo(p.getX() + x, p.getY(), p.getZ() + z);
        v.setNoAi(true);
        v.setNoGravity(true);
        v.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200);
        v.setHealth(200);
        p.level().addFreshEntity(v);
        return v;
    }

    public static void verify(ServerPlayer p) throws Exception {
        var slots =
                CuriosApi.getCuriosInventory(p)
                        .orElseThrow(IllegalStateException::new)
                        .getCurios()
                        .get("undead_warrior")
                        .getStacks();
        var before = slots.getStackInSlot(0).copy();
        // Hold external random critical hits constant when comparing two adjacent ranks.
        var attribute =
                net.minecraftforge.registries.ForgeRegistries.ATTRIBUTES.getValue(
                        net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                                "attributeslib", "crit_chance"));
        var criticalChance = attribute == null ? null : p.getAttribute(attribute);
        double originalChance = criticalChance == null ? 0 : criticalChance.getBaseValue();
        p.setYRot(0);
        p.setXRot(0);
        try {
            if (criticalChance != null) criticalChance.setBaseValue(0);
            check(
                    Math.abs(
                                    UltimateArt.THORN_CLEAVE.damageAt(5)
                                                    / UltimateArt.THORN_CLEAVE.damage
                                            - 1.61051F)
                            < .00001,
                    "base fifth power");
            check(
                    Math.abs(UltimateArt.BLIGHTED_ORBS.damageAt(6) - .45F * 1.771561F) < .00001,
                    "additive orb coefficient before rank multiplier");
            if (UltimateContent.IRON) verifyUpgrades(p);
            var behindSlash = cow(p, 0, 1);
            var tip = cow(p, 0, 6.5);
            start(p, UltimateArt.THORN_CLEAVE, ModItems.FERIN_WARRIOR.get());
            check(behindSlash.getHealth() == 200 && tip.getHealth() < 200, "forward slash");
            behindSlash.discard();
            tip.discard();
            var v = cow(p, 0, 7.9);
            var outside = cow(p, 0, 8.6);
            var casts = start(p, UltimateArt.LIONS_BLOOD_ROAR, ModItems.GROTH_WARRIOR.get());
            at(p, casts, 5);
            check(v.getHealth() == 200, "early roar");
            float previous = 200;
            for (int t : new int[] {6, 12, 18, 24}) {
                at(p, casts, t);
                check(v.getHealth() < previous, "roar pulse " + t);
                previous = v.getHealth();
            }
            check(
                    v.hasEffect(ModEffects.STUNNED.get()) && outside.getHealth() == 200,
                    "roar stun/range");
            v.discard();
            outside.discard();
            v = cow(p, 0, 18.2);
            var near = cow(p, 0, .8);
            outside = cow(p, 3, 12);
            casts = start(p, UltimateArt.BLASPHEMOUS_LANCE, ModItems.JULIUS_WARRIOR.get());
            check(UltimateCast.remaining(p, UltimateArt.BLASPHEMOUS_LANCE) == 110 + 140,
                    "beam cooldown begins after the channel");
            at(p, casts, 29);
            check(v.getHealth() == 200, "early beam");
            previous = 200;
            for (int t = 30; t < 110; t += 10) {
                at(p, casts, t);
                check(v.getHealth() < previous, "beam pulse " + t);
                previous = v.getHealth();
            }
            check(
                    outside.getHealth() == 200 && near.getHealth() == 200,
                    "beam width and rear clearance");
            near.discard();
            v.discard();
            outside.discard();
            v = cow(p, 0, 11);
            casts = start(p, UltimateArt.CLEANSING_NEEDLE_RAIN, ModItems.HOENIR_WARRIOR.get());
            for (int t = 3; t < 27; t += 3) at(p, casts, t);
            check(
                    v.hasEffect(MobEffects.WEAKNESS)
                            && v.getEffect(MobEffects.WEAKNESS).getAmplifier() == 4,
                    "needle poison substitution or miss");
            v.discard();
            v = cow(p, 0, 4.3);
            outside = cow(p, 0, 2);
            p.setHealth(p.getMaxHealth() * .4F);
            casts = start(p, UltimateArt.BLIGHTED_HOWL, ModItems.GUARDIAN_WARRIORS.get());
            at(p, casts, 10);
            check(v.getHealth() < 200 && outside.getHealth() == 200, "edge only");
            check(
                    p.hasEffect(MobEffects.DAMAGE_BOOST) && p.getHealth() > p.getMaxHealth() * .4F,
                    "allied heal");
            p.removeEffect(MobEffects.DAMAGE_BOOST);
            v.discard();
            outside.discard();
            v = cow(p, 0, 6);
            p.setHealth(p.getMaxHealth() * .3F);
            casts = start(p, UltimateArt.WOLF_SLAM, ModItems.ULV_WARRIOR.get());
            previous = v.getHealth();
            for (int t : new int[] {3, 6, 9, 12}) {
                at(p, casts, t);
                check(v.getHealth() < previous, "wolf pulse");
                previous = v.getHealth();
            }
            check(p.getHealth() > p.getMaxHealth() * .50F, "wolf sustain");
            v.discard();
            v = cow(p, 0, 2);
            casts = start(p, UltimateArt.WRAITH_TALONS, ModItems.FADEN_WARRIOR.get());
            at(p, casts, 7);
            check(v.getHealth() == 200, "early talon");
            for (int t = 8; t <= 16; t += 2) at(p, casts, t);
            previous = v.getHealth();
            check(previous < 200, "talon");
            for (int t = 8; t <= 16; t += 2) at(p, casts, t);
            check(previous == v.getHealth(), "talon repeat");
            check(
                    !p.level()
                            .getEntitiesOfClass(ItemEntity.class, v.getBoundingBox().inflate(2))
                            .isEmpty(),
                    "living target loot");
            v.discard();
            var target = EntityType.HUSK.create(p.level());
            target.setNoAi(true);
            target.setNoGravity(true);
            target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200);
            target.setHealth(200);
            target.moveTo(p.getX(), p.getY(), p.getZ() + 4);
            p.level().addFreshEntity(target);
            casts = start(p, UltimateArt.BLIGHTED_ORBS, ModItems.ELEINE_WARRIOR.get());
            check(casts.size() == 10, "ten orbs");
            for (int t = 1; t < 60; t++) at(p, casts, t);
            var effect = target.getEffect(UltimateContent.EXPOSED.get());
            check(effect != null && effect.getAmplifier() >= 1, "orb stacking");
            target.discard();
            System.out.println("ULTIMATE_COMBAT_OK");
        } finally {
            if (criticalChance != null) criticalChance.setBaseValue(originalChance);
            slots.setStackInSlot(0, before);
            for (var art : UltimateArt.values())
                p.getPersistentData().remove("purified_undead:ultimate/" + art.id);
            p.level()
                    .getEntitiesOfClass(UltimateCast.class, p.getBoundingBox().inflate(18))
                    .forEach(Entity::discard);
        }
    }

    private static List<UltimateCast> ranked(
            ServerPlayer p, UltimateArt art, int rank, Item warrior) {
        p.level()
                .getEntitiesOfClass(UltimateCast.class, p.getBoundingBox().inflate(18))
                .forEach(Entity::discard);
        CuriosApi.getCuriosInventory(p)
                .orElseThrow(IllegalStateException::new)
                .getCurios()
                .get("undead_warrior")
                .getStacks()
                .setStackInSlot(0, new ItemStack(warrior));
        p.getPersistentData().remove("purified_undead:ultimate/" + art.id);
        UltimateCooldownChecks.castAtLevel(p, art, rank);
        var casts =
                p.level()
                        .getEntitiesOfClass(
                                UltimateCast.class,
                                p.getBoundingBox().inflate(18),
                                e -> e.art() == art);
        check(!casts.isEmpty() && casts.get(0).rank() == rank, "cast level " + art);
        return casts;
    }

    // Record the spell's input to hurt separately from random damage modifiers of other mods.
    private static class HitProbe extends Cow {
        float incoming;

        HitProbe(ServerPlayer p) {
            super(EntityType.COW, p.level());
            moveTo(p.getX(), p.getY(), p.getZ() + 5);
            setNoAi(true);
            setNoGravity(true);
        }

        @Override
        public boolean hurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
            incoming = amount;
            return super.hurt(source, amount);
        }
    }

    private static final class BrokenPet extends HitProbe implements OwnableEntity {
        int reads;

        BrokenPet(ServerPlayer p) {
            super(p);
        }

        @Override
        public java.util.UUID getOwnerUUID() {
            reads++;
            throw new NoSuchMethodError("injected owner lookup failure in smoke test");
        }
    }

    private static void verifyUpgrades(ServerPlayer p) throws Exception {
        for (int rank : new int[] {5, 6, 10, 11, 12}) {
            for (var art :
                    new UltimateArt[] {UltimateArt.THORN_CLEAVE, UltimateArt.WRAITH_TALONS}) {
                ranked(p, art, rank, Items.AIR);
                long expected =
                        art == UltimateArt.THORN_CLEAVE
                                ? Math.max(10, 60 - (rank - 5) * 10)
                                : 3600 - (rank - 5) * 60;
                check(
                        UltimateCast.remaining(p, art) == expected,
                        "ranked cooldown " + art + " " + rank);
            }
        }
        var pet = new BrokenPet(p);
        var victim = new HitProbe(p);
        p.level().addFreshEntity(pet);
        p.level().addFreshEntity(victim);
        try {
            ranked(p, UltimateArt.WOLF_SLAM, 5, Items.AIR);
            float fifth = victim.incoming;
            check(victim.getHealth() < victim.getMaxHealth(), "rank five hit landed");
            victim.setHealth(victim.getMaxHealth());
            victim.incoming = 0;
            ranked(p, UltimateArt.WOLF_SLAM, 6, Items.AIR);
            float sixth = victim.incoming;
            check(victim.getHealth() < victim.getMaxHealth(), "rank six hit landed");
            check(
                    fifth > 0 && Math.abs(sixth / fifth - 1.1F) < .0002,
                    "adjacent levels scale damage on hit: " + fifth + " -> " + sixth);
            check(pet.reads >= 2 && pet.incoming == 0, "unknown pet protected on repeated hits");
            System.out.println("ULTIMATE_ISOLATION_OK " + fifth + " -> " + sixth);
        } finally {
            pet.discard();
            victim.discard();
        }
        var target = cow(p, 0, 9.8);
        var casts = ranked(p, UltimateArt.LIONS_BLOOD_ROAR, 8, Items.AIR);
        at(p, casts, 6);
        check(target.getHealth() == 200, "rank eight roar boundary");
        casts = ranked(p, UltimateArt.LIONS_BLOOD_ROAR, 9, Items.AIR);
        at(p, casts, 6);
        check(
                target.getHealth() < 200 && !target.hasEffect(ModEffects.STUNNED.get()),
                "rank nine roar expands without granting stun");
        target.discard();
        target = cow(p, 0, 11);
        casts = ranked(p, UltimateArt.BLASPHEMOUS_LANCE, 7, Items.AIR);
        at(p, casts, 30);
        check(!target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN), "uncommon beam");
        casts = ranked(p, UltimateArt.BLASPHEMOUS_LANCE, 8, Items.AIR);
        for (int tick : new int[] {30, 40}) {
            at(p, casts, tick);
            var slow = target.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
            check(
                    slow != null && slow.getAmplifier() == 3 && slow.getDuration() == 60,
                    "rare beam slow");
            target.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        }
        casts = ranked(p, UltimateArt.CLEANSING_NEEDLE_RAIN, 10, Items.AIR);
        at(p, casts, 3);
        check(!target.hasEffect(MobEffects.WEAKNESS), "legendary needle requires Hoenir");
        casts = ranked(p, UltimateArt.CLEANSING_NEEDLE_RAIN, 10, ModItems.HOENIR_WARRIOR.get());
        for (int tick = 3; tick < 27; tick += 3) at(p, casts, tick);
        check(
                target.hasEffect(MobEffects.WEAKNESS)
                        && target.getEffect(MobEffects.WEAKNESS).getAmplifier() == 9,
                "legendary weakness X");
        target.discard();
        var burnTarget = new HitProbe(p);
        burnTarget.moveTo(p.getX(), p.getY(), p.getZ() + 2);
        burnTarget.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200);
        burnTarget.setHealth(200);
        p.level().addFreshEntity(burnTarget);
        casts = ranked(p, UltimateArt.BLIGHTED_HOWL, 9, Items.AIR);
        at(p, casts, 10);
        check(
                burnTarget.incoming == 0 && burnTarget.getHealth() == 200,
                "flame interior requires sisters");
        casts = ranked(p, UltimateArt.BLIGHTED_HOWL, 9, ModItems.GUARDIAN_WARRIORS.get());
        p.setHealth(p.getMaxHealth() * .2F);
        float before = p.getHealth();
        at(p, casts, 10);
        float fraction = (p.getHealth() - before) / p.getMaxHealth();
        // Check the emitted percentage before optional critical hits modify the HP loss.
        check(
                Math.abs(fraction - .23579477F) < .0001
                        && Math.abs(burnTarget.incoming / burnTarget.getMaxHealth() - fraction)
                                < .0001
                        && burnTarget.getHealth() < burnTarget.getMaxHealth(),
                "epic fire and heal pulse");
        p.removeEffect(MobEffects.DAMAGE_BOOST);
        burnTarget.discard();
        target = cow(p, 0, 5);
        casts = ranked(p, UltimateArt.WOLF_SLAM, 10, Items.AIR);
        check(target.getHealth() < 200, "first wolf strike");
        for (int n = 1; n <= 10; n++) {
            float health = target.getHealth();
            at(p, casts, n * 3);
            check((target.getHealth() < health) == (n < 10), "wolf strike count " + n);
        }
        target.discard();
        System.out.println("ULTIMATE_RANK_COMBAT_OK");
    }

    private UltimateCombatChecks() {}
}
