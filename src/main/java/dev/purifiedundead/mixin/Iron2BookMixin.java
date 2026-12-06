package dev.purifiedundead.mixin;

import dev.purifiedundead.blightedarmaments.IronLegacyItems;

import net.minecraft.world.item.ItemStack;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "io.redspace.ironsspellbooks.capabilities.spellbook.SpellBookData", remap = false)
abstract class Iron2BookMixin {
    @Inject(method = "getSpellBookData", at = @At("HEAD"))
    private static void purifiedUndead$initialBook(ItemStack stack, CallbackInfoReturnable<?> cir) {
        IronLegacyItems.initializeBook(stack);
    }
}
