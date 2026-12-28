package dev.purifiedundead.combat;

import dev.purifiedundead.blightedarmaments.SpiritWeapons;
import dev.purifiedundead.blightedarmaments.ArsenalCast;
import dev.purifiedundead.content.ModItems;
import dev.purifiedundead.config.PurifiedUndeadConfig;
import dev.purifiedundead.network.GuardianActionPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import top.theillusivec4.curios.api.CuriosApi;

import java.util.HashMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.UUID;

/** Server authority for guardian and held blade movement. */
public final class GuardianMovementService {
    private static final Map<UUID, AirState> STATES = new HashMap<>();
    private static final Map<UUID, MovementRequestBudget> REQUESTS = new HashMap<>();
    static final long REQUEST_GRACE_TICKS = 5L;

    public static void perform(ServerPlayer player, GuardianActionPacket.Action action) {
        if (!REQUESTS.computeIfAbsent(player.getUUID(), ignored -> new MovementRequestBudget())
                .allow(player.server.getTickCount())) return;
        if (action == GuardianActionPacket.Action.TOGGLE_FERIN
                || action == GuardianActionPacket.Action.TOGGLE_GUARDIAN_MOVEMENT) {
            AbilityPreferences.toggle(player, action == GuardianActionPacket.Action.TOGGLE_FERIN);
            return;
        }
        if (action == GuardianActionPacket.Action.WALL_JUMP) {
            if (!dev.purifiedundead.slate.WallGrip.jump(player)) rejectPrediction(player);
            return;
        }
        if (action == GuardianActionPacket.Action.GRIP_HELD
                || action == GuardianActionPacket.Action.GRIP_RELEASED) {
            dev.purifiedundead.slate.WallGrip.input(
                    player, action == GuardianActionPacket.Action.GRIP_HELD);
            return;
        }
        if (!valid(player) || (!isEquipped(player) && !blade(player, action))) {
            rejectPrediction(player);
            return;
        }
        AirState state = STATES.computeIfAbsent(player.getUUID(), ignored -> new AirState());
        if (player.onGround()
                && !(player.isInWater()
                        && action == GuardianActionPacket.Action.AIR_DASH
                        && blade(player, action))) {
            state.queueForTakeoff(action, player.level().getGameTime());
            return;
        }
        if (!performAirborne(player, state, action)) rejectPrediction(player);
    }

    private static boolean valid(ServerPlayer p) {
        return p.isAlive()
                && !p.isRemoved()
                && !p.isSpectator()
                && !p.isPassenger()
                && !p.getAbilities().flying
                && !p.isFallFlying()
                && AbilityPreferences.movement(p);
    }

    private static boolean blade(ServerPlayer p, GuardianActionPacket.Action a) {
        return switch (a) {
            case AIR_DASH ->
                    p.getMainHandItem().is(SpiritWeapons.FIN.get())
                            && !p.getCooldowns().isOnCooldown(SpiritWeapons.FIN.get());
            case DOUBLE_JUMP -> p.getMainHandItem().is(SpiritWeapons.CLAW.get()) && !p.isInWater();
            default -> false;
        };
    }

    /** Script entry point, with the same priority, budget and airborne flags as keyboard input. */
    public static boolean useHeldBlade(ServerPlayer player) {
        if (!player.server.isSameThread() || !valid(player)) return false;
        var action =
                player.getMainHandItem().is(SpiritWeapons.FIN.get())
                        ? GuardianActionPacket.Action.AIR_DASH
                        : GuardianActionPacket.Action.DOUBLE_JUMP;
        if (!blade(player, action)
                || player.onGround() && !player.isInWater()
                || !REQUESTS.computeIfAbsent(
                                player.getUUID(), ignored -> new MovementRequestBudget())
                        .allow(player.server.getTickCount())) return false;
        if (!performAirborne(
                player,
                STATES.computeIfAbsent(player.getUUID(), ignored -> new AirState()),
                action)) return false;
        player.connection.send(new ClientboundSetEntityMotionPacket(player));
        return true;
    }

