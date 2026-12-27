package dev.purifiedundead.blightedarmaments;

import dev.purifiedundead.combat.*;
import dev.purifiedundead.content.ModEffects;
import dev.purifiedundead.content.ModItems;
import dev.purifiedundead.progress.ContractProgressService;
import dev.purifiedundead.slate.MemoryEffects;
import dev.purifiedundead.slate.SlateConfig;
import dev.purifiedundead.util.FailureIsolation;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.resources.*;
import net.minecraft.server.level.*;
import net.minecraft.world.damagesource.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.*;
import net.minecraft.world.level.storage.loot.*;
import net.minecraft.world.level.storage.loot.parameters.*;
import net.minecraft.world.phys.*;

import top.theillusivec4.curios.api.CuriosApi;

import java.util.*;

/** One short-lived cast anchor; only independently steered orbs need individual moving entities. */
public final class UltimateCast extends Entity {
    private static final EntityDataAccessor<Integer> KIND =
            SynchedEntityData.defineId(UltimateCast.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> START =
            SynchedEntityData.defineId(UltimateCast.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Integer> INDEX =
            SynchedEntityData.defineId(UltimateCast.class, EntityDataSerializers.INT);
    private static final UltimateArt[] ARTS = UltimateArt.values();
    private static final EntityDataAccessor<Integer> RANK =
            SynchedEntityData.defineId(UltimateCast.class, EntityDataSerializers.INT);
    public static final float ROAR_RADIUS = 8F;
    static final int BEAM_ACTIVE_TICKS = 110;
    private static final double AIMED_OFFSET = 2.5;
    private static final int[] LIFE = {20, 36, 118, 35, 36, 60, 24, 38};
    private static final float WOLF_HEAL =
            UltimateContent.CONFIG.decimal("wolf_slam.healFraction", .05F, 0, 1);
    private static final float RING_HEAL =
            UltimateContent.CONFIG.decimal("blighted_howl.healFraction", .10F, 0, 1);
    private static final float NEEDLE_BONUS =
            UltimateContent.CONFIG.decimal(
                    "cleansing_needle_rain.enhancedMultiplier", 1.25F, 0, 100);
    private static final float EXPOSURE =
            UltimateContent.CONFIG.decimal("blighted_orbs.exposurePerStack", .10F, 0, 10);
    private static final int STUN =
            UltimateContent.CONFIG.integer("lions_blood_roar.stunTicks", 60, 1, 12000);
    private final Set<Integer> pierced = new HashSet<>();
    private UUID owner;
    private float base;
    private float critical = 1F;
    private boolean enhanced;
    private LivingEntity homing;
    private Vec3 direction = Vec3.ZERO;

    public UltimateCast(EntityType<? extends UltimateCast> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(KIND, 0);
        entityData.define(START, 0L);
        entityData.define(INDEX, 0);
        entityData.define(RANK, UltimateArt.BASE_LEVEL);
    }

    public UltimateArt art() {
        int index = entityData.get(KIND);
        return ARTS[index >= 0 && index < ARTS.length ? index : 0];
    }

    public int rank() {
        return UltimateArt.castLevel(entityData.get(RANK));
    }

    public int lifetime() {
        return LIFE[art().ordinal()]
                + (art() == UltimateArt.WOLF_SLAM ? 3 * (rank() - UltimateArt.BASE_LEVEL) : 0);
    }

    public int index() {
        return net.minecraft.util.Mth.clamp(entityData.get(INDEX), 0, 9);
    }

    public int age() {
        return (int)
                Math.min(
                        Integer.MAX_VALUE,
                        Math.max(0L, level().getGameTime() - entityData.get(START)));
    }

    public static long remaining(ServerPlayer player, UltimateArt art) {
        return Math.max(
                0,
                player.getPersistentData().getLong("purified_undead:ultimate/" + art.id)
                        - player.serverLevel().getGameTime());
    }

    public static boolean ready(ServerPlayer player, UltimateArt art) {
        return player.serverLevel().getServer().isSameThread()
                && player.isAlive()
                && !player.isSpectator()
                && remaining(player, art) == 0;
    }

    public static boolean cast(ServerPlayer p, UltimateArt art) {
        boolean cast = cast(p, art, UltimateArt.BASE_LEVEL, 1F);
        if (cast && UltimateContent.IRON) IronUltimates.bookCooldown(p, art);
        return cast;
    }

    static boolean cast(ServerPlayer p, UltimateArt art, int effectiveLevel, float spellPower) {
        if (!Float.isFinite(spellPower) || spellPower < 0 || !ready(p, art)) return false;
        ServerLevel level = p.serverLevel();
        Item warrior =
                switch (art) {
                    case THORN_CLEAVE -> ModItems.FERIN_WARRIOR.get();
                    case LIONS_BLOOD_ROAR -> ModItems.GROTH_WARRIOR.get();
                    case BLASPHEMOUS_LANCE -> ModItems.JULIUS_WARRIOR.get();
                    case CLEANSING_NEEDLE_RAIN -> ModItems.HOENIR_WARRIOR.get();
                    case BLIGHTED_HOWL -> ModItems.GUARDIAN_WARRIORS.get();
                    case BLIGHTED_ORBS -> ModItems.ELEINE_WARRIOR.get();
                    case WOLF_SLAM -> ModItems.ULV_WARRIOR.get();
                    case WRAITH_TALONS -> ModItems.FADEN_WARRIOR.get();
                };
        boolean enhanced =
                CuriosApi.getCuriosInventory(p).map(h -> h.isEquipped(warrior)).orElse(false);
        float levelBase =
                1
                        + (ContractProgressService.hasContract(p)
                                ? ContractProgressService.talismanLevel(p)
                                : 0);
        int rank = UltimateArt.castLevel(effectiveLevel);
        float strength = levelBase * art.damageAt(rank) * spellPower;
        if (!Float.isFinite(strength) || strength < 0) return false;
        int duration = art == UltimateArt.BLASPHEMOUS_LANCE ? BEAM_ACTIVE_TICKS : 0;
        p.getPersistentData()
                .putLong(
                        "purified_undead:ultimate/" + art.id,
                        level.getGameTime() + duration + art.cooldownAt(rank));
        Vec3 forward = p.getLookAngle().normalize(),
                right = new Vec3(forward.z, 0, -forward.x).normalize();
        Vec3 origin =
                switch (art) {
                    case THORN_CLEAVE, WOLF_SLAM ->
                            p.position()
                                    .add(Vec3.directionFromRotation(0, p.getYRot()).scale(2.75));
                    case BLASPHEMOUS_LANCE, CLEANSING_NEEDLE_RAIN ->
                            p.getEyePosition().add(forward.scale(AIMED_OFFSET));
                    default -> p.position();
                };
        for (int i = 0; i < (art == UltimateArt.BLIGHTED_ORBS ? 10 : 1); i++) {
            UltimateCast e = new UltimateCast(UltimateContent.CAST.get(), level);
            e.owner = p.getUUID();
            e.enhanced = enhanced;
            e.base = strength;
            if (art == UltimateArt.THORN_CLEAVE)
                e.critical = FerinCombatEvents.rollStageCritical(p).multiplier();
            e.direction = forward;
            e.entityData.set(KIND, art.ordinal());
            e.entityData.set(RANK, rank);
            e.entityData.set(START, level.getGameTime());
            e.entityData.set(INDEX, i);
            Vec3 start = origin;
            if (art == UltimateArt.BLIGHTED_ORBS) {
                double a = 2 * Math.PI * i / 10;
                start =
                        p.getEyePosition()
                                .add(forward.scale(.85))
                                .add(right.scale(1.25 * Math.cos(a)))
                                .add(0, .70 * Math.sin(a), 0);
            }
            e.moveTo(start.x, start.y, start.z, p.getYRot(), p.getXRot());
            if (level.addFreshEntity(e) && art != UltimateArt.BLIGHTED_ORBS) e.resolve(p, 0);
        }
        return true;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel world)) return;
        if (!(world.getEntity(owner) instanceof ServerPlayer p)
                || !p.isAlive()
                || p.isSpectator()) {
            discard();
            return;
        }
        int t = age();
        if (t >= lifetime()) {
            discard();
            return;
        }
        if (t > 0) resolve(p, t);
    }

