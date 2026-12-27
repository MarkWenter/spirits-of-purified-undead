package dev.purifiedundead.lilyupdate.client;

import dev.purifiedundead.lilyupdate.LilyMove;
import dev.purifiedundead.lilyupdate.LilyFigure;
import net.minecraft.util.Mth;

import static dev.purifiedundead.lilyupdate.client.LilyClips.*;

/**
 * Each follower owns a motion clock, independent of renderer reuse and camera visibility.
 * All clips keep their authored local movement. World travel comes from LilyFigure only.
 */
final class LilyMotion implements LilyFigure.Presentation {
    final LilyRide ride = new LilyRide();

    float riding(LilyFigure figure, float partial) {
        return ride.weight(figure, partial);
    }

    int active;
    float phase, localY, flash;
    volatile boolean vanish;
    private float oldVeil, veil;

    float veil(float partial) {
        return Mth.lerp(partial, oldVeil, veil);
    }
    private double lastX, lastY, lastZ;
    private float lastYaw, swingSpeed, liftSpeed;
    float oldSwing, oldLift, swing, lift;

    static LilyMotion of(LilyFigure entity) { return (LilyMotion) entity.presentation(); }

    private static int id(String name) {
        for (int i = 0; i < NAMES.length; i++) if (name.equals(NAMES[i])) return i;
        throw new IllegalStateException("Unknown Lily clip " + name);
    }

    private static final int IDLE = id("idle"), WALK = id("walk"), RUN = id("run"),
            LOW = id("crouch_hold"), SNEAK = id("crouch_walk"),
            LEFT = id("turn_step_left"), RIGHT = id("turn_step"),
            LOOK = id("idle_lookaround"), PENDANT = id("idle_pendant"),
            BLINK = id("blink"), OUT = id("teleport_out"), IN = id("teleport_in"),
            KICK = id("double_jump_kick"), AIR = id("dash_air"),
            SUMMON = id("summon"), SUMMON_CHAIN = id("summon_chain"),
            LOW_CAST = id("summon_crouch"), LOW_CHAIN = id("summon_crouch_chain"),
            ASSIST = id("assist_upper"), CHAIN = id("assist_chain_upper"),
            CHAIN_LEFT = id("assist_chain_left_upper"), SNEAK_CAST = id("assist_crouch_walk_upper");

    private static final int PRAY = id("pray"), PRAY_RUN = id("pray_run"), PRAY_AIR = id("pray_air"),
            PRAY_FLY = id("pray_fly"), PRAY_SWIM = id("pray_swim"),
            FLY_CAST = id("assist_fly"), SWIM_CAST = id("assist_swim");

    private LilyMove mode, from;
    private long start, lastAssistTime, continuedTicks;
    private float oldYaw, yaw;
    private boolean sampledYaw;
    private int intro = -1, release = -1, loop = IDLE, assist, cast = -1, chained = -1;
    private float oldStride, stride, speed;
    private int turn = -1, turnTick;
    private float oldLook, look, oldUp, up, oldEye, eye, oldChest, chest;
    private float oldRoll, roll, oldPitch, pitch;

    // Render sample, shared only with this LilyFigure's current model and effect pass.
    int clip, overlay, previousOverlay;
    float time, upperTime, blinkTime, lookYaw, lookPitch, eyeX, chestYaw, bank, inclination;
    boolean blinking, turning;
    double kickX, kickY, kickZ;
    private long kick = Long.MIN_VALUE;
    float kickAge;

    private static boolean water(LilyMove m) {
        return m == LilyMove.WATER_IDLE || m == LilyMove.SWIM || m == LilyMove.DIVE
                || m == LilyMove.UNDERWATER || m == LilyMove.UNDERWATER_IDLE;
    }

    private static boolean airborne(LilyMove m) {
        return m == LilyMove.JUMP || m == LilyMove.DOUBLE_JUMP || m == LilyMove.DASH || m == LilyMove.FALL;
    }

    private static boolean flight(LilyMove m) {
        return m == LilyMove.FLY || m == LilyMove.FAST_FLY || m == LilyMove.HOVER;
    }

