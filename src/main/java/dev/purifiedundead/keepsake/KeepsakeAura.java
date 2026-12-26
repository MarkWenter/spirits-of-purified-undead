package dev.purifiedundead.keepsake;

import dev.purifiedundead.blightedarmaments.PhantomStrike;
import dev.purifiedundead.blightedarmaments.SpiritCombat;
import dev.purifiedundead.blightedarmaments.SpiritRetinue;
import dev.purifiedundead.content.ModEffects;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;

/** Server only. Positions are supplied by the companion adapter, never inferred from rendered bones. */
public final class KeepsakeAura {
    private static final int YOUTH = 1, BIRD = 1 << 2, HOUND = 1 << 3, BOW = 1 << 4,
            SUBJECT = 1 << 8, AXE = 1 << 9, CHIEF = 1 << 12, DRAGON = 1 << 15;
    private static final int ANY = YOUTH | BIRD | HOUND | BOW | SUBJECT | AXE | CHIEF | DRAGON;
    private static final Map<UUID, KeepsakeAura> ACTIVE = new HashMap<>();

    private final ServerPlayer owner;
    private final ServerLevel world;
    private final SpiritRetinue pets = new SpiritRetinue();
    private final Supplier<ItemStack> bell;
    private final int[] tried = new int[64];
    private int hand, column;
    private long nextWave, nextArrow;
    private Vec3 center;
    private int mask;

    private KeepsakeAura(ServerPlayer owner) {
        this.owner = owner;
        world = owner.serverLevel();
        bell = () -> KeepsakeSlots.get(Keepsake.worn(owner), 2);
    }

    public static void register() {
        var bus = net.minecraftforge.common.MinecraftForge.EVENT_BUS;
        bus.addListener(KeepsakeAura::logout);
        bus.addListener(KeepsakeAura::stop);
        bus.addListener(KeepsakeAura::melee);
    }

    private static void stop(ServerStoppedEvent event) {
        ACTIVE.clear();
    }

