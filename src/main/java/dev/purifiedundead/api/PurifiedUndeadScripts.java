package dev.purifiedundead.api;

import dev.purifiedundead.blightedarmaments.BreathgoldSettings;
import dev.purifiedundead.blightedrain.BlightedRainData;
import dev.purifiedundead.blightedrain.RainExposure;
import dev.purifiedundead.respiteupdate.forest.ForestApi;
import dev.purifiedundead.respiteupdate.forest.ForestRain;
import dev.purifiedundead.config.PurifiedUndeadConfig;
import dev.purifiedundead.keepsake.Keepsake;
import dev.purifiedundead.keepsake.KeepsakeConfig;
import dev.purifiedundead.keepsake.KeepsakeSlots;
import dev.purifiedundead.content.ModItems;
import dev.purifiedundead.content.item.AncientContractItem;
import dev.purifiedundead.content.relic.RelicEvents;
import dev.purifiedundead.content.relic.RelicRules;
import dev.purifiedundead.content.item.PurificationEyeItem;
import dev.purifiedundead.foundry.FoundryRecipes;
import dev.purifiedundead.progress.ContractProgressService;
import dev.purifiedundead.slate.MemoryStorage;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import top.theillusivec4.curios.api.CuriosApi;

/**
 * Stable entry points for trusted server_scripts. No script-engine classes on the mod classpath.
 */
public final class PurifiedUndeadScripts {
    private PurifiedUndeadScripts() {}

    public static boolean isTiredHeart(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.is(ModItems.TIRED_HEART.get());
    }

    /** Physical slot occupancy, independent of weather and the relic master switch. */
    public static boolean tiredHeartEquipped(ServerPlayer player) {
        if (player == null) return false;
        requireServerThread(player.serverLevel());
        return CuriosApi.getCuriosInventory(player).map(inventory -> {
            var relics = inventory.getCurios().get(AncientContractItem.WHITE_WITCH_RELIC_SLOT_ID);
            if (relics == null) return false;
            var stacks = relics.getStacks();
            for (int i = 0; i < stacks.getSlots(); i++)
                if (isTiredHeart(stacks.getStackInSlot(i))) return true;
            return false;
        }).orElse(false);
    }

    /** Per-copy bonus as a fraction, before global scaling. */
    public static double tiredHeartDamageBonus() {
        return RelicRules.tiredHeartDamageBonus();
    }

    /** The complete Tired Heart factor the next player-attributed hit would receive. */
    public static double tiredHeartDamageMultiplier(ServerPlayer player) {
        if (player == null) return 1;
        requireServerThread(player.serverLevel());
        return RelicEvents.tiredHeartMultiplier(player);
    }

    public static boolean tiredHeartActive(ServerPlayer player) {
        return tiredHeartDamageMultiplier(player) > 1;
    }

    public static boolean lostKeepsakeActive(ServerPlayer player) {
        if (player == null) return false;
        requireServerThread(player.serverLevel());
        return dev.purifiedundead.content.relic.LostKeepsakeItem.active(player);
    }

    public static boolean isLostKeepsake(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.is(ModItems.LOST_KEEPSAKE.get());
    }

    /** Zero-based slots. Never return the live Curios stack or its mutable contents. */
    public static ItemStack keepsakeSpirit(ItemStack stack, int slot) {
        if (!isLostKeepsake(stack) || slot < 0 || slot >= KeepsakeSlots.SIZE) return ItemStack.EMPTY;
        return KeepsakeSlots.get(stack, slot);
    }

    public static ItemStack keepsakeRequirement(int slot) {
        return slot < 0 || slot >= KeepsakeSlots.SIZE ? ItemStack.EMPTY : new ItemStack(KeepsakeSlots.required(slot));
    }

    public static int keepsakeMask(ServerPlayer player) {
        if (player == null) return -1;
        requireServerThread(player.serverLevel());
        return Keepsake.activeMask(player);
    }

    public static int lilyPrayerCharges(ServerPlayer player) {
        if (player == null) return 0;
        requireServerThread(player.serverLevel());
        return Keepsake.charges(player);
    }

