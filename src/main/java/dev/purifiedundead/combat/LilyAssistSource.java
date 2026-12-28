package dev.purifiedundead.combat;

import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;

/** Player attack for damage filters and kill credit. Keep it indirect so direct melee
 * listeners cannot cast another combo or roll a second direct-hit critical. */
public final class LilyAssistSource extends DamageSource {
    private final double penetration;

    LilyAssistSource(ServerPlayer owner, double penetration) {
        super(owner.level().registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                .getHolderOrThrow(DamageTypes.PLAYER_ATTACK), null, owner);
        this.penetration = penetration;
    }

    public float effectiveArmor(float armor) {
        return LilyDamage.armor(armor, penetration);
    }
}
