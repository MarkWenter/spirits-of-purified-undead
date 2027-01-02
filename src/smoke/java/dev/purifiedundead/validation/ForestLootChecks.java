package dev.purifiedundead.validation;

import com.mojang.authlib.GameProfile;

import dev.purifiedundead.blightedarmaments.BlightedMobSettings;
import dev.purifiedundead.blightedrain.RainEffects;
import dev.purifiedundead.blightedrain.content.RainItems;
import dev.purifiedundead.blightedrain.mob.BlightedMobRules;
import dev.purifiedundead.blightedrain.mob.BlightedVariant;
import dev.purifiedundead.content.ModItems;
import dev.purifiedundead.respiteupdate.kitchen.RespiteFoods;
import dev.purifiedundead.respiteupdate.mob.ForestMobs;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraftforge.common.util.FakePlayer;

import java.util.HashSet;
import java.util.List;
import java.util.UUID;

/** Exercise the registered tables, the real death event, and the distinction between the two. */
public final class ForestLootChecks {
    private ForestLootChecks() {}

    private static void check(boolean ok, String reason) {
        if (!ok) throw new IllegalStateException("FOREST_LOOT_FAILED " + reason);
    }

    public static void run(ServerLevel level, BlockPos ground) {
        var player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "ForestLoot"));
        player.setPos(ground.getX() + 3.5, ground.getY(), ground.getZ() + .5);
        verify(
                level,
                ground,
                player,
                ForestMobs.SHROOM.get(),
                6,
                List.of(Items.BROWN_MUSHROOM, Items.RED_MUSHROOM));
        verify(
                level,
                ground,
                player,
                ForestMobs.TREANT.get(),
                1,
                List.of(
                        RainItems.SINNER_SHACKLES.get(),
                        RainItems.BLIGHTED_TWIG.get(),
                        RainItems.CANDLE_STUB.get(),
                        RainItems.EXPERIMENTAL_SLUDGE.get(),
                        RainItems.DUST.get()));
        System.out.println(
                "FOREST_LOOT_OK 512 rolls per species/Looting level, player and environment");
    }

    private static void verify(
            ServerLevel level,
            BlockPos ground,
            ServerPlayer player,
            EntityType<? extends Mob> type,
            int max,
            List<Item> expected) {
        var mob = type.create(level);
        var core = RespiteFoods.MUDDY_TREE_CORE.get();
        int cores = type == ForestMobs.TREANT.get() ? 1 : 0;
        check(
                mob instanceof BlightedVariant
                        && type.is(BlightedMobRules.BLIGHTED)
                        && RainEffects.damageImmune(mob),
                "blighted identity " + type);
        check(mob.getMobType() == net.minecraft.world.entity.MobType.UNDEAD, "undead " + type);
        check(mob.getMaxHealth() == BlightedMobSettings.of(type).maxHealth(), "health " + type);
        mob.moveTo(ground, 0, 0);
        var table = level.getServer().getLootData().getLootTable(mob.getLootTable());
        var params =
                new LootParams.Builder(level)
                        .withParameter(LootContextParams.THIS_ENTITY, mob)
                        .withParameter(LootContextParams.ORIGIN, mob.position())
                        .withParameter(
                                LootContextParams.DAMAGE_SOURCE,
                                level.damageSources().playerAttack(player))
                        .withParameter(LootContextParams.KILLER_ENTITY, player)
                        .withParameter(LootContextParams.DIRECT_KILLER_ENTITY, player)
                        .withParameter(LootContextParams.LAST_DAMAGE_PLAYER, player)
                        .create(LootContextParamSets.ENTITY);
        for (int looting : new int[] {0, 3}) {
            var sword = new ItemStack(Items.IRON_SWORD);
            if (looting > 0) sword.enchant(Enchantments.MOB_LOOTING, looting);
            player.setItemInHand(InteractionHand.MAIN_HAND, sword);
            int[] seen = new int[expected.size()];
            boolean mixed = false;
            for (int i = 1; i <= 512; i++) {
                var items = table.getRandomItems(params, i * 104729L);
                check(count(items, core) == cores, "tree core count " + type + " looting=" + looting);
                // Zero-count set_count results can be exposed as empty stacks by the loot API.
                for (var stack : items)
                    check(
                            stack.isEmpty() || stack.is(core) || expected.contains(stack.getItem()),
                            "unexpected " + stack);
                int present = 0;
                for (int j = 0; j < seen.length; j++) {
                    int n = count(items, expected.get(j));
                    check(n >= 0 && n <= max, "out of bounds " + expected.get(j) + " " + n);
                    seen[j] |= 1 << n;
                    if (n > 0) present++;
                }
                mixed |= present > 0 && present < seen.length;
            }
            check(mixed, "materials must roll separately");
            for (int mask : seen) check(mask == (1 << (max + 1)) - 1, "missing quantity " + type);
        }
        // Don't let items from previous or neighboring checks affect this one.
        var rule = level.getGameRules().getRule(GameRules.RULE_DOMOBLOOT);
        boolean before = rule.get();
        try {
            rule.set(true, level.getServer());
            death(level, ground, player, type, expected, max, false);
            death(level, ground, player, type, expected, max, true);
            rule.set(false, level.getServer());
            death(level, ground, player, type, expected, max, true);
        } finally {
            rule.set(before, level.getServer());
        }
    }

    private static void death(
            ServerLevel level,
            BlockPos ground,
            ServerPlayer player,
            EntityType<? extends Mob> type,
            List<Item> expected,
            int max,
            boolean credited) {
        var mob = type.create(level);
        mob.moveTo(ground, 0, 0);
        mob.setNoAi(true);
        var area = mob.getBoundingBox().inflate(3);
        var old = new HashSet<>(level.getEntities((Entity) null, area));
        try {
            check(level.addFreshEntity(mob), "spawn " + type);
            mob.hurt(
                    credited
                            ? level.damageSources().playerAttack(player)
                            : level.damageSources().generic(),
                    Float.MAX_VALUE);
            check(!mob.isAlive(), "death " + type);
            boolean loot = level.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT);
            var items =
                    level.getEntitiesOfClass(ItemEntity.class, area, e -> !old.contains(e)).stream()
                            .map(ItemEntity::getItem)
                            .toList();
            check(
                    count(items, ModItems.BLIGHT_FRAGMENT.get()) == (loot ? 1 : 0),
                    "common fragment " + type + " " + items);
            check(
                    count(items, RespiteFoods.MUDDY_TREE_CORE.get())
                            == (loot && type == ForestMobs.TREANT.get() ? 1 : 0),
                    "tree core drop " + type + " player=" + credited + " loot=" + loot);
            for (var item : expected)
                check(
                        count(items, item) <= (loot && credited ? max : 0),
                        "uncredited or excess " + item);
        } finally {
            mob.discard();
            for (var e : level.getEntities((Entity) null, area)) {
                if (!old.contains(e) && (e instanceof ItemEntity || e instanceof ExperienceOrb))
                    e.discard();
            }
        }
    }

    private static int count(List<ItemStack> items, Item item) {
        return items.stream().filter(s -> s.is(item)).mapToInt(ItemStack::getCount).sum();
    }
}