    public static int lilyPrayerTicksRemaining(ServerPlayer player) {
        if (player == null) return 0;
        requireServerThread(player.serverLevel());
        return Keepsake.remaining(player);
    }

    public static boolean tryLilyPrayer(ServerPlayer player) {
        if (player == null) return false;
        requireServerThread(player.serverLevel());
        return Keepsake.tryPrayer(player);
    }

    public static boolean lilyCompanionPresent(ServerPlayer player) {
        if (player == null) return false;
        requireServerThread(player.serverLevel());
        return Keepsake.position(player) != null;
    }

    public static boolean isLilyAssist(net.minecraft.world.damagesource.DamageSource source) {
        return source instanceof dev.purifiedundead.combat.LilyAssistSource;
    }

    public static boolean lilyAssistEnabled() { return KeepsakeConfig.assistEnabled(); }
    public static double lilyAssistDamage() { return KeepsakeConfig.assistDamage(); }
    public static boolean keepsakeFullBlight() { return KeepsakeConfig.fullBlight(); }
    public static int lilyPrayerCapacity() { return KeepsakeConfig.prayerCapacity(); }
    public static int lilyPrayerInterval() { return KeepsakeConfig.prayerInterval(); }

    public static boolean isUngiftedPainting(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.is(ModItems.UNGIFTED_PAINTING.get());
    }

    public static boolean ungiftedPaintingEnabled() {
        return PurifiedUndeadConfig.get(PurifiedUndeadConfig.VALUES.eleineAcquisitionEnabled);
    }

    public static int ungiftedPaintingKillsRequired() {
        return PurifiedUndeadConfig.get(PurifiedUndeadConfig.VALUES.eleineDrownedKillsRequired);
    }

    public static int ungiftedPaintingKills(ServerPlayer player) {
        if (player == null) return 0;
        requireServerThread(player.serverLevel());
        return dev.purifiedundead.progress.ProgressManagement.snapshot(player).eleineDrownedKills();
    }

    public static boolean isPurificationEye(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.is(ModItems.EYE_OF_PURIFICATION.get());
    }

    public static boolean isForbiddenExperimentLog(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.is(ModItems.FORBIDDEN_EXPERIMENT_LOG.get());
    }

    public static boolean isWhitePriestessVessel(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.is(ModItems.WHITE_PRIESTESS_VESSEL.get());
    }

    public static boolean purificationEyeEnabled() {
        return PurifiedUndeadConfig.get(PurifiedUndeadConfig.VALUES.purificationEyeEnabled);
    }

    public static boolean purificationEyeCraftingEnabled() {
        return PurifiedUndeadConfig.get(PurifiedUndeadConfig.VALUES.purificationEyeCraftingEnabled);
    }

    public static int purificationEyeCooldownTicks() {
        return PurifiedUndeadConfig.get(PurifiedUndeadConfig.VALUES.purificationEyeCooldownTicks);
    }

    public static int purificationEyeRadius() {
        return PurifiedUndeadConfig.purificationEyeRadius();
    }

    /** A cheap readiness check. This does not perform a structure search. */
    public static boolean canUsePurificationEye(ServerPlayer player, boolean offHand) {
        if (player == null) return false;
        var level = player.serverLevel();
        requireServerThread(level);
        if (level.dimension() != Level.OVERWORLD
                || level.getServer().getPlayerList().getPlayer(player.getUUID()) != player) return false;
        var hand = offHand ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        var stack = player.getItemInHand(hand);
        return isPurificationEye(stack) && ((PurificationEyeItem) stack.getItem()).ready(player, hand);
    }

    /** Use the actual held eye. Failed searches do not consume it or start a cooldown. */
    public static boolean usePurificationEye(ServerPlayer player, boolean offHand) {
        if (!canUsePurificationEye(player, offHand)) return false;
        var hand = offHand ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
        return player.getItemInHand(hand).use(player.level(), player, hand).getResult().consumesAction();
    }

    public static boolean canCraftPurificationEye(ServerPlayer player) {
        if (player == null) return false;
        requireServerThread(player.serverLevel());
        return dev.purifiedundead.purification.PurificationEyeRecipe.unlocked(player);
    }

