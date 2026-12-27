package dev.purifiedundead.lilyupdate.client;

import static dev.purifiedundead.lilyupdate.client.LilyClips.*;
import dev.purifiedundead.lilyupdate.LilyFigure;
import software.bernie.geckolib.cache.object.GeoBone;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.core.animation.Animation;
import software.bernie.geckolib.core.keyframe.Keyframe;
import software.bernie.geckolib.core.keyframe.KeyframeStack;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Samples the actual baked GeckoLib data. This rig uses synchronized XYZ, linear numeric keys.
 * Flatten only on first use of a take, and invalidate when the baked model is replaced.
 * No mutable time, previous pose or events are shared between figures.
 */
final class LilyPlayer {
    private final Map<String,Integer> ids = new LinkedHashMap<>();
    private final Take[] cache = new Take[NAMES.length];
    private GeoBone[] parts = {};
    private float[] rest, current, upper, previousUpper, idleBase;
    private GeoBone root;
    private LilySeat seat;
    static final int STRIDE = 9;
    private int pelvis, head, torso, irisL, irisR;
    private Object rigToken;
    private static final int BLINK = find("blink");
    private static final int IDLE = find("idle");
    private static final int OUT = find("teleport_out");

    static int find(String name) {
        for (int i=0; i<NAMES.length; i++) if (NAMES[i].equals(name)) return i;
        return -1;
    }

    private record Curve(int offset, float[] points) {
        void write(float[] target, float t, float weight) {
            int a = 0, b = points.length / 4 - 1;
            while (b - a > 1) {
                int mid = (a+b) >>> 1;
                if (t < points[mid*4]) b=mid;
                else a=mid;
            }
            a *= 4;
            b *= 4;
            float dt=points[b]-points[a];
            float u=dt<=0 ? 0 : Math.min(1,Math.max(0,(t-points[a])/dt));
            for (int j=0; j<3; j++) {
                float x=points[a+1+j];
                float v=x+u*(points[b+1+j]-x);
                target[offset+j]+=weight*(v-target[offset+j]);
            }
        }
    }

    record Take(Curve[] data) {
        void sample(float[] target, float ticks, float weight) {
            for (Curve c:data) c.write(target,ticks,weight);
        }
    }

    private static Curve curve(float[] rest, int base, KeyframeStack<? extends Keyframe<?>> stack) {
        var x=stack.xKeyframes();
        var y=stack.yKeyframes();
        var z=stack.zKeyframes();
        int n=x.size();
        if (n==0) return null;
        if (n!=y.size() || n!=z.size()) throw new IllegalStateException("Lily XYZ mismatch");
        float[] data=new float[n*4];
        double t=0;
        for (int i=0;i<n;i++) {
            t+=x.get(i).length();
            data[i*4]=(float)t;
            data[i*4+1]=(float)x.get(i).endValue().get();
            data[i*4+2]=(float)y.get(i).endValue().get();
            data[i*4+3]=(float)z.get(i).endValue().get();
            if (base%STRIDE==0) for (int j=0;j<3;j++) data[i*4+1+j]+=rest[base+j];
        }
        return new Curve(base,data);
    }

    private Take take(GeoModel<LilyFigure> model, LilyFigure e, int clip) {
        if (cache[clip]!=null) return cache[clip];
        Animation a=model.getAnimation(e,"animation.lily."+NAMES[clip]);
        return cache[clip]=bake(a,ids,rest);
    }

    static Take bake(Animation a, Map<String,Integer> ids, float[] rest) {
        Curve[] out=new Curve[a.boneAnimations().length*3];
        int n=0;
        for (var track:a.boneAnimations()) {
            int index=ids.get(track.boneName())*STRIDE;
            if ((out[n]=curve(rest,index,track.rotationKeyFrames()))!=null) n++;
            if ((out[n]=curve(rest,index+3,track.positionKeyFrames()))!=null) n++;
            if ((out[n]=curve(rest,index+6,track.scaleKeyFrames()))!=null) n++;
        }
        return new Take(Arrays.copyOf(out,n));
    }

    private void bind(GeoBone b) {
        ids.put(b.getName(),ids.size());
        for (var child:b.getChildBones()) bind(child);
    }

    private void setup(GeoModel<LilyFigure> model, GeoBone base) {
        ids.clear();
        Arrays.fill(cache,null);
        bind(base);
        seat = new LilySeat(ids, STRIDE);
        parts=new GeoBone[ids.size()];
        rest=new float[parts.length*STRIDE];
        current=rest.clone();
        upper=rest.clone();
        previousUpper=rest.clone();
        idleBase=null;
        ids.forEach((name,i)->{
            GeoBone b=parts[i]=model.getBone(name).orElseThrow();
            var r=b.getInitialSnapshot();
            int j=i*STRIDE;
            rest[j]=r.getRotX(); rest[j+1]=r.getRotY(); rest[j+2]=r.getRotZ();
            rest[j+6]=rest[j+7]=rest[j+8]=1;
        });
        pelvis=ids.get("Body")*STRIDE;
        head=ids.get("Head")*STRIDE;
        torso=ids.get("Chest")*STRIDE;
        irisL=ids.get("IrisL")*STRIDE;
        irisR=ids.get("IrisR")*STRIDE;
        rigToken=new Object();
        root=base;
    }

