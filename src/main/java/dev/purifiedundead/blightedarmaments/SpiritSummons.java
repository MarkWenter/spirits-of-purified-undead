package dev.purifiedundead.blightedarmaments;

import static dev.purifiedundead.blightedarmaments.SpiritConfig.*;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Server thread only. No UUID scans of dimensions, persistent entities or permanent tickets. */
public final class SpiritSummons {
    private static final Map<UUID, SpiritSummons> ACTIVE = new HashMap<>();
    private final ServerPlayer player;
    private MerchantRaven raven;
    private CastleHound hound;
    private SporeCloud cloud, flower, fusion, garden;
    private Volley pending;
    private DragonMist mist;
    private KingDive dive;

    private SpiritSummons(ServerPlayer p) {
        player = p;
    }

    static void register() {
        var bus = net.minecraftforge.common.MinecraftForge.EVENT_BUS;
        bus.addListener(SpiritSummons::endTick);
        bus.addListener(SpiritSummons::stop);
        bus.register(SpiritEvents.class);
        bus.addListener(SpiritSummons::ignoreHound);
    }

    private static void ignoreHound(LivingChangeTargetEvent e) {
        if (e.getNewTarget() instanceof CastleHound) e.setNewTarget(null);
    }

    private static void stop(ServerStoppedEvent e) {
        ACTIVE.clear();
        SporeCloud.clearGardens();
    }

    private static SpiritSummons get(ServerPlayer p) {
        var old = ACTIVE.get(p.getUUID());
        if (old != null && old.player != p) {
            old.dismissAll();
            ACTIVE.remove(p.getUUID());
        }
        return ACTIVE.computeIfAbsent(p.getUUID(), id -> new SpiritSummons(p));
    }

    private static boolean alive(Entity e) {
        return e != null && e.isAlive();
    }

    private static void remove(Entity e) {
        if (alive(e)) e.discard();
    }

    private void dismissAll() {
        remove(raven);
        remove(hound);
        remove(cloud);
        remove(flower);
        remove(fusion);
        remove(garden);
        remove(mist);
        pending = null;
    }

    private static void endTick(ServerTickEvent e) {
        if (e.phase != net.minecraftforge.event.TickEvent.Phase.END) return;
        if (ACTIVE.isEmpty()) return;
        for (var slot : List.copyOf(ACTIVE.values())) {
            if (!slot.update()) ACTIVE.remove(slot.player.getUUID(), slot);
        }
    }

    private boolean update() {
        if (!player.isAlive()
                || player.isRemoved()
                || player.isSpectator()
                || player.serverLevel().getServer().getPlayerList().getPlayer(player.getUUID())
                        != player) {
            dismissAll();
            return false;
        }
        if (dive != null && !dive.update(player)) dive = null;
        cloud = retained(cloud);
        flower = retained(flower);
        fusion = retained(fusion);
        garden = retained(garden);
        if (mist != null && (!alive(mist) || mist.level() != player.level() || mist.expired())) {
            remove(mist);
            mist = null;
        }
        if (alive(hound)) {
            if (hound.level() != player.level()) {
                hound.discard();
                summonHound(player, this);
            } else if (hound.distanceToSqr(player) > 32 * 32) hound.recall(player);
        }
        if (alive(raven)) {
            if (raven.level() != player.level()) {
                var bell = raven.bell;
                raven.discard();
                raven(player, bell);
            } else if (raven.distanceToSqr(player) > 16 * 16) raven.anchor(player);
        }
        // An expired effect can otherwise retain an old dimension via another active pet.
        if (!alive(hound)) hound = null;
        if (!alive(raven)) raven = null;
        if (pending != null && !pending.tick(player)) pending = null;
        return dive != null
                || pending != null
                || alive(raven)
                || alive(hound)
                || alive(cloud)
                || alive(flower)
                || alive(fusion)
                || alive(mist)
                || alive(garden);
    }

    private SporeCloud retained(SporeCloud area) {
        if (!alive(area)) return null;
        if (area.level() == player.level() && !area.expired()) return area;
        area.discard();
        return null;
    }

