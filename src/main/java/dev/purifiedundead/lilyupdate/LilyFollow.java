package dev.purifiedundead.lilyupdate;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;

import static dev.purifiedundead.lilyupdate.LilyMove.*;

/** Server-thread ownership and lifetime. Activation lasts only for this login. */
final class LilyFollow {
    private static final Map<UUID, Session> ACTIVE = new HashMap<>();
    // /lily off silences this wearing of the relic, without changing the stack or save.
    private static final Set<UUID> DISMISSED = new HashSet<>();
    private static final ArrayList<Session> ORDER = new ArrayList<>();
    private static int first;
    private static long remaining;
    private static final long SEARCH_PER_TICK = 1_800_000L;

    private LilyFollow() {}

    static void install() {
        var bus = net.minecraftforge.common.MinecraftForge.EVENT_BUS;
        bus.addListener(LilyFollow::commands);
        bus.addListener(LilyFollow::tick);
        bus.addListener(LilyFollow::logout);
        bus.addListener(LilyFollow::stop);
    }

    private static void commands(RegisterCommandsEvent event) {
        var cmd = Commands.literal("lily").requires(src -> src.hasPermission(2));
        for (LilyForm form : LilyForm.values()) {
            String label = form.name().toLowerCase(java.util.Locale.ROOT);
            cmd.then(Commands.literal(label).executes(ctx -> {
                activate(ctx.getSource().getPlayerOrException(), form);
                ctx.getSource().sendSuccess(() -> Component.literal("Lily • " + label), false);
                return 1;
            }));
        }
        cmd.then(Commands.literal("off").executes(ctx -> {
            ServerPlayer player = ctx.getSource().getPlayerOrException();
            if (LilyConnections.wantsCompanion(player)) DISMISSED.add(player.getUUID());
            disable(player);
            ctx.getSource().sendSuccess(() -> Component.literal("Lily • off"), false);
            return 1;
        }));
        cmd.then(Commands.literal("assist").executes(ctx -> {
            var p = ctx.getSource().getPlayerOrException();
            if (figure(p) == null) return 0;
            assist(p);
            return 1;
        }));
        cmd.then(Commands.literal("status").executes(ctx -> {
            var p = ctx.getSource().getPlayerOrException();
            Session s = ACTIVE.get(p.getUUID());
            String info = s == null ? "off" : s.actor == null ? "waiting" :
                    s.actor.move() + "  " + (s.brain == null ? "departing" : s.brain.status()) + "  id=" + s.actor.getId();
            ctx.getSource().sendSuccess(() -> Component.literal("Lily • " + info), false);
            return 1;
        }));
        event.getDispatcher().register(cmd);
    }

    static void activate(ServerPlayer p, LilyForm form) {
        DISMISSED.remove(p.getUUID());
        Session s = ACTIVE.computeIfAbsent(p.getUUID(), Session::new);
        s.manual = true;
        s.form = form;
        if (s.actor != null) s.actor.shape(form);
    }

    static void disable(ServerPlayer p) {
        Session old = ACTIVE.remove(p.getUUID());
        if (old != null) old.stop();
    }

    static LilyFigure figure(ServerPlayer p) {
        Session s = ACTIVE.get(p.getUUID());
        return s == null ? null : s.actor;
    }

    static boolean owns(UUID owner, LilyFigure f) {
        Session s = ACTIVE.get(owner);
        return s != null && s.actor == f;
    }

    static void teleported(ServerPlayer p) {
        if (!p.serverLevel().getServer().isSameThread()) return;
        Session s = ACTIVE.get(p.getUUID());
        if (s != null && s.actor != null) s.teleport = true;
    }

    // Confirm admission at the end of the tick so a cancelled spawn cannot start a cast.
    static void released(UUID owner, ServerLevel level, int id) {
        Session s = ACTIVE.get(owner);
        if (s != null && s.actor != null && s.actor.level() == level && !s.actor.move().warp())
            s.pendingRelease = id;
    }

    static void assist(ServerPlayer p) {
        LilyFigure f = figure(p);
        if (f != null && f.level() == p.level() && !f.isRemoved()) f.summon();
    }

