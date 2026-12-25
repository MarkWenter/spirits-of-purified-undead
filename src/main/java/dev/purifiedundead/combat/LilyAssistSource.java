package dev.purifiedundead.combat;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;

/** Retain the owner and Ferin damage type, never a direct player or maid attack. */
public final class LilyAssistSource extends DamageSource {
    private final double penetration;

    LilyAssistSource(ServerPlayer owner, double penetration) {
        super(ModDamageTypes.ferinAssist(owner.level(), owner).typeHolder(), null, owner);
        this.penetration = penetration;
    }

    public float effectiveArmor(float armor) {
        return LilyDamage.armor(armor, penetration);
    }
}
