package dev.purifiedundead.blightedarmaments;

import static dev.purifiedundead.blightedarmaments.SpiritConfig.*;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class CryptShell extends SpiritEntity {
    private ItemStack focus = ItemStack.EMPTY;

    private Vec3 velocity = Vec3.ZERO;

    public CryptShell(EntityType<? extends CryptShell> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData() {}

    static void fire(ServerPlayer p, ItemStack focus, float yaw, float pitch, int n) {
        var shell = SpiritWeapons.SHELL.get().create(p.serverLevel());
        if (shell == null) return;
        shell.caster = p;
        shell.focus = focus;
        shell.setPos(p.getEyePosition().add(0, -.14, 0));
        shell.velocity =
                Vec3.directionFromRotation(Math.max(-75, Math.min(65, pitch - 20)), yaw)
                        .scale(.58 + .045 * ((n * 3) % 5));
        p.serverLevel().addFreshEntity(shell);
    }

    @Override
    public void tick() {
        super.tick();
        if (isRemoved()) return;
        if (level().isClientSide()) {
            level().addParticle(ParticleTypes.WITCH, getX(), getY(), getZ(), 0, .02, 0);
            return;
        }
        if (tickCount > 100) {
            discard();
            return;
        }
        Vec3 from = position(), end = from.add(velocity);
        if (!level().hasChunkAt(net.minecraft.core.BlockPos.containing(end))) {
            discard();
            return;
        }
        var block =
                level().clip(
                                new ClipContext(
                                        from,
                                        end,
                                        ClipContext.Block.COLLIDER,
                                        ClipContext.Fluid.NONE,
                                        this));
        Vec3 at = block.getLocation();
        boolean impact = block.getType() != HitResult.Type.MISS;
        for (var v :
                level().getEntitiesOfClass(
                                LivingEntity.class,
                                new AABB(from, at).inflate(.125),
                                e -> SpiritCombat.hostile(caster, e))) {
            var box = v.getBoundingBox().inflate(.125);
            if (box.contains(from)) {
                at = from;
                impact = true;
                break;
            }
            var cut = box.clip(from, at);
            if (cut.isPresent()) {
                at = cut.get();
                impact = true;
            }
        }
        setPos(at);
        if (!impact) {
            velocity = velocity.scale(.99).add(0, -.05, 0);
            return;
        }
        var server = (ServerLevel) level();
        server.sendParticles(ParticleTypes.WITCH, getX(), getY(), getZ(), 16, .55, .2, .55, .05);
        for (var v :
                level().getEntitiesOfClass(
                                LivingEntity.class,
                                getBoundingBox().inflate(SHELL_RADIUS),
                                e -> SpiritCombat.hostile(caster, e))) {
            if (v.getBoundingBox().distanceToSqr(at) <= SHELL_RADIUS * SHELL_RADIUS
                    && SpiritCombat.bowHit(caster, this, v, focus, SHELL_DAMAGE))
                v.addEffect(
                        new MobEffectInstance(MobEffects.WEAKNESS, WEAK_TICKS, WEAK_LEVEL - 1),
                        caster);
        }
        discard();
    }
}
