package dev.purifiedundead.combat;

import dev.purifiedundead.content.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/** Server-owned swing snapshot; a scoped context supplies delayed melee state without mutating the player. */
public final class GuardianWaveCombat {
    public record State(
            ServerPlayer owner,
            boolean falling,
            boolean sprinting,
            float strength,
            float baseDamage,
            float critical) {}

    private static final ThreadLocal<State> ACTIVE = new ThreadLocal<>();
    private static final String LAST = "purified_undead:guardian_wave_tick";

    public static boolean active() {
        return ACTIVE.get() != null;
    }

    public static boolean falling(Player p) {
        var s = ACTIVE.get();
        return s != null && s.owner() == p ? s.falling() : p.fallDistance > 0 && !p.onGround();
    }

    public static boolean sprinting(Player p) {
        var s = ACTIVE.get();
        return s != null && s.owner() == p ? s.sprinting() : p.isSprinting();
    }

    public static void with(State state, Runnable hit) {
        var previous = ACTIVE.get();
        ACTIVE.set(state);
        try {
            hit.run();
        } finally {
            if (previous == null) ACTIVE.remove();
            else ACTIVE.set(previous);
        }
    }

    public static void swing(ServerPlayer p) {
        swing(p, 0);
    }

    public static boolean canEmit(net.minecraft.world.item.ItemStack weapon) {
        return weapon.is(ModItems.BLIGHTED_GUARDIAN.get()) || socketedMelee(weapon);
    }

    public static boolean socketedMelee(net.minecraft.world.item.ItemStack weapon) {
        return net.minecraftforge.fml.ModList.get().isLoaded("tetra")
                && dev.purifiedundead.compat.TetraGuardianSocket.active(weapon);
    }

    public static void swing(ServerPlayer p, int shot) {
        swing(p, shot, false);
    }

    /** Server animation start only. Never routed from the client wave packet. */
    public static void chargedCombo(ServerPlayer p) {
        swing(p, 0, true);
    }

    private static void swing(ServerPlayer p, int shot, boolean chargedCombo) {
        if (shot < 0) return;
        if (!p.isAlive()
                || p.isSpectator()
                || p.isUsingItem()
                || !canEmit(p.getMainHandItem())
                || p.hasEffect(ModEffects.STUNNED.get())) return;
        long now = p.serverLevel().getGameTime();
        var data = p.getPersistentData();
        long previous = data.contains(LAST) ? data.getLong(LAST) : Long.MIN_VALUE;
        if (!GuardianCharge.elapsed(previous, now, p.getCurrentItemAttackStrengthDelay())) return;
        if (!chargedCombo && !GuardianCharge.full(p) && !GuardianCharge.atContact(p)) return;
        float base =
                (float)
                        p.getAttributeValue(
                                net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
        if (!Float.isFinite(base) || base <= 0) return;
        boolean falling = p.fallDistance > 0 && !p.onGround();
        boolean vanillaCrit =
                falling
                        && !p.isSprinting()
                        && !p.onClimbable()
                        && !p.isInWater()
                        && !p.hasEffect(net.minecraft.world.effect.MobEffects.BLINDNESS)
                        && !p.isPassenger();
        if (vanillaCrit) base *= 1.5F;
        var wave = ModEntities.GUARDIAN_WAVE.get().create(p.serverLevel());
        if (wave != null) {
            wave.launch(
                    new State(
                            p,
                            falling,
                            p.isSprinting(),
                            1F,
                            base,
                            FerinCombatEvents.rollStageCritical(p).multiplier()),
                    p.getMainHandItem().copy(),
                    shot);
            if (!p.serverLevel().addFreshEntity(wave)) return;
            data.putLong(LAST, now);
            if (p.getMainHandItem().is(ModItems.BLIGHTED_GUARDIAN.get())) {
                dev.purifiedundead.blightedarmaments.SpiritSounds.wave(p);
            }
        }
    }

    private GuardianWaveCombat() {}
}