    private void resolve(ServerPlayer p, int t) {
        switch (art()) {
            case THORN_CLEAVE -> {
                if (t == 0) lane(p, 4, .8, 1.8, false);
            }
            case LIONS_BLOOD_ROAR -> {
                if (t >= 6 && t <= 24 && (t - 6) % 6 == 0)
                    radial(p, UltimateArt.roarRadius(rank()), false);
            }
            case BLASPHEMOUS_LANCE -> {
                if (t >= 30 && t < 110 && (t - 30) % 10 == 0) lane(p, 16, 1.5, 1.5, true);
            }
            case CLEANSING_NEEDLE_RAIN -> {
                if (t < 27 && t % 3 == 0) needles(p, t / 3);
            }
            case BLIGHTED_HOWL -> {
                if (t >= 10 && t < 34 && (t - 10) % 10 == 0) radial(p, 4.5, true);
            }
            case BLIGHTED_ORBS -> orb(p, t);
            case WOLF_SLAM -> {
                if (t < 3 * rank() && t % 3 == 0) lane(p, 3.5, 1.75, 1.75, false);
            }
            case WRAITH_TALONS -> {
                if (t >= 8 && t <= 16 && t % 2 == 0) talon(p, 1 + (t - 8) / 2);
            }
        }
    }

