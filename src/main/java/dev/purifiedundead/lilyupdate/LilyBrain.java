package dev.purifiedundead.lilyupdate;

import java.util.function.Predicate;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import static dev.purifiedundead.lilyupdate.LilyMove.*;

/** One server-side controller per active owner. Positions always refer to the feet. */
final class LilyBrain {
    private static final double[][] SLOTS = {
            {1.10, 1.55}, {-1.10, 1.55}, {0, 1.85}, {1.55, .35}, {-1.55, .35},
            {.55, .85}, {-.55, .85}, {0, .93}, {1, -.4}, {-1, -.4}
    };
    private final LilyGround ground;
    private final Predicate<ServerPlayer> canBoost;
    private final LilyPath path = new LilyPath();
    private LilyPath.Status search;
    private Vec3 searchGoal, detour;
    private int retryJump, detourUntil;
    private LilyJump jump;
    private long followedDash = Long.MIN_VALUE;
    private int burst, kickAt;
    private boolean kickQueued;
    private double lift;

    private record Sample(Vec3 point, int tick, boolean water) {}
    private final Sample[] samples = new Sample[64];
    private int head, count, trailIndex = -1;
    private Vec3 anchor, parked, previous, target, lastCheck;
    private Vec3 velocity = Vec3.ZERO, flow = Vec3.ZERO;
    private float direction;
    private int age, followingTicks, still, outside, vertical, fast, slow, airTime, blocked, jammed, embedded;
    private int preferred, preferUntil, refresh, cooldown, landing, wet, dry, dive, depth, obstructed;
    private boolean air, swimming, submerged, running, fastFlight, chasing;
    private Vec3 beforeLongStride;
    private double strideOffset;
    private double pace;

    LilyBrain(LilyGround terrain, ServerPlayer p, Vec3 pos, boolean recovery, Predicate<ServerPlayer> canBoost) {
        this.canBoost = canBoost;
        ground = terrain;
        previous = anchor = p.position();
        parked = lastCheck = pos;
        direction = p.getYRot();
        swimming = terrain.deep(pos);
        submerged = swimming && terrain.submerged(pos);
        air = !swimming && terrain.floor(pos, .03, .04) == null;
        cooldown = recovery ? 40 : 0;
    }

    static boolean valid(Vec3 v) {
        return Math.abs(v.x) <= 30_000_000 && Math.abs(v.z) <= 30_000_000 && Math.abs(v.y) <= 30_000_000;
    }

    static float heading(Vec3 v) { return (float)Math.toDegrees(Math.atan2(-v.x, v.z)); }

    private static Vec3 forward(float yaw) {
        double angle = Math.toRadians(yaw);
        return new Vec3(-Math.sin(angle), 0, Math.cos(angle));
    }

    private static Vec3 slot(Vec3 center, Vec3 facing, int index, double extra) {
        double lateral = SLOTS[index][0], rear = SLOTS[index][1] + extra;
        return center.add(-facing.z * lateral - facing.x * rear, 0,
                facing.x * lateral - facing.z * rear);
    }

    private static boolean inWater(LilyGround g, ServerPlayer p) {
        return p.isSwimming() && p.isInWater() || g.deep(p.position());
    }

    // A prone swimmer's feet can be much closer to the surface than this upright rig.
    private static Vec3 waterSlot(LilyGround g, Vec3 point) {
        if (g.deep(point)) return point;
        for (int i = 1; i <= 2; ++i) {
            Vec3 lower = point.add(0, -.40 * i, 0);
            if (g.deep(lower) && g.clear(lower)) return lower;
        }
        return point;
    }

    static Vec3 arrival(LilyGround g, ServerPlayer p) {
        Vec3 center = p.position(), facing = forward(p.getYRot()), spare = null;
        boolean water = inWater(g, p);
        boolean flying = !water && (p.getAbilities().flying || p.isFallFlying()) && !p.onGround();
        for (int i = 0; i < SLOTS.length; ++i) {
            Vec3 candidate = slot(center, facing, i, 0);
            if (water) candidate = waterSlot(g, candidate);
            if (g.clear(candidate)) {
                if (water && g.deep(candidate) || flying) return candidate;
                if (spare == null) spare = candidate;
            }
            Vec3 floor = g.floor(candidate, 1.1, 1.6);
            if (!flying && !water && floor != null) return floor;
        }
        if (spare != null) return spare;
        for (int dy = 1; dy <= 2; ++dy) {
            for (int i = 0; i < 5; i++) {
                Vec3 above = slot(center, facing, i, 0).add(0, dy, 0);
                if (g.clear(above)) return above;
            }
        }
        return null;
    }

