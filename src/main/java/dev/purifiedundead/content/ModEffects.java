package dev.purifiedundead.content;

import dev.purifiedundead.PurifiedUndead;
import dev.purifiedundead.content.effect.StunnedEffect;
import dev.purifiedundead.content.effect.BlightedTransformationEffect;
import net.minecraft.world.effect.MobEffect;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEffects {
    private static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, PurifiedUndead.MOD_ID);

    public static final RegistryObject<MobEffect> STUNNED =
            EFFECTS.register("stunned", StunnedEffect::new);
    public static final RegistryObject<MobEffect> BLIGHTED_TRANSFORMATION =
            EFFECTS.register("blighted_transformation", BlightedTransformationEffect::new);

    public static final RegistryObject<MobEffect> IMMACULATE =
            EFFECTS.register("immaculate", () -> new MobEffect(net.minecraft.world.effect.MobEffectCategory.HARMFUL, 0x488AC8) {});

    public static final RegistryObject<MobEffect> DISTANT_LONGING =
            EFFECTS.register("distant_longing", () -> new MobEffect(
                    net.minecraft.world.effect.MobEffectCategory.BENEFICIAL, 0xC2774C) {});

    public static final RegistryObject<MobEffect> BLEEDING =
            EFFECTS.register("bleeding", dev.purifiedundead.content.effect.BleedingEffect::new);
    public static final RegistryObject<MobEffect> CORROSION =
            EFFECTS.register("corrosion", () -> new MobEffect(net.minecraft.world.effect.MobEffectCategory.HARMFUL, 0x86283F) {});

    private ModEffects() {}

    public static void register(IEventBus modBus) {
        EFFECTS.register(modBus);
    }
}
