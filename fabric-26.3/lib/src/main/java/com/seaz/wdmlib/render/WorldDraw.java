package com.seaz.wdmlib.render;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import net.minecraft.world.entity.LivingEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.BlockModelResolver;
import net.minecraft.client.renderer.block.model.BlockDisplayContext;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Items and blocks in the world, called like the old item and block renderers. */
public final class WorldDraw {

    private static final int NO_OUTLINE = 0;
    private static final BlockDisplayContext BLOCK = BlockDisplayContext.create();

    private static BlockModelResolver blocks;

    private static final Matrix4f STRAIGHT = new Matrix4f();
    private static boolean handsFollowCamera;
    private static boolean inScreen;

    private WorldDraw() {
    }

    /** From (0, 0, 0) to (1, 1, 1) of the pose. */
    public static void block(BlockState state, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (blocks == null) {
            blocks = new BlockModelResolver(Minecraft.getInstance().getModelManager());
        }

        BlockModelRenderState model = new BlockModelRenderState();
        blocks.update(model, state, BLOCK);
        model.submit(pose, buffers.collector(), light, overlay, NO_OUTLINE);
    }

    /** Turns a flat picture towards the camera; its front looks the way it did in 1.20.1. */
    public static Quaternionf cameraOrientation() {
        return Minecraft.getInstance().gameRenderer.mainCamera().rotation().rotateY((float) Math.PI, new Quaternionf());
    }

    /**
     * Which way the axes of the first-person hands point. The game draws the hands along the axes of the world,
     * Iris draws them along those of the camera when a shader pack is on.
     */
    public static Quaternionf handAxes() {
        return handsFollowCamera
                ? new Quaternionf()
                : new Quaternionf(Minecraft.getInstance().gameRenderer.mainCamera().rotation());
    }

    /** The hands are about to be drawn with this pose; the game's own one starts with the turn of the camera. */
    public static void beginHands(PoseStack pose) {
        handsFollowCamera = pose.last().pose().equals(STRAIGHT, 1.0E-6F);
    }

    /** True while an entity is drawn as a part of a screen, such as the player in the inventory. */
    public static boolean inScreen() {
        return inScreen;
    }

    public static void setInScreen(boolean now) {
        inScreen = now;
    }

    /** What Font.drawInBatch did. */
    public static void text(Component text, float x, float y, int color, boolean shadow, PoseStack pose,
                            MultiBufferSource buffers, Font.DisplayMode mode, int background, int light) {
        buffers.collector().submitText(pose, x, y, text.getVisualOrderText(), shadow, mode, light, color, background, 0);
    }

    /** The board behind a text; a text of the same pose drawn after it is in front. */
    public static void board(float left, float top, float right, float bottom, int color, PoseStack pose,
                             MultiBufferSource buffers, Font.DisplayMode mode, int light) {
        buffers.collector().submitTextBackground(pose, left, top, right, bottom, color, mode, light);
    }

    public static void item(ItemStack stack, ItemDisplayContext context, int light, int overlay, PoseStack pose,
                            MultiBufferSource buffers, Level level, int seed) {
        item(null, stack, context, light, overlay, pose, buffers, level, seed);
    }

    /** In somebody's hand. */
    public static void item(LivingEntity holder, ItemStack stack, ItemDisplayContext context, int light, int overlay,
                            PoseStack pose, MultiBufferSource buffers, Level level, int seed) {
        ItemStackRenderState model = new ItemStackRenderState();
        Minecraft.getInstance().getItemModelResolver().updateForTopItem(model, stack, context, level, holder, seed);
        model.submit(pose, buffers.collector(), light, overlay, NO_OUTLINE);
    }
}
