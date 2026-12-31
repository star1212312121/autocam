package com.seaz.wdmlib.gui;

import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.GpuFormat;
import java.util.function.Consumer;
import net.minecraft.client.renderer.texture.AbstractTexture;

/** A texture that interface code draws, again and again if it likes. Its first row is the lowest one of the picture. */
public final class DrawnTexture extends AbstractTexture {

    private final TextureTarget target;

    public DrawnTexture(String name, int width, int height) {
        target = new TextureTarget(name, width, height, GpuFormat.RGBA8_UNORM, GpuFormat.D32_FLOAT);
        texture = target.getColorTexture();
        textureView = target.getColorTextureView();
        sampler = RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST);
    }

    public int width() {
        return target.width;
    }

    public int height() {
        return target.height;
    }

    /** Render thread only, and not while the world is drawn. */
    public void draw(int background, Consumer<GuiGraphics> drawing) {
        GuiPicture.draw(target, background, drawing);
    }

    @Override
    public void close() {
        target.destroyBuffers();
    }
}
