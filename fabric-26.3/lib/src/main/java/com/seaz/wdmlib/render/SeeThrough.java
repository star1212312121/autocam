package com.seaz.wdmlib.render;

import net.fabricmc.fabric.api.client.rendering.v1.FeatureRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.SubmitRenderPhases;
import net.minecraft.client.renderer.feature.FeatureFrameContext;
import net.minecraft.client.renderer.feature.FeatureRendererType;
import net.minecraft.client.renderer.feature.RenderTypeFeatureRenderer;
import net.minecraft.client.renderer.feature.submit.TranslucentSubmit;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;

import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Matrix4f;

import java.util.List;

/**
 * Pictures seen through walls, together with the texts of that kind. The game draws all of these from far to near
 * by the origin of their pose, and in the order of the calls when it is the same: parts of one label must share it.
 */
public final class SeeThrough extends RenderTypeFeatureRenderer<SeeThrough.Picture> {

    private static final FeatureRendererType<Picture> TYPE = FeatureRendererType.create("wdmlib see-through picture");

    record Picture(Matrix4f pose, RenderType look, VertexConsumer vertices) implements TranslucentSubmit {

        @Override
        public float distanceToCameraSq() {
            return TranslucentSubmit.computeDistanceToCameraSq(pose);
        }

        @Override
        public FeatureRendererType<Picture> featureType() {
            return TYPE;
        }
    }

    private SeeThrough() {
    }

    public static void register() {
        FeatureRendererRegistry.register(TYPE, SeeThrough::new);
    }

    /** The vertices are already moved with the pose; they need a color, a place in the texture and light. */
    public static void picture(PoseStack pose, MultiBufferSource buffers, Identifier texture, VertexConsumer vertices) {
        Picture picture = new Picture(new Matrix4f(pose.last().pose()), RenderTypes.textSeeThrough(texture), vertices);
        buffers.collector().submitCustom(SubmitRenderPhases.SEE_THROUGH_NAME_TAGS, picture);
    }

    @Override
    protected void buildGroup(FeatureFrameContext context, List<Picture> pictures) {
        for (Picture picture : pictures) {
            picture.vertices().replay(getVertexBuilder(picture.look()));
        }
    }
}
