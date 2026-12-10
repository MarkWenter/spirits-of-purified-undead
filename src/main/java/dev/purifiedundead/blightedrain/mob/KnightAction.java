package dev.purifiedundead.blightedrain.mob;

import dev.purifiedundead.blightedarmaments.RoyalKnightSettings;
import java.util.Locale;

/** Times in ticks, measured from the start of the corresponding Blockbench clip. */
public enum KnightAction {
    READY(0, -1), SWEEP(25, 11), THRUST(22, 9), CLEAVE(24, 12),
    GUARD(9, -1), LOWER_SHIELD(8, -1), SHIELD_BREAK(26, -1), DRAW(16, -1);

    static final KnightAction[] ALL = values();
    public final String id = name().toLowerCase(Locale.ROOT);
    public final int duration;
    public final int contact;

    KnightAction(int duration, int contact) {
        this.duration = duration;
        this.contact = contact;
    }

    public static KnightAction attack(String id) {
        if ("sweep".equals(id)) return SWEEP;
        if ("thrust".equals(id)) return THRUST;
        if ("cleave".equals(id)) return CLEAVE;
        return null;
    }

    double defaultMultiplier() {
        return switch (this) {
            case SWEEP -> RoyalKnightSettings.SWEEP;
            case THRUST -> RoyalKnightSettings.THRUST;
            case CLEAVE -> RoyalKnightSettings.CLEAVE;
            default -> 1;
        };
    }
}
