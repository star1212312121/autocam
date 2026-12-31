package com.seaz.wdmlib.gui;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.GpuFormat;
import java.util.Collections;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.state.WindowRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.util.ARGB;
import org.joml.Vector4f;

/** Draws interface elements into a picture instead of the window. One unit is one pixel. */
public final class GuiPicture {

    private static final double NOTHING_DRAWN_YET = 0.0;

    /** Where the interface goes while a picture is made; null is the window. */
    private static RenderTarget target;

    private GuiPicture() {
    }

    /** Used by the mixin of the interface renderer. */
    public static RenderTarget targetOr(RenderTarget window) {
        return target == null ? window : target;
    }

    /**
     * Render thread only. The picture arrives a little later, on the render thread, and has to be closed then.
     *
     * @param background what is seen where nothing is drawn
     */
    public static void draw(int width, int height, int background, Consumer<GuiGraphics> drawing,
                            Consumer<NativeImage> whenDone) {
        RenderTarget picture = new TextureTarget("picture", width, height, GpuFormat.RGBA8_UNORM, GpuFormat.D32_FLOAT);
        draw(picture, background, drawing);

        Screenshot.takeScreenshot(picture, image -> {
            picture.destroyBuffers();
            whenDone.accept(image);
        });
    }

    static void draw(RenderTarget picture, int background, Consumer<GuiGraphics> drawing) {
        Minecraft minecraft = Minecraft.getInstance();
        GuiRenderState state = new GuiRenderState();
        GuiGraphics graphics = GuiGraphics.of(new GuiGraphicsExtractor(minecraft, state, 0, 0));
        drawing.accept(graphics);
        graphics.flush();

        Vector4f color = new Vector4f(ARGB.redFloat(background), ARGB.greenFloat(background),
                ARGB.blueFloat(background), ARGB.alphaFloat(background));
        RenderSystem.getDevice().createCommandEncoder().clearColorAndDepthTextures(picture.getColorTexture(), color,
                picture.getDepthTexture(), NOTHING_DRAWN_YET);
        render(minecraft, state, picture);
    }

    /** The interface renderer asks the window for its size, so the window is the picture for a moment. */
    private static void render(Minecraft minecraft, GuiRenderState state, RenderTarget picture) {
        WindowRenderState window = minecraft.gameRenderer.gameRenderState().windowRenderState;
        int width = window.width;
        int height = window.height;
        int guiScale = window.guiScale;
        window.width = picture.width;
        window.height = picture.height;
        window.guiScale = 1;
        target = picture;

        try (GuiRenderer renderer = new GuiRenderer(state, minecraft.gameRenderer.featureRenderDispatcher(),
                Collections.emptyList())) {
            renderer.render();
        } finally {
            target = null;
            window.width = width;
            window.height = height;
            window.guiScale = guiScale;
        }
    }
}
