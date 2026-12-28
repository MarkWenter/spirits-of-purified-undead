package dev.purifiedundead.blightedarmaments;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraft.util.Mth;

public abstract class SpiritCompanion extends SpiritEntity {
    protected SpiritCompanion(EntityType<?> type, Level level) {
        super(type, level);
    }

    // Optional server-side formation centre. Damage, allegiance and pet orders still belong to caster.
    private Vec3 formation;

    final void centerOn(Vec3 point) {
        formation = point;
    }

    protected final boolean hasFormation() {
        return formation != null;
    }

    protected final Vec3 center(net.minecraft.world.entity.player.Player owner) {
        return formation == null ? owner.position() : formation;
    }

    private int lerpSteps;
    private Vec3 packetPosition = Vec3.ZERO;
    private float previousHeading;
    private float heading;
    private boolean headingReady;

    // Base Entity applies remote updates immediately. Interpolate the latest packet instead.
    @Override
    public void lerpTo(
            double x, double y, double z, float yaw, float pitch, int steps, boolean teleport) {
        if (!level().isClientSide() || distanceToSqr(x, y, z) > 64 || teleport) {
            lerpSteps = 0;
            headingReady = false;
            super.lerpTo(x, y, z, yaw, pitch, steps, teleport);
            return;
        }
        // Position-only packets reuse the entity yaw. Keep that value authoritative
        // and ease only the rendered heading, or the next packet cuts a turn short.
        setYRot(yaw);
        if (x != getX() || y != getY() || z != getZ()) {
            packetPosition = new Vec3(x, y, z);
            lerpSteps = Mth.clamp(steps, 1, 3);
        }
    }

    protected final void interpolate() {
        if (lerpSteps > 0) setPos(position().lerp(packetPosition, 1D / lerpSteps--));
        previousHeading = headingReady ? heading : getYRot();
        heading = Mth.rotLerp(.55F, previousHeading, getYRot());
        headingReady = true;
    }

    public float renderHeading(float partial) {
        return headingReady ? Mth.rotLerp(partial, previousHeading, heading) : getYRot();
    }

    protected final void face(float heading) {
        setYRot(getYRot() + Mth.clamp(Mth.wrapDegrees(heading - getYRot()), -45F, 45F));
    }
}