    private static boolean performAirborne(
            ServerPlayer player, AirState state, GuardianActionPacket.Action action) {
        if (!valid(player)) return false;
        boolean air = !player.onGround();
        boolean equipped = air && isEquipped(player);
        if (action == GuardianActionPacket.Action.DOUBLE_JUMP && air) {
            if (equipped && !state.jumped) {
                state.jumped = true;
                state.jumpTick = player.level().getGameTime();
            } else if (!state.claw && blade(player, action) && ArsenalCast.trail(player, false))
                state.claw = true;
            else return false;
            player.setDeltaMovement(
                    GuardianMotion.jump(
                            player.getDeltaMovement(),
                            PurifiedUndeadConfig.get(
                                    PurifiedUndeadConfig.VALUES.guardianDoubleJumpVelocity)));
            player.fallDistance = 0;
        } else if (action == GuardianActionPacket.Action.AIR_DASH) {
            boolean firstDash = equipped && !player.isInWater() && !state.dashed;
            if (firstDash) {
                state.dashed = true;
                state.dashTick = player.level().getGameTime();
            } else if (!(blade(player, action)
                    && (air || player.isInWater())
                    && ArsenalCast.trail(player, true))) return false;
            double speed = PurifiedUndeadConfig.get(PurifiedUndeadConfig.VALUES.guardianAirDashSpeed);
            player.setDeltaMovement(
                    firstDash
                            ? GuardianMotion.dash(player.getDeltaMovement(), player.getYRot(), speed)
                            : GuardianMotion.surge(player.getXRot(), player.getYRot(), speed));
        } else return false;
        // Normal keyboard input is already predicted by the client.
        player.hasImpulse = true;
        return true;
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) {
            return;
        }
        AirState state = STATES.get(player.getUUID());
        if (state == null) {
            return;
        }
        long gameTime = player.level().getGameTime();
        if (!player.isAlive()) {
            STATES.remove(player.getUUID());
        } else if (player.onGround()) {
            if (!state.hasLivePending(gameTime)) {
                STATES.remove(player.getUUID());
            }
        } else if (state.hasLivePending(gameTime)) {
            for (GuardianActionPacket.Action action : state.takePending(gameTime)) {
                performAirborne(player, state, action);
            }
        }
    }

    @SubscribeEvent
    public void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        STATES.remove(event.getEntity().getUUID());
        REQUESTS.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public void onServerStopped(net.minecraftforge.event.server.ServerStoppedEvent event) {
        STATES.clear();
        REQUESTS.clear();
    }

    private static void rejectPrediction(ServerPlayer player) {
        player.connection.teleport(
                player.getX(), player.getY(), player.getZ(), player.getYRot(), player.getXRot());
        player.connection.send(new ClientboundSetEntityMotionPacket(player));
    }

    private static void syncMotion(ServerPlayer player) {
        AbilityPreferences.sync(player);
        var packet =
                new dev.purifiedundead.network.GuardianMotionSettingsPacket(
                        PurifiedUndeadConfig.get(
                                PurifiedUndeadConfig.VALUES.guardianDoubleJumpVelocity),
                        PurifiedUndeadConfig.get(PurifiedUndeadConfig.VALUES.guardianAirDashSpeed));
        dev.purifiedundead.network.ModNetwork.CHANNEL.send(
                net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> player), packet);
    }

    @SubscribeEvent
    public void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) syncMotion(player);
    }

    @SubscribeEvent
    public void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            STATES.remove(player.getUUID());
            syncMotion(player);
        }
    }

    @SubscribeEvent
    public void onDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            STATES.remove(player.getUUID());
            syncMotion(player);
        }
    }

    @SubscribeEvent
    public void onClone(PlayerEvent.Clone event) {
        AbilityPreferences.copy(event.getOriginal(), event.getEntity());
    }

    private static boolean isEquipped(ServerPlayer player) {
        if (!AbilityPreferences.movement(player)) return false;
        return CuriosApi.getCuriosInventory(player)
                .map(
                        handler ->
                                handler.isEquipped(ModItems.ANCIENT_CONTRACT.get())
                                        && handler.isEquipped(ModItems.GUARDIAN_WARRIORS.get()))
                .orElse(false);
    }

    /** Read only successful guardian inputs, including requests accepted on takeoff. */
    public static long airDashTick(ServerPlayer player) {
        AirState state = STATES.get(player.getUUID());
        return state != null && state.dashed ? state.dashTick : Long.MIN_VALUE;
    }

    public static boolean jumpedAfterDash(ServerPlayer player) {
        AirState state = STATES.get(player.getUUID());
        return state != null && state.jumped && state.dashed && state.jumpTick >= state.dashTick;
    }

    static final class AirState {
        // Buffered inputs may be consumed in enum order on the same takeoff tick.
        private long dashTick, jumpTick;
        private boolean jumped;
        private boolean dashed, claw;
        private final EnumSet<GuardianActionPacket.Action> pending =
                EnumSet.noneOf(GuardianActionPacket.Action.class);
        private long pendingUntil = Long.MIN_VALUE;

        void queueForTakeoff(GuardianActionPacket.Action action, long gameTime) {
            if (!hasLivePending(gameTime)) {
                jumped = false;
                dashed = false;
                claw = false;
                pending.clear();
            }
            pending.add(action);
            pendingUntil = gameTime + REQUEST_GRACE_TICKS;
        }

        boolean hasLivePending(long gameTime) {
            if (pending.isEmpty() || gameTime > pendingUntil) {
                pending.clear();
                return false;
            }
            return true;
        }

        EnumSet<GuardianActionPacket.Action> takePending(long gameTime) {
            if (!hasLivePending(gameTime)) {
                return EnumSet.noneOf(GuardianActionPacket.Action.class);
            }
            EnumSet<GuardianActionPacket.Action> actions = EnumSet.copyOf(pending);
            pending.clear();
            return actions;
        }
    }
}
