package dev.purifiedundead.client;

import static org.junit.jupiter.api.Assertions.*;

import com.mojang.blaze3d.vertex.VertexConsumer;

import org.joml.Matrix4f;
import org.joml.Vector4f;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.util.Random;

class EffectVertexTest {
    @Test
    void projectedVerticesRetainJomlCoordinates() {
        float[] xyz = new float[3];
        var sink =
                (VertexConsumer)
                        Proxy.newProxyInstance(
                                VertexConsumer.class.getClassLoader(),
                                new Class<?>[] {VertexConsumer.class},
                                (proxy, method, args) -> {
                                    assertEquals(3, args.length);
                                    for (int i = 0; i < 3; i++)
                                        xyz[i] = ((Number) args[i]).floatValue();
                                    return proxy;
                                });
        var rng = new Random(142);
        for (int i = 0; i < 512; i++) {
            var matrix =
                    new Matrix4f()
                            .translate(rng.nextFloat(), rng.nextFloat(), rng.nextFloat())
                            .rotateXYZ(
                                    rng.nextFloat() * 6, rng.nextFloat() * 6, rng.nextFloat() * 6)
                            .scale(2F * rng.nextFloat(), 3F * rng.nextFloat(), rng.nextFloat());
            float x = rng.nextFloat() * 33 - 17,
                    y = rng.nextFloat() * 33 - 17,
                    z = rng.nextFloat() * 33 - 17;
            var expected = new Vector4f(x, y, z, 1).mul(matrix);
            assertSame(sink, EffectVertex.write(sink, matrix, x, y, z));
            assertArrayEquals(new float[] {expected.x, expected.y, expected.z}, xyz);
        }
    }
}