    private static boolean teleport(LilyMove m) {
        return m == LilyMove.TELEPORT_OUT || m == LilyMove.TELEPORT_IN || m == LilyMove.TELEPORT_AIR
                || m == LilyMove.TELEPORT_WATER || m == LilyMove.RECOVER_OUT || m == LilyMove.RECOVER_IN;
    }

    private static boolean sneak(LilyMove m) {
        return m == LilyMove.CROUCH || m == LilyMove.CROUCH_WALK;
    }

    private static float duration(int clip) {
        return clip < 0 ? 0 : SECONDS[clip];
    }

    // The two plant/settle takes have opposite supporting feet. Prefer the nearest phase.
    private void enter(LilyFigure e, LilyMove next, long now) {
        boolean left = stride >= .25f && stride < .75f;
        int previousIntro = intro;
        long previousStart = start;
        continuedTicks = 0;
        from = mode;
        mode = next;
        start = e.moveStart();
        intro = release = turn = -1;
        oldStride = stride = 0;
        if (teleport(next) || e.phasing()) {
            cast = chained = -1;
            kick = Long.MIN_VALUE;
        }
        loop = switch (next) {
            case IDLE -> {
                if (water(from)) intro = id("water_exit");
                else if (sneak(from)) intro = id("crouch_out");
                else if (from == LilyMove.RUN) {
                    intro = id(left ? "run_plant_left" : "run_plant");
                    release = id(left ? "brake_release_left" : "brake_release");
                } else if (from == LilyMove.WALK) intro = id(left ? "step_settle_left" : "step_settle");
                else if (flight(from)) intro = id("float_land");
                yield IDLE;
            }
            case WALK -> {
                if (water(from)) intro = id("water_exit");
                else if (sneak(from)) intro = id("crouch_out");
                else if (from == LilyMove.RUN) intro = id("run_walk");
                else if (from != LilyMove.LAND) intro = id("walk_start");
                yield WALK;
            }
            case RUN -> {
                if (from == LilyMove.WALK) {
                    intro = id("walk_run");
                    stride = .5f;
                } else if (from == LilyMove.LAND) stride = left ? .5f : 0;
                else if (water(from)) intro = id("water_exit");
                else intro = id("run_start");
                yield RUN;
            }
            case CROUCH, CROUCH_WALK -> {
                if (!sneak(from)) intro = id("crouch_in");
                yield next == LilyMove.CROUCH ? LOW : SNEAK;
            }
            case JUMP -> {
                intro = id(from == LilyMove.RUN ? "jump_stride" : "jump_takeoff");
                yield id("jump_air");
            }
            case DOUBLE_JUMP -> {
                intro = KICK;
                kick = start;
                kickX = e.xo;
                kickY = e.yo;
                kickZ = e.zo;
                yield id("jump_air");
            }
            case DASH -> {
                intro = AIR;
                yield id("jump_air");
            }
            case FALL -> {
                intro = id(from == LilyMove.WALK || from == LilyMove.RUN ? "edge_drop" : "jump_fall");
                yield id("fall_follow");
            }
            case LAND -> {
                if (flight(from)) intro = id(from == LilyMove.HOVER ? "float_land" : "fly_land");
                else if (speed > .06f) {
                    intro = id(left ? "land_stride_left" : "land_stride");
                    stride = left ? .5f : 0;
                } else intro = id("land_stop");
                yield IDLE;
            }
            case HOVER -> {
                if (flight(from)) intro = id("fly_brake");
                else if (from == LilyMove.FALL) intro = id("fall_arrest");
                else if (from != null && !teleport(from)) intro = id("lift_off");
                yield id("float_follow");
            }
            case FLY, FAST_FLY -> {
                if (from == LilyMove.DASH) intro = id("dash_fly");
                else if (from == LilyMove.FAST_FLY) intro = id("fly_decel");
                else if (from == LilyMove.FLY) intro = id("fly_accel");
                // The swim loops already lean forward. Blend directly rather than
                // resetting to the standing pose at the start of fly_start.
                else if (from != LilyMove.SWIM && from != LilyMove.UNDERWATER && from != LilyMove.DIVE)
                    intro = id("fly_start");
                yield id(next == LilyMove.FLY ? "fly" : "fly_fast");
            }
            case WATER_IDLE, SWIM, DIVE, UNDERWATER, UNDERWATER_IDLE -> {
                if (next == LilyMove.DIVE) intro = id("swim_dive");
                else if (from != null && !water(from) && !teleport(from)
                        && !(flight(from) && (next == LilyMove.UNDERWATER || next == LilyMove.UNDERWATER_IDLE)))
                    intro = id("water_enter");
                else if ((from == LilyMove.UNDERWATER || from == LilyMove.UNDERWATER_IDLE)
                        && (next == LilyMove.SWIM || next == LilyMove.WATER_IDLE)) intro = id("swim_rise");
                else if (from == LilyMove.SWIM && next == LilyMove.WATER_IDLE) intro = id("swim_glide");
                yield switch (next) {
                    case WATER_IDLE -> id("water_tread");
                    case SWIM -> id("swim_surface");
                    case UNDERWATER_IDLE -> id("swim_idle");
                    default -> id("swim_underwater");
                };
            }
            case TELEPORT_OUT, RECOVER_OUT -> OUT;
            case TELEPORT_IN, RECOVER_IN -> IN;
            case TELEPORT_AIR -> id("teleport_air");
            case TELEPORT_WATER -> id("teleport_water");
        };
        // A short landing or dive may finish after the server has already resumed
        // ordinary travel. Carry those local keys across the state boundary once.
        boolean landed = from == LilyMove.LAND && (next == LilyMove.IDLE || next == LilyMove.WALK || next == LilyMove.RUN);
        boolean submerged = from == LilyMove.DIVE && (next == LilyMove.UNDERWATER || next == LilyMove.UNDERWATER_IDLE);
        if ((landed || submerged) && previousIntro >= 0 && start >= previousStart
                && (start - previousStart) * .05f < duration(previousIntro)) {
            intro = previousIntro;
            continuedTicks = start - previousStart;
        }
        if (from == null && now - start > 0) {
            // Newly tracking a follower already in motion. Join the ongoing loop.
            float seconds = (now - start) * .05f - duration(intro) - duration(release);
            if (seconds > 0) stride = seconds / duration(loop) % 1;
        }
        oldStride = stride;
    }