    LilyMove restMove(Vec3 pos) {
        return swimming ? (submerged ? UNDERWATER_IDLE : WATER_IDLE) : air ? HOVER : IDLE;
    }

    String status() {
        return (anchor != null ? "stay" : air ? "flight" : swimming ? "water" : "follow")
                + (search == null ? "" : " path=" + search + "/" + path.expanded());
    }

    private static Vec3 flat(Vec3 v) { return new Vec3(v.x, 0, v.z); }

    private static Vec3 limit(Vec3 v, double speed) {
        return v.lengthSqr() > speed * speed ? v.scale(speed / v.length()) : v;
    }

    boolean observe(ServerPlayer p) {
        ++age;
        Vec3 now = p.position(), delta = now.subtract(previous);
        previous = now;
        boolean stopped = delta.lengthSqr() < .000225;
        still = stopped ? still + 1 : 0;
        // A batched sprint can advance two steps at once and correct back by one.
        // Keep the heading for that one correction only. The actual feet, collision
        // checks and distance to the owner still use the latest server position.
        boolean reverse = flow.dot(delta) < 0;
        boolean gliding = p.isFallFlying() || p.getAbilities().flying && !p.onGround();
        boolean water = inWater(ground, p);
        boolean runningOnLand = running && !air && !swimming && jump == null && burst == 0
                && !gliding && !water && p.isSprinting() && Math.abs(delta.y) < .02;
        double groundLimitSq = LilyGait.GROUND_LIMIT * LilyGait.GROUND_LIMIT;
        double stepSq = delta.horizontalDistanceSqr();
        boolean correction = beforeLongStride != null && runningOnLand && (stopped || reverse)
                && stepSq <= groundLimitSq && beforeLongStride.dot(forward(p.yBodyRot)) > 0;
        if (correction) {
            // Undo the speed spike too, so repeated pairs cannot trigger flight.
            flow = beforeLongStride;
            beforeLongStride = null;
            strideOffset = Math.min(.45, Math.sqrt(stepSq));
        } else {
            strideOffset = runningOnLand && !reverse && !stopped ? Math.max(0, strideOffset - .15) : 0;
            beforeLongStride = runningOnLand && !reverse && stepSq > groundLimitSq
                    && stepSq <= 4 * groundLimitSq && pace > .23 && pace <= LilyGait.GROUND_LIMIT
                    ? flow : null;
            flow = reverse ? Vec3.ZERO : flow.lerp(limit(delta, 4), stopped ? .68 : .37);
        }
        pace = flow.horizontalDistance();
        if (!correction && stepSq > .0009) {
            Vec3 travel = flat(delta).normalize();
            Vec3 body = forward(p.yBodyRot);
            if (travel.dot(body) < -.72 && !p.isSprinting() && pace < .25) travel = body;
            direction += Mth.clamp(Mth.wrapDegrees(heading(travel) - direction), -14f, 14f);
        }
        // Diving and rising can outrun swimming even with no horizontal motion.
        double travelSpeed = water ? flow.length() : pace;
        fast = LilyGait.fast(travelSpeed, delta.lengthSqr(), gliding, water) ? fast + 1 : 0;
        slow = LilyGait.slow(travelSpeed, gliding, water) ? slow + 1 : 0;
        if (anchor != null) {
            Vec3 away = now.subtract(anchor);
            outside = away.horizontalDistanceSqr() > 9 ? outside + 1 : 0;
            vertical = Math.abs(away.y) > 1.68 ? vertical + 1 : 0;
            if (outside >= 2 || vertical >= 4 || fast >= 3 || water != swimming && Math.abs(away.y) > 1) {
                anchor = null;
                refresh = 0;
            }
        }
        if (cooldown > 0) cooldown--;
        Sample last = count == 0 ? null : samples[(head - 1) & 63];
        if (last == null || water != last.water || age - last.tick >= 3 && last.point.distanceToSqr(now) > .12) {
            if (trailIndex == head) trailIndex = -1;
            samples[head] = new Sample(now, age, water);
            head = (head + 1) & 63;
            count = Math.min(64, count + 1);
        }
        return water;
    }

