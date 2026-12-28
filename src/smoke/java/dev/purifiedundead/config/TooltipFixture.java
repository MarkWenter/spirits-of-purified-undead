package dev.purifiedundead.config;

import io.netty.buffer.Unpooled;
import static dev.purifiedundead.config.AccessoryTooltips.Stat.*;

/** Build a second server's payload without touching TOML or the integrated server's active config. */
public final class TooltipFixture {
    private TooltipFixture() {}

    public static AccessoryTooltips simulateServer() {
        AccessoryTooltips original = AccessoryTooltips.serverSnapshot();
        if (original == null) throw new IllegalStateException("Missing tooltip login sync");
        var wire = Unpooled.buffer();
        try {
            original.write(wire);
            wire.setDouble(RELICS_ENABLED.ordinal() * 8, 1);
            wire.setDouble(SCALE.ordinal() * 8, 1.5);
            wire.setDouble(COOLDOWN_SCALE.ordinal() * 8, .01);
            wire.setDouble(STATUE.ordinal() * 8, 1);
            wire.setDouble(HEART.ordinal() * 8, .32);
            wire.setDouble(DROWNED.ordinal() * 8, 13);
            wire.setDouble(FERIN_MELEE.ordinal() * 8, .875);
            wire.setDouble(FERIN_DRAIN.ordinal() * 8, .2125);
            wire.setDouble(MEM_FERIN.ordinal() * 8, 1.75);
            wire.setDouble(CRIT.ordinal() * 8, .078);
            wire.setDouble(LUCK.ordinal() * 8, 1.125);
            AccessoryTooltips.read(wire).install();
            return original;
        } finally {
            wire.release();
        }
    }
}
