package dev.purifiedundead.mixin;

import dev.purifiedundead.blightedarmaments.IronUltimates;
import dev.purifiedundead.blightedarmaments.UltimateArt;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Native scrolls and arbitrary spellbooks share this constructor when loading old slots. */
@Pseudo
@Mixin(targets = "io.redspace.ironsspellbooks.api.spells.SpellData", remap = false)
abstract class UltimateScrollLevelMixin {
    @ModifyVariable(
            method = "<init>(Lio/redspace/ironsspellbooks/api/spells/AbstractSpell;IZ)V",
            at = @At("LOAD"),
            argsOnly = true,
            ordinal = 0)
    private int purifiedUndead$upgradeLegacyLevel(
            int stored, AbstractSpell spell, int level, boolean locked) {
        return stored < UltimateArt.BASE_LEVEL && spell instanceof IronUltimates.ArtSpell
                ? UltimateArt.BASE_LEVEL
                : stored;
    }
}
