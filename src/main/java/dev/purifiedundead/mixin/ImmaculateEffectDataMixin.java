package dev.purifiedundead.mixin;

import dev.purifiedundead.blightedarmaments.ImmaculateSealData;
import dev.purifiedundead.content.ModEffects;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MobEffectInstance.class)
abstract class ImmaculateEffectDataMixin implements ImmaculateSealData {
    @Unique private static final String purifiedUndead$KEY = "purified_undead:sealed_benefits";
    @Unique private Set<ResourceLocation> purifiedUndead$seals;

    public boolean immaculate$contains(ResourceLocation id) {
        return purifiedUndead$seals != null && purifiedUndead$seals.contains(id);
    }

    public boolean immaculate$add(ResourceLocation id) {
        if (purifiedUndead$seals == null) purifiedUndead$seals = new HashSet<>();
        return purifiedUndead$seals.add(id);
    }

    public void immaculate$remove(ResourceLocation id) {
        if (purifiedUndead$seals != null) purifiedUndead$seals.remove(id);
    }

    public boolean immaculate$isEmpty() {
        return purifiedUndead$seals == null || purifiedUndead$seals.isEmpty();
    }

    @Inject(method = "save", at = @At("RETURN"))
    private void purifiedUndead$save(
            CompoundTag input, CallbackInfoReturnable<CompoundTag> result) {
        if (immaculate$isEmpty()) return;
        var tag = result.getReturnValue();
        ListTag list = new ListTag();
        for (var id : purifiedUndead$seals) list.add(StringTag.valueOf(id.toString()));
        tag.put(purifiedUndead$KEY, list);
    }

    @Inject(method = "load", at = @At("RETURN"))
    private static void purifiedUndead$load(
            CompoundTag tag, CallbackInfoReturnable<MobEffectInstance> result) {
        var instance = result.getReturnValue();
        if (!tag.contains(purifiedUndead$KEY, Tag.TAG_LIST)
                || instance == null
                || instance.getEffect() != ModEffects.IMMACULATE.get()) return;
        var table = (ImmaculateSealData) instance;
        var list = tag.getList(purifiedUndead$KEY, Tag.TAG_STRING);
        for (int i = 0; i < list.size(); i++) {
            var id = ResourceLocation.tryParse(list.getString(i));
            if (id != null && BuiltInRegistries.MOB_EFFECT.containsKey(id))
                table.immaculate$add(id);
        }
    }
}
