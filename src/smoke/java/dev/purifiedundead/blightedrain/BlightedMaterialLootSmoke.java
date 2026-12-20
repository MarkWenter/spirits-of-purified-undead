package dev.purifiedundead.blightedrain;

import com.mojang.authlib.GameProfile;
import dev.purifiedundead.blightedrain.content.RainItems;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraftforge.common.util.FakePlayer;

/** Samples the table selected by the entity, including nested vanilla drops and Looting. */
public final class BlightedMaterialLootSmoke {
    private static final int ROLLS = 512;

    private record Drop(String mob, Item material, int baseMax, boolean guaranteed, Item oldDrop) {}

    private static void check(boolean ok, String reason) {
        if (!ok) throw new IllegalStateException("BLIGHTED_MATERIAL_LOOT_FAILED " + reason);
    }

    private static Mob create(ServerLevel level, String id) {
        return (Mob) BuiltInRegistries.ENTITY_TYPE.getOptional(ResourceLocation.parse(id))
                .orElseThrow().create(level);
    }

    public static void run(ServerLevel level) {
        var sludge = RainItems.EXPERIMENTAL_SLUDGE.get();
        var candle = RainItems.CANDLE_STUB.get();
        var shackles = RainItems.SINNER_SHACKLES.get();
        var twig = RainItems.BLIGHTED_TWIG.get();
        var snow = RainItems.DIRTY_SNOW.get();
        var materials = Set.of(sludge, candle, shackles, twig, snow, RainItems.BROKEN_KNIGHT_SWORD.get());
        var drops = List.of(
                new Drop("drowned", sludge, 3, true, Items.ROTTEN_FLESH),
                new Drop("villager", candle, 3, true, null),
                new Drop("golem", candle, 3, true, Items.IRON_INGOT),
                new Drop("stray", snow, 3, true, Items.BONE),
                new Drop("skeleton", shackles, 2, false, Items.BONE),
                new Drop("zombie", shackles, 2, false, Items.ROTTEN_FLESH),
                new Drop("pillager", twig, 2, true, null),
                new Drop("witch", twig, 2, true, Items.REDSTONE));
        var attacker = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "LootChecks"));
        for (var drop : drops) {
            var mob = create(level, "purified_undead:blighted_" + drop.mob());
            for (int looting : new int[]{0, 3}) {
                var sword = new ItemStack(Items.IRON_SWORD);
                if (looting > 0) sword.enchant(Enchantments.MOB_LOOTING, looting);
                attacker.setItemInHand(InteractionHand.MAIN_HAND, sword);
                sample(level, attacker, mob, drop, looting, materials);
                if (drop.mob().equals("zombie")) {
                    var knight = create(level, "purified_undead:royal_knight_zombie");
                    var table = level.getServer().getLootData().getLootTable(knight.getLootTable());
                    boolean flesh = false, shacklesSeen = false;
                    for (int n = 1; n <= 128; ++n) {
                        int broken = 0;
                        for (var stack : table.getRandomItems(context(level, attacker, knight), n * 104729L)) {
                            if (stack.is(RainItems.BROKEN_KNIGHT_SWORD.get())) broken += stack.getCount();
                            flesh |= stack.is(Items.ROTTEN_FLESH);
                            shacklesSeen |= stack.is(shackles);
                        }
                        check(broken == 1, "knight sword count, Looting " + looting);
                    }
                    check(flesh && shacklesSeen, "knight inherits both zombie loot pools");
                    System.out.println("ROYAL_KNIGHT_LOOT_OK looting=" + looting + " rolls=128");
                }
            }
        }
        for (var id : List.of("minecraft:zombie", "minecraft:skeleton", "minecraft:drowned",
                "minecraft:stray", "minecraft:iron_golem", "minecraft:pillager", "minecraft:witch",
                "purified_undead:blighted_husk", "purified_undead:blighted_vindicator",
                "purified_undead:blighted_spider")) {
            var mob = create(level, id);
            var params = context(level, attacker, mob);
            var table = level.getServer().getLootData().getLootTable(mob.getLootTable());
            for (int i = 1; i <= 96; ++i) {
                check(table.getRandomItems(params, i * 104729L).stream()
                        .noneMatch(s -> materials.contains(s.getItem())), "unexpected material from " + id);
            }
        }
        var rule = level.getGameRules().getRule(GameRules.RULE_DOMOBLOOT);
        boolean previous = rule.get();
        try {
            for (boolean enabled : new boolean[]{true, false}) {
                rule.set(enabled, level.getServer());
                actualDeath(level, "purified_undead:blighted_drowned", sludge, enabled);
                actualDeath(level, "purified_undead:blighted_villager", candle, enabled);
                actualDeath(level, "purified_undead:royal_knight_zombie", RainItems.BROKEN_KNIGHT_SWORD.get(), enabled);
            }
        } finally {
            rule.set(previous, level.getServer());
        }
        System.out.println("BLIGHTED_MATERIAL_LOOT_OK sources=" + drops.size()
                + " rollsPerSourceAndLooting=" + ROLLS + " looting=0,3 environmentalDeath=true doMobLoot=true,false");
    }

    private static LootParams context(ServerLevel level, ServerPlayer attacker, Mob mob) {
        return new LootParams.Builder(level)
                .withParameter(LootContextParams.THIS_ENTITY, mob)
                .withParameter(LootContextParams.ORIGIN, mob.position())
                .withParameter(LootContextParams.DAMAGE_SOURCE, level.damageSources().playerAttack(attacker))
                .withParameter(LootContextParams.KILLER_ENTITY, attacker)
                .withParameter(LootContextParams.DIRECT_KILLER_ENTITY, attacker)
                .withParameter(LootContextParams.LAST_DAMAGE_PLAYER, attacker)
                .create(LootContextParamSets.ENTITY);
    }

    private static void sample(ServerLevel level, ServerPlayer attacker, Mob mob, Drop drop,
            int looting, Set<Item> materials) {
        var params = context(level, attacker, mob);
        var table = level.getServer().getLootData().getLootTable(mob.getLootTable());
        int hits = 0;
        Set<Integer> counts = new HashSet<>();
        boolean oldDropSeen = false;
        for (int i = 1; i <= ROLLS; ++i) {
            int amount = 0;
            for (var stack : table.getRandomItems(params, i * 104729L)) {
                if (stack.is(drop.material())) amount += stack.getCount();
                else {
                    check(!materials.contains(stack.getItem()), "unexpected " + stack + " from " + drop.mob());
                    check(!drop.mob().equals("villager"), "villager inherited " + stack);
                }
                oldDropSeen |= stack.getItem() == drop.oldDrop();
            }
            if (amount > 0) {
                check(amount <= drop.baseMax() + looting, "excess " + drop.mob() + " " + amount);
                counts.add(amount);
                hits++;
            }
        }
        check(drop.guaranteed() ? hits == ROLLS : hits > ROLLS * .32 && hits < ROLLS * .48,
                "frequency " + drop.mob() + " " + hits);
        for (int i = 1; i <= drop.baseMax() + looting; ++i)
            check(counts.contains(i), "missing count " + i + " for " + drop.mob() + ", Looting " + looting);
        check(drop.oldDrop() == null || oldDropSeen, "vanilla pool " + drop.mob());
        System.out.println("BLIGHTED_MATERIAL_ROLL " + drop.mob() + " looting=" + looting + " hits=" + hits + "/" + ROLLS);
    }

    private static void actualDeath(ServerLevel level, String id, Item material, boolean enabled) {
        var mob = create(level, id);
        var pos = level.getSharedSpawnPos().above(35);
        level.getChunkAt(pos);
        mob.setPos(pos.getX() + .5, pos.getY(), pos.getZ() + .5);
        mob.setNoAi(true);
        check(level.addFreshEntity(mob), "spawn " + id);
        var area = mob.getBoundingBox().inflate(2);
        var before = new HashSet<>(level.getEntitiesOfClass(ItemEntity.class, area));
        try {
            mob.hurt(level.damageSources().generic(), Float.MAX_VALUE);
            check(!mob.isAlive(), "environmental death " + id);
            var items = level.getEntitiesOfClass(ItemEntity.class, area, item -> !before.contains(item));
            int quantity = items.stream().map(ItemEntity::getItem).filter(stack -> stack.is(material))
                    .mapToInt(ItemStack::getCount).sum();
            check(enabled ? quantity >= 1 && quantity <= (material == RainItems.BROKEN_KNIGHT_SWORD.get() ? 1 : 3) : quantity == 0, "death drops " + id + " " + quantity);
        } finally {
            level.getEntitiesOfClass(ItemEntity.class, area, item -> !before.contains(item)).forEach(Entity::discard);
            mob.discard();
        }
    }

    private BlightedMaterialLootSmoke() {}
}
