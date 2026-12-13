package dev.purifiedundead.blightedarmaments;

import static dev.purifiedundead.blightedarmaments.SpiritConfig.*;

import dev.purifiedundead.content.ModEffects;
import dev.purifiedundead.combat.ModDamageTypes;
import java.util.*;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public final class SporeCloud extends SpiritEntity {
    public static final int SPORE = 0, FLOWER = 1, FUSION = 2, GARDEN = 3;
    private static final EntityDataAccessor<Integer> FORM =
            SynchedEntityData.defineId(SporeCloud.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> SIDE =
            SynchedEntityData.defineId(SporeCloud.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> START =
            SynchedEntityData.defineId(SporeCloud.class, EntityDataSerializers.LONG);
    private static final DustParticleOptions GREEN =
            new DustParticleOptions(new Vector3f(.61F, .70F, .23F), 1.15F);
    private static final DustParticleOptions DUSK =
            new DustParticleOptions(new Vector3f(.41F, .25F, .52F), .95F);
    private static final DustParticleOptions ROSE =
            new DustParticleOptions(new Vector3f(.71F, .13F, .25F), 1.12F);
    private static final DustParticleOptions GOLD =
            new DustParticleOptions(new Vector3f(1F, .74F, .43F), .92F);

    // Server thread only. No entity lookup on ordinary damage, no world scan when a garden exists.
    private static final Map<Level, Set<SporeCloud>> GARDENS = new IdentityHashMap<>();
    private AABB area;
    private int duration;
    private AttributeModifier tether;
    private final Set<LivingEntity> rooted = new HashSet<>();
    private DamageSource wither, poison;

    public SporeCloud(EntityType<? extends SporeCloud> type, Level level) {
        super(type, level);
        noCulling = true;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(FORM, 0);
        entityData.define(SIDE, 6);
        entityData.define(START, 0L);
    }

    public int form() {
        return entityData.get(FORM);
    }

    public int side() {
        return entityData.get(SIDE);
    }

    public float elapsed(float partial) {
        return Math.max(0, level().getGameTime() - entityData.get(START) + partial);
    }

    boolean expired() {
        return level().getGameTime() - entityData.get(START) > duration;
    }

    private void place(Vec3 center, int kind, int width, int ticks) {
        setPos(center);
        area = AABB.ofSize(center.add(0, 1, 0), width, 2.5, width);
        entityData.set(FORM, kind);
        entityData.set(SIDE, width);
        duration = ticks;
    }

    SporeCloud cast(ServerPlayer p, int kind) {
        caster = p;
        entityData.set(START, level().getGameTime());
        int width = kind == GARDEN ? GARDEN_SIDE : kind == FLOWER ? FLOWER_SIDE : CLOUD_SIDE;
        int ticks = kind == GARDEN ? GARDEN_TICKS : kind == FLOWER ? FLOWER_TICKS : CLOUD_DURATION;
        Vec3 f = Vec3.directionFromRotation(0, p.getYRot());
        place(
                p.position().add(f.scale((Math.abs(f.x) + Math.abs(f.z)) * width * .5)),
                kind,
                width,
                ticks);
        SporeCloud partner = null;
        if (kind != GARDEN) {
            int other = kind == FLOWER ? SPORE : FLOWER;
            // Only the two original stationary fields can meet. Resolve ties deterministically.
            for (SporeCloud c :
                    level().getEntitiesOfClass(SporeCloud.class, area.inflate(10, 2, 10))) {
                if (c.form() != other || c.area == null || !c.active() || !c.area.intersects(area))
                    continue;
                if (partner == null
                        || distanceToSqr(c) < distanceToSqr(partner)
                        || (distanceToSqr(c) == distanceToSqr(partner)
                                && c.getId() < partner.getId())) partner = c;
            }
            if (partner != null)
                place(
                        area.intersect(partner.area).getCenter().add(0, -1, 0),
                        FUSION,
                        FUSION_SIDE,
                        FUSION_TICKS);
        }
        if (form() != SPORE) {
            tether =
                    new AttributeModifier(
                            getUUID(),
                            "Petal tether",
                            -1.0,
                            AttributeModifier.Operation.MULTIPLY_TOTAL);
            wither = new DamageSource(p.damageSources().wither().typeHolder(), this, p);
        }
        poison = ModDamageTypes.eleineMagicOrb(level(), this, p);
        return partner;
    }

    private boolean active() {
        return !isRemoved()
                && !expired()
                && caster != null
                && caster.isAlive()
                && !caster.isRemoved()
                && !caster.isSpectator()
                && caster.level() == level();
    }

    void trackGarden() {
        GARDENS.computeIfAbsent(
                        level(), ignored -> new java.util.concurrent.CopyOnWriteArraySet<>())
                .add(this);
    }

    static void clearGardens() {
        GARDENS.clear();
    }

    public static void drain(LivingEntity target, float lost) {
        if (GARDENS.isEmpty() || !(lost > 0) || !Float.isFinite(lost) || GARDEN_DRAIN <= 0) return;
        var gardens = GARDENS.get(target.level());
        if (gardens == null) return;
        for (var cloud : gardens) {
            if (!cloud.area.intersects(target.getBoundingBox()) || !cloud.active()) continue;
            var owner = cloud.caster;
            if (owner.getHealth() >= owner.getMaxHealth()
                    || SpiritCombat.relation(owner, target) != SpiritCombat.Relation.OTHER)
                continue;
            // Damage at this point excludes absorption and overkill.
            owner.heal(lost * GARDEN_DRAIN);
        }
    }

    private void free(LivingEntity v) {
        var speed = v.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) speed.removeModifier(tether.getId());
    }

    private void cleanup() {
        if (!rooted.isEmpty()) {
            rooted.forEach(this::free);
            rooted.clear();
        }
        if (form() == GARDEN) {
            var gardens = GARDENS.get(level());
            if (gardens != null && gardens.remove(this) && gardens.isEmpty())
                GARDENS.remove(level());
        }
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide()) cleanup();
        super.remove(reason);
    }

    @Override
    public void onRemovedFromWorld() {
        if (!level().isClientSide()) cleanup();
        super.onRemovedFromWorld();
    }

    private void restrain() {
        for (var it = rooted.iterator(); it.hasNext(); ) {
            LivingEntity v = it.next();
            if (v.isRemoved()
                    || v.level() != level()
                    || !area.intersects(v.getBoundingBox())
                    || !v.isAlive()
                    || (tickCount % 4 == 0 && !SpiritCombat.canHit(caster, v))) {
                free(v);
                it.remove();
                continue;
            }
            if (v instanceof Mob mob && !mob.getNavigation().isDone()) mob.getNavigation().stop();
            var speed = v.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speed != null && speed.getModifier(tether.getId()) == null)
                speed.addTransientModifier(tether);
            var vel = v.getDeltaMovement();
            if (vel.x != 0 || vel.z != 0 || vel.y > 0) v.setDeltaMovement(0, Math.min(0, vel.y), 0);
        }
    }

    private void pulse(LivingEntity v, int form) {
        if (form == SPORE || form == FUSION) {
            v.addEffect(
                    new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, SLOW_TICKS, SLOW_LEVEL - 1),
                    caster);
        }
        if (form == SPORE) {
            if (v.canBeAffected(new MobEffectInstance(MobEffects.POISON, 1)) && v.getHealth() > 1)
                v.hurt(poison, Math.min(CLOUD_DAMAGE, v.getHealth() - 1));
            return;
        }
        // Two independent magic hits. Wither can finish the victim at the vanilla poison floor.
        boolean hit = false;
        if (form != FLOWER
                && v.getHealth() > 1
                && v.canBeAffected(new MobEffectInstance(MobEffects.POISON, 1)))
            hit =
                    SpiritCombat.hit(
                            v,
                            poison,
                            Math.min(
                                    form == GARDEN ? GARDEN_POISON : FUSION_POISON,
                                    v.getHealth() - 1));
        if (isRemoved()) return;
        hit |=
                SpiritCombat.hit(
                        v,
                        wither,
                        form == GARDEN
                                ? GARDEN_WITHER
                                : form == FUSION ? FUSION_WITHER : FLOWER_WITHER);
        if (hit && !isRemoved() && v.isAlive()) rooted.add(v);
    }

    @Override
    public void tick() {
        super.tick();
        if (isRemoved()) return;
        int form = form();
        if (level().isClientSide()) {
            particles(form);
            return;
        }
        if (expired() || area == null) {
            discard();
            return;
        }
        boolean attack = (tickCount - 1) % (form == SPORE ? CLOUD_INTERVAL : PETAL_INTERVAL) == 0;
        boolean ward =
                form == GARDEN
                        && (tickCount - 1) % Math.min(10, Math.max(1, LONGING_TICKS / 2)) == 0;
        if (attack || ward) {
            for (var v : level().getEntitiesOfClass(LivingEntity.class, area)) {
                if (isRemoved()) return;
                if (!v.isAlive() || v.isSpectator()) continue;
                var relation = SpiritCombat.relation(caster, v);
                if (ward && relation == SpiritCombat.Relation.FRIEND) {
                    v.addEffect(
                            new MobEffectInstance(
                                    ModEffects.DISTANT_LONGING.get(),
                                    LONGING_TICKS,
                                    0,
                                    false,
                                    false,
                                    true),
                            caster);
                } else if (attack
                        && relation == SpiritCombat.Relation.OTHER
                        && SpiritCombat.attackable(caster, v)) pulse(v, form);
            }
        }
        if (!rooted.isEmpty()) restrain();
    }

    private void particles(int form) {
        int side = side();
        for (int i = 0; i < Math.min(15, side * 2); i++) {
            double x = getX() + (random.nextDouble() - .5) * side;
            double z = getZ() + (random.nextDouble() - .5) * side;
            if (i % 3 == 0 && form != FLOWER) {
                level().addParticle(
                                i % 6 == 0 ? ParticleTypes.SNEEZE : ParticleTypes.CLOUD,
                                x,
                                getY() + .1 + random.nextDouble() * .7,
                                z,
                                (random.nextDouble() - .5) * .018,
                                .012,
                                (random.nextDouble() - .5) * .018);
            } else {
                level().addParticle(
                                form == GARDEN && i % 4 == 0
                                        ? GOLD
                                        : form != SPORE && i % 2 == 0
                                                ? ROSE
                                                : form == FLOWER || i % 5 == 0
                                                        ? DUSK
                                                        : i % 4 == 0
                                                                ? ParticleTypes.SPORE_BLOSSOM_AIR
                                                                : GREEN,
                                x,
                                getY() + random.nextDouble() * 1.8,
                                z,
                                0,
                                .014,
                                0);
            }
        }
    }
}
