package com.example.examplemod.balance;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.resources.ResourceLocation;
import com.mojang.blaze3d.vertex.PoseStack;

public final class ArbiterRenderer extends HumanoidMobRenderer<Arbiter,HumanoidModel<Arbiter>> {
    public ArbiterRenderer(EntityRendererProvider.Context context) {
        super(context,new HumanoidModel<Arbiter>(context.bakeLayer(ModelLayers.PLAYER)){
            @Override public void setupAnim(Arbiter e,float swing,float amount,float age,float yaw,float pitch){
                super.setupAnim(e,swing,amount,age,yaw,pitch);
                switch(e.stance()){
                    case 1 -> {rightArm.xRot=leftArm.xRot=-1.55f;rightArm.yRot=-.43f;leftArm.yRot=.43f;}
                    case 2 -> {rightArm.xRot=-2.6f;leftArm.xRot=-.95f;}
                    case 3 -> {leftArm.xRot=rightArm.xRot=-1.4f;leftArm.zRot=-.9f;rightArm.zRot=.9f;}
                    case 4 -> rightArm.xRot=-1.9f;
                }
            }
        },.55f);
    }
    @Override protected void scale(Arbiter e,PoseStack pose,float partial){pose.scale(1.15f,1.15f,1.15f);}
    @Override public ResourceLocation getTextureLocation(Arbiter e) {
        return ResourceLocation.fromNamespaceAndPath("sevenstars","textures/entity/arbiter.png");
    }
}
