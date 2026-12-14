package dev.purifiedundead.content.effect;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import static dev.purifiedundead.blightedarmaments.ArsenalConfig.*;

public final class BleedingEffect extends MobEffect {
    public BleedingEffect() {
        super(MobEffectCategory.HARMFUL, 0xB12138);
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return duration % BLEED_INTERVAL == 0;
    }

    @Override
    public void applyEffectTick(LivingEntity target, int amplifier) {
        if (!target.level().isClientSide() && BLEED_DAMAGE > 0)
            target.hurt(
                    target.damageSources().magic(), BLEED_DAMAGE * (1 + Math.min(255, amplifier)));
    }
}