    /** Remaining regenerating uses, or -1 for items without spirit charges. */
    public static int spiritCharges(ItemStack stack) {
        return dev.purifiedundead.blightedarmaments.SpiritWeapons.charges(stack);
    }

    public static boolean setSpiritCharges(ServerPlayer player, ItemStack stack, int count) {
        requireServerThread(player.serverLevel());
        return dev.purifiedundead.blightedarmaments.SpiritWeapons.setCharges(stack, count);
    }

    public static boolean spiritActive(ServerPlayer player, String name) {
        requireServerThread(player.serverLevel());
        return dev.purifiedundead.blightedarmaments.SpiritSummons.active(player, name);
    }

    public static boolean dismissSpirit(ServerPlayer player, String name) {
        requireServerThread(player.serverLevel());
        return dev.purifiedundead.blightedarmaments.SpiritSummons.dismiss(player, name);
    }

    public static boolean useSpirit(ServerPlayer player, boolean offHand) {
        requireServerThread(player.serverLevel());
        var hand = offHand ? net.minecraft.world.InteractionHand.OFF_HAND
                : net.minecraft.world.InteractionHand.MAIN_HAND;
        var stack = player.getItemInHand(hand);
        if (!dev.purifiedundead.blightedarmaments.SpectralTools.usable(stack) || player.isUsingItem()
                || player.isSpectator() || !player.isAlive()
                || player.getCooldowns().isOnCooldown(stack.getItem())) return false;
        return stack.use(player.level(), player, hand).getResult().consumesAction();
    }

    /** Runs the same validation as the sprint/jump key. No client-supplied position or damage. */
    public static boolean useAirSpirit(ServerPlayer player) {
        requireServerThread(player.serverLevel());
        return dev.purifiedundead.combat.GuardianMovementService.useHeldBlade(player);
    }

    public static int corrosionLevel(net.minecraft.world.entity.LivingEntity target) {
        if (!(target.level() instanceof ServerLevel level)) return 0;
        requireServerThread(level);
        var effect = target.getEffect(dev.purifiedundead.content.ModEffects.CORROSION.get());
        return effect == null ? 0 : effect.getAmplifier() + 1;
    }

    public static int spiritChargeTicks(ItemStack stack) {
        return dev.purifiedundead.blightedarmaments.SpectralTools.chargeTicks(stack);
    }

    /** Releases an already charged held item. Targeting and cost stay in the normal use path. */
    public static boolean releaseSpirit(ServerPlayer player) {
        requireServerThread(player.serverLevel());
        if (!player.isUsingItem() || !player.isAlive() || player.isSpectator()) return false;
        var stack = player.getUseItem();
        int ticks = spiritChargeTicks(stack);
        if (ticks < 1 || player.getTicksUsingItem() < ticks
                || player.getItemInHand(player.getUsedItemHand()) != stack) return false;
        player.releaseUsingItem();
        return true;
    }

    public static int distantLongingTicks(net.minecraft.world.entity.LivingEntity entity) {
        if (!(entity.level() instanceof net.minecraft.server.level.ServerLevel level)) return 0;
        requireServerThread(level);
        var ward = entity.getEffect(dev.purifiedundead.content.ModEffects.DISTANT_LONGING.get());
        return ward == null ? 0 : ward.getDuration();
    }

    public static int breathgoldConversionTicks() {
        return BreathgoldSettings.CONVERSION_TICKS;
    }

    public static boolean immaculateEffectSealed(net.minecraft.world.entity.LivingEntity entity, String effectId) {
        if (!(entity.level() instanceof ServerLevel level)) return false;
        requireServerThread(level);
        var id = net.minecraft.resources.ResourceLocation.tryParse(effectId == null ? "" : effectId);
        return id != null && dev.purifiedundead.blightedarmaments.ImmaculateSeals.isSealed(entity, id);
    }

