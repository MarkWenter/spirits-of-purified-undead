package dev.purifiedundead.lilyupdate;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.CollisionGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Server-thread terrain view. Only block shapes participate in movement. The vanilla
 * collision iterator probes neighbouring chunks even for small boxes, so route every
 * such lookup (including queries by dynamic shapes) through getChunkNow.
 */
final class LilyGround implements CollisionGetter {
    private static final double EPS = 1e-5;
    private static final double R = .28 - EPS, H = 1.48 - EPS;
    private final ServerLevel level;

    LilyGround(ServerLevel level) {
        this.level = level;
    }

    @Override public int getMinBuildHeight() { return level.getMinBuildHeight(); }
    @Override public int getHeight() { return level.getHeight(); }
    @Override public WorldBorder getWorldBorder() { return level.getWorldBorder(); }
    @Override public List<VoxelShape> getEntityCollisions(Entity e, AABB box) { return List.of(); }

    @Override
    public LevelChunk getChunkForCollisions(int cx, int cz) {
        return level.getChunkSource().getChunkNow(cx, cz);
    }

    private LevelChunk chunk(BlockPos pos) {
        return getChunkForCollisions(pos.getX() >> 4, pos.getZ() >> 4);
    }

    @Override
    public BlockEntity getBlockEntity(BlockPos pos) {
        LevelChunk c = chunk(pos);
        return c == null ? null : c.getBlockEntity(pos, LevelChunk.EntityCreationType.CHECK);
    }

    @Override
    public BlockState getBlockState(BlockPos pos) {
        LevelChunk c = chunk(pos);
        return c == null ? Blocks.BARRIER.defaultBlockState() : c.getBlockState(pos);
    }

    @Override public FluidState getFluidState(BlockPos pos) { return getBlockState(pos).getFluidState(); }

    private boolean area(double x0, double z0, double x1, double z1) {
        WorldBorder border = getWorldBorder();
        if (!(x0 >= border.getMinX() && x1 <= border.getMaxX()
                && z0 >= border.getMinZ() && z1 <= border.getMaxZ())) return false;
        int maxX = Mth.floor(x1) >> 4, maxZ = Mth.floor(z1) >> 4;
        for (int x = Mth.floor(x0) >> 4; x <= maxX; x++)
            for (int z = Mth.floor(z0) >> 4; z <= maxZ; z++)
                if (getChunkForCollisions(x, z) == null) return false;
        return true;
    }

    boolean loaded(Vec3 feet) {
        return validHeight(feet.y) && area(feet.x - R, feet.z - R, feet.x + R, feet.z + R);
    }

    private boolean validHeight(double y) {
        return y >= getMinBuildHeight() && y + H <= getMaxBuildHeight();
    }

    private static AABB body(Vec3 feet) {
        return new AABB(feet.x - R, feet.y + EPS, feet.z - R,
                feet.x + R, feet.y + H, feet.z + R);
    }

    boolean clear(Vec3 feet) {
        return loaded(feet) && !getBlockCollisions(null, body(feet)).iterator().hasNext();
    }

    /** Continuous swept body; the diagonal broad phase alone would clip clear corners. */
    boolean sweep(Vec3 from, Vec3 to) {
        double dx = to.x - from.x, dy = to.y - from.y, dz = to.z - from.z;
        if (!(Math.abs(dx) <= 8 && Math.abs(dy) <= 8 && Math.abs(dz) <= 8)
                || !validHeight(from.y) || !validHeight(to.y)) return false;
        AABB zone = body(from).expandTowards(dx, dy, dz);
        if (!area(zone.minX, zone.minZ, zone.maxX, zone.maxZ)) return false;
        boolean straight = (dx == 0 ? 1 : 0) + (dy == 0 ? 1 : 0) + (dz == 0 ? 1 : 0) >= 2;
        for (VoxelShape shape : getBlockCollisions(null, zone)) {
            if (straight) return false;
            for (AABB part : shape.toAabbs()) {
                AABB expanded = new AABB(part.minX - R, part.minY - H, part.minZ - R,
                        part.maxX + R, part.maxY - EPS, part.maxZ + R);
                if (expanded.contains(from) || expanded.contains(to)
                        || expanded.clip(from, to).isPresent()) return false;
            }
        }
        return true;
    }

