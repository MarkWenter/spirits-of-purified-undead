package dev.purifiedundead.combat;

import com.mojang.authlib.GameProfile;
import dev.purifiedundead.api.PurifiedUndeadScripts;
import dev.purifiedundead.content.ModItems;
import dev.purifiedundead.slate.MemoryEffects;
import dev.purifiedundead.slate.MemoryStorage;
import dev.purifiedundead.slate.SlateContent;
import java.util.UUID;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.util.FakePlayer;
import top.theillusivec4.curios.api.CuriosApi;

/** Exercise the actual slash, damage events, attribution and kill credit in a fresh world. */
public final class LilyAssistSmoke {
    public static void run(ServerLevel level) {
        var owner = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "LilyAttackProbe"));
        var spawn = level.getSharedSpawnPos();
        owner.setPos((spawn.getX() & ~15) + 8, 182, (spawn.getZ() & ~15) + 8);
        var slots = CuriosApi.getCuriosInventory(owner).orElseThrow(IllegalStateException::new).getCurios();
        slots.get("ancient_contract").getStacks().setStackInSlot(0, new ItemStack(ModItems.ANCIENT_CONTRACT.get()));
        var warriorGroup = slots.get("undead_warrior");
        if (warriorGroup.getSlots() < 2) warriorGroup.grow(2 - warriorGroup.getSlots());
        warriorGroup.update();
        var warriors = warriorGroup.getStacks();
        warriors.setStackInSlot(0, new ItemStack(ModItems.FERIN_WARRIOR.get()));
        warriors.setStackInSlot(1, new ItemStack(ModItems.HOENIR_WARRIOR.get()));
        var logGroup = slots.get("wanderer_log");
        if (logGroup.getSlots() < 1) logGroup.grow(1);
        logGroup.update();
        var diaries = logGroup.getStacks();
        var book = new ItemStack(ModItems.LILY_DIARY.get());
        var memories = NonNullList.withSize(8, ItemStack.EMPTY);
        memories.set(0, new ItemStack(SlateContent.MEMORIES.get("julius").get()));
        MemoryStorage.write(book, memories);
        diaries.setStackInSlot(0, book);
        owner.setSprinting(true);
        owner.setHealth(10);
        var target = EntityType.COW.create(level);
        target.setPos(owner.position().add(0, 0, 3));
        try {
            check(level.addFreshEntity(target), "target spawn");
            check(MemoryEffects.active(owner, "julius") && MemoryEffects.sprintMultiplier(owner) > 1,
                    "sprint setup");
            var slash = LilyAssist.capture(owner, 0, target);
            float expected = slash.power() * slash.multiplier();
            float before = target.getHealth();
            slash.hit(owner, target, 1);
            var source = target.getLastDamageSource();
            check(source != null && source.is(DamageTypes.PLAYER_ATTACK) && source.getEntity() == owner
                            && source.getDirectEntity() != owner && PurifiedUndeadScripts.isLilyAssist(source),
                    "player damage identity and script marker");
            check(Math.abs(before - target.getHealth() - expected) < 0.001, "single sprint application");
            check(owner.getHealth() > 10 && HoenirCombatEvents.hasMark(owner, target), "lifesteal and mark");
            target.setHealth(1);
            slash.hit(owner, target, 1);
            check(!target.isAlive() && target.getKillCredit() == owner, "player kill credit");
            check(!FerinPlayerStateStorage.has(owner), "no recursive Ferin combo");
            check(ModDamageTypes.ferinAssist(level, owner).is(ModDamageTypes.FERIN_ASSIST), "ordinary Ferin type");
            System.out.println("LILY_PLAYER_DAMAGE_OK player kill, lifesteal, mark, sprint and no recursion");
        } finally {
            HoenirCombatEvents.consumeMark(owner, target);
            target.discard();
        }
    }

    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError("Lily attack: " + message);
    }
}
