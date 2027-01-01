package com.example.examplemod.light;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.EntityRenderersEvent;
import static com.example.examplemod.light.LightMob.Action;
import static com.example.examplemod.light.Radiance.*;
import static com.example.examplemod.light.SunMotion.*;
import static java.lang.Math.*;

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
    private static final ResourceLocation MAGE_SKIN=ResourceLocation.fromNamespaceAndPath("sevenstars","textures/entity/lost_sorcerer.png");
    private static final ResourceLocation GUARD_SKIN=ResourceLocation.fromNamespaceAndPath("sevenstars","textures/entity/light_guard.png");
    private static float rad(double degrees){return (float)toRadians(degrees);}
    private static float scaleOf(LightMob m){return m.mage()?1:1.17f;}
    private static float sit(LightMob m){return (float)AcolyteMotion.sit(m.mage(),m.stun());}

    LightRenderer(EntityRendererProvider.Context c){
        super(c,new HumanoidModel<LightMob>(c.bakeLayer(ModelLayers.PLAYER)){
            // The per-action clips already include the swing and its recovery.
            @Override protected void setupAttackAnimation(LightMob m,float age){}
            @Override public void setupAnim(LightMob m,float walk,float strength,float age,float yaw,float pitch){
                head.resetPose();body.resetPose();rightArm.resetPose();leftArm.resetPose();
                rightLeg.resetPose();leftLeg.resetPose();
                super.setupAnim(m,walk,strength,m.tickCount&~1,yaw,pitch);
                if(m.stun()>0){
                    float f=sit(m);
                    int elapsed=com.example.examplemod.qi.QiCollapse.TICKS-m.stun();
                    double shake=sin(elapsed*(elapsed<16?1.1:.22));
                    head.yRot=(float)(shake*(elapsed<16?.84:.29));
                    head.zRot=.24f*f;
                    head.xRot=.52f*f;body.xRot=.31f*f;
                    rightLeg.xRot=leftLeg.xRot=-1.48f*f;rightLeg.yRot=-.34f*f;leftLeg.yRot=.34f*f;
                    rightArm.xRot=-.49f*f;leftArm.xRot=-.7f*f;
                    rightArm.zRot=.38f*f;leftArm.zRot=-.28f*f;
                }else{
                    Action action=m.motion();
                    var pose=AcolyteMotion.sample(action,m.clock());
                    double hurt=bell(m.hurtTime,0,7,11);
                    body.xRot=rad(pose.lean()-hurt*13);
                    body.yRot=rad(pose.turn()+hurt*(m.mage()?11:5));
                    head.xRot+=rad(pose.nod()-hurt*16);
                    head.zRot=rad((m.mage()?5*sin((m.tickCount/2)*.24):0)+hurt*7);
                    if(pose!=AcolyteMotion.REST){
                        rightArm.xRot=rad(pose.arm());
                        rightArm.yRot=rad(pose.across());
                        rightArm.zRot=rad(pose.spread());
                        leftArm.xRot=rad(pose.free());
                        leftArm.yRot=rad(-pose.open()*.49);
                        leftArm.zRot=rad(pose.open());
                        rightLeg.xRot=rad(pose.step());leftLeg.xRot=-rightLeg.xRot;
                        if(action==Action.BLESS||action==Action.WEIGH){
                            rightArm.yRot=rad(pose.spread());
                            leftArm.yRot=-rightArm.yRot;
                            rightArm.zRot=leftArm.zRot=0;
                        }
                    }else if(m.mage()){
                        rightArm.xRot-=.58f;leftArm.zRot-=.21f;
                    }else rightArm.xRot=rightArm.xRot*.38f-.84f;
                    rightArm.xRot-=.24f*(float)hurt;
                }
                // Rotate the shoulder pivots with the chest. Leave the hips at the feet.
                rightArm.x=-5*Mth.cos(body.yRot);leftArm.x=-rightArm.x;
                rightArm.z=5*Mth.sin(body.yRot);leftArm.z=-rightArm.z;
                hat.copyFrom(head);
            }
        },.58f);
    }
    @Override protected void scale(LightMob m,PoseStack pose,float partial){
        float size=scaleOf(m);
        pose.scale(size,size,size);pose.translate(0,sit(m)*.6,0);
    }
    @Override public ResourceLocation getTextureLocation(LightMob m){return m.mage()?MAGE_SKIN:GUARD_SKIN;}
    @Override public boolean shouldRender(LightMob m,Frustum f,double x,double y,double z){
        return super.shouldRender(m,f,x,y,z)||m.motion()!=Action.IDLE;
    }
    @Override public void render(LightMob m,float yaw,float partial,PoseStack p,MultiBufferSource b,int light){
        super.render(m,yaw,partial,p,b,light);
        if(m.isInvisible()||m.deathTime>0||m.motion()==Action.IDLE&&m.stun()==0)return;
        var mesh=PhaethonRenderer.shine(p,b);
        if(m.stun()>0){
            AcolyteArts.dizzy(mesh,m.tickCount,m.getBbHeight()-scaleOf(m)*sit(m)*.6);
            return;
        }
        var base=SunMesh.WORLD.turn(-Mth.rotLerp(partial,m.yBodyRotO,m.yBodyRot),0);
        // Use the actual posed model pivot, including recoil, for the casting hand.
        var handPose=new PoseStack();
        model.rightArm.translateAndRotate(handPose);
        var hand=handPose.last().pose().transformPosition(0,.625f,0,new org.joml.Vector3f());
        Vec3 palm=base.offset(hand.x,1.501-hand.y,-hand.z).scale(scaleOf(m));
        Vec3 pos=m.getPosition(partial),eye=new Vec3(0,m.getEyeHeight(),0);
        double range=switch(m.motion()){
            case RAY->9; case CHAIN,BURST->5; case WEIGH,CHOP->3.2; default->0;
        };
        Vec3 to=eye;
        if(m.released()){
            to=m.impact().subtract(pos);
        }else if(range>0){
            to=SunArt.clip(m,pos.add(eye),pos.add(eye).add(m.direction().scale(range))).subtract(pos);
        }
        new AcolyteArts(mesh,base,palm,to).draw(m.motion(),max(0,m.clock()),m.released());
    }
}
