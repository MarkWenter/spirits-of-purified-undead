package dev.purifiedundead.lilyupdate;

/** Shared identity of a movement. Pose details and phase interpolation stay client-side. */
public enum LilyMove {
    IDLE, WALK, RUN, CROUCH, CROUCH_WALK, JUMP, DOUBLE_JUMP, DASH, FALL, LAND,
    HOVER, FLY, FAST_FLY, WATER_IDLE, SWIM, DIVE, UNDERWATER, UNDERWATER_IDLE,
    TELEPORT_OUT, TELEPORT_IN, TELEPORT_AIR, TELEPORT_WATER, RECOVER_OUT, RECOVER_IN;

    boolean warp() {
        return switch (this) {
            case TELEPORT_OUT, TELEPORT_IN, TELEPORT_AIR, TELEPORT_WATER, RECOVER_OUT, RECOVER_IN -> true;
            default -> false;
        };
    }
}
