package dev.purifiedundead.blightedrain.mob;

import dev.purifiedundead.blightedarmaments.BreathgoldContent;
import dev.purifiedundead.blightedarmaments.RoyalKnightSettings;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.ZombieAttackGoal;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.*;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.util.GeckoLibUtil;

public final class RoyalKnightZombie extends BlightedZombie implements GeoEntity {
    private static final EntityDataAccessor<Long> MOTION =
            SynchedEntityData.defineId(RoyalKnightZombie.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Boolean> COMBAT_STANCE =
            SynchedEntityData.defineId(RoyalKnightZombie.class, EntityDataSerializers.BOOLEAN);
    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final String OVERRIDES = "PurifiedUndeadKnightDamage";
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final double[] overrides = {Double.NaN, Double.NaN, Double.NaN};
    private int lastAttack = -1;
    private long nextAttack;
    private LivingEntity markedTarget;
    private KnightAction dealingDamage = KnightAction.READY;

    public RoyalKnightZombie(EntityType<? extends Zombie> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(MOTION, 0L);
        entityData.define(COMBAT_STANCE, false);
    }

    public KnightAction action() {
        return KnightAction.ALL[(int)(entityData.get(MOTION) & 15)];
    }

    public long actionStart() { return entityData.get(MOTION) >>> 4; }

    public boolean hasCombatTarget() { return entityData.get(COMBAT_STANCE); }

    private void pose(KnightAction action) {
        entityData.set(MOTION, (level().getGameTime() << 4) | action.ordinal());
    }

    @Override
    protected void addBehaviourGoals() {
        super.addBehaviourGoals();
        goalSelector.removeAllGoals(goal -> goal instanceof ZombieAttackGoal);
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1, false) {
            @Override
            public void tick() {
                if (action() == KnightAction.READY) super.tick();
                else getNavigation().stop();
            }

            @Override
            protected void checkAndPerformAttack(LivingEntity target, double distanceSquared) {
                beginAttack(target);
            }
        });
    }

    private boolean inReach(LivingEntity enemy) {
        double range = 2.05 + (getBbWidth() + enemy.getBbWidth()) * .5;
        return enemy.level() == level() && enemy.isAlive() && canAttack(enemy)
                && distanceToSqr(enemy) <= range * range && getSensing().hasLineOfSight(enemy);
    }

    private void beginAttack(LivingEntity target) {
        if (level().getGameTime() < nextAttack || !inReach(target)) return;
        int index = lastAttack < 0 ? random.nextInt(3) : (lastAttack + 1) % 3;
        lastAttack = index;
        var move = KnightAction.ALL[KnightAction.SWEEP.ordinal() + index];
        getLookControl().setLookAt(target, 60, 45);
        double dx = target.getX() - getX(), dz = target.getZ() - getZ();
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        setYRot(yaw);
        setYHeadRot(yaw);
        setYBodyRot(yaw);
        markedTarget = target;
        nextAttack = level().getGameTime() + move.duration + RoyalKnightSettings.REST;
        pose(move);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) return;
        var currentTarget = getTarget();
        boolean engaged = currentTarget != null && currentTarget.isAlive();
        if (hasCombatTarget() != engaged) entityData.set(COMBAT_STANCE, engaged);
        var move = action();
        if (move == KnightAction.READY) return;
        long age = level().getGameTime() - actionStart();
        if (move.contact >= 0 && age >= move.contact && markedTarget != null) {
            var target = markedTarget;
            markedTarget = null;
            if (!isNoAi() && getTarget() == target && inReach(target) && inFront(target.position())) {
                dealingDamage = move;
                try { super.doHurtTarget(target); }
                finally { dealingDamage = KnightAction.READY; }
            }
        }
        if (age >= move.duration) {
            markedTarget = null;
            pose(move == KnightAction.GUARD ? KnightAction.LOWER_SHIELD : KnightAction.READY);
        }
    }

    private boolean inFront(Vec3 point) {
        double angle = Math.toRadians(yBodyRot);
        return (point.x - getX()) * -Math.sin(angle) + (point.z - getZ()) * Math.cos(angle) > .00001;
    }

    @Override
    public boolean isDamageSourceBlocked(DamageSource source) {
        if (isDeadOrDying() || !(getOffhandItem().getItem() instanceof ShieldItem)
                || source.is(DamageTypeTags.BYPASSES_SHIELD)
                || source.getDirectEntity() instanceof AbstractArrow arrow && arrow.getPierceLevel() > 0) return false;
        Vec3 origin = source.getSourcePosition();
        return origin != null && inFront(origin);
    }

    @Override
    protected void hurtCurrentlyUsedShield(float amount) {
        var shield = getOffhandItem();
        if (!(level() instanceof ServerLevel) || !(shield.getItem() instanceof ShieldItem)
                || !Float.isFinite(amount) || amount <= 0) return;
        markedTarget = null;
        int wear = 1 + (int)Math.min(65535, Math.floor(amount * RoyalKnightSettings.WEAR));
        shield.hurtAndBreak(wear, this, e -> e.broadcastBreakEvent(EquipmentSlot.OFFHAND));
        if (shield.isEmpty()) {
            setItemSlot(EquipmentSlot.OFFHAND, ItemStack.EMPTY);
            playSound(net.minecraft.sounds.SoundEvents.SHIELD_BREAK, .8F, .9F);
            pose(KnightAction.SHIELD_BREAK);
        } else {
            if (action() != KnightAction.GUARD || level().getGameTime() - actionStart() >= 4) {
                playSound(net.minecraft.sounds.SoundEvents.SHIELD_BLOCK, .65F, .85F + random.nextFloat() * .2F);
                pose(KnightAction.GUARD);
            }
        }
    }

    public double damageMultiplier(KnightAction move) {
        if (move == null || move.contact < 0) return 1;
        double value = overrides[move.ordinal() - KnightAction.SWEEP.ordinal()];
        return Double.isNaN(value) ? move.defaultMultiplier() : value;
    }

    private boolean applyMultiplier(KnightAction move, double value) {
        if (move == null || move.contact < 0 || !Double.isFinite(value) || value < 0 || value > 16) return false;
        overrides[move.ordinal() - KnightAction.SWEEP.ordinal()] = value;
        return true;
    }

    public boolean setDamageMultiplier(KnightAction move, double value) {
        return level() instanceof ServerLevel server && server.getServer().isSameThread()
                && applyMultiplier(move, value);
    }

    float strikeDamage(float amount) {
        if (!Float.isFinite(amount)) return 0;
        float scaled = (float) (amount * damageMultiplier(dealingDamage));
        return Float.isFinite(scaled) ? scaled : amount;
    }

    void equipKnight() {
        setLeftHanded(false);
        setCanPickUpLoot(false);
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(BreathgoldContent.SWORD.get()));
        setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
        var slots = ARMOR.clone();
        int count = RoyalKnightSettings.MIN_ARMOR + random.nextInt(5 - RoyalKnightSettings.MIN_ARMOR);
        for (int i = 0; i < slots.length; i++) {
            int j = i + random.nextInt(slots.length - i);
            var slot = slots[j]; slots[j] = slots[i]; slots[i] = slot;
            ItemStack armor = ItemStack.EMPTY;
            if (i < count) {
                Item item = switch (slot) {
                    case HEAD -> BreathgoldContent.HELMET.get();
                    case CHEST -> BreathgoldContent.CHESTPLATE.get();
                    case LEGS -> BreathgoldContent.LEGGINGS.get();
                    case FEET -> BreathgoldContent.BOOTS.get();
                    default -> throw new IllegalStateException(slot.name());
                };
                armor = new ItemStack(item);
                if (random.nextFloat() < RoyalKnightSettings.ENCHANT_CHANCE)
                    armor = EnchantmentHelper.enchantItem(random, armor, 5 + random.nextInt(16), false);
            }
            setItemSlot(slot, armor);
        }
        for (var slot : EquipmentSlot.values()) setDropChance(slot, .085F);
        pose(KnightAction.DRAW);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
            SpawnGroupData group, CompoundTag tag) {
        var data = super.finalizeSpawn(level, difficulty, reason, group, tag);
        equipKnight();
        return data;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        var saved = new CompoundTag();
        for (var move : KnightAction.ALL)
            if (move.contact >= 0 && Double.isFinite(overrides[move.ordinal() - KnightAction.SWEEP.ordinal()]))
                saved.putDouble(move.id, damageMultiplier(move));
        if (!saved.isEmpty()) tag.put(OVERRIDES, saved);
        tag.putInt("KnightRecovery", (int)Math.max(0, Math.min(1300, nextAttack - level().getGameTime())));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        java.util.Arrays.fill(overrides, Double.NaN);
        var saved = tag.getCompound(OVERRIDES);
        for (var move : KnightAction.ALL)
            if (saved.contains(move.id, net.minecraft.nbt.Tag.TAG_ANY_NUMERIC)) applyMultiplier(move, saved.getDouble(move.id));
        nextAttack = level().getGameTime() + Math.max(0, Math.min(1300, tag.getInt("KnightRecovery")));
        markedTarget = null;
    }

    private long lastMotion = Long.MIN_VALUE;
    private static final RawAnimation[] CLIPS =
            java.util.Arrays.stream(KnightAction.ALL).map(action -> action == KnightAction.READY
                    ? RawAnimation.begin().thenLoop("animation.royal_knight.ready")
                    : RawAnimation.begin().thenPlayAndHold("animation.royal_knight." + action.id))
                    .toArray(RawAnimation[]::new);
    private static final RawAnimation WALK =
            RawAnimation.begin().thenLoop("animation.royal_knight.walk");
    private static final RawAnimation RELAXED =
            RawAnimation.begin().thenLoop("animation.royal_knight.relaxed");
    private static final RawAnimation PATROL =
            RawAnimation.begin().thenLoop("animation.royal_knight.patrol");
    private RawAnimation lastClip;

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<RoyalKnightZombie>(
                this, "knight", 0, state -> {
                    long motion = entityData.get(MOTION);
                    var move = action();
                    RawAnimation clip = CLIPS[move.ordinal()];
                    if (move == KnightAction.READY) {
                        if (hasCombatTarget()) clip = state.isMoving() ? WALK : CLIPS[KnightAction.READY.ordinal()];
                        else clip = state.isMoving() ? PATROL : RELAXED;
                    }
                    if (lastClip != clip || lastMotion != motion) {
                        int blend = 0;
                        if (lastClip != null && move == KnightAction.READY) blend = 5;
                        else if (lastClip == RELAXED || lastClip == PATROL) blend = 2;
                        state.getController().transitionLength(blend);
                        lastClip = clip;
                    }
                    if (lastMotion != motion) {
                        state.getController().forceAnimationReset();
                        lastMotion = motion;
                    }
                    return state.setAndContinue(clip);
                }) {
            @Override protected double adjustTick(double tick) {
                double local = super.adjustTick(tick);
                var move = action();
                if (move == KnightAction.READY || getAnimationState() != State.RUNNING) return local;
                // Late observers enter at server time, including the remaining windup or recovery.
                return Math.max(0, Math.min(move.duration - .001,
                        level().getGameTime() - actionStart() + tick - Math.floor(tick)));
            }
        });
    }
    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
}
