package dev.purifiedundead.respiteupdate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Rotation;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Local, face-connected skeletons built once. Foliage distance follows actual log paths. */
final class BlightedTreeShape {
    // Height of the leading fork, crown radii, then outward branch walks (U = riser).
    // Alternate high and low scaffolds so that the outline varies below as well as above.
    private record Form(int fork, double across, double along, String... arms) {}

    private static final Form[] SMALL = {
        new Form(4, 2.4, 2.0, "EE", "WUN", "SSW"),
        new Form(4, 2.1, 2.5, "NNE", "WW", "SUS", "ES"),
        new Form(4, 2.6, 1.9, "WWS", "EEN", "SUW"),
        new Form(5, 2.4, 2.3, "EEN", "SWU", "NNW", "WWS"),
        new Form(5, 2.0, 2.6, "SS", "WUNN", "EES", "NW"),
        new Form(5, 2.6, 2.0, "WWN", "EUE", "SUS", "NNE"),
        new Form(6, 2.2, 2.2, "NWW", "EUS", "SSW", "WWS"),
        new Form(6, 2.1, 2.5, "SSE", "WUW", "NN", "EEN"),
        new Form(7, 2.0, 2.1, "EN", "SSU", "WUN", "EES", "SW")
    };
    private static final Form[] LARGE = {
        new Form(5, 2.7, 2.2, "EEE", "NUNW", "WWS", "SSE", "WWN"),
        new Form(5, 2.3, 2.7, "NNW", "WWSU", "SSE", "EEN", "SSW"),
        new Form(5, 2.8, 2.1, "WWWS", "EEUN", "NNW", "SSE", "WNN"),
        new Form(6, 2.6, 2.5, "EENN", "SSUW", "WWN", "EES", "NNW"),
        new Form(6, 2.3, 2.8, "SSSE", "NUNN", "WWN", "EES", "SWW"),
        new Form(6, 2.7, 2.4, "WWN", "EEUE", "SSW", "NNE", "ESS"),
        new Form(7, 2.5, 2.7, "NNEE", "WUNW", "SSSE", "EES", "WSW"),
        new Form(7, 2.7, 2.3, "SSWW", "EEUN", "WUNN", "ESS", "NNW"),
        new Form(8, 2.3, 2.3, "EEN", "WWUS", "NNU", "SSE", "WNN", "ESS")
    };
    static final int COUNT = SMALL.length;
    private static final List<BlightedTreeShape> SHAPES = shapes();

    private static List<BlightedTreeShape> shapes() {
        var shapes = new ArrayList<BlightedTreeShape>();
        for (boolean wide : new boolean[] {false, true}) {
            for (Form form : wide ? LARGE : SMALL) {
                shapes.add(new BlightedTreeShape(form, wide, false));
                shapes.add(new BlightedTreeShape(form, wide, true));
            }
        }
        return List.copyOf(shapes);
    }

    static BlightedTreeShape of(boolean large, int variant, boolean lantern) {
        if (variant < 0 || variant >= COUNT)
            throw new IllegalArgumentException("tree variant " + variant);
        return SHAPES.get(((large ? COUNT : 0) + variant) * 2 + (lantern ? 1 : 0));
    }

    final Map<BlockPos, Direction.Axis> logs;
    final Map<BlockPos, Integer> leaves;
    final List<BlockPos> chains;
    final BlockPos lamp;
    private final int span;