    private boolean wetAt(Vec3 feet, double offset) {
        double y = feet.y + offset;
        BlockPos pos = BlockPos.containing(feet.x, y, feet.z);
        FluidState fluid = getFluidState(pos);
        return fluid.is(FluidTags.WATER) && y < pos.getY() + fluid.getHeight(this, pos);
    }

    boolean deep(Vec3 feet) { return loaded(feet) && wetAt(feet, .70); }
    boolean submerged(Vec3 feet) { return loaded(feet) && wetAt(feet, 1.32); }

    Vec3 floor(Vec3 near, double up, double down) {
        Vec3 landing = support(near, up, down);
        return landing != null && standable(landing) ? landing : null;
    }

    /** The current position was already checked for clearance and depth in this tick.
     * Still probe the floor every time, including when a supporting block is removed. */
    Vec3 floorAtDryPoint(Vec3 near, double up, double down) {
        Vec3 landing = support(near, up, down);
        return landing != null && (landing.y == near.y || standable(landing)) ? landing : null;
    }

    boolean standable(Vec3 landing) {
        return clear(landing) && !wetAt(landing, .70);
    }

    /** Foot plate only. Check standability before using the result as a destination. */
    Vec3 support(Vec3 near, double up, double down) {
        if (!(up >= 0 && down >= 0 && up <= 8 && down <= 8) || !loaded(near)) return null;
        double y = near.y + up + EPS;
        double drop = up + down + 2 * EPS;
        AABB foot = new AABB(near.x - R, y, near.z - R, near.x + R, y + EPS, near.z + R);
        double hit = Shapes.collide(Direction.Axis.Y, foot,
                getBlockCollisions(null, foot.expandTowards(0, -drop, 0)), -drop);
        if (hit <= -drop) return null;
        return new Vec3(near.x, y + hit, near.z);
    }

    Vec3 step(Vec3 from, Vec3 to) {
        double dx = to.x - from.x, dz = to.z - from.z;
        double distanceSq = dx * dx + dz * dz;
        if (!(distanceSq <= .55 * .55 + EPS)) return null;
        // A .56-wide footprint can touch opposite rims of a one-block gap
        // on consecutive long strides. Verify support between those samples.
        if (distanceSq > .40 * .40 + EPS
                && floor(from.add(dx * .5, 0, dz * .5), .60, .68) == null) return null;
        Vec3 levelPoint = new Vec3(to.x, from.y, to.z);
        Vec3 p = support(levelPoint, .60, .68);
        if (p == null) return null;
        // On a level cardinal move the swept box already includes the complete body
        // at the landing. Keep the separate clearance test for corners and risers.
        if (p.y == from.y && (dx == 0 || dz == 0))
            return sweep(from, p) && !wetAt(p, .70) ? p : null;
        if (!standable(p)) return null;
        if (Math.abs(p.y - from.y) <= EPS) return sweep(from, levelPoint) ? p : null;
        Vec3 corner = p.y > from.y ? new Vec3(from.x, p.y, from.z) : levelPoint;
        return sweep(from, corner) && sweep(corner, p) ? p : null;
    }

    boolean direct(Vec3 from, Vec3 to) {
        double dist = Math.hypot(to.x - from.x, to.z - from.z);
        if (!(dist <= 6)) return false;
        int count = Math.max(1, (int)Math.ceil(dist / .40));
        Vec3 at = from;
        for (int i = 1; i <= count; i++) {
            at = step(at, from.lerp(to, i / (double)count));
            if (at == null) return false;
        }
        return Math.abs(at.y - to.y) <= .20;
    }
}