    private static float ease(float x) {
        x=Math.max(0,Math.min(1,x));
        return x*x*(3-2*x);
    }

    private void single(GeoModel<LilyFigure> model, LilyFigure e, int id, float t, float[] target) {
        System.arraycopy(rest,0,target,0,rest.length);
        if (LOOP[id]) t%=SECONDS[id];
        take(model,e,id).sample(target,t*20,1);
    }

    // Only arm joints are replaced. Chest, head and jewel act relative to the moving torso.
    private void layer(GeoModel<LilyFigure> model, LilyFigure e, int id, float time,
                       float len, float[] target, int previousId, boolean leaving) {
        boolean entering = previousId<0;
        len = Math.min(len,SECONDS[id]);
        if (time>=len) return;
        if (idleBase==null) {
            idleBase=rest.clone();
            take(model,e,IDLE).sample(idleBase,0,1);
        }
        // Keep the guard across repeated strikes and hand it back to the moving pose afterwards.
        float pass = entering ? 1 : ease(time/.085f);
        if (pass < 1) {
            // A previous guard may not key the crouch hair channel. Never inherit
            // unkeyed values from a different figure sharing this renderer.
            System.arraycopy(idleBase,0,previousUpper,0,rest.length);
            take(model,e,previousId).sample(previousUpper,20*SECONDS[previousId],1);
        }
        float w=Math.min(entering ? ease(time/.112f) : 1,
                         leaving ? ease((len-time)/.122f) : 1);
        if (w<=0) return;
        Take take=take(model,e,id);
        take.sample(upper,20*time,1);
        for (var c:take.data) {
            int b=c.offset;
            String name=parts[b/STRIDE].getName();
            // The head tendrils follow the torso relative to idle. Leg strands
            // must stay in phase with the gait or crouch underneath the cast.
            if (name.startsWith("BlightLeg")) continue;
            boolean joint=name.startsWith("Arm")||name.startsWith("Hand")||name.startsWith("Elbow");
            for (int j=b;j<b+3;j++) {
                float goal = pass==1 ? upper[j] : previousUpper[j]+pass*(upper[j]-previousUpper[j]);
                target[j]+=w*(goal-(joint?target[j]:idleBase[j]));
            }
        }
    }

    void apply(GeoModel<LilyFigure> model, LilyFigure e, float partial) {
        GeoBone base=model.getBone("Root").orElseThrow();
        if (root!=base) setup(model,base);
        LilyMotion m=LilyMotion.of(e);
        m.sample(e,partial);
        single(model,e,m.clip,m.time,current);
        // The live yaw already includes the turn. Keep its steps and relative shoulders.
        if (m.turning) current[pelvis+1]=rest[pelvis+1];
        // Replace just the ground gait, leaving the cast/prayer and gaze layers above it.
        float riding = m.riding(e, partial);
        if (riding > 0) seat.apply(current, riding, m.ride.phase(partial),
                e.move() == dev.purifiedundead.lilyupdate.LilyMove.RUN);
        if (m.overlay>=0)
            layer(model,e,m.overlay,m.upperTime,SECONDS[m.overlay],current,m.previousOverlay,true);
        if (m.blinking) {
            for (Curve c:take(model,e,BLINK).data)
                if (!parts[c.offset/STRIDE].getName().startsWith("Blight"))
                    c.write(current,20*m.blinkTime,1);
        }
        current[irisL+3]+=m.eyeX;
        current[irisR+3]+=m.eyeX;
        current[head]+=(float)Math.toRadians(m.lookPitch);
        current[head+1]+=(float)Math.toRadians(m.lookYaw);
        current[torso+1]+=(float)Math.toRadians(m.chestYaw);
        current[pelvis]+=(float)Math.toRadians(m.inclination);
        current[pelvis+2]+=(float)Math.toRadians(m.bank);
        m.blend(rigToken,current,e.tickCount+(double)partial,riding > 0);
        present(m,m.clip,m.time,m.yaw(e,partial));
    }

    private void present(LilyMotion e, int id, float seconds, float yaw) {
        e.active=id;
        float phase=seconds/SECONDS[id];
        e.phase=phase;
        e.localY=current[4]*.038125f;
        e.flash = id==OUT ? ease((phase-.787f)/.125f) :
                  NAMES[id].startsWith("teleport_") ? 1-ease(phase/.255f) : 0;
        e.vanish = id==OUT && phase>.923f;
        for (int i=0,j=0;i<parts.length;i++,j+=STRIDE) {
            GeoBone b=parts[i];
            b.setRotX(current[j]); b.setRotY(current[j+1]); b.setRotZ(current[j+2]);
            b.setPosX(current[j+3]); b.setPosY(current[j+4]); b.setPosZ(current[j+5]);
            // An interrupted blink can overshoot its additive transition and mirror
            // the eye. Preserve the authored closed-eye minimum on all three rigs.
            b.setScaleX(Math.max(.001f,current[j+6]));
            b.setScaleY(Math.max(.001f,current[j+7]));
            b.setScaleZ(Math.max(.001f,current[j+8]));
        }
        root.setRotY(root.getRotY()-(float)Math.toRadians(yaw));
        root.setHidden(e.vanish);
        root.setChildrenHidden(e.vanish);
    }
}