    private enum Relation {
        FRIEND,
        OTHER,
        UNKNOWN
    }

    private static Relation relation(ServerPlayer p, LivingEntity v) {
        if (v == p) return Relation.FRIEND;
        try {
            if (p.isAlliedTo(v)
                    || v.isAlliedTo(p)
                    || (v instanceof OwnableEntity pet && p.getUUID().equals(pet.getOwnerUUID()))
                    || (UltimateContent.IRON && IronUltimates.summonedBy(p, v)))
                return Relation.FRIEND;
        } catch (RuntimeException | LinkageError failure) {
            // Ownership may come from other mods. Do not assume friend or foe on failure.
            FailureIsolation.report("Ultimate target ownership", failure);
            return Relation.UNKNOWN;
        }
        return Relation.OTHER;
    }

    private static boolean attackable(ServerPlayer p, LivingEntity v) {
        return v.isAlive()
                && v.isAttackable()
                && !v.isSpectator()
                && (!(v instanceof Player other) || p.canHarmPlayer(other));
    }

    private boolean enemy(ServerPlayer p, LivingEntity v) {
        return attackable(p, v) && relation(p, v) == Relation.OTHER;
    }

    private Vec3 flat() {
        return Vec3.directionFromRotation(0, getYRot());
    }

    private void lane(ServerPlayer p, double length, double width, double height, boolean aimed) {
        Vec3 dir = aimed ? direction : flat(), start = aimed ? position() : position().add(0, 1, 0);
        Vec3 end = start.add(dir.scale(length)),
                right = new Vec3(flat().z, 0, -flat().x),
                up = dir.cross(right).normalize();
        AABB broad = new AABB(start, end).inflate(width + height);
        for (var v : level().getEntitiesOfClass(LivingEntity.class, broad, x -> enemy(p, x))) {
            AABB b = v.getBoundingBox();
            Vec3 delta = b.getCenter().subtract(start);
            if (overlaps(delta, b, dir, 0, length)
                    && overlaps(delta, b, right, -width, width)
                    && overlaps(delta, b, up, -height, height)) hit(p, v);
        }
    }

    private static boolean overlaps(Vec3 d, AABB box, Vec3 axis, double min, double max) {
        double radius =
                (Math.abs(axis.x) * box.getXsize()
                                + Math.abs(axis.y) * box.getYsize()
                                + Math.abs(axis.z) * box.getZsize())
                        * .5;
        double value = d.dot(axis);
        return value + radius >= min && value - radius <= max;
    }