    /** Stable ids for the synchronised knight poses, or an empty string for another entity type. */
    public static String royalKnightAction(net.minecraft.world.entity.LivingEntity entity) {
        if (!(entity instanceof dev.purifiedundead.blightedrain.mob.RoyalKnightZombie knight)
                || !(entity.level() instanceof ServerLevel level)) return "";
        requireServerThread(level);
        return knight.action().id;
    }

    public static double royalKnightAttackMultiplier(net.minecraft.world.entity.LivingEntity entity, String attack) {
        var move = dev.purifiedundead.blightedrain.mob.KnightAction.attack(attack);
        if (move == null || !(entity instanceof dev.purifiedundead.blightedrain.mob.RoyalKnightZombie knight)
                || !(entity.level() instanceof ServerLevel level)) return -1;
        requireServerThread(level);
        return knight.damageMultiplier(move);
    }

    /** Edits only this entity. Finite values in [0,16] persist in the entity save. */
    public static boolean setRoyalKnightAttackMultiplier(net.minecraft.world.entity.LivingEntity entity, String attack, double value) {
        return entity instanceof dev.purifiedundead.blightedrain.mob.RoyalKnightZombie knight
                && knight.setDamageMultiplier(dev.purifiedundead.blightedrain.mob.KnightAction.attack(attack), value);
    }

    private static void requireServerThread(ServerLevel level) {
        if (!level.getServer().isSameThread())
            throw new IllegalStateException("Expected server thread");
    }

    public static boolean rainActive(ServerLevel level) {
        requireServerThread(level);
        return level.dimension() == Level.OVERWORLD && BlightedRainData.get(level).isActive();
    }

    public static boolean exposedToBlightedRain(ServerLevel level, BlockPos pos) {
        requireServerThread(level);
        return RainExposure.blightedAt(level, pos);
    }

    /** Biome at the given block. The rain queries instead use the precipitation column. */
    public static boolean isBlightedForest(ServerLevel level, BlockPos pos) {
        requireServerThread(level);
        return ForestApi.isForest(level, pos);
    }

    public static java.util.Map<String, Object> forestSettings() {
        return ForestApi.settings();
    }

    public static boolean forestCanSpawn(String vanillaId) {
        return ForestApi.canSpawn(vanillaId);
    }

    public static String forestVariant(String vanillaId) {
        return ForestApi.variant(vanillaId);
    }

    public static boolean forestRainEnabled(ServerLevel level) {
        requireServerThread(level);
        return ForestRain.enabled(level);
    }

    public static boolean setForestRainEnabled(ServerLevel level, boolean enabled) {
        requireServerThread(level);
        return ForestRain.setEnabled(level, enabled);
    }

    public static boolean resetForestRain(ServerLevel level) {
        requireServerThread(level);
        return ForestRain.reset(level);
    }

    /** True for local forest rain, regardless of overhead cover. */
    public static boolean forestRainAt(ServerLevel level, BlockPos pos) {
        requireServerThread(level);
        return ForestRain.localRain(level, pos);
    }

    /** Global or local blighted rain before shelter. rainActive(level) remains global-only. */
    public static boolean blightedRainAt(ServerLevel level, BlockPos pos) {
        requireServerThread(level);
        return ForestRain.activeAt(level, pos);
    }

    public static boolean contractEquipped(ServerPlayer player) {
        requireServerThread(player.serverLevel());
        return ContractProgressService.hasContract(player);
    }

    public static boolean warriorEquipped(ServerPlayer player, WarriorId warrior) {
        requireServerThread(player.serverLevel());
        return CuriosApi.getCuriosInventory(player)
                .map(handler -> handler.isEquipped(warrior.item()))
                .orElse(false);
    }

    public static boolean memoryActive(ServerPlayer player, String warrior) {
        requireServerThread(player.serverLevel());
        return MemoryStorage.active(player, warrior);
    }

    /** Preview one batch, without consuming items or reserving fuel. */
    public static ItemStack foundryResult(ServerLevel level, ItemStack top, ItemStack bottom) {
        requireServerThread(level);
        var recipe = FoundryRecipes.find(top, bottom);
        return recipe == null ? ItemStack.EMPTY : recipe.result();
    }
}