    private Vec3 destination(boolean ownerWet) {
        if (target != null && refresh > age) {
            // Predict the intervening tick as well so the goal does not alternate between stops and jumps.
            if (still == 0 && !air && !swimming) target = target.add(limit(flat(flow), .25));
            return target;
        }
        refresh = age + (air || swimming || pace > .23 ? 1 : still > 6 ? 6 : 2);
        Vec3 center = previous.add(limit(flat(flow).scale(1.5), .48));
        // Ease a corrected slot back over at most three ticks. The actual goal must
        // still pass the usual separation, floor and clearance tests below.
        if (strideOffset > 0 && !air && !swimming) center = center.add(flat(flow).normalize().scale(strideOffset));
        Vec3 facing = forward(direction), spare = null;
        double extra = air && chasing ? Mth.clamp(pace * .85, .3, 2.4) : 0;
        for (int i = preferUntil > age ? -1 : 0; i < SLOTS.length; i++) {
            int index = i < 0 ? preferred : i;
            if (i == preferred && preferUntil > age) continue;
            Vec3 wish = slot(center, facing, index, extra);
            if (ownerWet) wish = waterSlot(ground, wish);
            if (wish.distanceToSqr(previous) < .72) continue;
            Vec3 safe = null;
            if (ownerWet || chasing) {
                if (ground.clear(wish) && (!ownerWet || ground.deep(wish))) safe = wish;
            } else {
                safe = ground.floor(wish, .65, 1.65);
            }
            if (safe != null) {
                if (index != preferred) preferUntil = age + 24;
                preferred = index;
                return target = safe;
            }
            if (spare == null && ground.clear(wish)) spare = wish;
        }
        for (int i = 1; i <= Math.min(count, 12); i++) {
            Sample old = samples[(head - i) & 63];
            double d = old.point.distanceToSqr(previous);
            if (old.water != ownerWet || d < 1 || d > 6.25 || age - old.tick > 55) continue;
            Vec3 q = ownerWet ? (ground.clear(old.point) ? old.point : null) : ground.floor(old.point, .2, .65);
            if (q != null) return target = q;
        }
        // In a one-wide tunnel a diagonal formation may have no valid slot.
        // Test the two axes in trailing order before falling back to recovery.
        if (spare == null && !ownerWet) {
            int first = Math.abs(facing.x) >= Math.abs(facing.z) ? 0 : 1;
            for (int i = 0; i < 4; ++i) {
                double offset = i < 2 ? -1.45 : 1.45;
                Vec3 q = ((i + first) & 1) == 0
                        ? previous.add(Math.copySign(1, facing.x) * offset, 0, 0)
                        : previous.add(0, 0, Math.copySign(1, facing.z) * offset);
                Vec3 floor = ground.floor(q, .65, 1.65);
                if (floor != null) return target = floor;
            }
        }
        return target = spare;
    }

    /** Prefer the newest visible owner footprint, then progress only towards newer samples. */
    private Vec3 trail(Vec3 at, boolean water) {
        int oldest = trailIndex < 0 ? count : (head - trailIndex + 63) % 64 + 1;
        int checks = 0;
        for (int i = 1; i <= oldest && checks < 4; i++) {
            int index = (head - i) & 63;
            Sample s = samples[index];
            if (s == null || age - s.tick > 110) break;
            double d = at.distanceToSqr(s.point);
            if (s.water != water || d < .18 || d > 30) continue;
            checks++;
            if (water ? ground.sweep(at, s.point) : ground.direct(at, s.point)) {
                trailIndex = index;
                return s.point;
            }
        }
        return null;
    }

    private void cancelPath() {
        if (search != null) path.reset();
        search = null;
        searchGoal = detour = null;
        trailIndex = -1;
    }

    private void takeFlight() {
        burst = 0;
        if (!air) {
            cancelPath();
            jump = null;
            air = true;
            swimming = submerged = false;
            dive = depth = landing = wet = dry = blocked = 0;
            airTime = 0;
            refresh = 0;
        }
    }

