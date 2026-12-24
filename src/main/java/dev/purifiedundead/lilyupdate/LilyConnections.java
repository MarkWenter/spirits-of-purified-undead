package dev.purifiedundead.lilyupdate;

import dev.purifiedundead.content.ModItems;
import dev.purifiedundead.entity.FerinEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import top.theillusivec4.curios.api.CuriosApi;

/** Read-only adapter to the two existing game features used by Lily. */
final class LilyConnections {
    private LilyConnections() {}

    static void install() {
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(LilyConnections::onRelease);
    }

    private static void onRelease(EntityJoinLevelEvent event) {
        if (event.getLevel() instanceof ServerLevel level && event.getEntity() instanceof FerinEntity ferin) {
            ferin.getOwnerUuid().ifPresent(owner -> LilyFollow.released(owner, level, event.getEntity().getId()));
        }
    }

    static boolean accepted(ServerLevel world, int id, java.util.UUID owner) {
        return world.getEntity(id) instanceof FerinEntity visual && visual.belongsTo(owner);
    }

    static boolean wantsCompanion(ServerPlayer player) {
        return dev.purifiedundead.content.relic.LostKeepsakeItem.active(player);
    }

    static long airDashTick(ServerPlayer p) {
        return dev.purifiedundead.combat.GuardianMovementService.airDashTick(p);
    }

    static boolean jumpedAfterDash(ServerPlayer p) {
        return dev.purifiedundead.combat.GuardianMovementService.jumpedAfterDash(p);
    }

    static boolean sisters(ServerPlayer p) {
        // Recheck the live slots, including an unequip in the same tick. Curios 9
        // caches item-keyed queries and can otherwise grant a stale second impulse.
        return CuriosApi.getCuriosInventory(p)
                .map(inv -> inv.findFirstCurio(stack -> stack.is(ModItems.GUARDIAN_WARRIORS.get())).isPresent())
                .orElse(false);
    }

}
