package dev.purifiedundead.keepsake;

import dev.purifiedundead.config.PurifiedUndeadConfig;
import dev.purifiedundead.content.ModEffects;
import dev.purifiedundead.content.item.AncientContractItem;
import dev.purifiedundead.content.relic.LostKeepsakeItem;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import top.theillusivec4.curios.api.CuriosApi;

import static dev.purifiedundead.keepsake.KeepsakeConfig.*;

/** The relic owns gameplay. Only the adapter knows the companion entity and its movement states. */
public final class Keepsake {
    public interface Companion {
        Vec3 position(ServerPlayer player);
        default float heading(ServerPlayer player) { return player.getYRot(); }
        default void riding(ServerPlayer player, boolean enabled) {}
        void pray(ServerPlayer player);
    }

    private static Companion companion;
    private static final String KEY = "purified_undead:lost_keepsake";
    private static final java.util.UUID ARMOR = java.util.UUID.fromString("021afc55-03b3-47b6-a99f-c69d112d0089");
    private static final java.util.UUID STEP = java.util.UUID.fromString("a0203518-bc3d-47b9-8265-7b35396d5329");

    public static void bind(Companion adapter) {
        companion = adapter;
    }

    public static Vec3 position(ServerPlayer p) {
        return companion == null ? null : companion.position(p);
    }

    static float heading(ServerPlayer player) {
        return companion == null ? player.getYRot() : companion.heading(player);
    }

    /** Return the first functional slot. Duplicate relics never multiply passives or charges. */
    public static ItemStack worn(ServerPlayer p) {
        if (p == null || p.isRemoved() || p.isSpectator()
                || !PurifiedUndeadConfig.get(PurifiedUndeadConfig.VALUES.whiteWitchRelicsEnabled)
                || !PurifiedUndeadConfig.get(PurifiedUndeadConfig.VALUES.keepsakeFollow)) return ItemStack.EMPTY;
        var inv = CuriosApi.getCuriosInventory(p).orElse(null);
        if (inv == null) return ItemStack.EMPTY;
        var slots = inv.getCurios().get(AncientContractItem.WHITE_WITCH_RELIC_SLOT_ID);
        if (slots == null) return ItemStack.EMPTY;
        var worn = slots.getStacks();
        for (int i = 0; i < worn.getSlots(); ++i) {
            var stack = worn.getStackInSlot(i);
            if (!stack.isEmpty() && stack.getItem() instanceof LostKeepsakeItem) return stack;
        }
        return ItemStack.EMPTY;
    }

    public static int activeMask(ServerPlayer p) {
        var stack = worn(p);
        return stack.isEmpty() ? -1 : KeepsakeSlots.mask(stack);
    }

    public static boolean halfBlighted(ServerPlayer p) {
        return fullBlight() && activeMask(p) == (1 << KeepsakeSlots.SIZE) - 1;
    }

    private static void modifier(AttributeInstance attr, java.util.UUID key, double amount) {
        if (attr == null) return;
        var old = attr.getModifier(key);
        if (old != null) {
            if (old.getAmount() == amount) return;
            attr.removeModifier(key);
        }
        if (amount != 0) attr.addTransientModifier(new AttributeModifier(key, "Lost keepsake", amount,
                AttributeModifier.Operation.ADDITION));
    }

    // Store time worn on the player. Moving stacks and opening the menu cannot reset or duplicate it.
    private static CompoundTag data(ServerPlayer p) {
        var root = p.getPersistentData();
        if (!root.contains(KEY, 10)) root.put(KEY, new CompoundTag());
        return root.getCompound(KEY);
    }

    @SubscribeEvent
    public void clonePlayer(PlayerEvent.Clone event) {
        var old = event.getOriginal().getPersistentData();
        if (old.contains(KEY, 10)) event.getEntity().getPersistentData().put(KEY, old.getCompound(KEY).copy());
    }