    private void enterWater(boolean below) {
        cancelPath();
        jump = null;
        swimming = true;
        air = chasing = fastFlight = false;
        dive = wet = dry = depth = blocked = landing = 0;
        submerged = below;
        refresh = 0;
        velocity = limit(velocity, .25);
    }

    private boolean place(LilyFigure f, Vec3 pos, LilyMove state, boolean phasing) {
        if (!valid(pos) || !ground.loaded(pos)) return false;
        Vec3 delta = pos.subtract(f.position());
        Vec3 gaze = anchor != null || delta.horizontalDistanceSqr() < .0001 ? previous.subtract(pos) : delta;
        if (!f.faceRelease() && gaze.horizontalDistanceSqr() > .0001) {
            float limit = anchor != null ? 4 : air ? 15 : 19;
            float turn = Mth.wrapDegrees(heading(gaze) - f.getYRot());
            f.setYRot(f.getYRot() + Mth.clamp(turn * (anchor != null ? .13f : .45f), -limit, limit));
        }
        if (delta.lengthSqr() > 1e-12) f.setPos(pos);
        f.pose(state, phasing);
        embedded = phasing ? embedded + 1 : 0;
        return embedded < 45;
    }

    private boolean stay(ServerPlayer p, LilyFigure f) {
        Vec3 at = f.position();
        if (!ground.clear(at)) {
            anchor = null;
            takeFlight();
            return place(f, at, HOVER, true);
        }
        if (ground.deep(at)) {
            dry = 0;
            if (!swimming) enterWater(false);
            return place(f, parked, waterPose(at, false), false);
        }
        if (swimming) {
            if (++dry < 4) return place(f, parked, restMove(at), false);
            swimming = false;
        }
        Vec3 support = parked.equals(at) ? ground.floorAtDryPoint(at, .02, air ? 1.35 : .06)
                : ground.floor(parked, .02, air ? 1.35 : .06);
        if (support == null) {
            takeFlight();
        } else if (air) {
            Vec3 next = parked.add(0, Math.max(-.12, support.y - parked.y), 0);
            if (ground.sweep(parked, next)) {
                parked = next;
                if (parked.distanceToSqr(support) < .0001) {
                    air = false;
                    landing = 4;
                }
            }
        }
        return place(f, parked, air ? HOVER : landing > 0 ? LAND : p.isShiftKeyDown() ? CROUCH : IDLE, false);
    }

    private boolean settle(Vec3 pos, Vec3 goal) {
        if (still < 10 || pos.distanceToSqr(goal) > .16 || velocity.lengthSqr() > .004
                || pos.distanceToSqr(previous) > 10 || landing > 0 || dive > 0) return false;
        anchor = previous;
        parked = pos;
        followingTicks = outside = vertical = jammed = blocked = 0;
        velocity = Vec3.ZERO;
        target = null;
        cancelPath();
        return true;
    }