    private void radial(ServerPlayer p, double radius, boolean flame) {
        Vec3 pos = position();
        float healFraction =
                flame && enhanced ? RING_HEAL * UltimateArt.levelMultiplier(rank()) : 0;
        for (var v :
                level().getEntitiesOfClass(
                                LivingEntity.class,
                                new AABB(pos, pos)
                                        .inflate(radius + .6, flame ? 3 : radius, radius + .6))) {
            if (!v.isAlive() || v.isSpectator()) continue;
            AABB box = v.getBoundingBox();
            double x = net.minecraft.util.Mth.clamp(pos.x, box.minX, box.maxX) - pos.x;
            double z = net.minecraft.util.Mth.clamp(pos.z, box.minZ, box.maxZ) - pos.z;
            double near = x * x + z * z;
            if (near > radius * radius) continue;
            if (!flame) {
                if (box.distanceToSqr(pos) <= radius * radius && enemy(p, v)) hit(p, v);
                continue;
            }
            if (box.minY > pos.y + 2.6 || box.maxY < pos.y - .3) continue;
            double farX = Math.max(Math.abs(box.maxX - pos.x), Math.abs(box.minX - pos.x)),
                    farZ = Math.max(Math.abs(box.maxZ - pos.z), Math.abs(box.minZ - pos.z));
            howlPulse(p, v, farX * farX + farZ * farZ >= 3.85 * 3.85, healFraction);
        }
    }

