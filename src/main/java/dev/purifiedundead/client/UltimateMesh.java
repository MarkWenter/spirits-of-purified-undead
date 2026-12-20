package dev.purifiedundead.client;

import org.joml.Matrix4f;

import java.io.DataInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Blockbench vertex data and per-part transforms, read once per effect and renderer. */
record UltimateMesh(int frames, List<Part> parts) {
    record Part(int surface, float[] vertices, int[] corners, Matrix4f[] frames) {}

    private static int bounded(DataInputStream in, int max) throws IOException {
        int n = in.readInt();
        if (n < 1 || n > max) throw new IOException("Invalid ultimate mesh count: " + n);
        return n;
    }

    private static float finite(DataInputStream in) throws IOException {
        float value = in.readFloat();
        if (!Float.isFinite(value)) throw new IOException("Non-finite ultimate geometry");
        return value;
    }

    static UltimateMesh read(DataInputStream in) throws IOException {
        int count = bounded(in, 128), frames = bounded(in, 256);
        List<Part> parts = new ArrayList<>(count);
        int budget = 1500000;
        for (int j = 0; j < count; j++) {
            int surface = in.readUnsignedByte(),
                    verts = bounded(in, 65535),
                    indices = bounded(in, 100000);
            if ((budget -= verts * 5 + indices + frames * 16) < 0 || indices % 3 != 0)
                throw new IOException("Invalid geometry");
            float[] data = new float[verts * 5];
            for (int i = 0; i < data.length; i++) data[i] = finite(in);
            int[] triangles = new int[indices];
            for (int i = 0; i < indices; i++) {
                triangles[i] = in.readUnsignedShort();
                if (triangles[i] >= verts) throw new IOException("Invalid vertex");
            }
            int[] corners = new int[indices / 3 * 4];
            int used = 0;
            for (int i = 0; i < indices; i += 3) {
                corners[used++] = triangles[i];
                corners[used++] = triangles[i + 1];
                corners[used++] = triangles[i + 2];
                if (i + 5 < indices
                        && triangles[i] == triangles[i + 3]
                        && triangles[i + 2] == triangles[i + 4]) {
                    corners[used++] = triangles[i + 5];
                    i += 3;
                } else corners[used++] = triangles[i + 2];
            }
            Matrix4f[] poses = new Matrix4f[frames];
            float[] matrix = new float[16];
            for (int f = 0; f < frames; f++) {
                for (int k = 0; k < 16; k++) matrix[k] = finite(in);
                poses[f] = new Matrix4f().set(matrix);
            }
            parts.add(new Part(surface, data, Arrays.copyOf(corners, used), poses));
        }
        return new UltimateMesh(frames, List.copyOf(parts));
    }
}
