package com.example.examplemod.client.model;

import com.example.examplemod.relic.ChainWarden;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.util.Mth;

/** Layered lamellar plates, an anchor hook and two alternate wrist-ring colors. */
final class WardenModel {
    // UVs use the undeformed integer box dimensions. Lift the trim off its
    // backing plate without moving its joints or sampling a wider UV island.
    private static final CubeDeformation TRIM = new CubeDeformation(0.125F);
    private static final CubeDeformation RIB = new CubeDeformation(0.25F, 0, 0);
    private static CubeListBuilder ring(int u) {
        return CubeListBuilder.create().texOffs(u, 61).addBox(-3, 9, -3, 6, 1, 6, TRIM)
                .texOffs(u, 61).addBox(-3, 11, -3, 6, 1, 6, TRIM);
    }

    static LayerDefinition layer() {
        MeshDefinition model = new MeshDefinition();
        PartDefinition root = model.getRoot();
        root.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0).addBox(-4, -8, -4, 8, 8, 8)
                .texOffs(44, 0).addBox(-5, -8.25F, -5, 10, 2, 10, TRIM)
                .texOffs(44, 18).addBox(-5, -6.125F, -5, 10, 1, 2)
                .texOffs(44, 18).addBox(-1, -9, -5.375F, 2, 5, 1)
                .texOffs(44, 33).addBox(-1, -12, -1, 2, 4, 4)
                .texOffs(44, 33).addBox(-1, -11, 3, 2, 2, 4)
                .texOffs(44, 0).addBox(-5.25F, -5, 0, 1, 6, 5)
                .texOffs(44, 0).addBox(4.25F, -5, 0, 1, 6, 5), PartPose.offset(0, -1, 0));
        root.addOrReplaceChild("chest", CubeListBuilder.create().texOffs(0, 18).addBox(-5, -1, -3, 10, 13, 6)
                .texOffs(44, 0).addBox(-5.5F, 8, -3.5F, 11, 2, 7)
                .texOffs(44, 18).addBox(-2, 7, -4.25F, 4, 4, 1, TRIM)
                .texOffs(44, 33).addBox(-2, 10, -4, 4, 7, 1), PartPose.ZERO);
        for (int sign : new int[]{-1, 1}) {
            String side = sign < 0 ? "right" : "left";
            root.addOrReplaceChild("leg_" + side, CubeListBuilder.create().texOffs(0, 39)
                    .addBox(-2.5F, 0, -2.5F, 5, 12, 5)
                    .texOffs(44, 0).addBox(-3, 0, -3, 6, 5, 6, new CubeDeformation(-0.25F, -0.125F, 0))
                    .texOffs(44, 18).addBox(-3, 4, -3, 6, 1, 6, TRIM), PartPose.offset(sign * 3.125F, 12, 0));
            PartDefinition arm = root.addOrReplaceChild("arm_" + side, CubeListBuilder.create()
                    .texOffs(22, 39).addBox(-2.5F, -1.25F, -2.5F, 5, 13, 5)
                    .texOffs(44, 0).addBox(-3.5F, -2, -3.5F, 7, 4, 7, TRIM)
                    .texOffs(44, 18).addBox(-3.5F, 2, -3.5F, 7, 1, 7)
                    .texOffs(44, 33).addBox(-3, 3, -3, 6, 2, 6, TRIM), PartPose.offset(sign * 7.5F, 0, 0));
            if (sign > 0) {
                arm.addOrReplaceChild("cool", ring(0), PartPose.ZERO);
                arm.addOrReplaceChild("hot", ring(26), PartPose.ZERO);
            } else {
                arm.addOrReplaceChild("anchor", CubeListBuilder.create()
                        .texOffs(44, 0).addBox(-1, 9, -10, 2, 2, 14)
                        .texOffs(44, 18).addBox(-1, 6, -5, 2, 8, 1, RIB)
                        .texOffs(44, 0).addBox(-1, 5, -11, 2, 10, 2, RIB)
                        .texOffs(44, 18).addBox(-1, 4, -10, 2, 2, 4, TRIM)
                        .texOffs(44, 18).addBox(-1, 14, -10, 2, 2, 4, TRIM), PartPose.ZERO);
            }
        }
        return LayerDefinition.create(model, 96, 72);
    }

    static void animate(ModelPart root, ChainWarden guard, float age) {
        ModelPart right = root.getChild("arm_right"), left = root.getChild("arm_left");
        float time = guard.elapsed() + age - guard.tickCount;
        boolean red = guard.moveType() == ChainWarden.Move.WINCH && time > 20
                || guard.moveType() == ChainWarden.Move.REEL || guard.moveType() == ChainWarden.Move.PYRE || guard.moveType() == ChainWarden.Move.ERUPT;
        left.getChild("cool").visible = !red;
        left.getChild("hot").visible = red;
        switch (guard.moveType()) {
            case SLASH -> {
                // Contact occurs on the server's first frame. Follow through, then lower the hook.
                float swing = Mth.clamp(time / 4, 0, 1);
                float hold = Mth.clamp((ChainWarden.SLASH_RECOVERY - time) / (ChainWarden.SLASH_RECOVERY - 4), 0, 1);
                right.xRot = (-1.94F + .85F * swing) * hold;
                right.yRot = (-.78F + 2.08F * swing) * hold;
                right.zRot = -.58F * hold;
                left.zRot = -.72F * hold;
                root.getChild("chest").yRot = (-.32F + .74F * swing) * hold;
            }
            case SWEEP -> {
                right.xRot = -1.35F;
                right.yRot = -1.45F + 2.8F * Mth.clamp((time - 14) / 4, 0, 1);
                left.zRot = -.52F;
            }
            case HOOK -> {
                left.xRot = -1.63F;
                right.xRot = -2.85F + 1.34F * Mth.clamp((time - 21) / 5, 0, 1);
                right.zRot = .45F;
            }
            case REEL -> {
                left.xRot = -1.06F;
                right.xRot = -.92F;
                left.zRot = -.68F;
                right.zRot = .68F;
            }
            case WINCH -> {
                float pull = Mth.sin(time * .48F) * .68F;
                left.xRot = -1.35F + pull;
                right.xRot = -1.35F - pull;
                if (time > 21) right.xRot = -2.9F + 2.55F * Mth.clamp((time - 26) / 4, 0, 1);
            }
            case PYRE -> {
                float raise = Mth.clamp(time / 9, 0, 1);
                float slam = Mth.clamp((time - ChainWarden.PYRE_TICKS + 5) / 5, 0, 1);
                left.xRot = -2.84F * raise + 2.1F * slam;
                left.zRot = -.5F * raise * (1 - slam);
                right.xRot = -.65F;
                right.zRot = 1.14F * raise;
                root.getChild("head").xRot += .46F * slam;
            }
            case ERUPT -> {
                left.xRot = -.74F;
                right.xRot = -.65F;
                right.zRot = 1.14F;
                root.getChild("head").xRot += .46F;
            }
            case KNEEL -> {
                float bend = Mth.clamp(Math.min(time, 50 - time) / 6, 0, 1);
                root.y += 6 * bend;
                root.getChild("leg_left").xRot = -1.10F * bend;
                root.getChild("leg_right").xRot = 1.10F * bend;
                root.getChild("head").xRot += .78F * bend;
            }
            default -> { }
        }
    }
}