    private Entity lookup(String name) {
        if (name == null) return null;
        return switch (name) {
            case "raven", "western_merchant" -> raven;
            case "hound", "castle_town_maiden" -> hound;
            case "cloud", "fungal_sorcerer" -> alive(cloud) ? cloud : fusion;
            case "flower", "floral_witch" -> alive(flower) ? flower : fusion;
            case "fusion" -> fusion;
            case "mist", "rot_dragon_orphan" -> mist;
            case "garden", "fungi_and_flowers" -> garden;
            default -> null;
        };
    }

    public static boolean active(ServerPlayer p, String name) {
        var s = ACTIVE.get(p.getUUID());
        return s != null && s.player == p && alive(s.lookup(name));
    }

    public static boolean dismiss(ServerPlayer p, String name) {
        if (!active(p, name)) return false;
        ACTIVE.get(p.getUUID()).lookup(name).discard();
        return true;
    }

    static boolean raven(ServerPlayer p, ItemStack stack) {
        var s = get(p);
        if (alive(s.raven)) {
            s.raven.discard();
            return true;
        }
        var bird = SpiritWeapons.RAVEN.get().create(p.serverLevel());
        if (bird == null) return false;
        bird.bind(p, stack);
        if (!p.serverLevel().addFreshEntity(bird)) return false;
        s.raven = bird;
        return true;
    }

    static boolean hound(ServerPlayer p) {
        var s = get(p);
        if (p.isShiftKeyDown()) return dismiss(p, "hound");
        if (alive(s.hound)) {
            s.hound.recall(p);
            return true;
        }
        return summonHound(p, s);
    }

    private static boolean summonHound(ServerPlayer p, SpiritSummons s) {
        var dog = SpiritWeapons.HOUND.get().create(p.serverLevel());
        if (dog == null) return false;
        dog.bind(p);
        if (!p.serverLevel().addFreshEntity(dog)) return false;
        dog.maintainTicket();
        s.hound = dog;
        return true;
    }

    static boolean cloud(ServerPlayer p, int form) {
        var s = get(p);
        var mist = SpiritWeapons.CLOUD.get().create(p.serverLevel());
        if (mist == null) return false;
        var partner = mist.cast(p, form);
        if (!p.serverLevel().addFreshEntity(mist) || !mist.isAlive()) return false;
        // The last cast owns the fusion, including its damage, expiration and script controls.
        if (form == SporeCloud.GARDEN) {
            remove(s.garden);
            s.garden = mist;
            mist.trackGarden();
        } else {
            remove(s.fusion);
            if (form == SporeCloud.SPORE) remove(s.cloud);
            else remove(s.flower);
            if (partner != null) {
                remove(partner);
                s.fusion = mist;
                SpiritSounds.play(
                        p, net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME, .7F, .7F);
            } else if (form == SporeCloud.SPORE) s.cloud = mist;
            else s.flower = mist;
        }
        return true;
    }

    static boolean dive(ServerPlayer p) {
        var s = get(p);
        if (s.dive != null) return false;
        s.dive = new KingDive(p);
        return true;
    }

    static boolean land(ServerPlayer p) {
        var s = ACTIVE.get(p.getUUID());
        if (s == null || s.player != p || s.dive == null) return false;
        var dive = s.dive;
        s.dive = null;
        return dive.land(p);
    }

    static boolean dragon(ServerPlayer p) {
        var fresh = DragonMist.create(p);
        if (fresh == null) return false;
        var s = get(p);
        remove(s.mist);
        s.mist = fresh;
        return true;
    }

    static boolean volley(ServerPlayer p, ItemStack stack) {
        var s = get(p);
        if (s.pending != null) return false;
        s.pending = new Volley(p, stack);
        return true;
    }

    private static final class Volley {
        private final Level level;
        private final ItemStack focus;
        private final float yaw, pitch;
        private int age, sent;

        Volley(ServerPlayer p, ItemStack stack) {
            level = p.level();
            focus = stack.copy();
            yaw = p.getYRot();
            pitch = p.getXRot();
        }

        boolean tick(ServerPlayer p) {
            if (level != p.level()) return false;
            // Round up so the first shell launches on the cast tick, including non-integral rates.
            int total = (++age * SHELL_COUNT + VOLLEY_TICKS - 1) / VOLLEY_TICKS;
            while (sent < total) {
                float offset = SHELL_COUNT == 1 ? 0 : ((float) sent / (SHELL_COUNT - 1) - .5F) * 50;
                CryptShell.fire(p, focus, yaw + offset, pitch, sent++);
            }
            return sent < SHELL_COUNT;
        }
    }
}
