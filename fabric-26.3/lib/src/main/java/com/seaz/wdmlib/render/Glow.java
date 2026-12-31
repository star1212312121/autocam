package com.seaz.wdmlib.render;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.seaz.wdmlib.WdmLib;
import java.util.List;
import java.util.function.Function;
import net.fabricmc.loader.api.FabricLoader;
import net.irisshaders.iris.api.v0.IrisApi;
import net.irisshaders.iris.api.v0.IrisProgram;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.oit.OitPipelineSet;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Util;

/**
 * Pictures that shine by themselves. Most are added to what is behind them: flames, sparks, halos. Shades lie over it like
 * colored glass: dark smoke, ink. Seen from both sides, hidden by blocks in front, and they hide nothing themselves.
 * All take the vertices of an entity.
 */
public final class Glow {

    private static final Identifier SHADER = Identifier.fromNamespaceAndPath(WdmLib.MOD_ID, "core/glow");
    private static final Identifier FLAT_SHADER = Identifier.fromNamespaceAndPath(WdmLib.MOD_ID, "core/shade");
    private static final Kind FOGGY = new Kind("glow", true, true, true);
    private static final Kind CLEAR = new Kind("glow_without_fog", true, false, true);
    private static final Kind ON_TOP = new Kind("glow_on_top", true, false, false);
    private static final Kind SHADE = new Kind("shade", false, true, true);
    private static final Kind CLEAR_SHADE = new Kind("shade_without_fog", false, false, true);
    private static final Kind SHADE_ON_TOP = new Kind("shade_on_top", false, false, false);
    private static final List<Kind> KINDS = List.of(FOGGY, CLEAR, ON_TOP, SHADE, CLEAR_SHADE, SHADE_ON_TOP);

    private static final class Kind {

        private final RenderPipeline pipeline;
        private final Function<Identifier, RenderType> types;
        private final boolean added;

        Kind(String name, boolean added, boolean fog, boolean hiddenByOthers) {
            this.added = added;
            DepthStencilState depth = new DepthStencilState(
                    hiddenByOthers ? CompareOp.GREATER_THAN_OR_EQUAL : CompareOp.ALWAYS_PASS, false);
            pipeline = RenderPipelines.register(builder(added, fog, depth)
                    .withLocation(Identifier.fromNamespaceAndPath(WdmLib.MOD_ID, "pipeline/" + name))
                    .withColorTargetState(new ColorTargetState(added ? BlendFunction.LIGHTNING : BlendFunction.TRANSLUCENT))
                    .build());
            OitPipelineSet sortedByPixel = RenderPipelines.register(OitPipelineSet
                    .builder("wdmlib_" + name, oitBuilder(added, fog, depth)).build());
            types = Util.memoize(texture -> RenderType.create("wdmlib_" + name, RenderSetup.builder(pipeline)
                    .setOitPipelines(sortedByPixel)
                    .withTexture("Sampler0", texture)
                    .createRenderSetup()));
        }

        private static RenderPipeline.Builder builder(boolean added, boolean fog, DepthStencilState depth) {
            RenderPipeline.Builder builder = RenderPipeline
                    .builder(RenderPipelines.ENTITY_NO_LIGHTMAP_SNIPPET, RenderPipelines.EYES_SNIPPET)
                    .withFragmentShader(SHADER)
                    .withDepthStencilState(depth)
                    .withCull(false);

            if (!added) {
                // without the light of an entity: only so does Iris find a program that keeps the colors
                builder.withVertexShader(FLAT_SHADER)
                        .withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
                        .withShaderDefine("SHADE");
            }

            return fog ? builder : builder.withShaderDefine("NO_FOG");
        }

        private static RenderPipeline.Builder oitBuilder(boolean added, boolean fog, DepthStencilState depth) {
            RenderPipeline.Builder builder = builder(added, fog, depth);
            return added ? builder.withShaderDefine("OIT_ADDITIVE") : builder;
        }
    }

    private Glow() {
    }

    /** Before the game loads its shaders. */
    public static void register() {
        if (FabricLoader.getInstance().isModLoaded("iris")) {
            ShaderPacks.tell();
        }
    }

    public static RenderType of(Identifier texture) {
        return FOGGY.types.apply(texture);
    }

    /** For light so strong that it is seen from afar, such as fireworks. */
    public static RenderType withoutFog(Identifier texture) {
        return CLEAR.types.apply(texture);
    }

    /** Not hidden by anything: for a light inside the own hand. */
    public static RenderType onTop(Identifier texture) {
        return ON_TOP.types.apply(texture);
    }

    /** Lies over what is behind it, as strong as its alpha. */
    public static RenderType shade(Identifier texture) {
        return SHADE.types.apply(texture);
    }

    public static RenderType shadeWithoutFog(Identifier texture) {
        return CLEAR_SHADE.types.apply(texture);
    }

    public static RenderType shadeOnTop(Identifier texture) {
        return SHADE_ON_TOP.types.apply(texture);
    }

    /** Hands over vertices that are already moved with the pose. Look after them no more: they are drawn later. */
    public static void draw(OrderedSubmitNodeCollector collector, RenderType type, VertexConsumer vertices) {
        if (vertices.size() > 0) {
            collector.submitCustomGeometry(new PoseStack(), type, (pose, to) -> vertices.replay(to));
        }
    }

    /** Only loaded with Iris present. */
    private static final class ShaderPacks {

        /** Iris adds everything of the emissive program to what is behind it, so ink would not be seen there. */
        static void tell() {
            for (Kind kind : KINDS) {
                IrisApi.getInstance().assignPipeline(kind.pipeline,
                        kind.added ? IrisProgram.EMISSIVE_ENTITIES : IrisProgram.TEXTURED);
            }
        }
    }
}
