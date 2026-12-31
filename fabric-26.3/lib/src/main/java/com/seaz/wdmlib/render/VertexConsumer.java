package com.seaz.wdmlib.render;

import java.util.Arrays;
import net.minecraft.client.Minecraft;
import org.joml.Matrix3f;
import org.joml.Matrix3x2fc;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Takes vertices the way 1.20.1 code writes them and keeps them, because 26.3 asks for them later.
 * One vertex is vertex(...).color(...).uv(...) and so on, then endVertex().
 */
public class VertexConsumer {

    private static final int FLOATS = 8;
    private static final int INTS = 3;
    private static final int FIRST_CAPACITY = 64;

    private final Vector3f moved = new Vector3f();

    private float[] floats = new float[FIRST_CAPACITY * FLOATS];
    private int[] ints = new int[FIRST_CAPACITY * INTS];
    private int count;

    public VertexConsumer vertex(double x, double y, double z) {
        int at = count * FLOATS;

        if (at + FLOATS > floats.length) {
            floats = Arrays.copyOf(floats, floats.length * 2);
            ints = Arrays.copyOf(ints, ints.length * 2);
        }

        floats[at] = (float) x;
        floats[at + 1] = (float) y;
        floats[at + 2] = (float) z;
        floats[at + 3] = 0.0F;
        floats[at + 4] = 0.0F;
        floats[at + 5] = 0.0F;
        floats[at + 6] = 1.0F;
        floats[at + 7] = 0.0F;
        ints[count * INTS] = -1;
        ints[count * INTS + 1] = 0;
        ints[count * INTS + 2] = 0;
        return this;
    }

    /** A whole vertex in one call; no endVertex() after it. */
    public void vertex(float x, float y, float z, float red, float green, float blue, float alpha, float u, float v,
                       int overlay, int light, float normalX, float normalY, float normalZ) {
        vertex(x, y, z);
        color(red, green, blue, alpha);
        uv(u, v);
        overlayCoords(overlay);
        uv2(light);
        normal(normalX, normalY, normalZ);
        endVertex();
    }

    public VertexConsumer vertex(Matrix4f matrix, float x, float y, float z) {
        matrix.transformPosition(x, y, z, moved);
        return vertex(moved.x, moved.y, moved.z);
    }

    public VertexConsumer color(int argb) {
        ints[count * INTS] = argb;
        return this;
    }

    public VertexConsumer color(int red, int green, int blue, int alpha) {
        return color((alpha & 255) << 24 | (red & 255) << 16 | (green & 255) << 8 | blue & 255);
    }

    public VertexConsumer color(float red, float green, float blue, float alpha) {
        return color((int) (red * 255.0F), (int) (green * 255.0F), (int) (blue * 255.0F), (int) (alpha * 255.0F));
    }

    public VertexConsumer uv(float u, float v) {
        floats[count * FLOATS + 3] = u;
        floats[count * FLOATS + 4] = v;
        return this;
    }

    public VertexConsumer overlayCoords(int packed) {
        ints[count * INTS + 1] = packed;
        return this;
    }

    public VertexConsumer overlayCoords(int u, int v) {
        return overlayCoords(u & 0xFFFF | v << 16);
    }

    public VertexConsumer uv2(int packed) {
        ints[count * INTS + 2] = packed;
        return this;
    }

    public VertexConsumer uv2(int u, int v) {
        return uv2(u & 0xFFFF | v << 16);
    }

    public VertexConsumer normal(float x, float y, float z) {
        floats[count * FLOATS + 5] = x;
        floats[count * FLOATS + 6] = y;
        floats[count * FLOATS + 7] = z;
        return this;
    }

    public VertexConsumer normal(Matrix3f matrix, float x, float y, float z) {
        matrix.transform(x, y, z, moved);
        return normal(moved.x, moved.y, moved.z);
    }

    public void endVertex() {
        count++;
    }

    public int size() {
        return count;
    }

    /** Something in it lets what is behind shine through. */
    boolean isFaint() {
        for (int i = 0; i < count; i++) {
            if (argb(i) >>> 24 != 255) {
                return true;
            }
        }

        return false;
    }

    public float x(int vertex) {
        return floats[vertex * FLOATS];
    }

    public float y(int vertex) {
        return floats[vertex * FLOATS + 1];
    }

    public float z(int vertex) {
        return floats[vertex * FLOATS + 2];
    }

    public float u(int vertex) {
        return floats[vertex * FLOATS + 3];
    }

    public float v(int vertex) {
        return floats[vertex * FLOATS + 4];
    }

    /** As ARGB. */
    public int argb(int vertex) {
        return ints[vertex * INTS];
    }

    public int light(int vertex) {
        return ints[vertex * INTS + 2];
    }

    /** For the flat formats of the GUI: position, color and maybe a texture. */
    public void replayFlat(com.mojang.blaze3d.vertex.VertexConsumer to, boolean textured) {
        for (int i = 0; i < count; i++) {
            int at = i * FLOATS;
            to.addVertex(floats[at], floats[at + 1], 0.0F);

            if (textured) {
                to.setUv(floats[at + 3], floats[at + 4]);
            }

            to.setColor(ints[i * INTS]);
        }
    }

    /** Colored corners on the screen, moved by a pose. */
    public void replayFlat(com.mojang.blaze3d.vertex.VertexConsumer to, Matrix3x2fc pose) {
        for (int i = 0; i < count; i++) {
            int at = i * FLOATS;
            to.addVertexWith2DPose(pose, floats[at], floats[at + 1]).setColor(ints[i * INTS]);
        }
    }

    /** For things in the world; a format ignores the values it does not have. */
    public void replay(com.mojang.blaze3d.vertex.VertexConsumer to) {
        float lineWidth = Minecraft.getInstance().gameRenderer.gameRenderState().windowRenderState.appropriateLineWidth;

        for (int i = 0; i < count; i++) {
            int at = i * FLOATS;
            to.addVertex(floats[at], floats[at + 1], floats[at + 2], ints[i * INTS], floats[at + 3], floats[at + 4],
                    ints[i * INTS + 1], ints[i * INTS + 2], floats[at + 5], floats[at + 6], floats[at + 7]);
            to.setLineWidth(lineWidth);
        }
    }
}
