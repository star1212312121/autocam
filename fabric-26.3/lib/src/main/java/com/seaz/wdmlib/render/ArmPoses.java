package com.seaz.wdmlib.render;

import java.util.IdentityHashMap;
import java.util.Map;
import net.fabricmc.fabric.api.client.rendering.v1.RenderStateDataKey;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Gives players the arm poses of mods. A pose is kept in the render state, because models are posed when drawn. */
public final class ArmPoses {

    private static final RenderStateDataKey<ArmPose> LEFT = RenderStateDataKey.create(() -> "wdmlib left arm pose");
    private static final RenderStateDataKey<ArmPose> RIGHT = RenderStateDataKey.create(() -> "wdmlib right arm pose");
    private static final Map<Item, ItemPose> ITEMS = new IdentityHashMap<>();

    /** The pose for an item in this hand, or null for the usual one. */
    @FunctionalInterface
    public interface ItemPose {
        ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack);
    }

    private ArmPoses() {
    }

    public static void register(Item item, ItemPose pose) {
        ITEMS.put(item, pose);
    }

    /** Only for this frame. */
    public static void set(HumanoidRenderState state, HumanoidArm arm, ArmPose pose) {
        if (arm == HumanoidArm.LEFT) {
            state.leftArmPose = pose.vanilla();
        } else {
            state.rightArmPose = pose.vanilla();
        }

        state.setData(arm == HumanoidArm.LEFT ? LEFT : RIGHT, pose.transformer() == null ? null : pose);
    }

    /** Called while the state of a player is filled. */
    public static void fromItems(LivingEntity player, AvatarRenderState state) {
        if (ITEMS.isEmpty()) {
            return;
        }

        fromItem(player, state, InteractionHand.MAIN_HAND);
        fromItem(player, state, InteractionHand.OFF_HAND);
    }

    private static void fromItem(LivingEntity player, AvatarRenderState state, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        ItemPose choice = ITEMS.get(stack.getItem());
        HumanoidArm arm = hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();

        // eating, blocking and so on go first
        if (choice == null || state.getArmPose(arm) != HumanoidModel.ArmPose.ITEM) {
            return;
        }

        ArmPose pose = choice.getArmPose(player, hand, stack);

        if (pose == null) {
            return;
        }

        set(state, arm, pose);

        if (pose.isTwoHanded()) {
            set(state, arm.getOpposite(), pose);
        }
    }

    /** True if a mod's pose was applied and the game should leave this arm alone. */
    public static boolean apply(HumanoidModel<?> model, HumanoidRenderState state, HumanoidArm arm) {
        ArmPose pose = state.getData(arm == HumanoidArm.LEFT ? LEFT : RIGHT);

        if (pose == null || !(state instanceof AvatarRenderState avatar) || Minecraft.getInstance().level == null
                || !(Minecraft.getInstance().level.getEntity(avatar.id) instanceof LivingEntity entity)) {
            return false;
        }

        pose.transformer().applyTransform(model, entity, arm);
        return true;
    }
}
