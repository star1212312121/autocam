package com.seaz.wdmlib.render;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;

/** How a player holds an arm: one of the game's own poses, or one a mod made with {@link #create}. */
public final class ArmPose {

    public static final ArmPose EMPTY = new ArmPose(HumanoidModel.ArmPose.EMPTY, false, null);
    public static final ArmPose ITEM = new ArmPose(HumanoidModel.ArmPose.ITEM, false, null);
    public static final ArmPose BLOCK = new ArmPose(HumanoidModel.ArmPose.BLOCK, false, null);

    /** Turns the arm. The model already has its walking pose. */
    @FunctionalInterface
    public interface Transformer {
        void applyTransform(HumanoidModel<?> model, LivingEntity entity, HumanoidArm arm);
    }

    private final HumanoidModel.ArmPose vanilla;
    private final boolean twoHanded;
    private final Transformer transformer;

    private ArmPose(HumanoidModel.ArmPose vanilla, boolean twoHanded, Transformer transformer) {
        this.vanilla = vanilla;
        this.twoHanded = twoHanded;
        this.transformer = transformer;
    }

    public static ArmPose create(String name, boolean twoHanded, Transformer transformer) {
        return new ArmPose(HumanoidModel.ArmPose.ITEM, twoHanded, transformer);
    }

    public boolean isTwoHanded() {
        return twoHanded;
    }

    /** What the game is told; for a mod's own pose something close to it. */
    public HumanoidModel.ArmPose vanilla() {
        return vanilla;
    }

    /** Null for the game's own poses. */
    public Transformer transformer() {
        return transformer;
    }
}
