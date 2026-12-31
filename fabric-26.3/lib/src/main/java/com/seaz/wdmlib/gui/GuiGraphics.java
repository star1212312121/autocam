package com.seaz.wdmlib.gui;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.seaz.wdmlib.render.VertexConsumer;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.state.gui.GuiElementRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix3x2f;
import org.joml.Matrix4f;
import org.joml.Vector2f;

/**
 * The drawing calls of 1.20.1 on top of the 26.3 GUI.
 *
 * <p>Later calls cover earlier ones where they overlap, so the z values of old code are not needed and are ignored.
 */
public final class GuiGraphics {

    /** What used to be RenderType.gui(): colored quads. */
    public static final RenderPipeline SHAPES = RenderPipelines.GUI;

    private static final int WHITE = -1;
    private static final int DEFAULT_TEXTURE_SIZE = 256;
    private static final int VISIBLE_ALPHA = 0xFC000000;

    private static int tint = WHITE;

    private final GuiGraphicsExtractor extractor;
    private final PoseStack pose = new PoseStack();
    private final Buffers buffers = new Buffers();

    /** Shapes written by hand that are not handed to the game yet. */
    private VertexConsumer shapes;

    /** Free shapes; the pose is that of the game's own object, the one here was applied to the corners already. */
    private record Shapes(VertexConsumer corners, Matrix3x2f pose, ScreenRectangle scissorArea,
                          ScreenRectangle bounds) implements GuiElementRenderState {

        @Override
        public void buildVertices(com.mojang.blaze3d.vertex.VertexConsumer to) {
            corners.replayFlat(to, pose);
        }

        @Override
        public RenderPipeline pipeline() {
            return SHAPES;
        }

        @Override
        public TextureSetup textureSetup() {
            return TextureSetup.noTexture();
        }
    }

    public final class Buffers {

        public VertexConsumer getBuffer(RenderPipeline kind) {
            if (kind != SHAPES) {
                throw new IllegalArgumentException("only GuiGraphics.SHAPES");
            }

            if (shapes == null) {
                shapes = new VertexConsumer();
            }

            return shapes;
        }

        public void endBatch() {
            flush();
        }
    }

    private GuiGraphics(GuiGraphicsExtractor extractor) {
        this.extractor = extractor;
    }

    public static GuiGraphics of(GuiGraphicsExtractor extractor) {
        return new GuiGraphics(extractor);
    }

    /** The game's own object; shapes drawn before are handed over first. */
    public GuiGraphicsExtractor extractor() {
        flush();
        return extractor;
    }

    public PoseStack pose() {
        return pose;
    }

    public Buffers bufferSource() {
        return buffers;
    }

    public int guiWidth() {
        return extractor.guiWidth();
    }

    public int guiHeight() {
        return extractor.guiHeight();
    }

    /** Hands the shapes over; every other call does this first, so the order of drawing stays. */
    public void flush() {
        VertexConsumer drawn = shapes;
        shapes = null;

        if (drawn == null || drawn.size() == 0) {
            return;
        }

        Matrix3x2f outer = new Matrix3x2f(extractor.pose());
        Vector2f corner = new Vector2f();
        float left = Float.MAX_VALUE;
        float top = Float.MAX_VALUE;
        float right = -Float.MAX_VALUE;
        float bottom = -Float.MAX_VALUE;

        for (int i = 0; i < drawn.size(); i++) {
            outer.transformPosition(drawn.x(i), drawn.y(i), corner);
            left = Math.min(left, corner.x);
            top = Math.min(top, corner.y);
            right = Math.max(right, corner.x);
            bottom = Math.max(bottom, corner.y);
        }

        int x = Mth.floor(left);
        int y = Mth.floor(top);
        ScreenRectangle bounds = new ScreenRectangle(x, y, Mth.ceil(right) - x, Mth.ceil(bottom) - y);
        ScreenRectangle scissor = extractor.scissorStack.peek();
        ScreenRectangle seen = scissor == null ? bounds : scissor.intersection(bounds);

        if (seen != null) {
            extractor.guiRenderState.addGuiElement(new Shapes(drawn, outer, scissor, seen));
        }
    }

