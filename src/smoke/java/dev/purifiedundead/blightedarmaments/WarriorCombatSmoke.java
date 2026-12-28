package dev.purifiedundead.blightedarmaments;

import com.mojang.authlib.GameProfile;
import dev.purifiedundead.combat.HoenirCombatEvents;
import dev.purifiedundead.combat.ModDamageTypes;
import dev.purifiedundead.config.PurifiedUndeadConfig;
import dev.purifiedundead.content.ModItems;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.util.FakePlayer;
import top.theillusivec4.curios.api.CuriosApi;

/** Only invoked in EleineOrbSmoke's disposable test world. */
final class WarriorCombatSmoke {
    // Loader fake players reject PvP and are invulnerable. Observe the spell's
    // actual calls to hurt, independent of post-hit defenses and spawn immunity.
    private static final class Probe extends FakePlayer {
        boolean allowPvp = true;
        boolean creative;
        boolean spectator;
        float incoming;
        int hits;

        Probe(ServerLevel level, String name) {
            super(level, new GameProfile(UUID.randomUUID(), name));
            setHealth(10);
        }

        @Override public boolean canHarmPlayer(Player other) { return allowPvp; }
        @Override public boolean isCreative() { return creative; }
        @Override public boolean isSpectator() { return spectator; }

        @Override
        public boolean hurt(DamageSource source, float damage) {
            incoming = damage;
            hits++;
            return true;
        }
    }

    static void run(ServerLevel level) {
        var owner = new Probe(level, "WarriorProbe");
        var spawn = level.getSharedSpawnPos();
        owner.setPos((spawn.getX() & ~15) + 8, 176, (spawn.getZ() & ~15) + 8);
        owner.setYRot(0);
        owner.setXRot(0);
        var slots = CuriosApi.getCuriosInventory(owner).orElseThrow(IllegalStateException::new).getCurios();
        slots.get("ancient_contract").getStacks().setStackInSlot(
                0, new ItemStack(ModItems.ANCIENT_CONTRACT.get()));
        var warriors = slots.get("undead_warrior").getStacks();
        if (warriors.getSlots() < 3) warriors.grow(3 - warriors.getSlots());
        warriors.setStackInSlot(0, new ItemStack(ModItems.FADEN_WARRIOR.get()));
        warriors.setStackInSlot(1, new ItemStack(ModItems.HOENIR_WARRIOR.get()));
        warriors.setStackInSlot(2, new ItemStack(ModItems.GUARDIAN_WARRIORS.get()));

        var ally = new Probe(level, "TeamProbe");
        var board = level.getServer().getScoreboard();
        var team = board.addPlayerTeam("pu_warrior_test");
        try {
            board.addPlayerToTeam(owner.getScoreboardName(), team);
            board.addPlayerToTeam(ally.getScoreboardName(), team);
            attacks(level, owner, ally);
            howl(level, owner, ally);
        } finally {
            board.removePlayerTeam(team);
        }
    }

