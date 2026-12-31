package com.seaz.wdmlib.client.event;

import com.mojang.blaze3d.vertex.PoseStack;
import com.seaz.wdmlib.event.Event;
import com.seaz.wdmlib.render.MultiBufferSource;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.ItemStack;

/** An item, not a map, in an item frame. The pose is in the frame and turned with the item; canceling leaves it out. */
public final class RenderItemInFrameEvent extends Event {

    private final ItemStack stack;
    private final ItemFrame frame;
    private final PoseStack pose;
    private final MultiBufferSource buffers;
    private final int packedLight;

    public RenderItemInFrameEvent(ItemStack stack, ItemFrame frame, PoseStack pose, MultiBufferSource buffers,
                                  int packedLight) {
        this.stack = stack;
        this.frame = frame;
        this.pose = pose;
        this.buffers = buffers;
        this.packedLight = packedLight;
    }

    public ItemStack getItemStack() {
        return stack;
    }

    public ItemFrame getItemFrameEntity() {
        return frame;
    }

    public PoseStack getPoseStack() {
        return pose;
    }

    public MultiBufferSource getMultiBufferSource() {
        return buffers;
    }

    public int getPackedLight() {
        return packedLight;
    }
}
