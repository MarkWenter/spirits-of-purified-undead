package dev.purifiedundead.validation;

import com.mojang.authlib.GameProfile;

import dev.purifiedundead.respiteupdate.mob.BlightedTreant;
import dev.purifiedundead.respiteupdate.mob.ForestMobs;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.common.util.FakePlayer;

import java.util.UUID;

/** Exercise the real goal and damage call without advancing the clock of the test world. */
public final class TreantChecks {
    private TreantChecks() {}

    private static final class Probe extends FakePlayer {
        int hits;
        DamageSource last;
        float incoming;
        boolean spectator;

        Probe(ServerLevel level) {
            super(level, new GameProfile(UUID.randomUUID(), "TreantProbe"));
        }

        @Override
        public boolean isCreative() {
            return false;
        }

        @Override
        public boolean isSpectator() {
            return spectator;
        }

        @Override
        public boolean hurt(DamageSource source, float amount) {
            hits++;
            last = source;
            incoming = amount;
            return true;
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError("Treant: " + message);
    }

    private static void advance(BlightedTreant tree, int ticks) {
        for (int i = 0; i < ticks; i++) {
            tree.tickCount++;
            tree.tick();
        }
    }

    public static void run(ServerLevel level, BlockPos ground) {
        var tree = ForestMobs.TREANT.get().create(level);
        var player = new Probe(level);
        var arrow = EntityType.ARROW.create(level);
        check(tree != null && arrow != null, "entity creation");
        double x = ground.getX() + .5, y = ground.getY(), z = ground.getZ() + .5;
        try {
            tree.moveTo(x, y, z, 0, 0);
            check(
                    tree.getMaxHealth() == 40
                            && tree.getAttributeValue(Attributes.ATTACK_DAMAGE) == 8,
                    "defaults");
            check(
                    !tree.isDisguised() && !tree.isAwake() && tree.removeWhenFarAway(20000),
                    "roaming/despawn");
            player.setPos(x, y, z + 8);
            tree.setTarget(player);
            check(tree.isDisguised(), "instant disguise");
            advance(tree, 24);
            check(
                    tree.isDisguised()
                            && tree.getNavigation().isDone()
                            && tree.distanceToSqr(x, y, z) < .01
                            && player.hits == 0,
                    "wait still outside trigger");
            player.setPos(x, y, z + 2);
            advance(tree, 1);
            check(tree.isAwake() && tree.attackTicks() == 0 && tree.attackingLeft(), "spring trap");
            advance(tree, 7);
            check(player.hits == 0, "no early contact");
            advance(tree, 1);
            check(
                    player.hits == 1
                            && player.incoming == 8
                            && player.last.is(DamageTypes.MOB_ATTACK)
                            && player.last.getDirectEntity() == tree,
                    "left physical contact at tick 8");
            advance(tree, 11);
            check(player.hits == 1 && tree.attackTicks() == -1, "swing recovery");
            advance(tree, 1);
            check(!tree.attackingLeft() && tree.attackTicks() == 0, "right swing 20 ticks later");
            advance(tree, 8);
            check(player.hits == 2 && player.incoming == 8, "right physical contact");
            advance(tree, 12);
            check(tree.attackingLeft() && tree.attackTicks() == 0, "alternation");
            player.setPos(x, y, z + 8);
            advance(tree, 8);
            check(player.hits == 2 && tree.isAwake(), "dodge without resetting the ambush");
            player.spectator = true;
            advance(tree, 2);
            check(
                    tree.getTarget() == null && !tree.isAwake() && !tree.isDisguised(),
                    "drop invalid target");

            player.spectator = false;
            tree.setTarget(player);
            check(tree.isDisguised(), "new encounter");
            arrow.setOwner(player);
            arrow.setPos(x, y + 1, z + 1);
            check(
                    tree.hurt(level.damageSources().arrow(arrow, player), 2)
                            && tree.isAwake()
                            && tree.getTarget() == player,
                    "ranged hit wakes and targets shooter");
            double before = tree.distanceToSqr(player);
            advance(tree, 16);
            check(tree.isAwake() && tree.distanceToSqr(player) < before, "pursue shooter");
        } finally {
            tree.discard();
            player.discard();
            arrow.discard();
        }
        System.out.println(
                "TREANT_AI_OK disguise, 8-tick contact, 20-tick alternation, dodge, reset, pursue"
                        + " shooter");
    }
}