    private static void attacks(ServerLevel level, Probe owner, Probe other) {
        var v = EntityType.COW.create(level);
        v.setPos(owner.position().add(0, 0, 4));
        v.getAttribute(Attributes.MAX_HEALTH).setBaseValue(200);
        v.setHealth(200);
        var chance = PurifiedUndeadConfig.VALUES.fadenPoisonChance;
        double original = chance.get();
        try {
            check(level.addFreshEntity(v), "target spawn");
            chance.set(1D);
            for (var source : new DamageSource[] {
                    ModDamageTypes.ferinAssist(level, owner),
                    ModDamageTypes.ulvFollowUp(level, owner),
                    ModDamageTypes.eleineMagicOrb(level, v, owner),
                    owner.damageSources().indirectMagic(null, owner)}) {
                check(SpiritCombat.hit(v, source, 4), "derived attack landed");
                check(v.hasEffect(MobEffects.POISON) && HoenirCombatEvents.hasMark(owner, v)
                        && !HoenirCombatEvents.hasMark(other, v), "owner effects " + source);
                v.removeEffect(MobEffects.POISON);
                HoenirCombatEvents.consumeMark(owner, v);
            }
            check(!owner.getPersistentData().contains("purified_undead:ferin_state"), "recursive assist");
            for (var source : new DamageSource[] {
                    owner.damageSources().magic(), ModDamageTypes.ulvBlight(level),
                    ModDamageTypes.ferinAssist(level, other)}) {
                check(SpiritCombat.hit(v, source, 4), "control attack landed");
                check(!v.hasEffect(MobEffects.POISON) && !HoenirCombatEvents.hasMark(owner, v)
                        && !HoenirCombatEvents.hasMark(other, v), "unattributed or unequipped " + source);
            }
            var board = level.getServer().getScoreboard();
            board.addPlayerToTeam(v.getScoreboardName(), board.getPlayerTeam("pu_warrior_test"));
            check(SpiritCombat.hit(v, ModDamageTypes.ferinAssist(level, owner), 4), "ally hit");
            check(!v.hasEffect(MobEffects.POISON) && !HoenirCombatEvents.hasMark(owner, v), "ally effects");
            board.removePlayerFromTeam(v.getScoreboardName());

            // Both attacks and both mark expirations occur in the very same tick.
            cast(owner, UltimateArt.THORN_CLEAVE, 5).discard();
            var first = HoenirCombatEvents.currentMark(owner, v);
            check(first != null && v.hasEffect(MobEffects.POISON), "first cleave leaves a mark");
            v.removeEffect(MobEffects.POISON);
            chance.set(0D);
            cast(owner, UltimateArt.THORN_CLEAVE, 5).discard();
            var second = HoenirCombatEvents.currentMark(owner, v);
            check(second != null && first != second && !v.hasEffect(MobEffects.POISON),
                    "cleave retains refreshed mark and honors zero poison chance");
            System.out.println("WARRIOR_ATTACKS_OK");
        } finally {
            chance.set(original);
            HoenirCombatEvents.consumeMark(owner, v);
            v.discard();
        }
    }

    private static UltimateCast cast(Probe owner, UltimateArt art, int rank) {
        owner.getPersistentData().remove("purified_undead:ultimate/" + art.id);
        check(UltimateCast.cast(owner, art, rank, 1F), "cast " + art);
        return owner.level().getEntitiesOfClass(UltimateCast.class, owner.getBoundingBox().inflate(8),
                e -> !e.isRemoved() && e.art() == art && e.rank() == rank).get(0);
    }

    private static void howl(ServerLevel level, Probe owner, Probe ally) {
        var enemy = new Probe(level, "HostileProbe");
        var wolf = EntityType.WOLF.create(level);
        wolf.setTame(true);
        wolf.setOwnerUUID(owner.getUUID());
        wolf.setHealth(5);
        var low = cast(owner, UltimateArt.BLIGHTED_HOWL, 8);
        var high = cast(owner, UltimateArt.BLIGHTED_HOWL, 9);
        try {
            for (var friend : new LivingEntity[] {owner, ally, wolf}) {
                float health = friend.getHealth();
                low.howlPulse(owner, friend, true, .1F);
                check(friend.getHealth() > health && friend.hasEffect(MobEffects.DAMAGE_BOOST),
                        "allied heal and strength");
            }
            check(owner.hits == 0 && ally.hits == 0, "friendly fire");
            low.howlPulse(owner, enemy, false, .1F);
            check(enemy.hits == 0 && enemy.getHealth() == 10 && !enemy.hasEffect(MobEffects.DAMAGE_BOOST),
                    "low rank enemy inside");
            low.howlPulse(owner, enemy, true, .1F);
            check(enemy.hits == 1 && enemy.incoming > 0, "low rank enemy edge");
            high.howlPulse(owner, enemy, false, .1F);
            check(enemy.hits == 2 && Math.abs(enemy.incoming - enemy.getMaxHealth() * .1F) < 1e-5,
                    "rank nine interior burn");
            high.howlPulse(owner, enemy, true, .1F);
            check(enemy.hits == 3 && enemy.incoming > enemy.getMaxHealth() * .1F,
                    "rank nine merged edge burn");
            owner.allowPvp = false;
            high.howlPulse(owner, enemy, true, .1F);
            owner.allowPvp = true;
            enemy.creative = true;
            low.howlPulse(owner, enemy, true, .1F);
            enemy.creative = false;
            enemy.spectator = true;
            high.howlPulse(owner, enemy, true, .1F);
            check(enemy.hits == 3 && enemy.getHealth() == 10 && !enemy.hasEffect(MobEffects.DAMAGE_BOOST),
                    "protected non-allies receive neither damage nor benefits");
            System.out.println("HOWL_ALLIES_OK");
        } finally {
            low.discard();
            high.discard();
            wolf.discard();
        }
    }

    private static void check(boolean ok, String label) {
        if (!ok) throw new AssertionError("Warrior combat: " + label);
    }
}
