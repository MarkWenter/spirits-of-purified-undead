package dev.purifiedundead.lilyupdate.client;

import static dev.purifiedundead.lilyupdate.client.LilyClips.*;
import com.google.gson.Gson;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.purifiedundead.lilyupdate.LilyUpdateContent;
import dev.purifiedundead.lilyupdate.LilyFigure;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Vector3f;

/**
 * PixelFX stamps in 3D. One read-only score per resource reload, no particle entities or tick list.
 * All positions use the same clock as the pose, including half-tick verification samples.
 */
final class Featherlight {
    private static final ResourceLocation SCORE = ResourceLocation.fromNamespaceAndPath(
            LilyUpdateContent.ID, "fx/lily/featherlight.json");
    private static final RenderType TYPE = RenderType.eyes(
            ResourceLocation.fromNamespaceAndPath(LilyUpdateContent.ID, "textures/entity/lily/featherlight.png"));
    private static final float UNIT = 1f / 2048; // 64 subpixels per sample, 32 samples per block
    private static final int KICK = LilyPlayer.find("double_jump_kick"), DOUBLE = LilyPlayer.find("double_jump");
    private static final int DASH = LilyPlayer.find("dash"), AIR = LilyPlayer.find("dash_air");
    private static final int OUT = LilyPlayer.find("teleport_out"), IN = LilyPlayer.find("teleport_in");
    private static final int AIR_IN = LilyPlayer.find("teleport_air"), WATER_IN = LilyPlayer.find("teleport_water");
    private final Vector3f right = new Vector3f(), up = new Vector3f(), normal = new Vector3f();
    private final int[][][] score;
    private float fx, fz, flightTime;
    private float partialTick;
    private boolean distant;

    Featherlight(int[][][] score) {
        this.score = score;
    }

    boolean missingScore() { return score.length==0; }

    static int[][][] load() {
        try (var input = Minecraft.getInstance().getResourceManager().openAsReader(SCORE)) {
            int[][][] frames = new Gson().fromJson(input, int[][][].class);
            if (frames.length != 5) throw new IllegalArgumentException("track count");
            for (int[][] track : frames) {
                if (track == null || track.length == 0 || track.length > 120) throw new IllegalArgumentException("duration");
                for (int[] row : track) {
                    if (row.length % 9 != 1 || row.length > 577) throw new IllegalArgumentException("frame width");
                    for (int i=1; i<row.length; i+=9)
                        if (row[i]<0 || row[i]>15 || row[i+1]<0 || row[i+1]>3)
                            throw new IllegalArgumentException("stamp");
                }
            }
            return frames;
        } catch (Exception ex) {
            com.mojang.logging.LogUtils.getLogger().warn("Invalid Lily feather effects, leaving pendant active", ex);
            return new int[0][][];
        }
    }

    void stage(LilyFigure e, float partial) {
        partialTick=partial;
        float yaw=(float)Math.toRadians(LilyMotion.of(e).yaw(e,partial));
        fx=-(float)Math.sin(yaw);
        fz=(float)Math.cos(yaw);
        flightTime=(e.tickCount%1200+partial)*.05f;
    }

    void render(LilyFigure e, PoseStack stack, MultiBufferSource buffers, double distanceSq) {
        if (distanceSq >= 1024 || e.isInvisible()) return;
        distant=distanceSq>256;
        LilyMotion m=LilyMotion.of(e);
        float t=m.phase*SECONDS[m.active];
        if (m.active!=KICK) cue(e,m.active,t,0,stack,buffers);
        // Keep the ring at the second jump even if the body has already dashed away.
        if (m.kickAge>=0 && m.kickAge<1.15f && !warp(m.active)) {
            double dx=m.kickX-(e.xo+(e.getX()-e.xo)*partialTick);
            double dy=m.kickY-(e.yo+(e.getY()-e.yo)*partialTick);
            double dz=m.kickZ-(e.zo+(e.getZ()-e.zo)*partialTick);
            stack.pushPose();
            stack.translate(dx,dy,dz);
            cue(e,KICK,m.kickAge,0,stack,buffers);
            stack.popPose();
        }
    }

    private static float smooth(float u) {
        u=Math.max(0,Math.min(1,u));
        return u*u*(3-2*u);
    }

    private static float wake(int id, float phase) {
        // Strength and length change in place. A stationary hover emits no slipstream.
        return switch (NAMES[id]) {
            case "fly_start" -> .78f*smooth(phase);
            case "fly" -> .78f;
            case "fly_accel" -> .78f+.22f*smooth(phase);
            case "fly_fast" -> 1f;
            case "fly_decel" -> 1f-.22f*smooth(phase);
            case "fly_brake" -> .78f*(1-smooth(phase));
            case "fly_land" -> 1-smooth(phase);
            case "dash_fly" -> smooth(phase);
            default -> 0;
        };
    }

