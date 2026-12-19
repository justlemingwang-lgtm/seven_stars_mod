package com.example.examplemod.client.renderer;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.client.model.AzureDragonModel;
import com.example.examplemod.entity.AzureDragonEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class AzureDragonRenderer extends MobRenderer<AzureDragonEntity, AzureDragonModel> {
    private static final ResourceLocation DRAGON_TEXTURE = ResourceLocation.fromNamespaceAndPath(
            ExampleMod.MODID, "textures/entity/azure_dragon.png");

    public AzureDragonRenderer(EntityRendererProvider.Context context) {
        super(context, new AzureDragonModel(context.bakeLayer(AzureDragonModel.LAYER)), 2.0F);
        addLayer(new AzureDragonEffects(this));
    }

    @Override
    public void render(AzureDragonEntity dragon, float yaw, float partial, PoseStack stack,
                       MultiBufferSource buffers, int light) {
        if (dragon.isAscending() && !dragon.isInvisible()) {
            AzureDragonEffects.renderAscension(stack, buffers, dragon, partial);
        }
        super.render(dragon, yaw, partial, stack, buffers, light);
    }

    @Override
    protected void setupRotations(AzureDragonEntity dragon, PoseStack stack, float age, float yaw, float partial) {
        super.setupRotations(dragon, stack, age, dragon.usesAttackAim() ? dragon.attackYaw() : yaw, partial);
    }

    @Override
    public ResourceLocation getTextureLocation(AzureDragonEntity entity) {
        return DRAGON_TEXTURE;
    }

    @Override
    public boolean shouldRender(AzureDragonEntity entity, net.minecraft.client.renderer.culling.Frustum frustum,
                                double x, double y, double z) {
        return super.shouldRender(entity, frustum, x, y, z) || entity.distanceToSqr(x, y, z) < 16384.0D;
    }
}
