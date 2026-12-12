package dev.purifiedundead.blightedarmaments;

import dev.purifiedundead.util.FailureIsolation;
import net.minecraft.core.registries.BuiltInRegistries;
import dev.purifiedundead.content.ModEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Direct melee removes one benefit and records it on the active, milk-curable status. */
public final class ImmaculateSeals {
    private static final int DURATION =
            ImmaculateTools.CONFIG.integer("swordSealDurationTicks", 3600, 1, 72000);
    private static final String LEGACY_KEY = "purified_undead:immaculate_seals";

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onMelee(LivingDamageEvent event) {
        var target = event.getEntity();
        var source = event.getSource();
        if (!ImmaculateTools.SEAL
                || target.level().isClientSide
                || !(event.getAmount() > 0)
                || !(source.getDirectEntity() instanceof LivingEntity attacker)
                || attacker != source.getEntity()
                || !(source.is(DamageTypes.PLAYER_ATTACK)
                    || source.is(DamageTypes.MOB_ATTACK)
                    || source.is(DamageTypes.MOB_ATTACK_NO_AGGRO))) return;
        var stack = attacker.getMainHandItem();
        if (stack.is(ImmaculateTools.SWORD.get()) || tetraSeal(stack)) strike(target);
    }

    private static boolean tetraSeal(net.minecraft.world.item.ItemStack stack) {
        if (stack.isEmpty() || !net.minecraftforge.fml.ModList.get().isLoaded("tetra")) return false;
        try {
            return dev.purifiedundead.compat.TetraMaterialTraits.immaculate(stack);
        } catch (RuntimeException | LinkageError failure) {
            FailureIsolation.report("Tetra immaculate trait", failure);
            return false;
        }
    }

    private static void strike(LivingEntity target) {
        for (var instance : target.getActiveEffects()) {
            var effect = instance.getEffect();
            if (effect.getCategory() != MobEffectCategory.BENEFICIAL) continue;
            ResourceLocation id = BuiltInRegistries.MOB_EFFECT.getKey(effect);
            if (id == null) continue;
            var marker = ModEffects.IMMACULATE.get();
            var active = target.getEffect(marker);
            boolean fresh = active == null;
            if (fresh) {
                target.addEffect(new MobEffectInstance(marker, DURATION));
                active = target.getEffect(marker);
                if (active == null) return;
            }
            var table = (ImmaculateSealData) active;
            // Some effect-removal listeners immediately try to reapply the removed effect.
            boolean inserted = table.immaculate$add(id);
            try {
                target.removeEffect(effect);
            } finally {
                if (target.hasEffect(effect)) {
                    if (inserted) table.immaculate$remove(id);
                    if (fresh && table.immaculate$isEmpty() && target.getEffect(marker) == active)
                        target.removeEffect(marker);
                }
            }
            if (!fresh && !target.hasEffect(effect) && target.getEffect(marker) == active)
                target.addEffect(new MobEffectInstance(marker, DURATION, active.getAmplifier()));
            return;
        }
    }

    public static boolean isSealed(LivingEntity target, ResourceLocation effect) {
        var active = target.getEffect(ModEffects.IMMACULATE.get());
        return active != null && ((ImmaculateSealData) active).immaculate$contains(effect);
    }

    private static boolean denies(MobEffectEvent event) {
        var target = event.getEntity();
        if (target.level().isClientSide) return false;
        var active = target.getEffect(ModEffects.IMMACULATE.get());
        if (active == null || event.getEffectInstance() == null) return false;
        var effect = event.getEffectInstance().getEffect();
        var id = BuiltInRegistries.MOB_EFFECT.getKey(effect);
        return id != null && ((ImmaculateSealData) active).immaculate$contains(id);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void applicable(MobEffectEvent.Applicable event) {
        if (denies(event)) event.setResult(net.minecraftforge.eventbus.api.Event.Result.DENY);
    }

    @SubscribeEvent
    public static void forgetPermanentSeals(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide
                && event.getEntity() instanceof LivingEntity target
                && (event.loadedFromDisk()
                        || target instanceof net.minecraft.world.entity.player.Player))
            target.getPersistentData().remove(LEGACY_KEY);
    }

    static void register() {
        var bus = net.minecraftforge.common.MinecraftForge.EVENT_BUS;
        bus.register(ImmaculateSeals.class);
        if (!net.minecraftforge.fml.ModList.get().isLoaded("l2library")) return;
        // L2's forced path writes directly to activeEffects after its own veto event.
        try {
            var forced =
                    Class.forName(
                                    "dev.xkmc.l2library.base.effects.ForceAddEffectEvent",
                                    false,
                                    ImmaculateSeals.class.getClassLoader())
                            .asSubclass(MobEffectEvent.class);
            bus.addListener(
                    EventPriority.LOWEST,
                    false,
                    forced,
                    event -> {
                        if (denies(event))
                            event.setResult(net.minecraftforge.eventbus.api.Event.Result.DENY);
                    });
        } catch (ClassNotFoundException | RuntimeException | LinkageError incompatible) {
            com.mojang.logging.LogUtils.getLogger()
                    .warn("L2 forced effect hook unavailable", incompatible);
        }
    }

    private ImmaculateSeals() {}
}
