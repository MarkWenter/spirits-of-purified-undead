package dev.purifiedundead.blightedarmaments;

import com.mojang.authlib.GameProfile;
import dev.purifiedundead.content.ModEntities;
import dev.purifiedundead.entity.EleineMagicOrbEntity;
import java.io.File;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Dedicated-server checks for both users of the same projectile. */
@Mod.EventBusSubscriber(modid = "purified_undead")
public final class EleineOrbSmoke {
    private static final float ELEINE_DAMAGE = 3.25F;

    @SubscribeEvent
    public static void start(ServerStartedEvent event) throws Exception {
        if (!Boolean.getBoolean("purified_undead.eleineServer")) return;
        var expected = new File(System.getProperty("purified_undead.eleineDirectory"));
        check(expected.getCanonicalFile().equals(new File(".").getCanonicalFile()), "test directory");
        var level = event.getServer().overworld();
        try {
            projectiles(level, true);
            projectiles(level, false);
            System.out.println("ELEINE_ORB_OK spawn data, updates, steering, speed and damage");
            RavenFacingSmoke.run(level);
            HoundFormationSmoke.run(level);
            WarriorCombatSmoke.run(level);
            dev.purifiedundead.keepsake.KeepsakeStorageSmoke.run(level);
            System.out.println("ELEINE_SERVER_OK");
        } finally {
            event.getServer().halt(false);
        }
    }

    private static void projectiles(ServerLevel level, boolean firstEleine) {
        var owner = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "OrbProbe"));
        // Keep this probe's impact deterministic even with optional critical-hit attributes.
        var critical = net.minecraftforge.registries.ForgeRegistries.ATTRIBUTES.getValue(
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                        "attributeslib", "crit_chance"));
        var chance = critical == null ? null : owner.getAttribute(critical);
        if (chance != null) chance.setBaseValue(0);
        var spawn = level.getSharedSpawnPos();
        var center = new Vec3((spawn.getX() & ~15) + 8, 160, (spawn.getZ() & ~15) + 8);
        owner.setPos(center.add(-5, 0, 0));
        var target = EntityType.COW.create(level);
        target.setPos(center.add(5, 0, 0));
        check(level.addFreshEntity(target) && level.getEntity(target.getUUID()) == target, "live target");

        var orb = ModEntities.ELEINE_MAGIC_ORB.get().create(level);
        var replica = ModEntities.ELEINE_MAGIC_ORB.get().create(level);
        try {
            configure(orb, owner, target, firstEleine);
            // Initial tracking sends only non-default values. Reuse sends a dirty update.
            var initial = orb.getEntityData().getNonDefaultValues();
            if (initial != null) replica.getEntityData().assignValues(initial);
            check(replica.usesEleineEffect() == firstEleine, "initial visual sync");
            orb.getEntityData().packDirty();
            configure(orb, owner, target, !firstEleine);
            var changes = orb.getEntityData().packDirty();
            check(changes != null, "source update");
            replica.getEntityData().assignValues(changes);
            check(replica.usesEleineEffect() != firstEleine, "updated visual sync");

            double speed = firstEleine ? SpiritConfig.RAVEN_SPEED : 0.55D;
            Vec3 before = orb.getDeltaMovement();
            target.setPos(target.position().add(0, 0, firstEleine ? 1.5 : -1.5));
            Vec3 toward = target.getEyePosition().subtract(orb.position()).normalize();
            Vec3 steered = before.normalize().lerp(toward, 0.12D).normalize().scale(speed);
            orb.tick();
            check(!orb.isRemoved() && orb.getDeltaMovement().distanceTo(steered) < 1e-6, "steering");
            check(orb.trailPositions().isEmpty(), "no server trail");
            float health = target.getHealth();
            for (int i = 0; i < 35 && !orb.isRemoved(); i++) orb.tick();
            float damage = firstEleine ? SpiritConfig.RAVEN_DAMAGE : ELEINE_DAMAGE;
            check(orb.isRemoved() && Math.abs(health - target.getHealth() - damage) < 1e-4,
                    "impact expected " + damage + ", got " + (health - target.getHealth()));
        } finally {
            target.discard();
        }
    }

    private static void configure(EleineMagicOrbEntity orb, FakePlayer owner, LivingEntity target, boolean eleine) {
        Vec3 origin = eleine ? owner.getEyePosition().add(owner.getLookAngle().scale(0.45)).add(0, -0.15, 0)
                : owner.position().add(0.38, 2.4, 0);
        if (eleine) orb.configure(owner, target, ELEINE_DAMAGE);
        else orb.configureRaven(owner, target, origin, new ItemStack(SpiritWeapons.MERCHANT.get()));
        check(orb.getOwner() == owner && orb.usesEleineEffect() == eleine, "source and owner");
        check(!orb.shouldBeSaved() && orb.position().distanceTo(origin) < 1e-6, "origin and persistence");
        Vec3 expected = target.getEyePosition().subtract(origin).normalize()
                .scale(eleine ? 0.55D : SpiritConfig.RAVEN_SPEED);
        check(orb.getDeltaMovement().distanceTo(expected) < 1e-6, "launch velocity");
    }

    private static void check(boolean ok, String label) {
        if (!ok) throw new AssertionError(label);
    }
}
