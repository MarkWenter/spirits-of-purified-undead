package dev.purifiedundead.blightedarmaments;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;

/** The two ravens share a damage owner, but follow different headings. */
public final class RavenFacingSmoke {
    public static void run(ServerLevel level) {
        var owner = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "RavenProbe"));
        var spawn = level.getSharedSpawnPos();
        var center = new Vec3((spawn.getX() & ~15) + 8, 180, (spawn.getZ() & ~15) + 8);
        owner.setPos(center.add(4, 0, 0));
        owner.setYRot(-90);
        var bell = new ItemStack(SpiritWeapons.MERCHANT.get());
        var ordinary = SpiritWeapons.RAVEN.get().create(level);
        var retinue = new SpiritRetinue();
        var target = EntityType.ZOMBIE.create(level);
        try {
            ordinary.bind(owner, bell);
            retinue.follow(owner, center, 90, true, false, () -> bell);
            var birds = level.getEntitiesOfClass(MerchantRaven.class, AABB.ofSize(center, 8, 8, 8));
            check(birds.size() == 1, "formation spawn");
            var bird = birds.get(0);
            check(bird.caster == owner && ordinary.caster == owner, "shared ownership");
            facing(ordinary, -90);
            facing(bird, 90);
            Vec3 perch = bird.position();
            check(Math.abs(perch.x - center.x + 1.06) < .001, "formation perch");

            owner.setYRot(0);
            for (int i = 0; i < 6; i++) {
                ordinary.tick();
                bird.tick();
            }
            facing(ordinary, 0);
            facing(bird, 90);
            check(bird.position().distanceTo(perch) < .001, "independent perch");
            retinue.follow(owner, center, -90, true, false, () -> bell);
            for (int i = 0; i < 6; i++) bird.tick();
            facing(bird, -90);
            facing(ordinary, 0);
            check(bird.getX() > center.x, "turned perch");

            var moved = center.add(0, 20, 0);
            owner.setYRot(-90);
            retinue.follow(owner, moved, 90, true, false, () -> bell);
            facing(bird, 90);
            check(bird.distanceToSqr(moved) < 9, "recall");

            // Targeting temporarily overrides the formation. Withdraw before the volley.
            target.setPos(bird.position().add(0, 0, 4));
            check(level.addFreshEntity(target), "target spawn");
            bird.tick();
            bird.tick();
            facing(bird, 0);
            target.discard();
            for (int i = 0; i < 16; i++) bird.tick();
            facing(bird, 90);
            retinue.clear();
            check(bird.isRemoved(), "retinue cleanup");
            System.out.println("RAVEN_FACING_OK independent headings, perch, recall, aim and recovery");
        } finally {
            target.discard();
            retinue.clear();
            ordinary.discard();
        }
    }

    private static void facing(MerchantRaven bird, float expected) {
        check(bird.isAlive() && Math.abs(Mth.wrapDegrees(bird.renderHeading(1) - expected)) < .01F,
                "expected yaw " + expected + ", got " + bird.getYRot());
    }

    private static void check(boolean ok, String label) {
        if (!ok) throw new AssertionError("Raven: " + label);
    }
}