    public static int charges(ServerPlayer p) {
        return Math.max(0, Math.min(prayerCapacity(), p.getPersistentData().getCompound(KEY).getInt("charges")));
    }

    public static int remaining(ServerPlayer p) {
        if (charges(p) >= prayerCapacity()) return 0;
        return Math.max(1, prayerInterval() - Math.max(0, p.getPersistentData().getCompound(KEY).getInt("wornTicks")));
    }

    @SubscribeEvent
    public void tick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        for (ServerPlayer p : event.getServer().getPlayerList().getPlayers()) {
            int mask = p.isAlive() ? activeMask(p) : -1;
            int equipped = Math.max(0, mask);
            modifier(p.getAttribute(Attributes.ARMOR), ARMOR, (equipped & (1 << 1)) != 0 ? armorBonus() : 0);
            modifier(p.getAttribute(net.minecraftforge.common.ForgeMod.STEP_HEIGHT_ADDITION.get()), STEP,
                    (equipped & (1 << 11)) != 0 ? stepBonus() : 0);
            // The maiden unlocks a visual layer only. Reuse the validated mask, even
            // when she is the sole socket and there is no gameplay aura to tick.
            if (companion != null) companion.riding(p, (equipped & (1 << 3)) != 0);
            Vec3 origin = mask >= 0 ? position(p) : null;
            KeepsakeAura.tick(p, origin, mask);
            if (mask < 0) continue;
            var state = data(p);
            int period = longingTicks();
            if ((mask & (1 << 6)) != 0 && period > 0 && p.tickCount % period == 0) {
                p.addEffect(new MobEffectInstance(ModEffects.DISTANT_LONGING.get(), period, 0));
            }
            if (origin == null) continue;
            int current = charges(p);
            if (current != state.getInt("charges")) state.putInt("charges", current);
            if (current < prayerCapacity()) {
                int ticks = Math.max(0, state.getInt("wornTicks"));
                if (ticks >= prayerInterval() - 1) {
                    state.putInt("charges", current + 1);
                    state.putInt("wornTicks", 0);
                } else state.putInt("wornTicks", ticks + 1);
            }
            if (!low(p)) state.remove("low");
            else if (!state.getBoolean("low")) spend(p, state, mask, false);
        }
    }

    private static boolean low(ServerPlayer p) {
        return p.getHealth() < p.getMaxHealth() * prayerThreshold();
    }

    public static boolean tryPrayer(ServerPlayer p) {
        if (p == null || !p.isAlive() || !low(p) || position(p) == null
                || p.serverLevel().getServer().getPlayerList().getPlayer(p.getUUID()) != p) return false;
        int mask = activeMask(p);
        if (mask < 0) return false;
        var state = data(p);
        return !state.getBoolean("low") && spend(p, state, mask, false);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void rescue(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || !rescueEnabled()
                || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                || position(p) == null || charges(p) == 0) return;
        int mask = activeMask(p);
        if (mask >= 0 && spend(p, data(p), mask, true)) event.setCanceled(true);
    }

    private static boolean spend(ServerPlayer p, CompoundTag state, int mask, boolean rescue) {
        int current = charges(p);
        if (current < 1) return false;
        state.putInt("charges", current - 1);
        state.putBoolean("low", true);
        if (rescue) {
            p.setHealth(Math.min(1F, p.getMaxHealth()));
            dev.purifiedundead.progress.HardcoreBlightRescue.onSaved(p);
        }
        int bonus = (mask & (1 << 14)) != 0 ? shieldBonus() : 0;
        int shield = (rescue ? rescueAbsorptionLevel() : absorptionLevel()) + bonus;
        int regen = (rescue ? rescueRegenerationLevel() : regenerationLevel()) + bonus;
        p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, prayerDuration(), shield - 1));
        p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, prayerDuration(), regen - 1));
        companion.pray(p);
        return true;
    }
}
