package dev.purifiedundead.blightedrain;

import dev.purifiedundead.blightedrain.mob.*;

import net.minecraft.server.level.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.monster.*;
import net.minecraft.world.item.*;

/** Integration checks exercise loaded registries, real conversion/death hooks and injected AI. */
public final class BlightedMobSmoke {
    private static void check(boolean ok, String why) {
        if (!ok) throw new IllegalStateException("BLIGHTED_MOBS_FAILED: " + why);
    }

    private static java.lang.reflect.Field field(Class<?> c, String name) throws Exception {
        var f = c.getDeclaredField(name);
        f.setAccessible(true);
        return f;
    }

    private static Mob spawn(EntityType<? extends Mob> type, ServerLevel level, double x) {
        level.getChunk(net.minecraft.core.BlockPos.containing(x, 150, 80));
        var m = type.create(level);
        m.setPos(x, 150, 80);
        m.setNoAi(true);
        check(level.addFreshEntity(m), "spawn " + type);
        return m;
    }

    private static void verifyWardenHealth(ServerLevel level) {
        var type = dev.purifiedundead.content.ModEntities.BLIGHTED_WARDEN.get();
        var warden = type.create(level);
        check(warden.getMaxHealth() == 2000 && warden.getHealth() == 2000
                        && warden.getAttributeValue(Attributes.MAX_HEALTH) == 2000,
                "new Warden starts at 2000 instead of vanilla's 1024 ceiling");
        check(warden.hurt(level.damageSources().generic(), 40)
                        && warden.getHealth() < 2000 && warden.getHealth() > 1024,
                "real damage leaves health above 1024");
        warden.heal(50);
        check(warden.getHealth() == 2000, "heals to the new cap");
        var vanilla = EntityType.WARDEN.create(level);
        check(vanilla.getMaxHealth() == 500, "vanilla Warden is unchanged");

        var hp = warden.getAttribute(Attributes.MAX_HEALTH);
        hp.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(
                java.util.UUID.randomUUID(), "warden_health", .25,
                net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.MULTIPLY_TOTAL));
        check(warden.getMaxHealth() == 2500, "health modifier preserved above vanilla cap");
        hp.removeModifiers();
        warden.setHealth(1512);
        var restored = type.create(level);
        restored.load(warden.saveWithoutId(new net.minecraft.nbt.CompoundTag()));
        check(restored.getMaxHealth() == 2000 && restored.getHealth() == 1512,
                "health above the vanilla ceiling survives save/load");
        hp.setBaseValue(1000);
        warden.setHealth(375);
        var legacy = warden.saveWithoutId(new net.minecraft.nbt.CompoundTag());
        legacy.remove("PurifiedUndeadWardenHealth");
        restored.load(legacy);
        check(restored.getMaxHealth() == 2000 && restored.getHealth() == 750,
                "old default is migrated with its health ratio");
        restored.load(restored.saveWithoutId(new net.minecraft.nbt.CompoundTag()));
        check(restored.getMaxHealth() == 2000 && restored.getHealth() == 750, "migrate only once");
        hp.setBaseValue(800);
        var custom = warden.saveWithoutId(new net.minecraft.nbt.CompoundTag());
        custom.remove("PurifiedUndeadWardenHealth");
        restored.load(custom);
        check(restored.getMaxHealth() == 800 && restored.getHealth() == 375, "custom old base kept");
        System.out.println("BLIGHTED_MOB_SETTINGS_OK: Warden HP, damage, healing, modifiers and saves");
    }

    public static void run(net.minecraft.server.MinecraftServer server) throws Exception {
        verifyWardenHealth(server.overworld());
        BlightedMaterialLootSmoke.run(server.overworld());
        RoyalKnightSmoke.run(server.overworld());
        RainFixSmoke.run(server);
        BlightedTraitsSmoke.run(server);
        RainPartThreeSmoke.run(server);
        RainPartFourSmoke.run(server);
        RainSixSmoke.run(server);
        var level = server.overworld();
        var fixtures = new java.util.ArrayList<Entity>();
        try {
            EntityType<?>[] nativeTypes = {
                EntityType.WARDEN,
                EntityType.SPIDER,
                EntityType.ZOMBIE,
                EntityType.SKELETON,
                EntityType.DROWNED,
                EntityType.HUSK,
                EntityType.STRAY,
                EntityType.VILLAGER,
                EntityType.PILLAGER,
                EntityType.VINDICATOR,
                EntityType.WITCH,
                EntityType.PIG,
                EntityType.COW,
                EntityType.SHEEP,
                EntityType.CHICKEN,
                EntityType.HORSE,
                EntityType.DONKEY
            };
            int index = 0;
            for (var type : nativeTypes) {
                var original = spawn((EntityType<? extends Mob>) type, level, 44 + index * .5);
                fixtures.add(original);
                boolean lethal = type == EntityType.VILLAGER || type == EntityType.CHICKEN;
                check(
                        BlightedMobConversions.candidate(original) != lethal,
                        "candidate timing " + type);
                check(BlightedMobConversions.clickable(original), "spirit conversion source " + type);
                float max = original.getMaxHealth();
                original.setHealth(max / 2);
                if (original instanceof Zombie z) z.setBaby(true);
                if (original instanceof net.minecraft.world.entity.npc.Villager v) {
                    v.setBaby(true);
                    v.setVillagerData(
                            v.getVillagerData()
                                    .setProfession(
                                            net.minecraft.world.entity.npc.VillagerProfession
                                                    .LIBRARIAN));
                }
                if (original instanceof net.minecraft.world.entity.animal.Sheep s)
                    s.setColor(DyeColor.RED);
                if (original instanceof net.minecraft.world.entity.animal.horse.Horse h) {
                    var coat = h.saveWithoutId(new net.minecraft.nbt.CompoundTag());
                    coat.putInt("Variant", 4 | (3 << 8));
                    h.load(coat);
                }
                Mob next;
                if (lethal) {
                    original.setHealth(1);
                    original.hurt(RainEffects.damage(level), 1);
                    check(original.isRemoved(), "death conversion removes source " + type);
                    next =
                            level
                                    .getEntitiesOfClass(
                                            Mob.class,
                                            original.getBoundingBox().inflate(1),
                                            m ->
                                                    m instanceof BlightedVariant
                                                            && BlightedMobConversions.nativeType(
                                                                            m.getType())
                                                                    == type)
                                    .stream()
                                    .findFirst()
                                    .orElseThrow();
                } else next = BlightedMobConversions.convert(original, level, false);
                check(
                        next != null && next instanceof BlightedVariant,
                        "registered conversion " + type);
                fixtures.add(next);
                check(
                        Math.abs(next.getMaxHealth() - BlightedMobRules.healthFactor(next) * max)
                                < .01,
                        "double max health " + type);
                check(
                        Math.abs(
                                        next.getHealth()
                                                - (lethal
                                                        ? next.getMaxHealth()
                                                        : next.getMaxHealth() / 2))
                                < .01,
                        "double health/full revival " + type);
                check(next.getCustomName() == null, "no generated name " + type);
                check(
                        next.getType().is(BlightedMobRules.BLIGHTED)
                                && RainEffects.damageImmune(next),
                        "blighted tag and immunity " + type);
                check(next.isInvertedHealAndHarm(), "actual undead healing semantics " + type);
                check(
                        BlightedMobConversions.nativeType(next.getType()) == type,
                        "native loot mapping " + type);
                if (next instanceof Zombie z) check(z.isBaby(), "baby zombie preservation " + type);
                if (next instanceof ZombieVillager v)
                    check(
                            v.getVillagerData().getProfession()
                                    == net.minecraft.world.entity.npc.VillagerProfession.LIBRARIAN,
                            "villager profession");
                if (next instanceof net.minecraft.world.entity.animal.Sheep s)
                    check(s.getColor() == DyeColor.RED, "sheep color");
                if (next instanceof net.minecraft.world.entity.animal.horse.Horse h)
                    check(
                            h.getVariant() == net.minecraft.world.entity.animal.horse.Variant.BLACK
                                    && h.getMarkings()
                                            == net.minecraft.world.entity.animal.horse.Markings
                                                    .WHITE_DOTS,
                            "horse coat/markings");
                index++;
            }
            var zombie = spawn(EntityType.ZOMBIE, level, 55);
            fixtures.add(zombie);
            zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
            zombie.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
            var mount = spawn(EntityType.PIG, level, 55);
            fixtures.add(mount);
            check(zombie.startRiding(mount, true), "rider setup");
            var child = spawn(EntityType.ZOMBIE, level, 55);
            fixtures.add(child);
            check(child.startRiding(zombie, true), "passenger setup");
            var replaced = BlightedMobConversions.convert(zombie, level, false);
            fixtures.add(replaced);
            check(
                    !mount.isVehicle()
                            && !child.isPassenger()
                            && !replaced.isPassenger()
                            && !replaced.isVehicle(),
                    "riders separate");
            check(
                    replaced.getMainHandItem().isEmpty()
                            && replaced.getItemBySlot(EquipmentSlot.HEAD).isEmpty()
                            && replaced.canPickUpLoot(),
                    "gear is dropped and can be collected again");
            var items =
                    level.getEntitiesOfClass(
                            net.minecraft.world.entity.item.ItemEntity.class,
                            replaced.getBoundingBox().inflate(2));
            check(
                    items.stream()
                                    .filter(
                                            i ->
                                                    i.getItem().is(Items.IRON_SWORD)
                                                            || i.getItem().is(Items.DIAMOND_HELMET))
                                    .mapToInt(i -> i.getItem().getCount())
                                    .sum()
                            == 2,
                    "exact equipment drops");
            items.forEach(Entity::discard);
            var wolf = (net.minecraft.world.entity.animal.Wolf) spawn(EntityType.WOLF, level, 144);
            fixtures.add(wolf);
            wolf.setOwnerUUID(java.util.UUID.randomUUID());
            wolf.setTame(true);
            check(RainEffects.damageImmune(wolf), "owned pet exempt");
            var nativeZombie = spawn(EntityType.ZOMBIE, level, 147);
            fixtures.add(nativeZombie);
            check(RainEffects.damageImmune(nativeZombie), "native undead immune");
            var phantom = spawn(EntityType.PHANTOM, level, 150);
            fixtures.add(phantom);
            check(!RainEffects.damageImmune(phantom), "phantom exception");
            var nameTag = spawn(EntityType.COW, level, 153);
            fixtures.add(nameTag);
            nameTag.setCustomName(net.minecraft.network.chat.Component.literal("NamedCow"));
            var named = BlightedMobConversions.convert(nameTag, level, false);
            fixtures.add(named);
            check(
                    named.getCustomName().getString().equals("NamedCow"),
                    "real player name preserved");
            for (var type :
                    java.util.List.of(
                            dev.purifiedundead.content.ModEntities.BLIGHTED_GOLEM.get(),
                            dev.purifiedundead.content.ModEntities.BLIGHTED_KING.get())) {
                var boss = spawn((EntityType<? extends Mob>) type, level, 55);
                fixtures.add(boss);
                check(
                        boss.getType().is(BlightedMobRules.BLIGHTED)
                                && RainEffects.damageImmune(boss),
                        "old bosses share tag/immunity");
                String key =
                        net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE
                                .getKey(type)
                                .getPath();
                boss.setCustomName(
                        net.minecraft.network.chat.Component.translatable(
                                "entity.purified_undead." + key));
                var legacy = boss.saveWithoutId(new net.minecraft.nbt.CompoundTag());
                boss.load(legacy);
                check(boss.getCustomName() == null, "remove legacy generated name " + key);
                boss.setCustomName(net.minecraft.network.chat.Component.literal("Keeper"));
                boss.load(boss.saveWithoutId(new net.minecraft.nbt.CompoundTag()));
                check(boss.getCustomName().getString().equals("Keeper"), "keep real boss name tag");
                check(boss.getMobType() == MobType.UNDEAD, "old bosses are undead");
            }
            // Test the transformed AI methods rather than only their numerical helper.
            var vanilla = spawn(EntityType.ZOMBIE, level, 156);
            fixtures.add(vanilla);
            var fast = spawn(BlightedMobContent.ZOMBIE.get(), level, 159);
            fixtures.add(fast);
            var interval = MeleeAttackGoal.class.getDeclaredMethod("getAttackInterval");
            interval.setAccessible(true);
            check(
                    (int) interval.invoke(new MeleeAttackGoal((PathfinderMob) vanilla, 1, false))
                            == 20,
                    "vanilla melee unchanged");
            check(
                    (int) interval.invoke(new MeleeAttackGoal((PathfinderMob) fast, 1, false))
                            == 10,
                    "actual doubled melee");
            var target = spawn(EntityType.COW, level, 180);
            fixtures.add(target);
            int[] delays = new int[2];
            for (int i = 0; i < 2; i++) {
                var caster =
                        (Witch)
                                spawn(
                                        i == 0 ? EntityType.WITCH : BlightedMobContent.WITCH.get(),
                                        level,
                                        170);
                fixtures.add(caster);
                caster.setTarget(target);
                var goal = new RangedAttackGoal(caster, 1, 40, 10);
                check(goal.canUse(), "ranged target");
                goal.tick();
                delays[i] = field(RangedAttackGoal.class, "attackTime").getInt(goal);
            }
            check(delays[0] == 40 && delays[1] == 20, "actual doubled potion/trident cadence");
            var healing = (BlightedWitch) spawn(BlightedMobContent.WITCH.get(), level, 58);
            fixtures.add(healing);
            healing.setHealth(20);
            var potion = new ItemStack(Items.POTION);
            net.minecraft.world.item.alchemy.PotionUtils.setPotion(
                    potion, net.minecraft.world.item.alchemy.Potions.HEALING);
            healing.setItemSlot(EquipmentSlot.MAINHAND, potion);
            healing.setUsingItem(true);
            field(Witch.class, "usingTime").setInt(healing, 0);
            healing.aiStep();
            healing.tick();
            check(healing.getHealth() > 20, "undead witch actually heals instead of self-harm");
            // Verify arrows release at half draw and crossbows really load ammunition, not only
            // advance AI state.
            for (int i = 0; i < 2; i++) {
                var archer =
                        (Skeleton)
                                spawn(
                                        i == 0
                                                ? EntityType.SKELETON
                                                : BlightedMobContent.SKELETON.get(),
                                        level,
                                        170);
                fixtures.add(archer);
                archer.setTarget(target);
                archer.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
                archer.startUsingItem(net.minecraft.world.InteractionHand.MAIN_HAND);
                field(LivingEntity.class, "useItemRemaining")
                        .setInt(archer, archer.getUseItem().getUseDuration() - 10);
                var bow = new RangedBowAttackGoal<Skeleton>(archer, 1, 20, 15);
                field(RangedBowAttackGoal.class, "seeTime").setInt(bow, 10);
                bow.tick();
                check(archer.isUsingItem(), "both bows still drawing at tick ten");
                field(LivingEntity.class, "useItemRemaining")
                        .setInt(archer, archer.getUseItem().getUseDuration() - 29);
                bow.tick();
                check(!archer.isUsingItem(), "both bows release by tick 29");
                if (i == 1)
                    check(
                            field(RangedBowAttackGoal.class, "attackTime").getInt(bow) == 29,
                            "actual bow interval");
                var cross =
                        (Pillager)
                                spawn(
                                        i == 0
                                                ? EntityType.PILLAGER
                                                : BlightedMobContent.PILLAGER.get(),
                                        level,
                                        170);
                fixtures.add(cross);
                cross.setTarget(target);
                cross.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.CROSSBOW));
                cross.startUsingItem(net.minecraft.world.InteractionHand.MAIN_HAND);
                var goal = new RangedCrossbowAttackGoal<Pillager>(cross, 1, 15);
                var state = field(RangedCrossbowAttackGoal.class, "crossbowState");
                state.set(goal, java.lang.Enum.valueOf((Class) state.getType(), "CHARGING"));
                int charge = CrossbowItem.getChargeDuration(cross.getUseItem());
                field(LivingEntity.class, "useItemRemaining")
                        .setInt(cross, cross.getUseItem().getUseDuration() - (charge + 1) / 2);
                goal.tick();
                check(
                        state.get(goal).toString().equals(i == 0 ? "CHARGING" : "CHARGED"),
                        "actual half crossbow charge");
                if (i == 1) {
                    check(
                            CrossbowItem.isCharged(cross.getMainHandItem()),
                            "real charged crossbow ammunition");
                    int delay = field(RangedCrossbowAttackGoal.class, "attackDelay").getInt(goal);
                    check(delay >= 10 && delay < 20, "actual crossbow delay");
                }
            }
            for (Entity e : fixtures)
                if (e instanceof BlightedVariant) {
                    var m = (Mob) e;
                    if (m instanceof dev.purifiedundead.entity.BlightedWarden warden) {
                        // Wardens inherit vanilla AI without a daylight ignition branch.
                        // Check the live tick instead of requiring an unused override.
                        warden.aiStep();
                        check(!warden.isOnFire(), "warden tick must not ignite");
                        continue;
                    }
                    Class<?> owner = m.getClass();
                    var sun = owner.getDeclaredMethod("isSunBurnTick");
                    sun.setAccessible(true);
                    check(!(boolean) sun.invoke(m), "sunlight does not ignite " + m.getType());
                }
            var doomed = spawn(BlightedMobContent.COW.get(), level, 58);
            fixtures.add(doomed);
            doomed.hurt(doomed.damageSources().genericKill(), 10000);
            var drops =
                    level.getEntitiesOfClass(
                            net.minecraft.world.entity.item.ItemEntity.class,
                            doomed.getBoundingBox().inflate(2));
            check(
                    drops.stream()
                                    .filter(
                                            i ->
                                                    i.getItem()
                                                            .is(
                                                                    dev.purifiedundead.content
                                                                            .ModItems
                                                                            .BLIGHT_FRAGMENT
                                                                            .get()))
                                    .mapToInt(i -> i.getItem().getCount())
                                    .sum()
                            == 1,
                    "independent fragment on animal death");
            drops.forEach(Entity::discard);

            for (boolean sheared : new boolean[] {false, true}) {
                var sheep =
                        (net.minecraft.world.entity.animal.Sheep)
                                spawn(BlightedMobContent.SHEEP.get(), level, 59);
                fixtures.add(sheep);
                sheep.setColor(DyeColor.RED);
                sheep.setSheared(sheared);
                sheep.hurt(sheep.damageSources().genericKill(), 10000);
                var loot =
                        level.getEntitiesOfClass(
                                net.minecraft.world.entity.item.ItemEntity.class,
                                sheep.getBoundingBox().inflate(1));
                check(
                        loot.stream().anyMatch(e -> e.getItem().is(Items.MUTTON)),
                        "native mutton, including sheared sheep");
                check(
                        loot.stream().anyMatch(e -> e.getItem().is(Items.RED_WOOL)) != sheared,
                        "native sheep wool color/shearing");
                loot.forEach(Entity::discard);
            }
            var boosted = spawn(EntityType.ZOMBIE, level, 56);
            fixtures.add(boosted);
            boosted.getAttribute(Attributes.MAX_HEALTH)
                    .addPermanentModifier(
                            new net.minecraft.world.entity.ai.attributes.AttributeModifier(
                                    java.util.UUID.randomUUID(),
                                    "health_test",
                                    6,
                                    net.minecraft.world.entity.ai.attributes.AttributeModifier
                                            .Operation.ADDITION));
            float boostedMax = boosted.getMaxHealth();
            boosted.setHealth(boostedMax / 2);
            var boostedNext = BlightedMobConversions.convert(boosted, level, false);
            fixtures.add(boostedNext);
            check(
                    boostedNext.getMaxHealth() == boostedMax * 1.5
                            && boostedNext.getHealth() == boostedMax * .75,
                    "modified health scales exactly once");
            var horse = spawn(EntityType.HORSE, level, 57);
            fixtures.add(horse);
            var horseData = horse.saveWithoutId(new net.minecraft.nbt.CompoundTag());
            horseData.put(
                    "SaddleItem",
                    new ItemStack(Items.SADDLE).save(new net.minecraft.nbt.CompoundTag()));
            horseData.put(
                    "ArmorItem",
                    new ItemStack(Items.DIAMOND_HORSE_ARMOR)
                            .save(new net.minecraft.nbt.CompoundTag()));
            horse.load(horseData);
            var bare = BlightedMobConversions.convert(horse, level, false);
            fixtures.add(bare);
            check(
                    !((net.minecraft.world.entity.animal.horse.AbstractHorse) bare).isSaddled(),
                    "saddle detaches");
            check(
                    !bare.saveWithoutId(new net.minecraft.nbt.CompoundTag()).contains("ArmorItem"),
                    "horse inventory does not retain armor copy");
            var horseDrops =
                    level.getEntitiesOfClass(
                            net.minecraft.world.entity.item.ItemEntity.class,
                            bare.getBoundingBox().inflate(1));
            check(
                    horseDrops.stream()
                                    .filter(
                                            i ->
                                                    i.getItem().is(Items.SADDLE)
                                                            || i.getItem()
                                                                    .is(Items.DIAMOND_HORSE_ARMOR))
                                    .mapToInt(i -> i.getItem().getCount())
                                    .sum()
                            == 2,
                    "exact saddle/armor drops");
            horseDrops.forEach(Entity::discard);
            var saddled = spawn(EntityType.PIG, level, 57);
            fixtures.add(saddled);
            var pigData = saddled.saveWithoutId(new net.minecraft.nbt.CompoundTag());
            pigData.putBoolean("Saddle", true);
            saddled.load(pigData);
            check(
                    ((net.minecraft.world.entity.animal.Pig) saddled).isSaddled(),
                    "pig saddle fixture");
            var pigNext = BlightedMobConversions.convert(saddled, level, false);
            fixtures.add(pigNext);
            check(
                    !((net.minecraft.world.entity.animal.Pig) pigNext).isSaddled(),
                    "pig saddle detaches");
            var pigDrops =
                    level.getEntitiesOfClass(
                            net.minecraft.world.entity.item.ItemEntity.class,
                            pigNext.getBoundingBox().inflate(1));
            check(
                    pigDrops.stream()
                                    .filter(e -> e.getItem().is(Items.SADDLE))
                                    .mapToInt(e -> e.getItem().getCount())
                                    .sum()
                            == 1,
                    "exact pig saddle drop");
            pigDrops.forEach(Entity::discard);
            boolean mobLoot =
                    level.getGameRules()
                            .getBoolean(net.minecraft.world.level.GameRules.RULE_DOMOBLOOT);
            try {
                level.getGameRules()
                        .getRule(net.minecraft.world.level.GameRules.RULE_DOMOBLOOT)
                        .set(false, server);
                var silent = spawn(BlightedMobContent.COW.get(), level, 60);
                fixtures.add(silent);
                silent.hurt(silent.damageSources().genericKill(), 10000);
                check(
                        level.getEntitiesOfClass(
                                        net.minecraft.world.entity.item.ItemEntity.class,
                                        silent.getBoundingBox().inflate(1))
                                .isEmpty(),
                        "doMobLoot disables additional fragment");
            } finally {
                level.getGameRules()
                        .getRule(net.minecraft.world.level.GameRules.RULE_DOMOBLOOT)
                        .set(mobLoot, server);
            }
            var rainState = BlightedRainData.get(level).model;
            int phase = rainState.phase().ordinal(), duration = rainState.duration();
            long deadline = rainState.deadline(), now = level.getGameTime();
            boolean raining = level.getLevelData().isRaining();
            float rain = level.getRainLevel(1);
            try {
                rainState.reset();
                rainState.start(now - 301, 1200);
                rainState.advance(now);
                level.setWeatherParameters(0, 12000, true, false);
                level.setRainLevel(1);
                var wet = spawn(EntityType.ZOMBIE, level, 58);
                fixtures.add(wet);
                float hp = wet.getHealth();
                for (int i = 1; i < 200; i++) {
                    wet.tickCount = i;
                    RainEffects.tick(wet);
                }
                check(
                        !wet.isRemoved() && wet.getHealth() == hp,
                        "undead rain immunity still accumulates 199 ticks");
                wet.tickCount = 200;
                RainEffects.tick(wet);
                check(wet.isRemoved(), "new undead source transforms at 200 ticks");
                for (var m :
                        level.getEntitiesOfClass(
                                BlightedZombie.class, wet.getBoundingBox().inflate(1)))
                    fixtures.add(m);
            } finally {
                rainState.restore(phase, deadline, duration, now);
                level.setWeatherParameters(0, 12000, raining, false);
                level.setRainLevel(rain);
            }
            spiritInteractions(level, nativeTypes, fixtures);
            System.out.println(
                    "BLIGHTED_MOBS_SERVER_OK: "
                            + nativeTypes.length
                            + " variants, death conversions, native state, variant health,"
                            + " equipment, riders, immunity, actual AI timing and independent"
                            + " fragment");
        } finally {
            fixtures.forEach(Entity::discard);
        }
    }

    private static boolean useSpirit(ServerPlayer player, Mob target) {
        var event = new net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract(
                player, net.minecraft.world.InteractionHand.MAIN_HAND, target);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(event);
        return event.isCanceled() && event.getCancellationResult() == net.minecraft.world.InteractionResult.SUCCESS;
    }

    private static void spiritInteractions(ServerLevel level, EntityType<?>[] rainTypes, java.util.List<Entity> fixtures) {
        var player = new net.minecraftforge.common.util.FakePlayer(level,
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "BlightTouch"));
        var hand = net.minecraft.world.InteractionHand.MAIN_HAND;
        var spirit = dev.purifiedundead.content.ModItems.BLIGHTED_SPIRIT.get();
        var visitor = new net.minecraftforge.common.util.FakePlayer(level,
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "NoContract"));
        var curios = top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(player)
                .orElseThrow(() -> new IllegalStateException("Curios inventory missing"));
        var contract = curios.getCurios().get("ancient_contract").getStacks();
        var visitorContract = top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(visitor)
                .orElseThrow(() -> new IllegalStateException("Curios inventory missing"))
                .getCurios().get("ancient_contract").getStacks();
        var contractItem = dev.purifiedundead.content.ModItems.ANCIENT_CONTRACT.get();
        player.setPos(92, 150, 81);
        var ordinary = spawn(EntityType.COW, level, 92);
        fixtures.add(ordinary);
        visitor.setItemInHand(hand, new ItemStack(spirit, 2));
        visitorContract.setStackInSlot(0, new ItemStack(contractItem));
        check(dev.purifiedundead.progress.ContractProgressService.hasContract(visitor), "warm occupied item lookup");
        visitorContract.setStackInSlot(0, ItemStack.EMPTY);
        check(!useSpirit(visitor, ordinary) && !ordinary.isRemoved() && visitor.getMainHandItem().getCount() == 2,
                "same-tick unequipped contract");
        check(!dev.purifiedundead.progress.ContractProgressService.hasContract(player), "warm empty item lookup");
        contract.setStackInSlot(0, new ItemStack(contractItem));
        player.setItemInHand(hand, new ItemStack(spirit, 2));
        player.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
        check(!useSpirit(player, ordinary) && !ordinary.isRemoved() && player.getMainHandItem().getCount() == 2,
                "spectator cannot convert");
        player.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        player.setHealth(0);
        check(!useSpirit(player, ordinary) && !ordinary.isRemoved() && player.getMainHandItem().getCount() == 2,
                "dead player cannot convert");
        player.setHealth(player.getMaxHealth());
        var types = new java.util.ArrayList<EntityType<?>>(java.util.Arrays.asList(rainTypes));
        types.add(EntityType.IRON_GOLEM);
        types.add(EntityType.EVOKER);
        for (var type : types) {
            var mob = spawn((EntityType<? extends Mob>) type, level, 94);
            fixtures.add(mob);
            var bounds = mob.getBoundingBox().inflate(.1);
            player.setItemInHand(hand, new ItemStack(spirit, 2));
            check(player.interactOn(mob, hand) == net.minecraft.world.InteractionResult.SUCCESS
                            && mob.isRemoved() && player.getMainHandItem().getCount() == 1,
                    "survival conversion and cost " + type);
            var results = level.getEntitiesOfClass(Mob.class, bounds, entity ->
                    type == EntityType.IRON_GOLEM ? entity instanceof dev.purifiedundead.entity.BlightedGolemEntity
                    : type == EntityType.EVOKER ? entity instanceof dev.purifiedundead.entity.BlightedKingEntity
                    : entity.getType() != type && BlightedMobConversions.nativeType(entity.getType()) == type);
            check(results.size() == 1, "one matching replacement " + type);
            var result = results.get(0);
            fixtures.add(result);
            if (type == EntityType.ZOMBIE) {
                check(!useSpirit(visitor, result) && !result.isRemoved(), "second click requires contract");
                check(useSpirit(player, result) && result.isRemoved() && player.getMainHandItem().isEmpty(), "knight upgrade");
                var knights = level.getEntitiesOfClass(dev.purifiedundead.blightedrain.mob.RoyalKnightZombie.class, bounds);
                check(knights.size() == 1, "one knight");
                var knight = knights.get(0);
                fixtures.add(knight);
                check(knight.getMainHandItem().is(dev.purifiedundead.blightedarmaments.BreathgoldContent.SWORD.get())
                        && knight.getHealth() == knight.getMaxHealth(), "live upgrade kit and health");
                player.setItemInHand(hand, new ItemStack(spirit));
                check(!useSpirit(player, knight) && player.getMainHandItem().getCount() == 1, "no third conversion");
                knight.discard();
            } else {
                check(!useSpirit(player, result) && player.getMainHandItem().getCount() == 1, "repeat " + type);
            }
            result.discard();
        }
        var rabbit = spawn(EntityType.RABBIT, level, 94);
        fixtures.add(rabbit);
        check(!useSpirit(player, rabbit) && !rabbit.isRemoved() && player.getMainHandItem().getCount() == 1,
                "unmapped species");
        var horse = (net.minecraft.world.entity.animal.horse.Horse) spawn(EntityType.HORSE, level, 94);
        fixtures.add(horse);
        horse.tameWithName(player);
        check(!useSpirit(player, horse) && !horse.isRemoved() && player.getMainHandItem().getCount() == 1,
                "owned horse protected");
        legacyTargets(level, player, fixtures);
        villagerInventory(level, player, fixtures);
        player.getAbilities().instabuild = true;
        check(useSpirit(player, ordinary) && ordinary.isRemoved() && player.getMainHandItem().getCount() == 1,
                "creative conversion");
        fixtures.addAll(level.getEntitiesOfClass(BlightedCow.class, ordinary.getBoundingBox().inflate(.1)));
        System.out.println("SPIRIT_CLICK_OK: " + types.size() + " species, live contract, spectator, rollback, food, legacy, creative and ownership");
    }

    private static void legacyTargets(ServerLevel level, ServerPlayer player, java.util.List<Entity> fixtures) {
        var golem = spawn(EntityType.IRON_GOLEM, level, 96);
        var evoker = spawn(EntityType.EVOKER, level, 96);
        fixtures.add(golem);
        fixtures.add(evoker);
        var rules = dev.purifiedundead.config.PurifiedUndeadConfig.VALUES;
        boolean grothEnabled = rules.grothAcquisitionEnabled.get(), juliusEnabled = rules.juliusAcquisitionEnabled.get();
        try {
            rules.grothAcquisitionEnabled.set(false);
            rules.juliusAcquisitionEnabled.set(false);
            check(!useSpirit(player, golem) && !golem.isRemoved(), "disabled golem conversion");
            check(!useSpirit(player, evoker) && !evoker.isRemoved(), "disabled evoker conversion");
        } finally {
            rules.grothAcquisitionEnabled.set(grothEnabled);
            rules.juliusAcquisitionEnabled.set(juliusEnabled);
        }
        evoker.getPersistentData().putBoolean("purified_undead:blighted_king", true);
        check(!useSpirit(player, evoker) && !evoker.isRemoved() && player.getMainHandItem().getCount() == 1,
                "legacy evoker remains available for migration, no charge for rejected conversions");
    }

    public static final class RejectVillagerOutput {
        private final net.minecraft.world.phys.AABB bounds;
        private final boolean rejectReplacement;

        RejectVillagerOutput(net.minecraft.world.phys.AABB bounds, boolean rejectReplacement) {
            this.bounds = bounds;
            this.rejectReplacement = rejectReplacement;
        }

        @net.minecraftforge.eventbus.api.SubscribeEvent
        public void onJoin(net.minecraftforge.event.entity.EntityJoinLevelEvent event) {
            var entity = event.getEntity();
            if (!bounds.contains(entity.position())) return;
            if (rejectReplacement ? entity instanceof BlightedVillager
                    : entity instanceof net.minecraft.world.entity.item.ItemEntity item && item.getItem().is(Items.CARROT)) {
                event.setCanceled(true);
            }
        }
    }

    private static void villagerInventory(ServerLevel level, ServerPlayer player, java.util.List<Entity> fixtures) {
        // Use the same loaded entity section as the individual species interactions above.
        var villager = (net.minecraft.world.entity.npc.Villager) spawn(EntityType.VILLAGER, level, 94);
        fixtures.add(villager);
        var inventory = villager.getInventory();
        var bread = new ItemStack(Items.BREAD, 7);
        bread.setHoverName(net.minecraft.network.chat.Component.literal("Pantry"));
        var carrots = new ItemStack(Items.CARROT, 12);
        inventory.setItem(0, bread.copy());
        inventory.setItem(6, carrots.copy());
        var bounds = villager.getBoundingBox().inflate(.5);
        var hand = net.minecraft.world.InteractionHand.MAIN_HAND;
        player.setItemInHand(hand, new ItemStack(dev.purifiedundead.content.ModItems.BLIGHTED_SPIRIT.get(), 2));
        for (boolean rejectReplacement : new boolean[]{true, false}) {
            var reject = new RejectVillagerOutput(bounds, rejectReplacement);
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(reject);
            try {
                check(!useSpirit(player, villager) && !villager.isRemoved() && player.getMainHandItem().getCount() == 2,
                        "failed villager conversion keeps source and cost " + rejectReplacement);
                check(ItemStack.matches(bread, inventory.getItem(0)) && ItemStack.matches(carrots, inventory.getItem(6)),
                        "failed villager conversion keeps original food");
                check(level.getEntitiesOfClass(BlightedVillager.class, bounds).isEmpty()
                                && level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, bounds).isEmpty(),
                        "failed villager conversion leaves no replacement or food drops");
            } finally {
                net.minecraftforge.common.MinecraftForge.EVENT_BUS.unregister(reject);
            }
        }
        check(player.interactOn(villager, hand) == net.minecraft.world.InteractionResult.SUCCESS
                        && villager.isRemoved() && player.getMainHandItem().getCount() == 1,
                "villager retry commits once from normal interaction");
        var results = level.getEntitiesOfClass(BlightedVillager.class, bounds);
        var drops = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, bounds);
        fixtures.addAll(results);
        fixtures.addAll(drops);
        check(results.size() == 1, "one replacement villager on retry, got " + results.size());
        Mob replacement = results.get(0);
        var stored = replacement.saveWithoutId(new net.minecraft.nbt.CompoundTag()).get("Inventory");
        check(stored == null || stored instanceof net.minecraft.nbt.ListTag list && list.isEmpty(),
                "replacement has no serialized duplicate food stacks: " + stored);
        if (replacement instanceof net.minecraft.world.entity.npc.InventoryCarrier carrier)
            check(carrier.getInventory().isEmpty(), "replacement has no live duplicate food stacks");
        check(drops.size() == 2 && drops.stream().anyMatch(e -> ItemStack.matches(bread, e.getItem()))
                        && drops.stream().anyMatch(e -> ItemStack.matches(carrots, e.getItem())),
                "villager food drops include both original stacks, counts and metadata exactly once");
    }
}
