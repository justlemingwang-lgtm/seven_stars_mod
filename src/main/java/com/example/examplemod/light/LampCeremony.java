package com.example.examplemod.light;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.world.phys.Vec3;

import static com.example.examplemod.light.SunMesh.*;
import static com.example.examplemod.light.SunMotion.*;
import static java.lang.Math.*;

/** One timestamp from the server drives the five-second summons, including late arrivals. */
final class LampCeremony implements BlockEntityRenderer<Lamp.Heart> {
    @Override public boolean shouldRenderOffScreen(Lamp.Heart h){return h.arrival>0&&h.getLevel()!=null&&h.arrival>h.getLevel().getGameTime();}
    @Override public void render(Lamp.Heart h,float partial,PoseStack p,MultiBufferSource b,int light,int overlay){
        if(!shouldRenderOffScreen(h))return;
        double t=100-(h.arrival-h.getLevel().getGameTime())+partial;
        var m=PhaethonRenderer.shine(p,b);
        Vec3 lamp=new Vec3(.5,1.08,.5),spot=new Vec3(.5,.035,3.5);
        double strength=ease(0,16,t)*(1-ease(88,100,t));
        for(int i=0;i<8;i++){
            double a=TAU*i/8;
            var dir=LightMob.radial(a,1);
            Vec3 far=lamp.add(0,-1.03,0).add(dir.scale(16));
            var close=lamp.add(dir.scale(.76));
            double v=ease(3*i,50+3*i,t);
            m.ray(far,far.lerp(close,v),.047,PALE,strength);
            m.flare(far.lerp(close,v),.35,GOLD,strength);
            var q=spot.add(LightMob.radial(a+t*.035,2.4-v*.9));
            m.ray(q,q.add(0,ease(32,73,t)*(3.9+cos(a*2)),0),.063,i%2==0?PALE:AZURE,strength);
            m.arc(spot,X,Z,3,.138,a-t*.019,.57,9,GOLD,strength);
        }
        if(t>40){
            double y=1.46+12*(1-ease(49,99,t));
            var hand=spot.add(.71,y,-.36);
            var tilt=dir(-14*ease(74,100,t),90-26*ease(74,100,t));
            m.lance(hand,new Vec3(-tilt.x,tilt.y,-tilt.z),X,1,AZURE,ease(40,54,t));
            m.ray(spot,spot.add(0,19,0),.33*strength,GOLD,.5*strength);
            for(int i=0;i<12;i++){
                var a=i*TAU/12+t*.04;
                var q=spot.add(0,y+1.07,0).add(polar(X,Y,a,1.05));
                m.kite(q,polar(X,Y,a,.25),polar(X,Y,a+PI/2,.085),PALE,strength);
            }
        }
    }
}