    /** Runs one call of the game under the pose of this object. */
    public void posed(Runnable call) {
        flush();
        Matrix4f matrix = pose.last().pose();
        extractor.pose().pushMatrix();
        extractor.pose().mul(new Matrix3x2f(matrix.m00(), matrix.m01(), matrix.m10(), matrix.m11(),
                matrix.m30(), matrix.m31()));
        call.run();
        extractor.pose().popMatrix();
    }

    // color

    /** Everything drawn until the next call is multiplied by this color. */
    public static void setShaderColor(float red, float green, float blue, float alpha) {
        tint = channel(alpha) << 24 | channel(red) << 16 | channel(green) << 8 | channel(blue);
    }

    public void setColor(float red, float green, float blue, float alpha) {
        setShaderColor(red, green, blue, alpha);
    }

    private static int channel(float value) {
        return Mth.clamp(Math.round(value * 255.0F), 0, 255);
    }

    private static int tinted(int argb) {
        if (tint == WHITE) {
            return argb;
        }

        int mixed = 0;

        for (int shift = 0; shift < 32; shift += 8) {
            mixed |= (argb >>> shift & 255) * (tint >>> shift & 255) / 255 << shift;
        }

        return mixed;
    }

    /** Old text colors without alpha mean opaque. */
    private static int textColor(int color) {
        return tinted((color & VISIBLE_ALPHA) == 0 ? color | 0xFF000000 : color);
    }

    // rectangles

    public void fill(int x1, int y1, int x2, int y2, int color) {
        posed(() -> extractor.fill(x1, y1, x2, y2, tinted(color)));
    }

    public void fill(int x1, int y1, int x2, int y2, int z, int color) {
        fill(x1, y1, x2, y2, color);
    }

    public void fillGradient(int x1, int y1, int x2, int y2, int from, int to) {
        posed(() -> extractor.fillGradient(x1, y1, x2, y2, tinted(from), tinted(to)));
    }

    public void hLine(int x1, int x2, int y, int color) {
        posed(() -> extractor.horizontalLine(x1, x2, y, tinted(color)));
    }

    public void vLine(int x, int y1, int y2, int color) {
        posed(() -> extractor.verticalLine(x, y1, y2, tinted(color)));
    }

    public void renderOutline(int x, int y, int width, int height, int color) {
        posed(() -> extractor.outline(x, y, width, height, tinted(color)));
    }

    /** In screen pixels: like before, the pose does not move it. */
    public void enableScissor(int x1, int y1, int x2, int y2) {
        flush();
        extractor.enableScissor(x1, y1, x2, y2);
    }

    public void disableScissor() {
        flush();
        extractor.disableScissor();
    }

    // text

    public int drawString(Font font, String text, int x, int y, int color) {
        return drawString(font, text, x, y, color, true);
    }

    public int drawString(Font font, String text, int x, int y, int color, boolean shadow) {
        if (text == null) {
            return 0;
        }

        posed(() -> extractor.text(font, text, x, y, textColor(color), shadow));
        return x + font.width(text);
    }

    public int drawString(Font font, String text, float x, float y, int color, boolean shadow) {
        return drawString(font, Component.literal(text).getVisualOrderText(), x, y, color, shadow);
    }

    public int drawString(Font font, Component text, int x, int y, int color) {
        return drawString(font, text, x, y, color, true);
    }

    public int drawString(Font font, Component text, int x, int y, int color, boolean shadow) {
        return drawString(font, text.getVisualOrderText(), x, y, color, shadow);
    }

    public int drawString(Font font, FormattedCharSequence text, int x, int y, int color) {
        return drawString(font, text, x, y, color, true);
    }

    public int drawString(Font font, FormattedCharSequence text, int x, int y, int color, boolean shadow) {
        posed(() -> extractor.text(font, text, x, y, textColor(color), shadow));
        return x + font.width(text);
    }

