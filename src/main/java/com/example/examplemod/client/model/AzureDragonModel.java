package com.example.examplemod.client.model;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.entity.AzureDragonEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.resources.ResourceLocation;

public final class AzureDragonModel extends EntityModel<AzureDragonEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(ExampleMod.MODID, "azure_dragon"), "main");
    private final ModelPart root;
    private final AzureDragonAnimations animations;

    public AzureDragonModel(ModelPart layer) {
        root = layer.getChild("root");
        animations = new AzureDragonAnimations(root);
    }

    public ModelPart echoPose(com.example.examplemod.stage3.AzureDragonAttackType type, float tick, float age, float pitch) {
        animations.echo(type, tick, age, pitch);
        return root;
    }

    public static LayerDefinition createBodyLayer() {
        return AzureDragonLayer.create();
    }

    @Override
    public void setupAnim(AzureDragonEntity dragon, float limbSwing, float stride, float age,
                          float netHeadYaw, float headPitch) {
        animations.apply(dragon, age, stride);
    }

    @Override
    public void renderToBuffer(PoseStack stack, VertexConsumer vertices, int light,
                               int overlay, float red, float green, float blue, float alpha) {
        stack.pushPose();
        stack.translate(0, 1.501, 0);
        stack.scale(1.6F, 1.6F, 1.6F);
        root.render(stack, vertices, light, overlay, red, green, blue, alpha);
        stack.popPose();
    }
}
