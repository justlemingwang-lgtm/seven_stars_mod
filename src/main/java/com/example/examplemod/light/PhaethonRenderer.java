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
    static final ResourceLocation ATLAS=ResourceLocation.fromNamespaceAndPath("sevenstars","textures/entity/solar_pixels.png");
    static final RenderType ARMOUR=RenderType.entityCutoutNoCull(ATLAS);
    static final RenderType SHINE=RenderType.entityTranslucentEmissive(ATLAS,false);
    PhaethonRenderer(EntityRendererProvider.Context context){super(context);shadowRadius=.72f;}
    @Override public ResourceLocation getTextureLocation(LightMob m){return ATLAS;}
    @Override public boolean shouldRender(LightMob m,Frustum f,double x,double y,double z){
        return super.shouldRender(m,f,x,y,z)||m.motion()!=Action.IDLE;
    }
    record Stream(PoseStack.Pose pose,VertexConsumer out,int overlay,int light) implements SunMesh.Faces {
        private void vertex(Vec3 p,int color,int alpha,float u,float v){
            out.vertex(pose.pose(),(float)p.x,(float)p.y,(float)p.z)
                .color(color>>16&255,color>>8&255,color&255,alpha).uv(u,v)
                .overlayCoords(overlay).uv2(light).normal(pose.normal(),0,1,0).endVertex();
        }
        public void tile(SunMesh.Tile tile,Vec3 a,Vec3 b,Vec3 c,Vec3 d,int tint,double opacity){
            if(opacity<=.01)return;
            int alpha=(int)(255*min(1,opacity));
            float u=(tile.ordinal()%4)*.25f,v=(tile.ordinal()/4)*.25f;
            // Inset just inside the first/last texel to avoid neighbouring cells.
            float lo=.001f,hi=.249f;
            vertex(a,tint,alpha,u+lo,v+hi);vertex(b,tint,alpha,u+hi,v+hi);
            vertex(c,tint,alpha,u+hi,v+lo);vertex(d,tint,alpha,u+lo,v+lo);
        }
    }
    static SunMesh shine(PoseStack pose,MultiBufferSource buffers){
        return new SunMesh(new Stream(pose.last(),buffers.getBuffer(SHINE),OverlayTexture.NO_OVERLAY,LightTexture.FULL_BRIGHT));
    }
    @Override public void render(LightMob m,float yaw,float partial,PoseStack pose,MultiBufferSource buffers,int light){
        super.render(m,yaw,partial,pose,buffers,light);
        Action action=m.motion();
        // Snap poses to game ticks. Keep world positions and facing interpolated.
        double t=max(0,m.clock());
        double age=m.tickCount&~1,death=m.deathTime;
        double stunned=m.stun()>0?min(ease(0,7,com.example.examplemod.qi.QiCollapse.TICKS-m.stun()+partial),ease(0,10,m.stun()-partial)):0;
        Vec3 pos=m.getPosition(partial),eye=new Vec3(0,m.getEyeHeight(),0),hub=m.center().subtract(pos);
        Vec3 direction=m.direction();
        double bodyYaw=Mth.rotLerp(partial,m.yBodyRotO,m.yBodyRot);
        double headYaw=Mth.rotLerp(partial,m.yHeadRotO,m.yHeadRot);
        double lock=action==Action.IDLE?0:ease(0,5,t)*(1-ease(end(action)-7,end(action),t));
        double heading=-bodyYaw+Mth.wrapDegrees(toDegrees(atan2(direction.x,direction.z))+bodyYaw)*lock;
        var base=SunMesh.WORLD.turn(heading,0);
        var knight=new SunKnight(base,action,t,age,m.eclipse(),stunned,death,m.walkAnimation.position(0)*.61,
            m.walkAnimation.speed(0),Mth.clamp(Mth.wrapDegrees(bodyYaw-headYaw),-48,48)*(1-lock),
            bell(m.hurtTime,0,7,11));
        if(!m.isInvisible()){
            int overlay=OverlayTexture.pack(0,m.hurtTime>0);
            var armour=new SunMesh(new Stream(pose.last(),buffers.getBuffer(ARMOUR),overlay,light));
            knight.body(armour);
        }
        Vec3 from=eye,to=eye;
        if(action==Action.THRUST||action==Action.SLAM||action==Action.BEAM||action==Action.RETURN
                ||action==Action.PLUNGE||action==Action.RUSH){
            if(m.released()){
                from=m.release().subtract(pos);to=m.impact().subtract(pos);
            }else{
                double range=switch(action){
                    case SLAM->9;case THRUST->6;case RUSH->7;case PLUNGE->36;default->24;
                };
                to=SunArt.clip(m,pos.add(eye),pos.add(eye).add(direction.scale(range))).subtract(pos);
            }
        }
        new SolarArts(shine(pose,buffers),knight,hub,eye,from,to,m.mark().subtract(pos),
            (a,b)->SunArt.clip(m,a.add(pos),b.add(pos)).subtract(pos)).draw();
    }
}
