package com.example.examplemod.light;

import com.example.examplemod.qi.QiManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import static com.example.examplemod.light.Radiance.*;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraftforge.client.event.EntityRenderersEvent;

public final class LightRenderer extends HumanoidMobRenderer<LightMob,HumanoidModel<LightMob>> {
    public static void register(EntityRenderersEvent.RegisterRenderers e){
        e.registerBlockEntityRenderer(HEART.get(),c->new LampCeremony());
        e.registerBlockEntityRenderer(HolySigns.NORMAL.get(),net.minecraft.client.renderer.blockentity.SignRenderer::new);
        e.registerBlockEntityRenderer(HolySigns.HANGING.get(),net.minecraft.client.renderer.blockentity.HangingSignRenderer::new);
        e.registerEntityRenderer(MAGE.get(),LightRenderer::new);
        e.registerEntityRenderer(GUARD.get(),LightRenderer::new);
        e.registerEntityRenderer(BOSS.get(),PhaethonRenderer::new);
        e.registerEntityRenderer(HULL.get(),c->new BoatRenderer(c,false));
        e.registerEntityRenderer(HOLD.get(),c->new BoatRenderer(c,true));
    }
    static float sit(LightMob m){return Math.min(1,Math.min((m.mage()?160:30)-m.stun(),m.stun())/12f);}
    LightRenderer(EntityRendererProvider.Context c){
        super(c,new HumanoidModel<LightMob>(c.bakeLayer(ModelLayers.PLAYER)){
            public void setupAnim(LightMob m,float walk,float strength,float age,float yaw,float pitch){
                super.setupAnim(m,walk,strength,age,yaw,pitch);
                if(m.stun()>0){
                    float f=sit(m);
                    head.yRot=(float)Math.sin(age*(m.stun()>148?1.3:.18))*.65f;
                    head.xRot=.4f*f;body.xRot=.3f*f;
                    rightLeg.xRot=leftLeg.xRot=-1.48f*f;rightLeg.yRot=-.3f*f;leftLeg.yRot=.3f*f;
                    leftArm.xRot=rightArm.xRot=-.7f*f;
                }else switch(m.move()){
                    case BLESS->{rightArm.xRot=leftArm.xRot=-1.3f;rightArm.zRot=1.3f;leftArm.zRot=-1.3f;}
                    case CHOP,WEIGH->{rightArm.xRot=m.clock()<m.move().wind?-2.82f:-1.1f;leftArm.xRot=-1.75f;}
                    case IDLE->{}
                    default->rightArm.xRot=-1.58f;
                }
                hat.copyFrom(head);
            }
        },.58f);
    }
    protected void scale(LightMob m,PoseStack pose,float partial){
        float size=m.mage()?1:1.17f;
        pose.scale(size,size,size);pose.translate(0,sit(m)*.6,0);
    }
    public ResourceLocation getTextureLocation(LightMob m){
        return ResourceLocation.fromNamespaceAndPath("sevenstars","textures/entity/"+(m.mage()?"lost_sorcerer":"light_guard")+".png");
    }
    void box(PoseStack p,MultiBufferSource b,Block block,double x,double y,double z,double w,double h,double d){
        p.pushPose();p.translate(x-w/2,y-h/2,z-d/2);p.scale((float)w,(float)h,(float)d);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(block.defaultBlockState(),p,b,LightTexture.FULL_BRIGHT,OverlayTexture.NO_OVERLAY);
        p.popPose();
    }
    public void render(LightMob m,float yaw,float partial,PoseStack p,MultiBufferSource b,int light){
        super.render(m,yaw,partial,p,b,light);
        double age=m.tickCount+partial;
        if(m.stun()>0){
            int n=3;
            for(int i=0;i<n;i++){
                var v=LightMob.radial(age*.17+Math.PI*2*i/n,.45);
                box(p,b,i%2==0?Blocks.GOLD_BLOCK:Blocks.GLOWSTONE,v.x,m.getBbHeight()-.26,v.z,.15,.17,.15);
            }
        }
    }
}
