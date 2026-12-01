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
        p.setYRot(0);
        p.setXRot(0);
        try {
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
            slots.setStackInSlot(0, before);
            for (var art : UltimateArt.values())
                p.getPersistentData().remove("purified_undead:ultimate/" + art.id);
            p.level()
                    .getEntitiesOfClass(UltimateCast.class, p.getBoundingBox().inflate(18))
                    .forEach(Entity::discard);
        }
    }

    private UltimateCombatChecks() {}
}
