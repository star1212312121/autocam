package com.seaz.wdmlib.pose;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.core.Direction;

/**
 * Knees, elbows and a waist for one player model. A bent part hides its own box and shows two halves instead, which
 * are a little longer than half, so that they meet in a clean corner on the outer side.
 */
public final class Joints {

    private static final int TEXTURE = 64;
    private static final float HALF = 6.0F;
    private static final float HALF_DEPTH = 2.0F;
    private static final float COVER = 0.25F;
    private static final float PIXEL = 1.0F / 16.0F;
    /** The lower half is this much narrower, so the two do not flicker where they overlap. */
    private static final float NARROWER = -0.01F;
    private static final float STRAIGHT = 0.001F;
    private static final Set<Direction> SIDES = EnumSet.of(Direction.NORTH, Direction.EAST, Direction.SOUTH,
            Direction.WEST);

    /** One part of the model that can bend: its own box, the second layer of the skin and the halves of both. */
    private static final class Limb {

        private final ModelPart whole;
        private final ModelPart cover;
        private final ModelPart[] upper = new ModelPart[2];
        private final ModelPart[] lower = new ModelPart[2];
        private final float middle;
        private final boolean lowerStays;
        private float bend;

        Limb(ModelPart whole, ModelPart cover, float left, float top, float width, int u, int v, int coverU,
             int coverV, boolean lowerStays) {
            this.whole = whole;
            this.cover = cover;
            this.middle = top + HALF;
            this.lowerStays = lowerStays;
            make(0, left, width, u, v, 0.0F);
            make(1, left, width, coverU, coverV, COVER);
        }

        private void make(int layer, float left, float width, int u, int v, float grow) {
            MeshDefinition mesh = new MeshDefinition();
            PartDefinition root = mesh.getRoot();
            Set<Direction> sidesAndTop = EnumSet.copyOf(SIDES);
            sidesAndTop.add(Direction.DOWN);
            float depth = 2.0F * HALF_DEPTH;
            root.addOrReplaceChild("upper", CubeListBuilder.create().texOffs(u, v)
                    .addBox(left, 0.0F, -HALF_DEPTH, width, HALF, depth, sidesAndTop), PartPose.ZERO);
            root.addOrReplaceChild("lower", CubeListBuilder.create()
                    .texOffs(u, v + (int) HALF)
                    .addBox(left, -HALF, -HALF_DEPTH, width, HALF, depth, SIDES)
                    .texOffs(u, v)
                    .addBox(left, -HALF, -HALF_DEPTH, width, HALF, depth, EnumSet.of(Direction.UP)), PartPose.ZERO);
            ModelPart baked = root.bake(TEXTURE, TEXTURE);
            upper[layer] = baked.getChild("upper");
            lower[layer] = baked.getChild("lower");
            sideways(upper[layer], left + width / 2.0F, width, grow);
            sideways(lower[layer], left + width / 2.0F, width, grow + NARROWER);
            Map<String, ModelPart> children = whole.children;
            children.put("wdmlib_upper_" + layer, upper[layer]);
            children.put("wdmlib_lower_" + layer, lower[layer]);
        }

        /** Grows a half around the middle of the part. */
        private static void sideways(ModelPart half, float center, float width, float grow) {
            half.xScale = (width + 2.0F * grow) / width;
            half.x = center - center * half.xScale;
            half.zScale = (HALF_DEPTH + grow) / HALF_DEPTH;
        }

        void straight() {
            bend = 0.0F;
            whole.skipDraw = false;

            for (int layer = 0; layer < upper.length; layer++) {
                upper[layer].visible = false;
                lower[layer].visible = false;
            }
        }

        void bend(float angle) {
            if (Math.abs(angle) < STRAIGHT) {
                return;
            }

            bend = angle;
            whole.skipDraw = true;
            boolean covered = cover.visible;
            cover.visible = false;

            for (int layer = 0; layer < upper.length; layer++) {
                float grow = layer * COVER;
                float corner = (HALF_DEPTH + grow) * (float) Math.tan(Math.abs(angle) / 2.0F);
                boolean shown = layer == 0 || covered;
                place(upper[layer], -1.0F, lowerStays ? angle : 0.0F, grow, corner, shown);
                place(lower[layer], 1.0F, lowerStays ? 0.0F : angle, grow, corner, shown);
            }
        }

        /** Puts the far end of a half where it belongs and stretches it to the corner. */
        private void place(ModelPart half, float side, float angle, float grow, float corner, boolean shown) {
            float length = side * (HALF + grow);
            half.visible = shown;
            half.xRot = angle;
            half.y = middle + length * (float) Math.cos(angle);
            half.z = length * (float) Math.sin(angle);
            half.yScale = (HALF + grow + corner) / HALF;
        }

        void followLower(PoseStack pose) {
            if (bend != 0.0F) {
                pose.translate(0.0F, middle * PIXEL, 0.0F);
                pose.rotate(Axis.XP, bend);
                pose.translate(0.0F, -middle * PIXEL, 0.0F);
            }
        }
    }

    private final Limb torso;
    private final Limb rightArm;
    private final Limb leftArm;
    private final Limb rightLeg;
    private final Limb leftLeg;

    public Joints(PlayerModel model, boolean slim) {
        float arm = slim ? 3.0F : 4.0F;
        torso = new Limb(model.body, model.jacket, -4.0F, 0.0F, 8.0F, 16, 16, 16, 32, true);
        rightArm = new Limb(model.rightArm, model.rightSleeve, 1.0F - arm, -2.0F, arm, 40, 16, 40, 32, false);
        leftArm = new Limb(model.leftArm, model.leftSleeve, -1.0F, -2.0F, arm, 32, 48, 48, 48, false);
        rightLeg = new Limb(model.rightLeg, model.rightPants, -2.0F, 0.0F, 4.0F, 0, 16, 0, 32, false);
        leftLeg = new Limb(model.leftLeg, model.leftPants, -2.0F, 0.0F, 4.0F, 16, 48, 0, 48, false);
        straight();
    }

    public void straight() {
        torso.straight();
        rightArm.straight();
        leftArm.straight();
        rightLeg.straight();
        leftLeg.straight();
    }

    void bend(KeyframePose.Part part, float angle) {
        Limb limb = switch (part) {
            case HEAD -> null;
            case TORSO -> torso;
            case RIGHT_ARM -> rightArm;
            case LEFT_ARM -> leftArm;
            case RIGHT_LEG -> rightLeg;
            case LEFT_LEG -> leftLeg;
        };

        if (limb != null) {
            limb.bend(angle);
        }
    }

    /** From the shoulder to the lower arm, for what the hand holds. */
    public void toHand(boolean left, PoseStack pose) {
        (left ? leftArm : rightArm).followLower(pose);
    }
}