    private void attack(LilyFigure e, long now) {
        if (teleport(mode) || e.phasing() || e.assist() == 0) {
            cast = chained = -1;
            assist = e.assist();
            return;
        }
        if (e.assist() == assist && e.assistStart() == lastAssistTime) return;
        int prior = assist;
        assist = e.assist();
        long delta = e.assistStart() - lastAssistTime;
        lastAssistTime = e.assistStart();
        boolean chain = prior != 0 && delta > 0 && delta <= 14;
        chained = chain && delta < 10 ? cast : -1;
        cast = mode == LilyMove.CROUCH_WALK ? SNEAK_CAST :
                water(mode) ? SWIM_CAST : flight(mode) || airborne(mode) ? FLY_CAST :
                !chain ? ASSIST : (assist & 1) == 0 ? CHAIN : CHAIN_LEFT;
        if (now - lastAssistTime >= 36) cast = -1;
    }

    private void inertia(LilyFigure e) {
        double dx = e.getX() - lastX, dy = e.getY() - lastY, dz = e.getZ() - lastZ;
        float turn = net.minecraft.util.Mth.wrapDegrees(e.getYRot() - lastYaw);
        lastX = e.getX();
        lastY = e.getY();
        lastZ = e.getZ();
        lastYaw = e.getYRot();
        oldSwing = swing;
        oldLift = lift;
        if (e.tickCount < 2 || dx*dx + dy*dy + dz*dz > 2.25 || Math.abs(turn) > 50) {
            oldSwing = oldLift = swingSpeed = liftSpeed = swing = lift = 0;
            return;
        }
        // A damped angular response at 20 Hz. Local idle and gait motion stay on the timeline.
        float wanted = net.minecraft.util.Mth.clamp(turn * .8f, -9f, 9f);
        float trailing = (float)Math.min(13, Math.hypot(dx, dz)*27 + Math.abs(dy)*15);
        swingSpeed = .69f * swingSpeed + .18f * (wanted - swing);
        liftSpeed = .65f * liftSpeed + .16f * (trailing - lift);
        swing += swingSpeed;
        lift += liftSpeed;
    }

