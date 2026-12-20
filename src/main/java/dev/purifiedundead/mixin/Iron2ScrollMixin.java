package dev.purifiedundead.mixin;

import dev.purifiedundead.blightedarmaments.IronLegacyItems;
import dev.purifiedundead.blightedarmaments.IronUltimates;
import dev.purifiedundead.blightedarmaments.UltimateArt;

import io.redspace.ironsspellbooks.api.spells.AbstractSpell;

import net.minecraft.world.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "io.redspace.ironsspellbooks.capabilities.spell.SpellData", remap = false)
abstract class Iron2ScrollMixin {
    // Books and loose scrolls both deserialize through this constructor in Iron 2.x.
    @ModifyVariable(
            method = "<init>(Lio/redspace/ironsspellbooks/api/spells/AbstractSpell;I)V",
            at = @At("LOAD"),
            argsOnly = true,
            ordinal = 0)
    private int purifiedUndead$minimumRank(int stored, AbstractSpell spell, int rank) {
        return spell instanceof IronUltimates.ArtSpell
                ? Math.max(stored, UltimateArt.BASE_LEVEL)
                : stored;
    }

    @Inject(method = "getSpellData", at = @At("HEAD"))
    private static void purifiedUndead$initialScroll(
            ItemStack stack, CallbackInfoReturnable<?> cir) {
        IronLegacyItems.initializeScroll(stack);
    }

    @Inject(method = "hasSpellData", at = @At("HEAD"))
    private static void purifiedUndead$initialPresence(
            ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        IronLegacyItems.initializeScroll(stack);
    }
}