    boolean tick(ServerPlayer p, LilyFigure f) {
        Vec3 at = f.position();
        if (!valid(at) || !ground.loaded(at) || at.distanceToSqr(p.position()) > 52 * 52) return false;
        boolean ownerWet = observe(p);
        if (landing > 0) landing--;
        boolean gliding = p.isFallFlying() || p.getAbilities().flying;
        if (!gliding && !ownerWet && !swimming) {
            long dash = LilyConnections.airDashTick(p);
            if (dash != Long.MIN_VALUE && dash != followedDash
                    && p.level().getGameTime() - dash <= 5 && canBoost.test(p)
                    && ground.clear(at) && (!air || ground.floor(at, .1, .35) != null)) {
                // Consume the actual airborne action once. It may have been queued on the ground.
                followedDash = dash;
                cancelPath();
                anchor = null;
                jump = null;
                air = chasing = fastFlight = kickQueued = false;
                followingTicks = refresh = landing = blocked = jammed = kickAt = 0;
                burst = 1;
                lift = .34;
            }
            if (burst != 0) {
                kickQueued |= dash == followedDash && LilyConnections.jumpedAfterDash(p);
                return burstStep(p, f);
            }
        } else if (burst != 0) takeFlight();
        if (anchor != null) return stay(p, f);
        // Never include time spent intentionally parked in a progress window.
        if (followingTicks == 0) lastCheck = at;
        if (++followingTicks % 20 == 0) {
            boolean stalled = at.distanceToSqr(lastCheck) < .45 && at.distanceToSqr(previous) > 14;
            jammed = stalled ? jammed + 1 : 0;
            lastCheck = at;
            if (jammed >= 3) return false;
            if (jammed >= 1) takeFlight();
        }

        // Ordinary jumps keep their swept arc through brief speed/height spikes.
        if (jump != null && !gliding && !ownerWet && at.distanceToSqr(previous) < 18 * 18)
            return jumpStep(p, f);
        boolean deep = swimming || ground.deep(at);
        boolean pursue = fast >= (gliding ? 5 : 10)
                || !ownerWet && still < 6 && Math.abs(at.y - previous.y) > 3.6 && !p.onGround();
        boolean settled = slow >= 8 || still >= 6;
        boolean chase = ownerWet || deep
                ? LilyGait.chaseInWater(chasing, at.distanceToSqr(previous), pursue, settled)
                : pursue || chasing && !settled;
        if (chasing != chase) refresh = 0;
        chasing = chase;
        if (chasing) takeFlight();
        if (jump != null) return jumpStep(p, f);
        if (!air && !ground.clear(at)) takeFlight();
        if (air) {
            if (!chasing && deep && ground.clear(at) && airTime >= 3) {
                // A submerged chase can finish without crossing the water surface.
                if (++wet >= 2) enterWater(ground.submerged(at));
            } else wet = 0;
        } else if (!swimming) {
            if (deep) enterWater(false);
            else if (ground.floorAtDryPoint(at, .02, .04) == null) takeFlight();
        }
        Vec3 goal = destination(ownerWet);
        if (goal == null) {
            if (++obstructed >= 32) return false;
            velocity = Vec3.ZERO;
            return place(f, at, restMove(at), !ground.clear(at));
        }
        obstructed = 0;
        if (air) return fly(f, goal, ownerWet);
        if (swimming) return swim(f, goal, ownerWet);
        if (landing > 0) return place(f, at, LAND, false);
        return walk(p, f, goal, ownerWet);
    }

    /** Jump, dash, then an optional second impulse. Steer toward a trailing point,
     * not the owner's feet. A swept collision always takes priority over the cue. */
    private boolean burstStep(ServerPlayer p, LilyFigure f) {
        Vec3 at = f.position();
        int step = burst++;
        boolean kick = kickQueued && kickAt == 0 && step >= 7;
        if (step > 26 || (lift < 0 && at.y < previous.y - 2.0) || ((step == 3 || kick) && !canBoost.test(p))) {
            takeFlight();
            return place(f, at, HOVER, !ground.clear(at));
        }
        if (kick) {
            kickAt = step;
            lift = .46;
        }
        boolean dash = step >= 3 && step <= 8 && kickAt == 0;
        if (dash) lift = Math.max(.03, lift);
        Vec3 aim = flat(previous.subtract(at));
        double gap = aim.length();
        double closing = (gap - 1.65) * .30;
        double paceLimit = step < 3 ? .36 : dash ? 1.24 : .88;
        double speed = Mth.clamp(pace + closing, 0, Math.min(Math.max(0, gap - 1.05), paceLimit));
        Vec3 horizontal = aim.normalize().scale(speed);
        Vec3 next = at.add(horizontal).add(0, lift, 0);
        velocity = horizontal;
        if (lift <= 0) {
            Vec3 floor = ground.floor(at.add(horizontal), .01, -lift + .02);
            if (floor != null && ground.sweep(at, floor)) {
                burst = refresh = 0;
                landing = 2;
                velocity = limit(horizontal, .45);
                return place(f, floor, LAND, false);
            }
        }
        if (!ground.sweep(at, next)) {
            takeFlight();
            velocity = Vec3.ZERO;
            return place(f, at, HOVER, !ground.clear(at));
        }
        LilyMove move = dash ? DASH : kickAt != 0 && step - kickAt < 6 ? DOUBLE_JUMP
                : lift < 0 ? FALL : JUMP;
        lift = Math.max(-.70, (lift - .08) * .98);
        return place(f, next, move, false);
    }

