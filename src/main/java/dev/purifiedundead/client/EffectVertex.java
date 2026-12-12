package dev.purifiedundead.client;

import static org.joml.Math.fma;

import com.mojang.blaze3d.vertex.VertexConsumer;

import org.joml.Matrix4f;

/** Same JOML x/y/z transform with w=1 as vanilla's matrix overload, without a vector per vertex. */
final class EffectVertex {
    private EffectVertex() {}

    static VertexConsumer write(VertexConsumer out, Matrix4f m, float x, float y, float z) {
        return out.vertex(
                fma(m.m00(), x, fma(m.m10(), y, fma(m.m20(), z, m.m30()))),
                fma(m.m01(), x, fma(m.m11(), y, fma(m.m21(), z, m.m31()))),
                fma(m.m02(), x, fma(m.m12(), y, fma(m.m22(), z, m.m32()))));
    }
}