    @Override public void tick(LilyFigure e) {
        ride.tick(e);
        inertia(e);
        long now = e.level().getGameTime();
        double dx = e.getX() - e.xo, dz = e.getZ() - e.zo, dy = e.getY() - e.yo;
        float distance = (float)Math.hypot(dx, dz);
        // Network lerpTo can precede ClientLevel's snapshot of yRotO. Keep the
        // actual preceding tick here for both the pose and its motion effects.
        oldYaw = sampledYaw ? yaw : e.getYRot();
        yaw = e.getYRot();
        sampledYaw = true;
        float deltaYaw = Mth.wrapDegrees(yaw - oldYaw);
        speed = Mth.lerp(.46f, speed, Math.min(1, distance));
        if (mode != e.move() || start != e.moveStart()) enter(e, e.move(), now);
        attack(e, now);
        oldVeil = veil;
        veil = Mth.clamp(veil + (e.phasing() ? .34f : -.20f), 0f, 1f);
        vanish = loop == OUT && now - start >= (mode == LilyMove.RECOVER_OUT ? 4 : 21);
        if (e.phasing()) kick = Long.MIN_VALUE;

        // Normalize to the three server gaits so normal strides do not saturate the speed cap.
        oldStride = stride;
        if (loop == WALK || loop == RUN || loop == SNEAK) {
            float elapsed = (now - start + continuedTicks) * .05f - duration(intro);
            float nominal = loop == RUN ? .27f : loop == WALK ? .16f : .09f;
            float rate = Mth.clamp(speed / nominal, .6f, 1.65f) / (20 * SECONDS[loop]);
            stride += rate * Mth.clamp(20 * elapsed, 0, 1);
            if (stride >= 1) { stride -= 1; oldStride -= 1; }
        }

        oldEye = eye;
        oldLook = look;
        oldUp = up;
        oldChest = chest;
        oldPitch = pitch;
        oldRoll = roll;
        float yaw = 0, elevation = 0;
        boolean stationary = mode == LilyMove.IDLE || mode == LilyMove.CROUCH || mode == LilyMove.HOVER
                || mode == LilyMove.WATER_IDLE || mode == LilyMove.UNDERWATER_IDLE;
        if (e.assist() != 0 && now - e.assistStart() < 12) {
            // Follow server release yaw instead of tracking the owner during a cast.
            yaw = 0;
        } else if (stationary && !e.phasing()) {
            var owner = e.level().getEntity(e.ownerId());
            if (owner != null) {
                double x = owner.getX() - e.getX(), z = owner.getZ() - e.getZ();
                double range = Math.hypot(x, z);
                if (range > .15 && range < 16) {
                    yaw = Mth.wrapDegrees((float)Math.toDegrees(Math.atan2(-x, z)) - e.getYRot());
                    elevation = (float)Math.toDegrees(Math.atan2(owner.getEyeY() - e.getY()
                            - (mode == LilyMove.CROUCH ? .96 : 1.19), range));
                }
            }
        } else if (speed > .04f && !teleport(mode)) {
            yaw = Mth.wrapDegrees((float)Math.toDegrees(Math.atan2(-dx, dz)) - e.getYRot());
        }
        // Eyes lead the head, shoulders settle last. A turn step changes the feet in place.
        float limit = stationary ? 42 : 23;
        if (Math.abs(yaw) > 165 && Math.abs(look) > 12) yaw = Math.copySign(165, look);
        eye = Mth.lerp(.64f, eye, Mth.clamp((yaw - look - chest) / 29, -1, 1));
        look = Mth.lerp(.29f, look, Mth.clamp(yaw - chest, -limit, limit));
        chest = Mth.lerp(.17f, chest, Mth.clamp(yaw * .21f, -12, 12));
        up = Mth.lerp(.26f, up, Mth.clamp(elevation, -24, 29));
        boolean steer = flight(mode) || mode == LilyMove.UNDERWATER;
        float slope = steer && speed > .025f ? (float)Math.toDegrees(Math.atan2(dy, distance)) : 0;
        pitch = Mth.lerp(.25f, pitch, Mth.clamp(slope * .45f, -20, 20));
        float lean = steer ? .65f : mode == LilyMove.RUN ? .34f : 0;
        roll = Mth.lerp(.3f, roll, Mth.clamp(-deltaYaw * lean, -11, 11));
        if (mode == LilyMove.IDLE && Math.abs(deltaYaw) > 3.5f && (turn < 0 || e.tickCount - turnTick > 14)
                && (now - start) * .05f > duration(intro) + duration(release)) {
            turn = deltaYaw > 0 ? RIGHT : LEFT;
            turnTick = e.tickCount;
        }
    }

