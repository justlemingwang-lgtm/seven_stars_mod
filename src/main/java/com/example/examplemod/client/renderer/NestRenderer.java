package com.example.examplemod.client.renderer;

import com.example.examplemod.ember.*;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.resources.ResourceLocation;
import com.mojang.blaze3d.vertex.PoseStack;

public final class NestRenderer extends HumanoidMobRenderer<NestMob,NestRenderer.Guard> {
    private final ResourceLocation texture;
    public NestRenderer(EntityRendererProvider.Context ctx,String name){
        super(ctx,new Guard(ctx),.52f);
        texture=Embers.id("textures/entity/"+name+".png");
    }
    public ResourceLocation getTextureLocation(NestMob e){return texture;}
    @Override protected void scale(NestMob e, PoseStack p, float delta){
        float k=e.getBbHeight()/1.9f;
        p.scale(e.plate()?1.55f:k,k,k);
    }
    static final class Guard extends HumanoidModel<NestMob> {
        Guard(EntityRendererProvider.Context c){super(c.bakeLayer(ModelLayers.ZOMBIE));}
        @Override public void setupAnim(NestMob m,float walk,float amp,float age,float yaw,float pitch){
            super.setupAnim(m,walk,amp,age,yaw,pitch);
            float t=m.wind();
            if(m.plate()){
                leftArm.xRot=-1.24f;leftArm.yRot=.32f;
                if(t>0){rightArm.xRot=-1.02f-Math.min(1,t/6)*1.78f;body.xRot=.42f*(1-t/24);}
            }else if(m.mage()&&t>0){
                rightArm.xRot=leftArm.xRot=-1.32f-.94f*t/19;
                rightArm.zRot=.55f;leftArm.zRot=-.55f;head.xRot=-.44f;
            }else if(!m.mage()&&t>0){
                body.yRot=-.5f*t/13;rightArm.xRot=-1.69f;rightArm.zRot=-.39f*t/13;
            }
        }
    }
}
