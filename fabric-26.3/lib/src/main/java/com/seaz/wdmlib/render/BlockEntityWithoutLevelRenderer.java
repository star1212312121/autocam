package com.seaz.wdmlib.render;

import net.minecraft.world.entity.LivingEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Draws items with code. Registered in {@link com.seaz.wdmlib.client.model.CodeItemModel}, and the item definition
 * has {@code "type": "wdmlib:code", "base": "mod:item/name"}, where base gives the sizes for the hands and the slots.
 */
public abstract class BlockEntityWithoutLevelRenderer {

    private static LivingEntity holder;

    /** Who has the item in hand that is being drawn; null for an item in a slot, on the ground or in a frame. */
    protected static LivingEntity holder() {
        return holder;
    }

    public final void draw(LivingEntity by, ItemStack stack, ItemDisplayContext context, PoseStack pose,
                           MultiBufferSource buffers, int light, int overlay) {
        holder = by;

        try {
            renderByItem(stack, context, pose, buffers, light, overlay);
        } finally {
            holder = null;
        }
    }

    /** Between (0, 0, 0) and (1, 1, 1) of the pose. */
    public abstract void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack pose,
                                      MultiBufferSource buffers, int light, int overlay);

    /**
     * Slots keep their picture for as long as this stays equal. Null, as it is here, draws them anew every frame.
     */
    public Object slotPicture(ItemStack stack) {
        return null;
    }
}