    void howlPulse(ServerPlayer p, LivingEntity v, boolean edge, float healFraction) {
        if (!v.isAlive() || v.isSpectator()) return;
        var side = SpiritCombat.relation(p, v);
        float pulse = v.getMaxHealth() * healFraction;
        if (side == SpiritCombat.Relation.FRIEND && enhanced) {
            if (Float.isFinite(pulse)) v.heal(pulse);
            v.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 1000, 3));
            return;
        }
        // PvP protection or unknown ownership does not establish an alliance.
        if (side != SpiritCombat.Relation.OTHER || !SpiritCombat.attackable(p, v)) return;
        float burn = enhanced && rank() >= 9 ? pulse : 0;
        if (edge || burn > 0) hit(p, v, (edge ? base : 0) + burn);
    }

    private void needles(ServerPlayer p, int batch) {
        Vec3 start = position(), end = start.add(direction.scale(10));
        var candidates =
                level().getEntitiesOfClass(
                                LivingEntity.class,
                                new AABB(start, end).inflate(2),
                                v -> enemy(p, v));
        Vec3 side = new Vec3(flat().z, 0, -flat().x), up = direction.cross(side);
        for (int j = 0; j < 4; j++) {
            double a = (batch * 1.7 + j * Math.PI * .5);
            Vec3 s = start.add(side.scale(.65 * Math.cos(a))).add(up.scale(.65 * Math.sin(a)));
            Vec3 e = s.add(direction.scale(10));
            e =
                    level().clip(
                                    new ClipContext(
                                            s.subtract(direction.scale(AIMED_OFFSET)),
                                            e,
                                            ClipContext.Block.COLLIDER,
                                            ClipContext.Fluid.NONE,
                                            this))
                            .getLocation();
            if (e.subtract(s).dot(direction) <= 0) continue;
            for (var v : candidates) {
                var box = v.getBoundingBox().inflate(.13);
                if (v.isAlive() && (box.contains(s) || box.clip(s, e).isPresent())) hit(p, v);
            }
        }
    }

    private void talon(ServerPlayer p, int finger) {
        Vec3 f = flat();
        Vec3 pos =
                position()
                        .add(f.scale(finger))
                        .add(new Vec3(f.z, 0, -f.x).scale((finger % 2 == 0 ? .45 : -.35)));
        for (var v :
                level().getEntitiesOfClass(
                                LivingEntity.class,
                                new AABB(pos, pos.add(0, 2.6, 0)).inflate(.62, .05, .62),
                                x -> enemy(p, x))) {
            if (pierced.add(v.getId()) && hit(p, v) && enhanced) sampleLoot(p, v);
        }
    }

    private void orb(ServerPlayer p, int t) {
        if (t < 6 + index() % 5) return;
        if ((homing == null || !enemy(p, homing) || homing.distanceToSqr(this) > 256)
                && (t - (6 + index() % 5)) % 5 == 0) {
            homing = null;
            double best = 144;
            for (var v :
                    level().getEntitiesOfClass(
                                    LivingEntity.class,
                                    getBoundingBox().inflate(12),
                                    x ->
                                            enemy(p, x)
                                                    && (x
                                                                    instanceof
                                                                    net.minecraft.world.entity
                                                                            .monster.Enemy
                                                            || x instanceof Mob mob
                                                                    && mob.getTarget() == p))) {
                double d = v.distanceToSqr(this);
                if (d < best) {
                    best = d;
                    homing = v;
                }
            }
        }
        if (homing != null && enemy(p, homing))
            direction =
                    direction
                            .lerp(
                                    homing.getBoundingBox()
                                            .getCenter()
                                            .subtract(position())
                                            .normalize(),
                                    .38)
                            .normalize();
        Vec3 from = position(), to = from.add(direction.scale(.58));
        var block =
                level().clip(
                                new ClipContext(
                                        from,
                                        to,
                                        ClipContext.Block.COLLIDER,
                                        ClipContext.Fluid.NONE,
                                        this));
        Vec3 stop = block.getLocation();
        LivingEntity first = null;
        double nearest = Double.POSITIVE_INFINITY;
        for (var v :
                level().getEntitiesOfClass(
                                LivingEntity.class,
                                new AABB(from, stop).inflate(.25),
                                x -> enemy(p, x))) {
            AABB b = v.getBoundingBox().inflate(.18);
            var at = b.contains(from) ? Optional.of(from) : b.clip(from, stop);
            if (at.isPresent() && from.distanceToSqr(at.get()) < nearest) {
                nearest = from.distanceToSqr(at.get());
                first = v;
            }
        }
        if (first != null) {
            hit(p, first);
            bloodBurst(from.add(direction.scale(Math.sqrt(nearest))));
            discard();
            return;
        }
        if (block.getType() != HitResult.Type.MISS
                || !level().hasChunkAt(BlockPos.containing(to))) {
            bloodBurst(stop);
            discard();
            return;
        }
        setPos(to.x, to.y, to.z);
    }

    private void bloodBurst(Vec3 at) {
        ((ServerLevel) level())
                .sendParticles(
                        dev.purifiedundead.content.ModParticles.BLOOD_BURST.get(),
                        at.x,
                        at.y,
                        at.z,
                        1,
                        0,
                        0,
                        0,
                        0);
    }

    private boolean hit(ServerPlayer p, LivingEntity v) {
        return hit(p, v, base);
    }

    private boolean hit(ServerPlayer p, LivingEntity v, float damage) {
        UltimateArt art = art();
        DamageSource source;
        var mark = art == UltimateArt.THORN_CLEAVE ? HoenirCombatEvents.currentMark(p, v) : null;
        if (art == UltimateArt.THORN_CLEAVE) {
            source = ModDamageTypes.ferinAssist(level(), p);
            if (MemoryEffects.active(p, "ferin"))
                damage *= 1 + SlateConfig.get(SlateConfig.ferinBonus);
            damage = HoenirModel.ferinDamage(damage, mark != null);
            damage = dev.purifiedundead.nocturne.NocturneEffect.damage(p, damage) * critical;
            source = dev.purifiedundead.nocturne.NocturneEffect.source(p, source);
        } else if (art == UltimateArt.BLIGHTED_ORBS)
            source = ModDamageTypes.eleineMagicOrb(level(), this, p);
        else {
            String id =
                    art == UltimateArt.BLIGHTED_HOWL
                            ? "blood_flame"
                            : art == UltimateArt.BLASPHEMOUS_LANCE && enhanced
                                    ? "piercing_lance"
                                    : "ultimate";
            var key =
                    ResourceKey.create(
                            Registries.DAMAGE_TYPE,
                            ResourceLocation.fromNamespaceAndPath("purified_undead", id));
            source =
                    new DamageSource(
                            level().registryAccess()
                                    .registryOrThrow(Registries.DAMAGE_TYPE)
                                    .getHolderOrThrow(key),
                            this,
                            p);
        }
        if (art == UltimateArt.CLEANSING_NEEDLE_RAIN && enhanced) damage *= NEEDLE_BONUS;
        if (!Float.isFinite(damage) || damage <= 0) return false;
        int invulnerable = v.invulnerableTime;
        boolean ok;
        try {
            if (art != UltimateArt.BLIGHTED_HOWL) v.invulnerableTime = 0;
            ok = v.hurt(source, damage);
        } finally {
            v.invulnerableTime = Math.max(invulnerable, v.invulnerableTime);
        }
        if (!ok) return false;
        HoenirCombatEvents.consumeMark(p, v, mark);
        if (art == UltimateArt.BLASPHEMOUS_LANCE && rank() >= 8)
            v.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 3));
        if (!enhanced) return true;
        switch (art) {
            case LIONS_BLOOD_ROAR ->
                    v.addEffect(new MobEffectInstance(ModEffects.STUNNED.get(), STUN));
            case WOLF_SLAM -> p.heal(p.getMaxHealth() * WOLF_HEAL);
            case CLEANSING_NEEDLE_RAIN ->
                    v.addEffect(
                            new MobEffectInstance(MobEffects.WEAKNESS, 600, rank() >= 10 ? 9 : 4));
            case BLIGHTED_ORBS -> {
                var effect = UltimateContent.EXPOSED.get();
                var old = v.getEffect(effect);
                v.addEffect(
                        new MobEffectInstance(
                                effect,
                                400,
                                old == null ? 0 : Math.min(49, old.getAmplifier() + 1)));
            }
            default -> {}
        }
        return true;
    }

    static void exposureDamage(net.minecraftforge.event.entity.living.LivingHurtEvent e) {
        var effect = e.getEntity().getEffect(UltimateContent.EXPOSED.get());
        if (effect != null) {
            float value =
                    e.getAmount() * (1 + EXPOSURE * (1 + Math.min(49, effect.getAmplifier())));
            if (Float.isFinite(value)) e.setAmount(value);
        }
    }

    private void sampleLoot(ServerPlayer p, LivingEntity target) {
        if (!(target instanceof Mob mob)
                || !level().getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) return;
        ServerLevel world = p.serverLevel();
        var source = damageSources().playerAttack(p);
        var params =
                new LootParams.Builder(world)
                        .withParameter(LootContextParams.THIS_ENTITY, mob)
                        .withParameter(LootContextParams.ORIGIN, mob.position())
                        .withParameter(LootContextParams.DAMAGE_SOURCE, source)
                        .withOptionalParameter(LootContextParams.KILLER_ENTITY, p)
                        .withOptionalParameter(LootContextParams.DIRECT_KILLER_ENTITY, this)
                        .withOptionalParameter(LootContextParams.LAST_DAMAGE_PLAYER, p)
                        .withLuck(p.getLuck())
                        .create(LootContextParamSets.ENTITY);
        java.util.List<net.minecraft.world.item.ItemStack> drops;
        try {
            var table = world.getServer().getLootData().getLootTable(mob.getLootTable());
            drops = table.getRandomItems(params);
        } catch (RuntimeException | LinkageError failure) {
            FailureIsolation.report("Ultimate extra mob loot", failure);
            return;
        }
        drops.forEach(mob::spawnAtLocation);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    public net.minecraft.network.protocol.Packet<
                    net.minecraft.network.protocol.game.ClientGamePacketListener>
            getAddEntityPacket() {
        return net.minecraftforge.network.NetworkHooks.getEntitySpawningPacket(this);
    }
}
