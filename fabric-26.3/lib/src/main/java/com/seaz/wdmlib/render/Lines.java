package com.seaz.wdmlib.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.LayeringTransform;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.phys.AABB;

/** Boxes of lines, for the render type LINES. */
public final class Lines {

    private static final RenderType FAINT = RenderType.create("wdmlib_faint_lines",
            RenderSetup.builder(RenderPipelines.LINES_TRANSLUCENT_NO_DEPTH_WRITE)
                    .setOitPipelines(RenderPipelines.OIT_LINES_TRANSLUCENT)
                    .setLayeringTransform(LayeringTransform.VIEW_OFFSET_Z_LAYERING)
                    .createRenderSetup());

    private Lines() {
    }

    /** The lines of 26.3 are always solid, those of 1.20.1 could be faint. */
    static RenderType typeFor(RenderType asked, VertexConsumer vertices) {
        return asked == RenderTypes.LINES && vertices.isFaint() ? FAINT : asked;
    }

    public static void box(PoseStack pose, VertexConsumer to, AABB box, float red, float green, float blue, float alpha) {
        box(pose, to, box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ, red, green, blue, alpha);
    }

    public static void box(PoseStack pose, VertexConsumer to, double x0, double y0, double z0,
                           double x1, double y1, double z1, float red, float green, float blue, float alpha) {
        int color = (int) (alpha * 255.0F) << 24 | (int) (red * 255.0F) << 16 | (int) (green * 255.0F) << 8
                | (int) (blue * 255.0F);

        for (double y : new double[] {y0, y1}) {
            line(pose, to, x0, y, z0, x1, y, z0, color);
            line(pose, to, x0, y, z1, x1, y, z1, color);
            line(pose, to, x0, y, z0, x0, y, z1, color);
            line(pose, to, x1, y, z0, x1, y, z1, color);
        }

        for (double x : new double[] {x0, x1}) {
            line(pose, to, x, y0, z0, x, y1, z0, color);
            line(pose, to, x, y0, z1, x, y1, z1, color);
        }
    }

    public static void line(PoseStack pose, VertexConsumer to, double x0, double y0, double z0,
                            double x1, double y1, double z1, int color) {
        double length = Math.sqrt((x1 - x0) * (x1 - x0) + (y1 - y0) * (y1 - y0) + (z1 - z0) * (z1 - z0));

        if (length == 0.0) {
            return;
        }

        float alongX = (float) ((x1 - x0) / length);
        float alongY = (float) ((y1 - y0) / length);
        float alongZ = (float) ((z1 - z0) / length);
        PoseStack.Pose last = pose.last();
        to.vertex(last.pose(), (float) x0, (float) y0, (float) z0).color(color)
                .normal(last.normal(), alongX, alongY, alongZ).endVertex();
        to.vertex(last.pose(), (float) x1, (float) y1, (float) z1).color(color)
                .normal(last.normal(), alongX, alongY, alongZ).endVertex();
    }
}
