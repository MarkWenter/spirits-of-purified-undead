package dev.purifiedundead.lilyupdate;

import dev.purifiedundead.content.ModItems;
import dev.purifiedundead.keepsake.Keepsake;
import net.minecraft.world.phys.Vec3;
import dev.purifiedundead.entity.FerinEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import top.theillusivec4.curios.api.CuriosApi;

/** Only translation point between game rules and companion presentation. */
final class LilyConnections {
    private LilyConnections() {}

    static void install() {
        Keepsake.bind(new Keepsake.Companion() {
            private LilyFigure present(ServerPlayer player) {
                LilyFigure actor = LilyFollow.figure(player);
                return actor != null && !actor.isRemoved() && actor.level() == player.level()
                        && actor.ownerId() == player.getId() && !actor.move().warp() ? actor : null;
            }
            @Override public Vec3 position(ServerPlayer player) {
                LilyFigure actor = present(player);
                return actor == null ? null : actor.position();
            }
            @Override public float heading(ServerPlayer player) {
                LilyFigure actor = present(player);
                return actor == null ? player.getYRot() : actor.getYRot();
            }
            @Override public void riding(ServerPlayer player, boolean enabled) {
                LilyFigure actor = LilyFollow.figure(player);
                if (actor != null && !actor.isRemoved() && actor.level() == player.level()
                        && actor.ownerId() == player.getId()) actor.rideEnabled(enabled);
            }
            @Override public void pray(ServerPlayer player) {
                LilyFigure actor = LilyFollow.figure(player);
                if (actor != null) actor.pray();
            }
        });
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(LilyConnections::onRelease);
    }

    private static void onRelease(EntityJoinLevelEvent event) {
        if (event.getLevel() instanceof ServerLevel level && event.getEntity() instanceof FerinEntity ferin && !ferin.lilyAssist()) {
            ferin.getOwnerUuid().ifPresent(owner -> LilyFollow.released(owner, level, event.getEntity().getId()));
        }
    }

    static Vec3 release(ServerLevel world, int id, java.util.UUID owner) {
        return world.getEntity(id) instanceof FerinEntity visual && !visual.lilyAssist() && visual.belongsTo(owner)
                ? visual.releaseDirection() : null;
    }

    static LilyForm automaticForm(ServerPlayer player) {
        return Keepsake.halfBlighted(player) ? LilyForm.BLIGHT : LilyForm.NORMAL;
    }

    static void struck(LilyFigure actor, java.util.UUID owner, net.minecraft.world.damagesource.DamageSource source) {
        if (owner == null || !(actor.level() instanceof ServerLevel level)
                || !level.getServer().isSameThread() || !LilyFollow.owns(owner, actor)) return;
        ServerPlayer p = level.getServer().getPlayerList().getPlayer(owner);
        if (p != null && p.level() == level) dev.purifiedundead.keepsake.KeepsakeAura.struck(p, source);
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