    float yaw(LilyFigure e, float partial) {
        return sampledYaw ? oldYaw + partial * Mth.wrapDegrees(yaw - oldYaw) : e.getYRot();
    }

    // Sample age in seconds against the server's start stamp. A late observer never
    // queues earlier episodes; long stationary loops retain float precision.
    void sample(LilyFigure e, float partial) {
        long now = e.level().getGameTime();
        if (mode != e.move() || start != e.moveStart()) enter(e, e.move(), now);
        double age = Math.max(0, now - start + continuedTicks + (double)partial) / 20;
        float introTime = duration(intro), releaseTime = duration(release);
        double elapsed = age - introTime - releaseTime;
        float turnTime = (e.tickCount - turnTick + partial) * .05f;
        float cycle = (float)((age + Math.floorMod(e.ownerId(), 67) * .05) % 33);
        overlay = previousOverlay = -1;
        upperTime = 0;
        if (age < introTime) {
            clip = intro;
            time = (float)age;
        } else if (release >= 0 && elapsed < 0) {
            clip = release;
            time = (float)(age - introTime);
        } else if (loop == IDLE && turn >= 0 && turnTime < duration(turn)) {
            clip = turn;
            time = turnTime;
        } else if (loop == IDLE && cycle >= 12 && cycle < 12 + SECONDS[PENDANT]) {
            clip = PENDANT;
            time = cycle - 12;
        } else if (loop == IDLE && cycle >= 26 && cycle < 26 + SECONDS[LOOK]) {
            clip = LOOK;
            time = cycle - 26;
        } else {
            clip = loop;
            if (clip == WALK || clip == RUN || clip == SNEAK) {
                float phase = Mth.lerp(partial, oldStride, stride);
                time = (phase < 0 ? phase + 1 : phase) * SECONDS[clip];
            } else if (mode == LilyMove.RECOVER_OUT || mode == LilyMove.RECOVER_IN) {
                time = SECONDS[clip] * Math.min(1, (float)age * 5);
            } else {
                time = (float)(LOOP[clip] ? elapsed % SECONDS[clip] : Math.min(elapsed, SECONDS[clip]));
            }
        }
        if (cast >= 0) {
            upperTime = Math.max(0, (now - lastAssistTime + partial) * .05f);
            boolean chain = cast == CHAIN || cast == CHAIN_LEFT;
            int full = mode == LilyMove.IDLE ? (chain ? SUMMON_CHAIN : SUMMON) :
                       mode == LilyMove.CROUCH ? (chain ? LOW_CHAIN : LOW_CAST) : -1;
            // Standing casts may use the full pose. Moving casts must leave the feet,
            // skirt, swim stroke and airborne motion in the locomotion layer.
            if (full >= 0 && upperTime < SECONDS[full] && lastAssistTime >= start) {
                clip = full;
                time = upperTime;
            } else if (upperTime < SECONDS[cast]) {
                overlay = cast;
                previousOverlay = chained;
            }
        }
        // The moving prayer variants key the upper rig only. Keep the gait clock
        // alive through landing, take-off and immersion. A short cast can interrupt it.
        long prayer = e.prayerStart();
        float prayerTime = (now - prayer + partial) * .05f;
        boolean praying = prayer >= 0 && prayerTime >= 0 && prayerTime < SECONDS[PRAY]
                && !teleport(mode) && overlay < 0 && clip != SUMMON && clip != SUMMON_CHAIN
                && clip != LOW_CAST && clip != LOW_CHAIN;
        if (praying) {
            if (mode == LilyMove.IDLE) {
                clip = PRAY;
                time = prayerTime;
            } else {
                overlay = water(mode) ? PRAY_SWIM : flight(mode) ? PRAY_FLY
                        : airborne(mode) ? PRAY_AIR : PRAY_RUN;
                upperTime = prayerTime;
            }
        }
        turning = clip == RIGHT || clip == LEFT;
        boolean warping = teleport(mode);
        blinking = !praying && !warping && (clip == IDLE || clip == WALK || clip == RUN || clip == LOW
                || clip == SNEAK || mode == LilyMove.HOVER || mode == LilyMove.WATER_IDLE);
        blinkTime = (Math.floorMod(e.tickCount + e.ownerId(), 96) + partial) * .05f;
        kickAge = kick == Long.MIN_VALUE || warping ? -1 : (now - kick + partial) * .05f;
        float attention = praying || warping || clip == LOOK || clip == PENDANT || clip == SUMMON || clip == SUMMON_CHAIN
                || clip == LOW_CAST || clip == LOW_CHAIN ? 0 : turning || overlay >= 0 ? .35f : 1;
        // GeckoLib applies position X with the inverse sign of Blockbench's local axis.
        eyeX = -Mth.lerp(partial, oldEye, eye) * .105f * attention;
        lookYaw = -Mth.lerp(partial, oldLook, look) * attention;
        lookPitch = Mth.lerp(partial, oldUp, up) * attention;
        chestYaw = -Mth.lerp(partial, oldChest, chest) * attention;
        bank = warping ? 0 : Mth.lerp(partial, oldRoll, roll);
        inclination = warping ? 0 : Mth.lerp(partial, oldPitch, pitch);
    }