    private static boolean warp(int id) { return id==OUT || id==IN || id==AIR_IN || id==WATER_IN; }

    private void cue(LilyFigure e, int id, float t, float y, PoseStack stack, MultiBufferSource buffers) {
        LilyMotion m=LilyMotion.of(e);
        int track;
        float strength=1;
        if (id==KICK || id==DOUBLE) {
            track=0;
            if (id==DOUBLE) { t-=14f/30; y+=.326f; }
            else t-=.043f;
        } else if (id==AIR || id==DASH) {
            track=1;
            if (id==DASH) { t-=.19f; y+=.16f; }
        } else if (warp(id)) {
            track=id==OUT ? 2 : 3;
            if (track==3) t/=SECONDS[id];
            y=m.localY;
        } else {
            strength=wake(id,m.phase);
            if (strength<=.025f) return;
            track=4;
            t=flightTime;
            y=m.localY;
        }
        if (t<0) return;
        if (score.length==0) return;
        int index=Math.round(60*t);
        // Avoid rounding the final half sample down to darkness just before the cut.
        if (id==OUT && t<SECONDS[OUT] && index>0 && index==score[track].length-1) index--;
        if (track==4) index%=score[track].length;
        if (index>=score[track].length) return;
        int[] row=score[track][index];
        if (row.length<10) return;
        var camera=Minecraft.getInstance().gameRenderer.getMainCamera();
        var cam=camera.rotation();
        var eye=camera.getPosition();
        float eyeX=(float)(eye.x-e.getX());
        float eyeY=(float)(eye.y-e.getY());
        float eyeZ=(float)(eye.z-e.getZ());
        VertexConsumer out=buffers.getBuffer(TYPE);
        for (int i=1; i<row.length; i+=9) {
            int tile=row[i], mode=row[i+1], alpha=Math.round(row[i+8]*strength);
            if (alpha<8 || (distant && (tile==9 || tile==10 || tile==15 || tile==7 || tile==1))) continue;
            float x=row[i+2]*UNIT, z=row[i+4]*UNIT, h=y+row[i+3]*UNIT;
            float width=row[i+5]*UNIT*.5f, height=row[i+6]*UNIT*.5f;
            if (track==4) {
                x*=.65f+.51f*strength;
                if (tile==4) width*=.60f+.47f*strength;
            }
            float a=row[i+7]/8192f;
            if (mode==1) {
                right.set(1,0,0);
                up.set(0,0,-1);
            } else if (mode==2) {
                right.set(fx,0,fz);
                if (right.dot(up.set(1,0,0).rotate(cam))<0) right.negate();
                up.set(0,1,0);
            } else {
                right.set(1,0,0).rotate(cam);
                up.set(0,1,0).rotate(cam);
            }
            float c=(float)Math.cos(a), sn=(float)Math.sin(a);
            float cx=fx*x+fz*z, cz=fz*x-fx*z;
            // Eyes culls back faces. Wind toward the actual observer, also below
            // a horizontal ring or on the opposite side of a dash.
            if (right.cross(up,normal).dot(eyeX-cx,eyeY-h,eyeZ-cz)<0) right.negate();
            if (mode==3) {
                // Push the glint toward the eye along its own sight line. A fixed
                // local Z bias shifts the center to one side as the figure turns.
                float dx=eyeX-cx;
                float dy=eyeY-h;
                float dz=eyeZ-cz;
                float push=Math.min(.6f,.56f/(float)Math.sqrt(dx*dx+dy*dy+dz*dz+.0001f));
                cx+=push*dx; h+=push*dy; cz+=push*dz;
                width*=1-push; height*=1-push;
            }
            float u=(tile&3)*.25f, v=(tile>>2)*.25f;
            for (int j=0;j<4;j++) {
                boolean left=j==0 || j==3, top=j>=2;
                float dx=left ? -width : width, dy=top ? height : -height;
                float r=c*dx+sn*dy, b=c*dy-sn*dx;
                vertex(stack,out,cx+r*right.x+b*up.x,h+r*right.y+b*up.y,cz+r*right.z+b*up.z,
                        u+(left?.001f:.249f),v+(top?.001f:.249f),alpha);
            }
        }
    }

    private static void vertex(PoseStack s, VertexConsumer v, float x, float y, float z,
                               float u, float t, int alpha) {
        v.vertex(s.last().pose(),x,y,z).color(alpha,alpha,alpha,alpha).uv(u,t)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(0xF000F0).normal(s.last().normal(),0,0,1).endVertex();
    }
}