    private BlightedTreeShape(Form form, boolean wide, boolean lit) {
        span = wide ? 1 : 0;
        var trunk = new LinkedHashMap<BlockPos, Direction.Axis>();
        var canopy = new HashSet<BlockPos>();
        int h = form.fork();
        for (int y = 0; y <= h; y++)
            for (int x = 0; x <= span; x++)
                for (int z = 0; z <= span; z++) trunk.put(new BlockPos(x, y, z), Direction.Axis.Y);

        crown(
                canopy,
                span * .5,
                h,
                span * .5,
                form.across() + .5 * span,
                form.along() + .5 * span,
                true);
        BlockPos hook = null;
        for (int i = 0; i < form.arms().length; i++) {
            String walk = form.arms()[i];
            int y = Math.max(3, h - (i + 1) / 2);
            // Start on the outer corner facing the branch, never replace a vertical trunk.
            BlockPos tip =
                    new BlockPos(walk.contains("E") ? span : 0, y, walk.contains("S") ? span : 0);
            for (char step : walk.toCharArray()) {
                Direction way =
                        switch (step) {
                            case 'E' -> Direction.EAST;
                            case 'W' -> Direction.WEST;
                            case 'N' -> Direction.NORTH;
                            case 'S' -> Direction.SOUTH;
                            case 'U' -> Direction.UP;
                            default -> throw new IllegalArgumentException(walk);
                        };
                tip = tip.relative(way);
                trunk.putIfAbsent(tip, way.getAxis());
            }
            if (i == 0) hook = tip;
            double radius = (wide ? 2.15 : 1.65) + (i % 3) * .11;
            crown(canopy, tip.getX(), tip.getY(), tip.getZ(), radius, radius, i == 1);
        }
        var links = new ArrayList<BlockPos>();
        if (lit) {
            int length = h >= 6 ? 2 : 1;
            for (int i = 1; i <= length; i++) links.add(hook.below(i));
            lamp = hook.below(length + 1);
            for (int i = 1; i <= length + 1; i++) {
                if (trunk.containsKey(hook.below(i)))
                    throw new IllegalStateException("Obstructed tree hook");
                canopy.remove(hook.below(i));
            }
            // Open the view immediately below the lamp.
            canopy.remove(lamp.below());
        } else lamp = null;
        chains = List.copyOf(links);
        logs = Map.copyOf(trunk);
        canopy.removeAll(logs.keySet());
        leaves = connectedLeaves(canopy);
    }

    /** Turn around the centre of the footprint, including the half-block pivot of a big tree. */
    BlockPos world(BlockPos origin, BlockPos local, Rotation rotation) {
        BlockPos p = local.rotate(rotation);
        return origin.offset(p)
                .offset(
                        rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.CLOCKWISE_180
                                ? span
                                : 0,
                        0,
                        rotation == Rotation.COUNTERCLOCKWISE_90
                                        || rotation == Rotation.CLOCKWISE_180
                                ? span
                                : 0);
    }

    private static void crown(
            Set<BlockPos> canopy, double cx, int y, double cz, double rx, double rz, boolean high) {
        // Broad lower shoulders, a smaller top, and ragged fringes at outer tips.
        for (int x = (int) Math.floor(cx - rx); x <= cx + rx; x++) {
            for (int z = (int) Math.floor(cz - rz); z <= cz + rz; z++) {
                double dx = (x - cx) / rx, dz = (z - cz) / rz;
                double d = dx * dx + dz * dz;
                int jitter = Math.floorMod(x * 31 + z * 13 + x * z * 11 + y * 23, 17);
                if (d > 1.03 || (d > .8 && jitter < 3)) continue;
                BlockPos p = new BlockPos(x, y, z);
                canopy.add(p.above());
                if (d < .8 || jitter < 12) canopy.add(p);
                if (high && d < .48 && jitter != 0) canopy.add(p.above(2));
                if (y > 3 && d > .52 && jitter <= 5) canopy.add(p.below());
            }
        }
    }

    private Map<BlockPos, Integer> connectedLeaves(Set<BlockPos> remaining) {
        var distance = new HashMap<BlockPos, Integer>();
        var front = new ArrayDeque<>(logs.keySet());
        for (int d = 1; d <= 6 && !front.isEmpty(); d++) {
            int count = front.size();
            for (int i = 0; i < count; i++) {
                var p = front.removeFirst();
                for (Direction side : Direction.values()) {
                    var q = p.relative(side);
                    if (remaining.remove(q)) {
                        distance.put(q, d);
                        front.addLast(q);
                    }
                }
            }
        }
        return Map.copyOf(distance);
    }
}
