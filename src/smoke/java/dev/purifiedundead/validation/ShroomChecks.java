package dev.purifiedundead.validation;

import com.mojang.authlib.GameProfile;

import dev.purifiedundead.respiteupdate.mob.BlightedShroom;
import dev.purifiedundead.respiteupdate.mob.ForestMobs;
import dev.purifiedundead.respiteupdate.mob.ShroomOrb;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;

import java.util.List;
import java.util.UUID;

/** Synchronous mechanics checks for a clean, level patch of the disposable forest mob world. */
public final class ShroomChecks {
    private ShroomChecks() {}

    private static void check(boolean ok, String detail) {
        if (!ok) throw new AssertionError("Blighted shroom: " + detail);
    }

    private static void step(BlightedShroom mob) {
        ++mob.tickCount;
        mob.tick();
    }

    private static List<ShroomOrb> shots(ServerLevel level, BlightedShroom caster) {
        return level.getEntitiesOfClass(
                ShroomOrb.class,
                caster.getBoundingBox().inflate(16),
                e -> e.getOwner() == caster && !e.isRemoved());
    }

    public static void run(ServerLevel level, BlockPos ground) {
        var caster = ForestMobs.SHROOM.get().create(level);
        var victim = EntityType.COW.create(level);
        var target = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "CapTarget"));
        check(caster != null && victim != null, "fixture");
        Vec3 origin = Vec3.atBottomCenterOf(ground);
        BlockPos obstacle = ground.east(3);
        var wall = List.of(obstacle.above(), obstacle.above(2), obstacle.above(3));
        check(wall.stream().allMatch(level::isEmptyBlock), "obstacle site");
        try {
            caster.setPos(origin);
            check(level.addFreshEntity(caster), "spawn");
            check(
                    caster.getMaxHealth() == 12
                            && caster.getAttributeValue(Attributes.ATTACK_DAMAGE) == 5,
                    "attributes");
            check(!caster.isPersistenceRequired() && caster.removeWhenFarAway(1600), "despawn");
            for (int i = 0; i < 40; i++) step(caster);
            double height = caster.getY() - origin.y;
            check(height >= 1 && height <= 2, "hover height " + height);
            check(caster.position().subtract(origin).horizontalDistance() > .35, "wander");
            caster.setPos(origin.add(0, 1.45, 0));
            caster.setDeltaMovement(Vec3.ZERO);
            target.setPos(origin.add(7, 0, 0));
            caster.setTarget(target);
            step(caster);
            check(caster.isCasting(), "start windup");
            for (int i = 1; i < 20; i++) step(caster);
            check(caster.isCasting() && shots(level, caster).isEmpty(), "no early release");
            step(caster);
            var first = shots(level, caster);
            check(first.size() == 1, "one projectile at 20");
            var orb = first.get(0);
            double speed = orb.getDeltaMovement().length();
            check(Math.abs(speed - .38) < .001, "projectile speed " + speed);
            // The fake player is outside the level's tracking lists. A real intervening
            // living entity validates swept collision, damage type, caster and amount.
            victim.setNoAi(true);
            victim.setPos(target.position());
            check(level.addFreshEntity(victim), "interceptor");
            float health = victim.getHealth();
            for (int i = 0; i < 26 && !orb.isRemoved(); i++) orb.tick();
            check(
                    orb.isRemoved() && health - victim.getHealth() == 5,
                    "indirect magic damage " + (health - victim.getHealth()));
            var source = victim.getLastDamageSource();
            check(
                    source != null
                            && source.is(DamageTypes.INDIRECT_MAGIC)
                            && source.getEntity() == caster
                            && source.getDirectEntity() == orb,
                    "attribution");
            victim.discard();

            for (int age = 21; age < 80; age++) step(caster);
            check(!caster.isCasting() && shots(level, caster).isEmpty(), "cooldown");
            step(caster);
            check(caster.isCasting(), "repeat cast");
            for (int i = 0; i < 20; i++) step(caster);
            var second = shots(level, caster);
            check(second.size() == 1, "repeat release");
            for (var block : wall) level.setBlock(block, Blocks.STONE.defaultBlockState(), 2);
            var blocked = second.get(0);
            for (int i = 0; i < 24 && !blocked.isRemoved(); i++) blocked.tick();
            check(blocked.isRemoved() && blocked.getX() < obstacle.getX() + 1, "wall impact");
            for (var block : wall) level.setBlock(block, Blocks.AIR.defaultBlockState(), 2);
            for (int i = 0; i < 60; i++) step(caster);
            check(caster.isCasting(), "third windup");
            caster.setTarget(null);
            for (int i = 0; i < 22; i++) step(caster);
            check(!caster.isCasting() && shots(level, caster).isEmpty(), "interrupted cast");
            System.out.println(
                    "SHROOM_AI_OK hover="
                            + height
                            + " speed="
                            + speed
                            + " delayed cast, magic, wall, rearm, interruption");
        } finally {
            for (var block : wall) level.setBlock(block, Blocks.AIR.defaultBlockState(), 2);
            shots(level, caster).forEach(ShroomOrb::discard);
            caster.discard();
            victim.discard();
            target.discard();
        }
    }
}