    // Transition memory belongs to this figure, never the shared renderer. Carry the
    // difference to the incoming pose briefly while its own keys continue advancing.
    private Object rig;
    private float[] lastPose, offset;
    private int lastClip = -1, lastOverlay = -1, lastCast;
    private double blendStart, lastFrame;
    private float blendLength;
    private boolean lastRiding;

    void blend(Object token, float[] pose, double frame, boolean riding) {
        boolean dismount = lastRiding && !riding;
        lastRiding = riding;
        if (rig != token) {
            rig = token;
            lastPose = new float[pose.length];
            offset = new float[pose.length];
            lastClip = -1;
        }
        if (lastClip < 0 || frame < lastFrame || frame - lastFrame > 4 || teleport(mode)) {
            blendLength = 0;
        } else if (dismount || lastClip != clip || lastOverlay != overlay || lastCast != assist) {
            blendStart = frame;
            blendLength = dismount || mode == LilyMove.LAND || clip == KICK || clip == AIR ? 1.5f : 2.5f;
            for (int i = 0; i < pose.length; i++) offset[i] = lastPose[i] - pose[i];
        }
        if (blendLength > 0 && frame - blendStart < blendLength) {
            float t = (float)(frame - blendStart) / blendLength;
            float w = 1 - t*t*(3 - 2*t);
            for (int i = 0; i < pose.length; i++) pose[i] += offset[i] * w;
        }
        lastFrame = frame;
        lastClip = clip;
        lastOverlay = overlay;
        lastCast = assist;
        System.arraycopy(pose, 0, lastPose, 0, pose.length);
    }
}
