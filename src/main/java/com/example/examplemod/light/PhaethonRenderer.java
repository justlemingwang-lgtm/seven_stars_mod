package com.example.examplemod.light;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import static com.example.examplemod.light.SunMotion.*;
import static com.example.examplemod.light.LightMob.Action;
import static java.lang.Math.*;

public final class PhaethonRenderer extends EntityRenderer<LightMob> {
    static final ResourceLocation WHITE=ResourceLocation.fromNamespaceAndPath("sevenstars","textures/entity/spell_white.png");
    static final RenderType ARMOUR=RenderType.entityCutoutNoCull(WHITE);
    static final RenderType SHINE=RenderType.entityTranslucentEmissive(WHITE,false);
    PhaethonRenderer(EntityRendererProvider.Context context){super(context);shadowRadius=.72f;}
    @Override public ResourceLocation getTextureLocation(LightMob m){return WHITE;}
    @Override public boolean shouldRender(LightMob m,Frustum f,double x,double y,double z){
        return super.shouldRender(m,f,x,y,z)||m.motion()!=Action.IDLE;
    }
    record Stream(PoseStack.Pose pose,VertexConsumer out,int overlay,int light) implements SunMesh.Faces {
        private void vertex(Vec3 p,int color,int alpha){
            out.vertex(pose.pose(),(float)p.x,(float)p.y,(float)p.z)
                .color(color>>16&255,color>>8&255,color&255,alpha).uv(.5f,.5f)
                .overlayCoords(overlay).uv2(light).normal(pose.normal(),0,1,0).endVertex();
        }
        public void quad(Vec3 a,Vec3 b,Vec3 c,Vec3 d,int tint,double opacity){
            if(opacity<=.01)return;
            int alpha=(int)(255*min(1,opacity));
            vertex(a,tint,alpha);vertex(b,tint,alpha);vertex(c,tint,alpha);vertex(d,tint,alpha);
        }
    }
    static SunMesh shine(PoseStack pose,MultiBufferSource buffers){
        return new SunMesh(new Stream(pose.last(),buffers.getBuffer(SHINE),OverlayTexture.NO_OVERLAY,LightTexture.FULL_BRIGHT));
    }
    @Override public void render(LightMob m,float yaw,float partial,PoseStack pose,MultiBufferSource buffers,int light){
        super.render(m,yaw,partial,pose,buffers,light);
        Action action=m.motion();
        double t=max(0,m.clock()+partial);
        double age=m.tickCount+partial,death=m.deathTime>0?m.deathTime+partial:0;
        double stunned=m.stun()>0?min(ease(0,7,60-m.stun()+partial),ease(0,10,m.stun()-partial)):0;
        Vec3 pos=m.getPosition(partial),eye=new Vec3(0,m.getEyeHeight(),0),hub=m.center().subtract(pos);
        Vec3 direction=m.direction();
        double bodyYaw=Mth.rotLerp(partial,m.yBodyRotO,m.yBodyRot);
        double headYaw=Mth.rotLerp(partial,m.yHeadRotO,m.yHeadRot);
        double lock=action==Action.IDLE?0:ease(0,5,t)*(1-ease(end(action)-7,end(action),t));
        double heading=-bodyYaw+Mth.wrapDegrees(toDegrees(atan2(direction.x,direction.z))+bodyYaw)*lock;
        var base=SunMesh.WORLD.turn(heading,0);
        var knight=new SunKnight(base,action,t,age,m.eclipse(),stunned,death,m.walkAnimation.position(partial)*.61,
            m.walkAnimation.speed(partial),Mth.clamp(Mth.wrapDegrees(bodyYaw-headYaw),-48,48)*(1-lock),
            bell(m.hurtTime-partial,0,7,11));
        if(!m.isInvisible()){
            int overlay=OverlayTexture.pack(0,m.hurtTime>0);
            var armour=new SunMesh(new Stream(pose.last(),buffers.getBuffer(ARMOUR),overlay,light));
            knight.body(armour);
        }
        Vec3 from=eye,to=eye;
        if(action==Action.THRUST||action==Action.SLAM||action==Action.BEAM||action==Action.RETURN){
            if(m.released()){
                from=m.release().subtract(pos);to=m.impact().subtract(pos);
            }else{
                double range=action==Action.SLAM?9:action==Action.THRUST?6:24;
                to=SunArt.clip(m,pos.add(eye),pos.add(eye).add(direction.scale(range))).subtract(pos);
            }
        }
        new SolarArts(shine(pose,buffers),knight,hub,eye,from,to,
            (a,b)->SunArt.clip(m,a.add(pos),b.add(pos)).subtract(pos)).draw();
    }
}