    private boolean jumpStep(ServerPlayer p, LilyFigure f) {
        Vec3 at = f.position();
        Vec3 next = jump.needsSisters() && !canBoost.test(p) ? null : jump.advance(ground, at);
        if (next == null) {
            takeFlight();
            velocity = Vec3.ZERO;
            return place(f, at, HOVER, !ground.clear(at));
        }
        LilyMove move = jump.move();
        velocity = limit(flat(next.subtract(at)), .34);
        if (jump.finished()) {
            landing = 4;
            jump = null;
            refresh = 0;
        }
        return place(f, next, move, false);
    }

    private boolean fly(LilyFigure f, Vec3 goal, boolean ownerWet) {
        ++airTime;
        Vec3 at = f.position(), delta = goal.subtract(at);
        double top = chasing ? Mth.clamp(flow.length() + .54, .78, 4.8) : .65;
        Vec3 correction = delta.scale(.24).add(flow.scale(.68));
        Vec3 desired = limit(correction, top);
        velocity = velocity.lerp(desired, velocity.dot(desired) < 0 ? .57 : .38);
        if (still > 1 && velocity.lengthSqr() > delta.lengthSqr()) velocity = delta;
        // Do not carry the owner's downward momentum beyond a safe landing slot.
        if (velocity.y < 0 && goal.y <= at.y && at.y + velocity.y < goal.y)
            velocity = new Vec3(velocity.x, goal.y - at.y, velocity.z);
        Vec3 next = at.add(velocity);
        boolean phasing = !ground.clear(next);
        if (!phasing && !chasing && !ownerWet && slow >= 6 && airTime >= 6 && delta.lengthSqr() < 7) {
            Vec3 floor = ground.floor(next, .03, .22);
            if (floor != null && Math.abs(floor.y - goal.y) < .68 && ground.sweep(next, floor)) {
                air = fastFlight = false;
                velocity = limit(flat(velocity), .26);
                landing = 4;
                return place(f, floor, LAND, false);
            }
        }
        if (!phasing && !chasing && !ownerWet && settle(next, goal)) return place(f, next, HOVER, false);
        double speed = velocity.length();
        fastFlight = speed > (fastFlight ? .64 : .88);
        return place(f, next, speed < .045 ? HOVER : fastFlight ? FAST_FLY : FLY, phasing);
    }

    private LilyMove waterPose(Vec3 next, boolean moving) {
        boolean below = ground.submerged(next);
        depth = below == submerged ? 0 : depth + 1;
        if (depth >= 4) {
            submerged = below;
            depth = 0;
            dive = below ? 7 : 0;
        }
        if (dive > 0) { dive--; return DIVE; }
        return submerged ? (moving ? UNDERWATER : UNDERWATER_IDLE) : moving ? SWIM : WATER_IDLE;
    }

    private boolean swim(LilyFigure f, Vec3 goal, boolean ownerWet) {
        Vec3 at = f.position();
        Vec3 aim = goal;
        if (!ownerWet && goal.y > at.y + .4) aim = new Vec3(at.x, goal.y, at.z);
        Vec3 wanted = limit(aim.subtract(at).scale(.24).add(flow.scale(.52)), LilyGait.SWIM_LIMIT);
        if (ownerWet && !ground.deep(at) && aim.y < at.y) {
            wanted = new Vec3(wanted.x, Math.min(-.24, wanted.y), wanted.z);
        }
        velocity = velocity.lerp(wanted, .38);
        Vec3 next = at.add(velocity);
        if (!ground.sweep(at, next)) {
            Vec3 step = trail(at, true);
            if (step != null) velocity = limit(step.subtract(at), .19);
            else velocity = new Vec3(0, .12, 0);
            next = at.add(velocity);
            if (!ground.sweep(at, next)) next = at;
            if (++blocked > 7) {
                takeFlight();
                return place(f, at, HOVER, false);
            }
        } else blocked = 0;
        dry = ground.deep(next) ? 0 : dry + 1;
        if (dry >= 4) {
            Vec3 floor = ground.floor(next, .06, .3);
            if (floor != null && ground.sweep(next, floor)) {
                swimming = false;
                velocity = flat(velocity);
                return place(f, floor, WALK, false);
            }
            takeFlight();
            return place(f, next, HOVER, false);
        }
        if (ownerWet && dry == 0) settle(next, goal);
        return place(f, next, waterPose(next, velocity.lengthSqr() > .0009), false);
    }

