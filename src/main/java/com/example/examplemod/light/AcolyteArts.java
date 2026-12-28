package com.example.examplemod.light;

import net.minecraft.world.phys.Vec3;
import static com.example.examplemod.light.LightMob.Action;
import static com.example.examplemod.light.SunMesh.*;
import static com.example.examplemod.light.SunMotion.*;
import static java.lang.Math.*;

/** The hit line appears on the damage tick. Moving pixels on it are light, not extra hits. */
record AcolyteArts(SunMesh m,Axes base,Vec3 hand,Vec3 end) {
    static void dizzy(SunMesh m,int age,double height){
        for(int i=0;i<3;i++){
            double a=(age/2)*.33+TAU*i/3;
            Vec3 p=LightMob.radial(a,.43).add(0,height+.12+.09*sin(a*2),0);
            m.cross(Tile.STAR,p,WORLD,.25,.32,i==1?PALE:GOLD,1);
        }
    }
    void draw(Action action,int t,boolean fired){
        int dt=t-action.wind;
        double charge=ease(0,action.wind-1,t);
        switch(action){
            case STAFF,SWEEP->sweep(action==Action.STAFF,dt,charge);
            case BURST,RAY->wave(action==Action.RAY,dt,charge,fired);
            case CHAIN->chain(dt,charge,fired);
            case CHOP->chop(dt,charge,fired);
            case WEIGH->weigh(dt,charge,fired);
            case BLESS->bless(dt,charge);
            default->{}
        }
    }
    private void scatter(Vec3 center,int dt,double size,int color){
        if(dt<0||dt>=7)return;
        double k=dt/7.;
        for(int i=0;i<7;i++){
            Vec3 p=center.add(LightMob.radial(i*2.4,size*k)).add(0,(i%3-.8)*size*k,0);
            m.flare(p,size*(1-k)*.24,i%2==0?color:HOT,1-k);
        }
    }
    private void sweep(boolean rod,int dt,double charge){
        double range=rod?2.8:3.5,amount=dt<0?charge:1-ease(0,7,dt);
        int tint=rod?EMBER:PALE;
        if(amount<=0)return;
        m.flare(hand,.24*amount,tint,amount);
        Vec3 floor=new Vec3(0,.051,0);
        m.arc(floor,base.z(),base.x(),range,.085,-1.4,2.8,14,tint,.8*amount);
        double progress=ease(rod?-3:-5,1,dt);
        if(progress<=0)return;
        Vec3 origin=new Vec3(0,rod?1:1.23,0);
        int n=(int)ceil(progress*10);
        for(int i=max(0,n-6);i<n;i++){
            double a=-1.4+i*.28;
            Vec3 v=polar(base.z(),base.x(),a,1),u=polar(base.z(),base.x(),a+.28,1);
            Vec3 q=origin.add(v.scale(range)),r=origin.add(u.scale(range));
            double f=amount*(1-(n-i-1)/6.);
            m.out.tile(Tile.SLASH,origin.add(v.scale(.46)),q,r,origin.add(u.scale(.46)),tint,f);
            m.ray(q,r,.095,HOT,f);
            m.flare(r,.17,tint,f);
        }
    }
    private void wave(boolean guard,int dt,double charge,boolean fired){
        Vec3 delta=end.subtract(hand);
        if(delta.lengthSqr()<.001)return;
        Axes beam=along(delta,base.x());
        int tint=guard?GOLD:AZURE;
        if(!fired){
            double r=charge*(guard?.52:.31);
            Vec3 pivot=hand.add(beam.y().scale(.23));
            m.flare(pivot,r,tint,1);
            if(guard){
                m.sprite(Tile.SIGIL,pivot,beam.x().scale(r),beam.z().scale(r),PALE,charge);
                m.ray(pivot,end,.044,PALE,charge);
            }else m.cross(Tile.BOLT,pivot,beam,r*1.6,r*2,HOT,charge);
            return;
        }
        int duration=guard?10:5;
        double f=1-ease(1,duration,dt);
        if(f<=0)return;
        m.beam(hand,end,(guard?.61:.31)*f,tint,.82*f);
        double len=delta.length();
        for(int i=0;i<(guard?3:1);i++){
            double at=guard?(.21+i*.26+min(dt,4)*.052):.32+.145*dt;
            double size=min(guard?1.52:1.13,2*len*min(at,1-at));
            if(size>0)m.cross(Tile.BOLT,hand.lerp(end,at),beam,size,size,HOT,f);
        }
        m.flare(end,(guard?.7:.41)*f,tint,f);
        scatter(end,dt,guard?1.13:.63,tint);
    }
    private void chain(int dt,double charge,boolean fired){
        if(!fired){
            for(int i=0;i<4;i++){
                double a=i*PI/2+dt*.27;
                Vec3 p=hand.add(polar(base.x(),Y,a,.36*charge));
                m.sprite(Tile.LINK,p,polar(base.x(),Y,a,.2),polar(base.x(),Y,a+PI/2,.17),PALE,charge);
            }
            return;
        }
        if(dt>=8)return;
        Vec3 tip=end.lerp(hand,ease(2,8,dt));
        int n=max(1,(int)ceil(tip.distanceTo(hand)/.27));
        var axis=along(tip.subtract(hand),base.x());
        for(int i=0;i<n;i++){
            double k=(i+.5)/n;
            Vec3 point=hand.lerp(tip,k).add(0,-.18*sin(PI*k)*ease(1,5,dt),0);
            m.cross(Tile.LINK,point,axis,i%2==0?.4:.26,.33,i%2==0?0xbcaede:PALE,1);
        }
        m.flare(tip,.28,EMBER,1);scatter(end,dt,.7,INDIGO);
    }
    private void chop(int dt,double charge,boolean fired){
        if(dt>6)return;
        double fall=ease(-3,0,dt),f=fired?1-ease(1,6,dt):charge;
        Vec3 head=hand.add(0,.49*(1-fall),0);
        m.cross(Tile.AXE,head,base,1.31,1.35,0xffcd89,f);
        if(!fired)return;
        Vec3 down=end.add(0,-.39,0),up=end.add(0,1.09,0);
        m.ribbon(Tile.SLASH,down,up,base.x().scale(.77),EMBER,f);
        m.ray(down,up,.121,HOT,f);
        Vec3 edge=head;
        for(int i=1;i<=5;i++){
            Vec3 next=head.lerp(end,i/5.).add(0,.87*sin(i*PI/5),0);
            m.ribbon(Tile.SLASH,edge,next,Y.scale(.45),EMBER,f);
            m.ray(edge,next,.061,PALE,f);
            edge=next;
        }
        scatter(end,dt,1,EMBER);
    }
    private void weigh(int dt,double charge,boolean fired){
        double f=fired?1-ease(1,7,dt):charge;
        if(f<=0)return;
        Vec3 mark=base.offset(0,2.52,.08);
        double angle=dt<0?sin(dt*.34)*.26:0;
        m.sprite(Tile.SCALES,mark,polar(base.x(),Y,angle,.62),polar(base.x(),Y,angle+PI/2,.62),PALE,f);
        if(!fired)return;
        m.ray(hand,end,.067,PALE,f);
        for(int i=1;i<5;i++){
            Vec3 p=hand.lerp(end,i/5.);
            m.sprite(Tile.GEM,p,base.x().scale(.12),Y.scale(.21),i%2==0?GOLD:AZURE,f);
        }
        m.sprite(Tile.SIGIL,end,base.x().scale(.67),Y.scale(.67),GOLD,f);
        for(int s:new int[]{-1,1}){
            var p=end.add(base.x().scale(s*(.22+.086*dt)));
            m.ray(p.add(0,.81,0),p.add(0,-.74,0),.089,AZURE,f);
        }
        scatter(end,dt,1.07,GOLD);
    }
    private void bless(int dt,double charge){
        double f=dt<0?charge:1-ease(4,22,dt);
        if(f<=0)return;
        var sun=base.offset(0,2.93,.04);
        m.sprite(Tile.SIGIL,sun,base.x().scale(.81*f),Y.scale(.81*f),PALE,f);
        m.flare(sun,.46*f,HOT,f);
        for(int s:new int[]{-1,1}){
            Vec3 root=base.offset(.31*s,1.62,-.34);
            for(int i=0;i<4;i++){
                var end=root.add(base.offset(s*(1.47-.14*i),1.21-.47*i,-.2).scale(f));
                m.ribbon(Tile.PLUME,root,end,Y.scale(.43),i%2==0?AZURE:PALE,f);
            }
        }
        if(dt<0){
            m.ring(new Vec3(0,.059,0),1.87-charge,.13,PALE,charge);
            return;
        }
        double r=10*ease(-1,14,dt);
        m.ring(new Vec3(0,.053,0),r,.17,AZURE,f);
        for(int i=0;i<16;i++){
            Vec3 p=LightMob.radial(i*TAU/16,r).add(0,.28+dt*.061,0);
            m.cross(Tile.CROSS,p,WORLD,.55,.55,PALE,f);
        }
    }
}