    private static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) clear(player);
    }

    public static void clear(ServerPlayer player) {
        KeepsakeAura aura = ACTIVE.get(player.getUUID());
        if (aura != null && aura.owner == player) {
            ACTIVE.remove(player.getUUID());
            aura.pets.clear();
        }
    }

    public static void tick(ServerPlayer player, Vec3 origin, int mask) {
        var aura = ACTIVE.get(player.getUUID());
        boolean enabled = mask >= 0 && (mask & ANY) != 0 && origin != null
                && player.isAlive() && !player.isSpectator() && !player.isRemoved();
        if (aura != null && (!enabled || aura.owner != player || aura.world != player.level())) {
            clear(aura.owner);
            aura = null;
        }
        if (!enabled) return;
        if (aura == null) {
            aura = new KeepsakeAura(player);
            ACTIVE.put(player.getUUID(), aura);
        }
        aura.update(origin, mask);
    }

    private void update(Vec3 origin, int mask) {
        this.mask = mask;
        center = origin.add(0, .76, 0);
        boolean bird = (mask & BIRD) != 0;
        pets.follow(owner, origin, bird ? Keepsake.heading(owner) : owner.getYRot(), bird, (mask & HOUND) != 0, bell);
        int radius = KeepsakeConfig.auraRadius();
        int phase = Math.floorMod(owner.tickCount + owner.getId(), 20);
        if ((mask & CHIEF) != 0) grow(origin, radius, phase);
        if (phase == 0 && (mask & (YOUTH | AXE | DRAGON)) != 0) pulse(radius);
        if ((mask & (BOW | SUBJECT)) != 0) defend(radius);
    }

    // Amortize a fixed number of columns over the second. A prime stride visits
    // every column before repeating for all configured diameters (3..25).
    private void grow(Vec3 origin, int radius, int phase) {
        int budget = KeepsakeConfig.cropAttempts();
        int attempts = (phase + 1) * budget / 20 - phase * budget / 20;
        if (attempts == 0) return;
        int width = radius * 2 + 1;
        BlockPos base = BlockPos.containing(origin);
        var pos = new BlockPos.MutableBlockPos();
        for (int n = 0; n < attempts; n++) {
            column = (column + 29) % (width * width);
            int x = column % width - radius, z = column / width - radius;
            int room = radius * radius - x * x - z * z;
            if (room < 0) continue;
            pos.setWithOffset(base, x, 0, z);
            if (!world.hasChunkAt(pos)) continue;
            for (int y = -2; y <= 2; y++) {
                if (y * y > room) continue;
                pos.setWithOffset(base, x, y, z);
                var state = world.getBlockState(pos);
                if (state.getBlock() instanceof CropBlock && state.isRandomlyTicking()) {
                    // Use normal growth hooks so that light, substrate and other mods still apply.
                    state.randomTick(world, pos.immutable(), world.random);
                }
            }
        }
    }

    private void pulse(int radius) {
        int extra = (mask & YOUTH) != 0 ? KeepsakeConfig.growthTicks() : 0;
        int ticks = (mask & DRAGON) != 0 ? KeepsakeConfig.corrosionTicks() : 0;
        boolean attack = (mask & AXE) != 0 && owner.getRandom().nextDouble() < KeepsakeConfig.executionChance();
        if (extra == 0 && ticks == 0 && !attack) return;
        LivingEntity nearest = null;
        double best = radius * radius;
        for (var e : world.getEntitiesOfClass(LivingEntity.class, new AABB(center, center).inflate(radius))) {
            if (!e.isAlive() || e.isRemoved() || e == owner) continue;
            double gap = e.getBoundingBox().distanceToSqr(center);
            if (gap > radius * radius) continue;
            if (extra > 0 && e instanceof AgeableMob young && young.getAge() < 0)
                young.setAge(Math.min(0, young.getAge() + extra));
            if ((!attack && ticks == 0) || !SpiritCombat.hostile(owner, e)) continue;
            if (ticks > 0)
                e.addEffect(new MobEffectInstance(ModEffects.CORROSION.get(), ticks, 0, false, false, true), owner);
            if (attack && gap <= best && visible(e.getEyePosition())) {
                nearest = e;
                best = gap;
            }
        }
        if (nearest != null)
            PhantomStrike.ambush(owner, center, nearest, KeepsakeSlots.get(Keepsake.worn(owner), 9));
    }

    private boolean visible(Vec3 to) {
        return world.clip(new ClipContext(center, to, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, owner)).getType() == HitResult.Type.MISS;
    }

    private AABB reach() {
        return new AABB(center, center).inflate(.36, .78, .36);
    }

    // Direct hits include vanilla explosions. A wave must never start another wave.
    public static void struck(ServerPlayer player, DamageSource source) {
        KeepsakeAura aura = ACTIVE.get(player.getUUID());
        if (aura == null || aura.owner != player || aura.world != player.level()
                || source.getDirectEntity() instanceof PhantomStrike) return;
        if (source.getEntity() instanceof LivingEntity attacker && !SpiritCombat.canHit(player, attacker)) return;
        aura.wave();
    }

    // Non-colliding companions cannot block a melee swing or act as projectile targets.
    // A swing that crosses the companion on its way to the wearer still counts.
    private static void melee(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.getAmount() <= 0
                || !(event.getSource().getDirectEntity() instanceof LivingEntity attacker)) return;
        KeepsakeAura aura = ACTIVE.get(player.getUUID());
        if (aura == null || aura.owner != player || aura.world != player.level()
                || (aura.mask & SUBJECT) == 0 || !SpiritCombat.canHit(player, attacker)) return;
        var box = aura.reach().inflate(.28);
        Vec3 to = player.getBoundingBox().getCenter();
        if (box.contains(to) || box.clip(attacker.getEyePosition(), to).isPresent()) aura.wave();
    }

    private void wave() {
        long now = world.getGameTime();
        if ((mask & SUBJECT) == 0 || now < nextWave || !owner.isAlive() || owner.isSpectator()) return;
        nextWave = now + KeepsakeConfig.waveCooldown();
        PhantomStrike.repel(owner, center);
    }

    private boolean hostile(Projectile shot) {
        if (shot instanceof ThrownTrident || shot instanceof ThrownEnderpearl || shot instanceof FishingHook
                || shot instanceof ThrownExperienceBottle || shot.isRemoved() || shot.noPhysics) return false;
        var shooter = shot.getOwner();
        if (shooter == null) return shot instanceof AbstractArrow || shot instanceof AbstractHurtingProjectile;
        return shooter instanceof LivingEntity attacker && SpiritCombat.canHit(owner, attacker);
    }

    private boolean firstTry(int id) {
        for (int seen : tried) if (id == seen) return false;
        tried[hand++ & (tried.length - 1)] = id;
        return true;
    }

    private void defend(int radius) {
        long now = world.getGameTime();
        boolean bow = (mask & BOW) != 0 && now >= nextArrow && KeepsakeConfig.interceptChance() > 0;
        boolean repel = (mask & SUBJECT) != 0 && now >= nextWave;
        if (!bow && !repel) return;
        var body = reach();
        int distance = bow ? radius : 4;
        for (var shot : world.getEntitiesOfClass(Projectile.class, body.inflate(distance))) {
            Vec3 delta = shot.getDeltaMovement();
            if (delta.lengthSqr() < 1.0e-6 || !hostile(shot)) continue;
            Vec3 here = shot.position();
            boolean contact = repel && (body.contains(here) || body.clip(here, here.add(delta)).isPresent());
            boolean incoming = bow && here.distanceToSqr(center) <= radius * radius
                    && delta.dot(center.subtract(here)) > 0;
            if ((!contact && !incoming) || !visible(here)) continue;
            if (incoming && firstTry(shot.getId())
                    && owner.getRandom().nextDouble() < KeepsakeConfig.interceptChance()
                    && PhantomStrike.countershot(owner, center, here)) {
                nextArrow = now + 3;
                shot.discard();
                world.playSound(null, center.x, center.y, center.z,
                        SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, .48F, 1.65F);
                world.sendParticles(ParticleTypes.CRIT, here.x, here.y, here.z, 7, .09, .09, .09, .08);
                bow = false;
            } else if (contact) {
                wave();
                repel = false;
            }
            if (!bow && !repel) break;
        }
    }
}
