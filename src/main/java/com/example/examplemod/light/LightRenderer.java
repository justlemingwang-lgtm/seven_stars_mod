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
        e.registerBlockEntityRenderer(HolySigns.NORMAL.get(),net.minecraft.client.renderer.blockentity.SignRenderer::new);
        e.registerBlockEntityRenderer(HolySigns.HANGING.get(),net.minecraft.client.renderer.blockentity.HangingSignRenderer::new);
        e.registerEntityRenderer(MAGE.get(),LightRenderer::new);
        e.registerEntityRenderer(GUARD.get(),LightRenderer::new);
        e.registerEntityRenderer(BOSS.get(),LightRenderer::new);
        e.registerEntityRenderer(HULL.get(),c->new BoatRenderer(c,false));
        e.registerEntityRenderer(HOLD.get(),c->new BoatRenderer(c,true));
    }
    static float sit(LightMob m){return Math.min(1,Math.min((m.mage()?160:m.boss()?60:30)-m.stun(),m.stun())/12f);}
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
                    case SUN,BLESS,PHASE->{rightArm.xRot=leftArm.xRot=-1.3f;rightArm.zRot=1.3f;leftArm.zRot=-1.3f;}
                    case WHEEL,RAIN,WALL->{rightArm.xRot=-2.94f;leftArm.xRot=-1.64f;}
                    case SLAM,CHOP,WEIGH->{rightArm.xRot=m.clock()<m.move().wind?-2.82f:-1.1f;leftArm.xRot=-1.75f;}
                    case IDLE->{}
                    default->rightArm.xRot=-1.58f;
                }
                hat.copyFrom(head);
            }
        },.58f);
    }
    protected void scale(LightMob m,PoseStack pose,float partial){
        float size=m.boss()?1.55f:m.mage()?1:1.17f;
        pose.scale(size,size,size);pose.translate(0,sit(m)*.6,0);
    }
    public ResourceLocation getTextureLocation(LightMob m){
        return ResourceLocation.fromNamespaceAndPath("sevenstars","textures/entity/"+(m.boss()?"phaethon":m.mage()?"lost_sorcerer":"light_guard")+".png");
    }
    void box(PoseStack p,MultiBufferSource b,Block block,double x,double y,double z,double w,double h,double d){
        p.pushPose();p.translate(x-w/2,y-h/2,z-d/2);p.scale((float)w,(float)h,(float)d);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(block.defaultBlockState(),p,b,LightTexture.FULL_BRIGHT,OverlayTexture.NO_OVERLAY);
        p.popPose();
    }
    public boolean shouldRender(LightMob m,net.minecraft.client.renderer.culling.Frustum f,double x,double y,double z){
        return m.boss()||super.shouldRender(m,f,x,y,z);
    }
    public void render(LightMob m,float yaw,float partial,PoseStack p,MultiBufferSource b,int light){
        super.render(m,yaw,partial,p,b,light);
        double age=m.tickCount+partial;
        if(m.stun()>0||m.boss()){
            boolean stun=m.stun()>0;
            int n=stun?3:12;
            for(int i=0;i<n;i++){
                var v=LightMob.radial(age*(stun?.17:.023)+Math.PI*2*i/n,stun?.45:.86);
                box(p,b,i%2==0?Blocks.GOLD_BLOCK:Blocks.GLOWSTONE,v.x,m.getBbHeight()+(stun?-.26:.16),v.z,.15,.17,.15);
            }
        }
        if(!m.boss())return;
        Vec3 delta=m.center().subtract(m.getPosition(partial));
        int t=m.clock()-m.move().wind;
        p.pushPose();p.translate(delta.x,delta.y,delta.z);
        if(m.move()==LightMob.Action.WHEEL){
            double height=t< -32?1+(t+48)*.58:t<80?10:Math.max(1,10-(t-80)*.45);
            box(p,b,Blocks.GOLD_BLOCK,0,height+1,0,.19,3.5,.19);
            box(p,b,Blocks.GLOWSTONE,0,height-.72,0,.38,.62,.38);
            if(t>=-32&&t<80)for(int i=0;i<8;i++){
                double angle=Math.PI*i/4+Math.max(0,t+partial)*Math.PI/120;
                Vec3 src=m.center().add(0,.65,0);
                double len=src.distanceTo(SunArt.clip(m,src,src.add(LightMob.radial(angle,22))));
                if(len<=3)continue;
                p.pushPose();p.mulPose(Axis.YP.rotation((float)-angle));
                double end=Math.min(len,12);
                box(p,b,t<0?Blocks.GOLD_BLOCK:Blocks.GLOWSTONE,(3+end)/2,.65,0,end-3,t<0?.045:.17,t<0?.06:.22);
                if(len>12){
                    box(p,b,Blocks.GOLD_BLOCK,(12+len)/2,.65,0,len-12,.12,.15);
                    box(p,b,Blocks.YELLOW_STAINED_GLASS,(12+len)/2,1.5,0,len-12,3,.09);
                }
                p.popPose();
            }
        }else if(m.move()==LightMob.Action.WALL){
            for(int i=0;i<4;i++){
                double dt=t+partial-i*27;
                if(dt< -27||dt>=27)continue;
                double x=-21+Math.max(0,dt)*1.65;
                for(int side:new int[]{-1,1}){
                    double edge=LightMob.gap(i)+side*2.5;
                    box(p,b,Blocks.GLOWSTONE,x,1.5,edge,.19,3,.19);
                    box(p,b,Blocks.ORANGE_STAINED_GLASS,x,2,(edge+side*21)/2,.18,4,21-edge*side);
                }
            }
        }
        p.popPose();
    }
}
