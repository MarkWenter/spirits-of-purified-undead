package dev.purifiedundead.blightedrain;

import com.mojang.authlib.GameProfile;
import dev.purifiedundead.api.PurifiedUndeadScripts;
import dev.purifiedundead.config.PurifiedUndeadConfig;
import dev.purifiedundead.content.ModItems;
import dev.purifiedundead.content.item.AncientContractItem;
import dev.purifiedundead.content.relic.DesignedRelicItem;
import dev.purifiedundead.content.relic.RelicKind;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.Snowball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.common.util.FakePlayer;
import top.theillusivec4.curios.api.CuriosApi;

import java.util.UUID;

/** Real damage and weather checks for the disposable flat development world. */
public final class TiredHeartSmoke {
    private TiredHeartSmoke() {}

    public static void run(ServerLevel level) {
        var wearer = new FakePlayer(level, new GameProfile(
                UUID.fromString("623ba5c2-a7d6-448b-a3ef-f7e142f15c20"), "HeartSmoke"));
        // Optional attribute mods give players a random critical chance even without gear.
        // Only this disposable fake player should have deterministic damage.
        var critical = net.minecraftforge.registries.ForgeRegistries.ATTRIBUTES.getValue(
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(
                        "attributeslib", "crit_chance"));
        var chance = critical == null ? null : wearer.getAttribute(critical);
        if (chance != null) chance.setBaseValue(0);
        var slots = CuriosApi.getCuriosInventory(wearer)
                .orElseThrow(() -> new IllegalStateException("Curios missing"))
                .getCurios().get(AncientContractItem.WHITE_WITCH_RELIC_SLOT_ID).getStacks();
        if (slots.getSlots() < 2) slots.grow(2 - slots.getSlots());
        var heart = new ItemStack(ModItems.TIRED_HEART.get());
        check(heart.getItem() instanceof DesignedRelicItem relic && relic.kind == RelicKind.TIRED_HEART
                && heart.getMaxStackSize() == 1, "registered relic");
        check(PurifiedUndeadScripts.isTiredHeart(heart)
                && !PurifiedUndeadScripts.isTiredHeart(ItemStack.EMPTY)
                && !PurifiedUndeadScripts.isTiredHeart(new ItemStack(ModItems.UNGIFTED_PAINTING.get())),
                "script item identity");
        var config = PurifiedUndeadConfig.VALUES;
        double bonus = config.relicTiredHeartDamage.get();
        double factor = 1 + bonus * config.whiteWitchRelicEffectScale.get();
        check(PurifiedUndeadScripts.tiredHeartDamageBonus() == bonus, "script config");

        var feet = new BlockPos(8, 150, 8);
        var head = feet.above();
        var roof = feet.above(3);
        level.getChunkAt(feet);
        check(level.isEmptyBlock(feet) && level.isEmptyBlock(head) && level.isEmptyBlock(roof)
                && level.canSeeSky(feet), "clear fixture");
        wearer.setPos(8.5, 150, 8.5);
        var rain = BlightedRainData.get(level).model;
        int phase = rain.phase().ordinal(), duration = rain.duration(), pause = rain.pausedCooldown();
        long deadline = rain.deadline(), now = level.getGameTime();
        float oldRain = level.getRainLevel(1);
        try {
            rain.reset();
            level.setRainLevel(0);
            slots.setStackInSlot(0, heart);
            check(PurifiedUndeadScripts.tiredHeartEquipped(wearer), "equipped");
            attack(wearer, 1, false, "dry");
            level.setBlock(feet, Blocks.WATER.defaultBlockState(), 2);
            wearer.baseTick();
            check(!wearer.isEyeInFluid(FluidTags.WATER), "shallow fixture");
            attack(wearer, 1, false, "shallow");
            level.setBlock(head, Blocks.WATER.defaultBlockState(), 2);
            wearer.baseTick();
            check(wearer.isEyeInFluid(FluidTags.WATER), "submerged fixture");
            attack(wearer, factor, false, "submerged");
            level.setRainLevel(1);
            attack(wearer, factor, true, "rain plus water");
            level.setBlock(head, Blocks.AIR.defaultBlockState(), 2);
            level.setBlock(feet, Blocks.AIR.defaultBlockState(), 2);
            wearer.baseTick();
            check(!wearer.isEyeInFluid(FluidTags.WATER) && level.isRainingAt(feet), "rain fixture");
            attack(wearer, factor, false, "rain");
            rain.start(now - 301, 1200);
            rain.advance(now);
            check(BlightedRainData.get(level).isActive() && RainExposure.exposed(wearer), "blighted rain fixture");
            attack(wearer, factor, true, "blighted rain");
            level.setBlock(roof, Blocks.STONE.defaultBlockState(), 2);
            attack(wearer, 1, false, "shelter");
            level.setBlock(roof, Blocks.AIR.defaultBlockState(), 2);
            slots.setStackInSlot(1, heart.copy());
            attack(wearer, config.allowDuplicateWhiteWitchRelics.get() ? 2 * factor - 1 : factor,
                    false, "duplicate policy");
            slots.setStackInSlot(0, ItemStack.EMPTY);
            slots.setStackInSlot(1, ItemStack.EMPTY);
            check(!PurifiedUndeadScripts.tiredHeartEquipped(wearer), "unequipped");
            attack(wearer, 1, false, "unequipped");
        } finally {
            level.setBlock(roof, Blocks.AIR.defaultBlockState(), 2);
            level.setBlock(head, Blocks.AIR.defaultBlockState(), 2);
            level.setBlock(feet, Blocks.AIR.defaultBlockState(), 2);
            rain.restore(phase, deadline, duration, now);
            rain.restorePause(pause);
            level.setRainLevel(oldRain);
        }
        System.out.println("TIRED_HEART_OK multiplier=" + factor
                + " dry shallow submerged rain blighted shelter projectile duplicate unequipped scripts");
    }

    private static void attack(ServerPlayer player, double factor, boolean projectile, String label) {
        check(Math.abs(PurifiedUndeadScripts.tiredHeartDamageMultiplier(player) - factor) < 1e-6
                && PurifiedUndeadScripts.tiredHeartActive(player) == (factor > 1), label + " script");
        var level = player.serverLevel();
        var target = EntityType.COW.create(level);
        target.setPos(10.5, 150, 8.5);
        var source = projectile
                ? level.damageSources().thrown(new Snowball(level, player), player)
                : level.damageSources().playerAttack(player);
        float health = target.getHealth();
        float base = (float) Math.min(4D, 8D / factor);
        check(target.hurt(source, base), label + " hit");
        double actual = health - target.getHealth();
        check(Math.abs(actual - base * factor) < .001, label + " damage " + actual);
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new IllegalStateException("TIRED_HEART_FAILED " + message);
    }
}