    private boolean walk(ServerPlayer p, LilyFigure f, Vec3 goal, boolean ownerWet) {
        Vec3 at = f.position();
        if (search != null && searchGoal.distanceToSqr(goal) > 25) cancelPath();
        if (search == LilyPath.Status.SEARCHING) {
            search = LilyFollow.advance(path, ground);
            // A spent search budget is not a teleport. Use the same flight fallback as a blocked route.
            if (search == LilyPath.Status.SEARCHING) return place(f, at, IDLE, false);
            if (search != LilyPath.Status.FOUND) {
                takeFlight();
                return place(f, at, HOVER, false);
            }
        }
        Vec3 waypoint = search == null ? null : path.next(at);
        if (waypoint == null && search != null) cancelPath();
        if (detour != null && (age >= detourUntil || at.distanceToSqr(detour) < .09)) detour = null;
        Vec3 aim = waypoint != null ? waypoint : detour != null ? detour : goal;
        Vec3 delta = flat(aim.subtract(at));
        double distance = delta.length();
        boolean sneaking = p.isShiftKeyDown() && distance < 4.5;
        if (distance < .10 && Math.abs(aim.y - at.y) > .67) {
            takeFlight();
            return place(f, at, HOVER, false);
        }
        if (distance < .17 && aim == goal && still > 1) {
            velocity = Vec3.ZERO;
            settle(at, goal);
            return place(f, at, sneaking ? CROUCH : IDLE, false);
        }
        double max = LilyGait.limit(pace, distance, sneaking);
        double speed = LilyGait.speed(pace, distance, max);
        Vec3 wanted = delta.normalize().scale(speed);
        // A reversal brakes harder than a normal start. Keep path segments from overshooting.
        Vec3 change = limit(wanted.subtract(velocity), velocity.dot(wanted) < 0 ? .122 : .067);
        velocity = limit(velocity.add(change), Math.min(max, distance));
        Vec3 next = ground.step(at, at.add(velocity));
        if (next != null) {
            blocked = 0;
            double moving = velocity.horizontalDistance();
            running = LilyGait.run(moving, running, p.isSprinting(), sneaking);
            LilyMove move = moving < .021 ? (sneaking ? CROUCH : IDLE) : sneaking ? CROUCH_WALK : running ? RUN : WALK;
            if (aim == goal && settle(next, goal)) move = sneaking ? CROUCH : IDLE;
            return place(f, next, move, false);
        }
        // Enter a pool from its lip in two swept segments. No walking through the bank.
        Vec3 edge = at.add(velocity), surface = edge.add(0, -.90, 0);
        if (ground.deep(surface) && ground.sweep(at, edge) && ground.sweep(edge, surface)) {
            enterWater(false);
            velocity = velocity.add(0, -.16, 0);
            return place(f, edge, SWIM, false);
        }
        velocity = Vec3.ZERO;
        if (++blocked >= 9 || cooldown > 0) {
            takeFlight();
            return place(f, at, HOVER, false);
        }
        if (retryJump <= age) {
            retryJump = age + 5;
            // The owner may still be over a gap. Look for the far bank in their
            // direction of travel instead of cutting the arc off at a midair slot.
            Vec3 end = aim;
            boolean sisters = canBoost.test(p);
            if (aim == goal && !ownerWet && pace > .12 && delta.dot(flow) > 0
                    && ground.floor(aim, .35, .68) == null) {
                Vec3 along = flat(flow).normalize();
                end = at.add(along.scale(sisters ? 8.4 : 3.2));
            }
            jump = LilyJump.plan(ground, at, end, sisters);
            if (jump != null) {
                blocked = 0;
                return jumpStep(p, f);
            }
        }
        if (waypoint == null && detour == null) {
            detour = trail(at, false);
            if (detour != null) {
                detourUntil = age + 18;
            } else if (blocked >= 2) {
                searchGoal = goal;
                path.begin(at, goal);
                search = LilyPath.Status.SEARCHING;
            }
        } else if (detour != null) {
            detour = null;
        }
        return place(f, at, sneaking ? CROUCH : IDLE, false);
    }
}