    public int drawString(Font font, FormattedCharSequence text, float x, float y, int color, boolean shadow) {
        pose.pushPose();
        pose.translate(x, y, 0.0F);
        drawString(font, text, 0, 0, color, shadow);
        pose.popPose();
        return (int) x + font.width(text);
    }

    public void drawCenteredString(Font font, String text, int x, int y, int color) {
        drawString(font, text, x - font.width(text) / 2, y, color);
    }

    public void drawCenteredString(Font font, Component text, int x, int y, int color) {
        drawString(font, text, x - font.width(text) / 2, y, color);
    }

    public void drawCenteredString(Font font, FormattedCharSequence text, int x, int y, int color) {
        drawString(font, text, x - font.width(text) / 2, y, color);
    }

    public void drawWordWrap(Font font, FormattedText text, int x, int y, int width, int color) {
        int line = y;

        for (FormattedCharSequence part : font.split(text, width)) {
            drawString(font, part, x, line, color, false);
            line += font.lineHeight;
        }
    }

    // pictures

    public void blit(Identifier texture, int x, int y, int u, int v, int width, int height) {
        blit(texture, x, y, u, v, width, height, DEFAULT_TEXTURE_SIZE, DEFAULT_TEXTURE_SIZE);
    }

    public void blit(Identifier texture, int x, int y, int z, float u, float v, int width, int height,
                     int textureWidth, int textureHeight) {
        blit(texture, x, y, u, v, width, height, textureWidth, textureHeight);
    }

    public void blit(Identifier texture, int x, int y, float u, float v, int width, int height, int textureWidth,
                     int textureHeight) {
        posed(() -> extractor.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, u, v, width, height, textureWidth,
                textureHeight, tint));
    }

    public void blit(Identifier texture, int x, int y, int width, int height, float u, float v, int partWidth,
                     int partHeight, int textureWidth, int textureHeight) {
        posed(() -> extractor.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, u, v, width, height, partWidth,
                partHeight, textureWidth, textureHeight, tint));
    }

    /** A picture out of the GUI atlas. */
    public void blitSprite(Identifier sprite, int x, int y, int width, int height) {
        posed(() -> extractor.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, width, height, tint));
    }

    // items

    public void renderItem(ItemStack stack, int x, int y) {
        posed(() -> extractor.item(stack, x, y));
    }

    public void renderFakeItem(ItemStack stack, int x, int y) {
        posed(() -> extractor.fakeItem(stack, x, y));
    }

    public void renderItemDecorations(Font font, ItemStack stack, int x, int y) {
        posed(() -> extractor.itemDecorations(font, stack, x, y));
    }

    public void renderItemDecorations(Font font, ItemStack stack, int x, int y, String count) {
        posed(() -> extractor.itemDecorations(font, stack, x, y, count));
    }

    // tooltips: the game draws them after everything else

    public void renderTooltip(Font font, ItemStack stack, int x, int y) {
        renderTooltip(font, net.minecraft.client.gui.screens.Screen.getTooltipFromItem(Minecraft.getInstance(), stack),
                stack.getTooltipImage(), x, y);
    }

    public void renderTooltip(Font font, Component text, int x, int y) {
        extractor().setTooltipForNextFrame(font, text, x, y);
    }

    public void renderTooltip(Font font, List<Component> lines, Optional<TooltipComponent> image, int x, int y) {
        extractor().setTooltipForNextFrame(font, lines, image, x, y);
    }

    public void renderTooltip(Font font, List<? extends FormattedCharSequence> lines, int x, int y) {
        extractor().setTooltipForNextFrame(font, lines, x, y);
    }

    public void renderComponentTooltip(Font font, List<Component> lines, int x, int y) {
        extractor().setComponentTooltipForNextFrame(font, lines, x, y);
    }

    /** The face of a skin with its hat, as PlayerFaceRenderer.draw drew it. */
    public void playerFace(Identifier skin, int x, int y, int size) {
        posed(() -> PlayerFaceExtractor.extractRenderState(extractor, skin, x, y, size, true, false, tint));
    }
}
