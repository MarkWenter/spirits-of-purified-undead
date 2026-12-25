package dev.purifiedundead.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import dev.purifiedundead.entity.FerinEntity;
import dev.purifiedundead.entity.FerinSlashMesh;

import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

import org.joml.Matrix4f;

/** Shared 3D blade path with separate colours and a client-only wake for Lily. */
public final class FerinRenderer extends EntityRenderer<FerinEntity> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation("purified_undead", "textures/entity/ferin_slash_dynamic.png");

    // Capture once per tracked visual. Weak keys retire with the client entity.
    private final java.util.Map<FerinEntity, net.minecraft.world.phys.Vec3> offsets =
            new java.util.WeakHashMap<>();

    private net.minecraft.world.phys.Vec3 launchOffset(FerinEntity entity, double age, float partial) {
        if (entity.lilyAssist() || age > 7) return net.minecraft.world.phys.Vec3.ZERO;
        return offsets.computeIfAbsent(entity, key -> {
            var owner = key.getOwnerUuid().map(key.level()::getPlayerByUUID).orElse(null);
            var light = owner == null ? null : ContractWispClient.findFor(owner);
            if (light == null || light.isRemoved() || age > 3) return net.minecraft.world.phys.Vec3.ZERO;
            var offset = light.getPosition(partial).subtract(key.releasePosition());
            return offset.lengthSqr() <= 64 ? offset : net.minecraft.world.phys.Vec3.ZERO;
        });
    }

    private final LilyFeatherWake feathers = new LilyFeatherWake();
    private final EntityRendererProvider.Context context;
    private dev.purifiedundead.client.echo.MaidEchoRenderer echoes;

    private boolean echoLinkageFailed;
    private static final ResourceLocation RIPTIDE =
            ResourceLocation.fromNamespaceAndPath("minecraft", "textures/entity/trident_riptide.png");
    private final net.minecraft.client.model.geom.ModelPart water;

    /** Two spinning shells around the travel axis, independent of the slash mesh rotation. */
    private void drawRiptide(PoseStack stack, MultiBufferSource buffers,
            net.minecraft.world.phys.Vec3 direction, double age, double left) {
        if (age < 0 || left <= 0) return;
        var out = buffers.getBuffer(RenderType.entityCutoutNoCull(RIPTIDE));
        float size = (float) Math.min(1, Math.min((age + .5) / 2, left / 2));
        stack.pushPose();
        try {
            stack.mulPose(new org.joml.Quaternionf().rotationTo(0, 1, 0,
                    (float) direction.x, (float) direction.y, (float) direction.z));
            for (int i = 0; i < 2; ++i) {
                stack.pushPose();
                stack.mulPose(com.mojang.math.Axis.YP.rotationDegrees((float) (-age * (43 + i * 9))));
                float radius = (.84F + i * .35F) * size;
                stack.translate(0, -.24 + i * .44, 0);
                stack.scale(radius, radius * 1.16F, radius);
                water.render(stack, out, 15728880, OverlayTexture.NO_OVERLAY);
                stack.popPose();
            }
        } finally {
            stack.popPose();
        }
    }

    public FerinRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.context = context;
        water = context.bakeLayer(net.minecraft.client.model.geom.ModelLayers.PLAYER_SPIN_ATTACK)
                .getChild("box");
        shadowRadius = 0.0F;
    }

    @Override
    public void render(
            FerinEntity entity,
            float yaw,
            float partialTick,
            PoseStack poses,
            MultiBufferSource buffers,
            int packedLight) {
        double age = entity.level().getGameTime() - entity.getStageStartedAt() + partialTick;
        if (age < 0 || entity.getStage() < 1 || entity.getStage() > 5) return;
        boolean lily = entity.lilyAssist();
        int frame = FerinSlashEffects.frame(age, lily);
        var direction = entity.flightDirection();
        var basis = dev.purifiedundead.combat.FerinFlightMotion.basis(entity.visualHeading(partialTick));
        double x = net.minecraft.util.Mth.lerp(partialTick, entity.xOld, entity.getX());
        double y = net.minecraft.util.Mth.lerp(partialTick, entity.yOld, entity.getY());
        double z = net.minecraft.util.Mth.lerp(partialTick, entity.zOld, entity.getZ());
        boolean flight = entity.flightLifetime() > 0;
        var offset = flight ? launchOffset(entity, age, partialTick) : net.minecraft.world.phys.Vec3.ZERO;
        boolean authoredCut = false;
        if (flight && !lily && age < dev.purifiedundead.combat.FerinBladeTrajectory.sweepEnd(entity.getStage()) + 2
                && !echoLinkageFailed && !entity.echoAppearance().isEmpty() && dev.purifiedundead.content.ModItems.KNIGHT_NOCTURNE != null
                && dev.purifiedundead.config.PurifiedUndeadConfig.SHOW_ECHO.get()) {
            var origin = entity.releasePosition().add(offset);
            poses.pushPose();
            try {
                poses.translate(origin.x - x, origin.y - y, origin.z - z);
                if (echoes == null) echoes = new dev.purifiedundead.client.echo.MaidEchoRenderer(context);
                authoredCut = echoes.render(entity, age, partialTick, origin, poses, buffers);
            } catch (LinkageError ex) {
                // A mismatched optional maid API must not stop the ordinary slash renderer.
                echoLinkageFailed = true;
                echoes = null;
                com.mojang.logging.LogUtils.getLogger().warn("Maid apparition API unavailable until renderer reload", ex);
            } finally {
                poses.popPose();
            }
        }
        if (flight && entity.riptide()) {
            var center = entity.predictedFlightPosition(partialTick);
            poses.pushPose();
            poses.translate(center.x - x, center.y - y, center.z - z);
            drawRiptide(poses, buffers, basis.forward(), age, entity.flightLifetime() - age);
            poses.popPose();
        }
        double flightAge = Math.min(entity.flightAge() + 2 + partialTick, age);
        boolean detailed = entity.distanceToSqr(net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()) < 32 * 32
                && net.minecraft.client.Minecraft.getInstance().options.particles().get()
                        != net.minecraft.client.ParticleStatus.MINIMAL;
        if (flight && lily && detailed)
            feathers.render(entity, poses, buffers, flightAge, partialTick, x, y, z);
        VertexConsumer vertices = buffers.getBuffer(RenderType.entityTranslucentEmissive(TEXTURE));
        if (flight
                && age >= 0
                && age
                        < dev.purifiedundead.combat.FerinBladeTrajectory.sweepEnd(entity.getStage())
                                + 2) {
            var origin = entity.releasePosition().add(offset);
            poses.pushPose();
            try {
                poses.translate(origin.x - x, origin.y - y, origin.z - z);
                draw(
                        vertices,
                        poses.last().pose(),
                        switch (authoredCut ? entity.getStage() : 0) {
                            case 3 -> FerinSlashMesh.overheadLaunch(age);
                            case 4 -> FerinSlashMesh.spinLaunch(age);
                            case 5 -> FerinSlashMesh.flipLaunch(age);
                            default -> FerinSlashMesh.launch(entity.getStage(), age);
                        },
                        dev.purifiedundead.combat.FerinFlightMotion.basis(
                                entity.releaseDirection()),
                        true,
                        frame,
                        // A brief pink after-image behind the moving edge.
                        (float)FerinSlashMesh.smoothPhase(age,
                                dev.purifiedundead.combat.FerinBladeTrajectory.sweepEnd(entity.getStage()) - 1,
                                dev.purifiedundead.combat.FerinBladeTrajectory.sweepEnd(entity.getStage()) + 1));
            } finally {
                poses.popPose();
            }
        }
        poses.pushPose();
        try {
            if (flight) {
                var predicted = entity.predictedFlightPosition(partialTick);
                double distance = predicted.distanceTo(entity.releasePosition());
                double blend = 1 - Math.min(1, Math.max(distance / 5, age / 6));
                predicted = predicted.add(offset.scale(Math.max(0, blend)));
                // Change heading around the forward cutting tip. Its position is
                // independent of the instantaneous rotation of the blade plane.
                double reach = dev.purifiedundead.combat.FerinBladeTrajectory.reach(entity.getStage());
                var pivotOffset = direction.subtract(basis.forward()).scale(reach);
                predicted = predicted.add(pivotOffset);
                poses.translate(predicted.x - x, predicted.y - y, predicted.z - z);
                if (entity.getStage() >= 4) {
                    // Spin within the sweep plane: the silhouette and forward reach stay fixed.
                    var axis = entity.getStage() == 5 ? basis.side()
                            : basis.side().scale(Math.sin(Math.toRadians(20)))
                                    .add(basis.vertical().scale(Math.cos(Math.toRadians(20))));
                    poses.mulPose(new org.joml.Quaternionf().rotationAxis(
                            (float)(age * (entity.getStage() == 5 ? .40 : -.48)),
                            (float)axis.x, (float)axis.y, (float)axis.z));
                }
            }
            if (flight && detailed) {
                draw(
                        vertices,
                        poses.last().pose(),
                        FerinSlashEffects.trail(
                                entity.getStage(), flightAge, entity.flightLifetime()),
                        basis,
                        true, frame, 0);
            }
            if (flight && detailed && flightAge > 0 && flightAge < entity.flightLifetime() + 1) {
                draw(vertices, poses.last().pose(),
                        FerinCrystalModel.sample(entity.getStage(), flightAge, entity.flightLifetime()),
                        basis, true, frame, 0);
            }
            draw(
                    vertices,
                    poses.last().pose(),
                    flight
                            ? FerinSlashMesh.flight(
                                    entity.getStage(), flightAge, entity.flightLifetime())
                            : FerinSlashMesh.sample(entity.getStage(), age),
                    basis,
                    flight, frame,
                    flight ? (float) FerinSlashMesh.smoothPhase(flightAge, entity.flightLifetime() - 2, entity.flightLifetime() + 1) : 0);
        } finally {
            poses.popPose();
        }
    }

    private static void draw(
            VertexConsumer vertices,
            Matrix4f matrix,
            java.util.List<FerinSlashMesh.Quad> mesh,
            dev.purifiedundead.combat.FerinFlightMotion.Basis basis,
            boolean flight,
            int frame, float cooling) {
        for (var quad : mesh) {
            vertex(vertices, matrix, quad.a(), basis, flight, frame, cooling);
            vertex(vertices, matrix, quad.b(), basis, flight, frame, cooling);
            vertex(vertices, matrix, quad.c(), basis, flight, frame, cooling);
            vertex(vertices, matrix, quad.d(), basis, flight, frame, cooling);
        }
    }

    private static void vertex(
            VertexConsumer out,
            Matrix4f matrix,
            FerinSlashMesh.Vertex v,
            dev.purifiedundead.combat.FerinFlightMotion.Basis basis,
            boolean flight,
            int frame, float cooling) {
        boolean lily = frame >= FerinSlashEffects.FRAMES;
        // Tint both the bevel and faceted shards. The two textured faces
        // already have their own palettes and take only the cooling tint.
        int r = v.red(), g = v.green(), b = v.blue();
        if (lily) {
            if (!v.texturedFace()) {
                int light = (r + g + b) / 3;
                r = 115 + light / 2;
                g = 146 + light / 3;
                b = 255;
            }
            r -= (int)(45 * cooling);
            g -= (int)(18 * cooling);
        } else {
            g -= (int)(g * .63f * cooling);
            b -= (int)(b * .58f * cooling);
        }
        double up = v.up() - (flight ? 1.05 : 0);
        double x =
                basis.side().x * v.right()
                        + basis.vertical().x * up
                        + basis.forward().x * v.forward();
        double y =
                basis.side().y * v.right()
                        + basis.vertical().y * up
                        + basis.forward().y * v.forward();
        double z =
                basis.side().z * v.right()
                        + basis.vertical().z * up
                        + basis.forward().z * v.forward();
        out.vertex(matrix, (float) x, (float) y, (float) z)
                .color(r, g, b, v.alpha())
                .uv(v.texU(), FerinSlashEffects.atlasV(v.texV(), frame))
                .overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(15728880)
                .normal(0, 1, 0)
                .endVertex();
    }

    @Override
    public boolean shouldRender(FerinEntity entity, Frustum frustum, double x, double y, double z) {
        if (!entity.shouldRender(x, y, z)) return false;
        if (entity.flightLifetime() > 0
                && entity.level().getGameTime() - entity.getStageStartedAt()
                        < dev.purifiedundead.combat.FerinBladeTrajectory.sweepEnd(entity.getStage())
                                + 2
                && frustum.isVisible(
                        new net.minecraft.world.phys.AABB(
                                        entity.releasePosition(), entity.releasePosition())
                                .inflate(12))) return true;
        return frustum.isVisible(
                entity.getBoundingBox()
                        .minmax(
                                new net.minecraft.world.phys.AABB(
                                        entity.predictedFlightPosition(0),
                                        entity.predictedFlightPosition(1)))
                        .inflate(26));
    }

    @Override
    public ResourceLocation getTextureLocation(FerinEntity entity) {
        return TEXTURE;
    }
}