    private static void logout(PlayerEvent.PlayerLoggedOutEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            DISMISSED.remove(p.getUUID());
            disable(p);
        }
    }

    private static void stop(ServerStoppedEvent e) {
        DISMISSED.clear();
        ACTIVE.clear();
        ORDER.clear();
        first = 0;
    }

    private static void tick(net.minecraftforge.event.TickEvent.ServerTickEvent event) {
        if (event.phase != net.minecraftforge.event.TickEvent.Phase.END) return;
        // Reconcile the real slot, including login, death retention and same-tick swaps.
        // A manual preview takes precedence until /lily off or logout.
        for (ServerPlayer player : event.getServer().getPlayerList().getPlayers()) {
            Session current = ACTIVE.get(player.getUUID());
            if (current != null && current.manual) continue;
            if (LilyConnections.wantsCompanion(player)) {
                if (DISMISSED.contains(player.getUUID())) continue;
                if (current == null) {
                    current = new Session(player.getUUID());
                    ACTIVE.put(current.owner, current);
                }
                LilyForm desired = LilyConnections.automaticForm(player);
                if (current.form != desired) {
                    current.form = desired;
                    if (current.actor != null) current.actor.shape(desired);
                }
            } else {
                DISMISSED.remove(player.getUUID());
                if (current != null) disable(player);
            }
        }
        if (ACTIVE.isEmpty()) return;
        remaining = SEARCH_PER_TICK;
        ORDER.clear();
        ORDER.addAll(ACTIVE.values());
        int count = ORDER.size();
        int next = (first + 1) % count;
        for (int i = 0; i < count; i++) {
            int slot = (first + i) % count;
            Session s = ORDER.get(slot);
            if (ACTIVE.get(s.owner) != s) continue;
            ServerPlayer p = event.getServer().getPlayerList().getPlayer(s.owner);
            if (p == null) {
                s.stop();
                ACTIVE.remove(s.owner);
                continue;
            }
            long before = remaining;
            s.update(p);
            if (before > 0 && remaining <= 0) next = (slot + 1) % count;
        }
        first = next;
        ORDER.clear();
    }

    static LilyPath.Status advance(LilyPath path, LilyGround terrain) {
        if (remaining <= 0) return LilyPath.Status.SEARCHING;
        long start = System.nanoTime();
        LilyPath.Status state = path.advance(terrain, remaining);
        remaining -= System.nanoTime() - start;
        return state;
    }

    private static final class Session {
        final UUID owner;
        LilyForm form;
        LilyFigure actor;
        LilyBrain brain;
        int remainingTicks, pendingRelease;
        boolean teleport, manual;
        private boolean arriving, recovery;
        private int cooldown, repairDelay;

        Session(UUID owner) { this.owner = owner; }

        void remove() {
            LilyFigure previous = actor;
            actor = null;
            if (previous != null) previous.retire();
            brain = null;
            pendingRelease = 0;
        }

        void stop() {
            remove();
            teleport = arriving = recovery = false;
            remainingTicks = cooldown = repairDelay = 0;
        }

        void depart(boolean emergency) {
            remainingTicks = emergency ? 4 : 22;
            recovery = emergency;
            arriving = false;
            pendingRelease = 0;
            brain = null;
            actor.pose(emergency ? RECOVER_OUT : TELEPORT_OUT, actor.phasing());
        }

        void update(ServerPlayer p) {
            ServerLevel world = p.serverLevel();
            Vec3 now = p.position();
            if (!p.isAlive() || p.isRemoved() || p.isSpectator() || !LilyBrain.valid(now)) {
                stop();
                return;
            }
            // Entity.setRemoved is final. Also detect a detached entry even when a
            // third-party purge bypassed the removal flag. ID lookup never loads chunks.
            if (repairDelay > 0) --repairDelay;
            if (actor != null && (actor.isRemoved() || (actor.level() == world
                    && world.getEntity(actor.getId()) != actor))) {
                boolean unexpected = actor.level() == world && !teleport && brain != null;
                remove();
                arriving = true;
                remainingTicks = 0;
                if (unexpected) {
                    // Repair immediately once, then bound repeated purge/recreate churn.
                    recovery = true;
                    cooldown = repairDelay;
                    repairDelay = cooldown + 10;
                }
            }
            if (actor != null) {
                if (actor.level() != world || teleport) {
                    // A burst of teleports changes only the eventual destination.
                    teleport = false;
                    if (brain != null || recovery) {
                        depart(false);
                        return;
                    }
                }
                if (brain == null) {
                    if (--remainingTicks > 0) return;
                    remove();
                    arriving = true;
                } else if (actor.ownerId() != p.getId()) {
                    stop();
                }
            }
            if (actor == null) {
                teleport = false;
                if (cooldown > 0 && --cooldown > 0) return;
                LilyGround terrain = new LilyGround(world);
                Vec3 pos = LilyBrain.arrival(terrain, p);
                if (pos == null) {
                    cooldown = 5;
                    return;
                }
                LilyFigure next = LilyUpdateContent.FIGURE.get().create(world);
                if (next == null) { cooldown = 20; return; }
                next.bind(owner, p.getId(), form);
                next.setPos(pos);
                next.setYRot(LilyBrain.heading(now.subtract(pos)));
                actor = next;
                brain = new LilyBrain(terrain, p, pos, recovery, LilyConnections::sisters);
                LilyMove state = brain.restMove(pos);
                if (arriving) {
                    state = recovery ? RECOVER_IN : switch (state) {
                        case HOVER -> TELEPORT_AIR;
                        case WATER_IDLE, UNDERWATER_IDLE -> TELEPORT_WATER;
                        default -> TELEPORT_IN;
                    };
                }
                next.pose(state, false);
                if (!world.addFreshEntity(next)) {
                    remove();
                    cooldown = 20;
                    return;
                }
                remainingTicks = switch (state) {
                    case RECOVER_IN -> 4;
                    case TELEPORT_IN -> 27;
                    case TELEPORT_AIR -> 22;
                    case TELEPORT_WATER -> 23;
                    default -> 0;
                };
                arriving = recovery = false;
                return;
            }
            if (remainingTicks > 0 && --remainingTicks > 0) {
                brain.observe(p);
                return;
            }
            if (!brain.tick(p, actor)) {
                depart(true);
                return;
            }
            if (pendingRelease != 0) {
                var direction = LilyConnections.release(world, pendingRelease, owner);
                if (direction != null) actor.summonTowards(direction);
                pendingRelease = 0;
            }
        }
    }
}
