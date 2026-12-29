package com.example.examplemod.light;

import net.minecraft.world.phys.Vec3;
import java.util.function.BiFunction;

import static com.example.examplemod.light.SunMesh.*;
import static com.example.examplemod.light.SunMotion.*;
import static com.example.examplemod.light.LightMob.Action;
import static java.lang.Math.*;

/** Local space for the caster, fixed world axes for hazards. No particle setting dependency. */
final class SolarArts {
    final SunMesh m;
    final SunKnight actor;
    final Axes base;
    final double t,dt,age;
    final int jewel;
    final Vec3 hub,eye,start,end,mark;
    final BiFunction<Vec3,Vec3,Vec3> clip;
    SolarArts(SunMesh mesh,SunKnight knight,Vec3 hub,Vec3 eye,Vec3 start,Vec3 end,Vec3 mark,
              BiFunction<Vec3,Vec3,Vec3> clip){
        this.m=mesh;actor=knight;base=actor.base;
        t=actor.t;dt=t-actor.action.wind;age=actor.age;jewel=actor.jewel;
        this.hub=hub;this.eye=eye;this.start=start;this.end=end;this.clip=clip;this.mark=mark;
    }
    Vec3 at(double x,double y,double z){return base.offset(x,y,z);}
    void draw(){
        crown();
        if(actor.death>0){
            burst(at(0,1.5,0),actor.death,3.1,PALE,28);
            m.ray(at(0,0,0),at(0,14,0),.07+actor.death*.032,GOLD,bell(actor.death,1,10,20));
            return;
        }
        if(actor.stagger>0)return;
        switch(actor.action){
            case THRUST->thrust();
            case SLAM->slam();
            case BEAM->corridor();
            case RETURN->recall();
            case WHEEL->chariot();
            case RAIN->rosefall();
            case SUN->benediction();
            case WALL->gates();
            case PHASE->eclipse();
            case RUSH->rush();
            case PLUNGE->plunge();
            case VERDICT->verdict();
            default->{}
        }
    }
    void crown(){
        double split=actor.action==Action.PHASE?bell(t,16,58,88):0;
        double crack=actor.stagger+ease(0,12,actor.death);
        var p=actor.crown().add(0,.036*sin(age*.082)-.3*crack,0);
        for(int i=0;i<12;i++){
            double a=TAU*i/12+age*.009;
            var n=polar(base.x(),Y,a,1);
            var side=polar(base.x(),Y,a+PI*.5,1);
            var offset=p.add(base.x().scale(signum(cos(a))*split*.94))
                .add(n.scale(crack*(.34+i%3*.25))).add(0,crack*sin(age*.23+i),0);
            int c=actor.dark?i%3==0?EMBER:0xed8e50:i%3==0?PALE:GOLD;
            m.sprite(Tile.GLASS,offset.add(n.scale(.89)),side.scale(.21),n.scale(.113),c,.96);
            var edge=offset.add(n.scale(1.06));
            m.kite(edge,side.scale(.061),n.scale(i%3==0?.34:.14),c,.96);
            if(i%3==0)m.flare(edge,.123,jewel,.93);
        }
        if(actor.stagger>.04){
            for(int i=0;i<5;i++){
                double a=TAU*i/5;
                Vec3 v=LightMob.radial(a,1.1);
                m.ray(v.scale(.32).add(0,.035,0),v.add(0,.035,0),.03,EMBER,actor.stagger);
            }
        }
    }
    void burst(Vec3 p,double time,double size,int color,int count){
        if(time<0||time>=18)return;
        double k=time/18,f=1-k;
        for(int i=0;i<count;i++){
            double a=i*2.399963;
            Vec3 at=p.add(LightMob.radial(a,size*(.3+.14*(i%5))*k)).add(0,size*(1+i%4*.37)*k*f*1.6,0);
            m.kite(at,LightMob.radial(a+time*.21,.079*f),Y.scale(.21*f),i%3==0?HOT:color,f);
        }
    }
    void lane(double width){
        lane(width,dt);
    }
    void lane(double width,double dt){
        Vec3 d=end.subtract(start),side=base.x().scale(width);
        double ready=ease(-13,-1,dt);
        if(dt>=0||d.lengthSqr()<.01)return;
        Vec3 ground=new Vec3(0,.042,0),to=ground.add(d.x,0,d.z);
        m.strip(ground,to,side,EMBER,.08+.1*ready);
        for(int s:new int[]{-1,1}){
            var off=side.scale(s);
            m.strip(ground.add(off),to.add(off),base.x().scale(.018+ready*.016),GOLD,.91);
        }
        for(int i=0;i<3;i++){
            double z=((t*.044+i/3.)%1)*ground.distanceTo(to);
            Vec3 p=at(0,.064,z);
            for(int s:new int[]{-1,1})m.ray(p,p.add(at(.55*width*s,0,-.24)),.044,PALE,.86);
        }
    }
    void cut(double begin,double stop,double trail){
        double finish=min(stop,t),from=max(begin,t-trail);
        if(from>=finish)return;
        int steps=(int)ceil(finish-from);
        for(int i=0;i<steps;i++){
            Key a=sample(actor.action,from+(finish-from)*i/steps),b=sample(actor.action,from+(finish-from)*(i+1)/steps);
            Vec3 p=a.tip(),q=b.tip();
            p=at(p.x,p.y,p.z);q=at(q.x,q.y,q.z);
            double f=(i+1.)/steps*unit((stop+trail-t)/trail);
            Vec3 v=a.hand().add(a.shaft().scale(1.71)),w=b.hand().add(b.shaft().scale(1.71));
            m.out.tile(Tile.SLASH,at(v.x,v.y,v.z),p,q,at(w.x,w.y,w.z),jewel,.94*f);
            m.ray(p,q,.078,PALE,f);
        }
    }
    void rush(){
        if(t<12){
            double f=ease(0,8,t);
            Vec3 p=at(0,.05,0),q=new Vec3(mark.x,.05,mark.z);
            m.ribbon(Tile.STREAM,p,q,base.x().scale(.78),GOLD,f);
            m.flare(actor.hand(),.52,PALE,f);
        }else if(t<28){
            for(int side:new int[]{-1,1}){
                for(int i=0;i<3;i++){
                    Vec3 p=at(side*(.38+.16*i),.24+.37*i,0);
                    m.ribbon(Tile.STREAM,p.add(at(0,.31,-2.9+i*.41)),p,Y.scale(.42),i==0?jewel:PALE,.84);
                }
            }
        }
        if(t>=19&&t<35){
            double f=bell(t,19,29,35);
            m.arc(at(0,.07,0),base.z(),base.x(),4,.14,-1.4,2.8,15,EMBER,f);
            m.arc(at(0,.045,0),base.z(),base.x(),4,4,-1.4,2.8,15,COPPER,.18*f);
            cut(25,32,4);
        }
        if(t>=33&&t<45){
            lane(.6,t-45);
            m.flare(actor.hand().add(actor.shaft().scale(2.4)),.42,AZURE,ease(33,42,t));
        }
        if(t>=45&&t<56){
            double f=1-ease(45,56,t);
            m.beam(actor.hand(),end,.74*f,jewel,f);
            burst(end,t-45,1.48,PALE,13);
        }
    }
    void danger(Vec3 p,double left,double duration,int color){
        Vec3 floor=p.add(0,.064,0);
        double k=unit(left/duration);
        m.ring(floor,3.5,.15,color,1);
        m.ring(floor.add(0,.013,0),3.5*k,.095,HOT,.94);
        m.sprite(Tile.SIGIL,floor.add(0,.024,0),X.scale(2.4),Z.scale(2.4),color,.55);
        for(int i=0;i<12;i++){
            double a=i*TAU/12;
            Vec3 at=floor.add(LightMob.radial(a,3.42));
            m.cross(Tile.HEAD,at.add(0,.63+.31*k,0),WORLD,.61,1.36,i%3==0?PALE:color,1);
        }
    }
    void plunge(){
        if(t>=12&&t<43){
            for(int side:new int[]{-1,1})for(int i=0;i<5;i++){
                Vec3 root=at(.29*side,2.14-.14*i,-.29);
                Vec3 tip=root.add(at(side*(2.52-i*.29),1.1-i*.44,-.62));
                m.ribbon(Tile.PLUME,root,tip,Y.scale(.61),i%2==0?PALE:jewel,bell(t,12,22,43));
            }
        }
        if(t>=21&&t<40){
            Vec3 muzzle=actor.hand().add(actor.shaft().scale(1.86));
            if(t<34){
                m.ray(start,end,.062,PALE,1);
                m.flare(muzzle,.53,GOLD,ease(21,32,t));
                m.flare(end,.32,EMBER,1);
            }else{
                m.beam(start,end,1.07,PALE,1-ease(34,40,t));
                burst(end,t-34,1.74,jewel,12);
            }
        }
        if(t>=32&&t<56)danger(mark,56-t,24,EMBER);
        if(t>=42&&t<56){
            Vec3 tip=actor.hand().add(actor.shaft().scale(2.4));
            m.beam(tip,at(0,4.83,-1.92),1.04,jewel,.82);
            m.flare(tip,.68,HOT,1);
        }
        if(t>=56&&t<74){
            double k=unit((t-56)/18);
            Vec3 p=mark.lengthSqr()<=2.25?mark:Vec3.ZERO;
            burst(p,t-56,3.6,EMBER,22);
            m.ring(p.add(0,.086,0),3.5*ease(55,65,t),.32,PALE,1-k);
        }
    }
    void verdict(){
        double power=ease(0,16,t)*(1-ease(48,64,t));
        Vec3 sun=at(0,3.92,-.34);
        m.sprite(Tile.SIGIL,sun,base.x().scale(1.25),Y.scale(1.25),EMBER,power);
        m.flare(sun,.71,PALE,power);
        if(t<16||t>=68)return;
        if(dt<0){
            danger(mark,-dt,32,INDIGO);
            for(int i=0;i<8;i++){
                double a=i*PI/4+t*.041;
                Vec3 p=mark.add(LightMob.radial(a,2.63)).add(0,1.54,0);
                m.sprite(Tile.LINK,p,LightMob.radial(a+PI/2,.46),Y.scale(.57),GOLD,.85);
            }
        }else{
            Vec3 foot=mark.add(0,.11,0),top=clip.apply(foot,foot.add(0,9,0));
            double f=1-ease(4,20,dt);
            for(int i=0;i<8;i++){
                var off=LightMob.radial(TAU*i/8,2.78*f);
                m.beam(foot.add(off),top.add(off),.86,i%2==0?PALE:INDIGO,f);
            }
            m.beam(foot,top,1.56,HOT,f);burst(foot,dt,3.5,GOLD,26);
        }
    }
    void thrust(){
        if(dt<0){lane(.55);m.flare(actor.hand().add(actor.shaft().scale(2.4)),.28*ease(3,17,t),HOT,1);}
        if(dt>=0&&dt<9){
            Vec3 a=actor.hand(),b=end;
            double k=dt/9;
            m.beam(a.lerp(b,k),b,.57*(1-k),PALE,1-k);
            for(int i=0;i<4;i++){
                var u=polar(base.x(),Y,i*PI/2+k*2,.36*(1-k));
                m.ray(a.add(u),b,.066,GOLD,1-k);
            }
            burst(b,dt,1.1,GOLD,9);
        }
        // Half-moon follows the blade across the second, 160 degree hit.
        cut(26,37,5.5);
        if(dt>6&&dt<21){
            double at=-1.39,span=2.78;
            double f=bell(dt,6,14,21);
            m.arc(at(0,.051,0),base.z(),base.x(),3.7,.099,at,span,32,PALE,f);
            m.arc(at(0,.049,0),base.z(),base.x(),3.58,3.45,at,span,32,COPPER,.16*f);
            if(dt>=13)m.arc(at(0,1.25,0),base.z(),base.x(),3.55,.39,at,span*ease(13,18,dt),32,PALE,.72*f);
        }
    }
    void slam(){
        lane(1);cut(18,25,7);
        if(dt<0){
            m.ray(actor.hand(),actor.hand().add(actor.shaft().scale(2.52)),.19,EMBER,ease(9,22,t)*.67);
            return;
        }
        Vec3 floor=new Vec3(start.x,.037,start.z),d=end.subtract(start).multiply(1,0,1);
        double len=d.length();
        if(dt<20)for(int i=0;i<18;i++){
            double z=(i+.2)/18;
            double delay=dt-4*z,k=bell(delay,-.5,2,14);
            var p=floor.add(d.scale(z)).add(at(.15*sin(i*17),0,0));
            if(dt<14)m.ray(p,p.add(at(.22*cos(i),.015,len/18+.1)),.137*(1-dt/15),HOT,1-dt/15);
            if(k<=0)continue;
            int side=i%2==0?-1:1;
            var edge=p.add(at(side*(.47+.23*sin(i*3.44)),0,0));
            m.ray(p,edge,.061,GOLD,k);
            var splinter=along(Y.add(at(.44*side,0,.15)),base.x());
            m.tapered(splinter,edge.add(0,k*.34,0),.29,k*(.58+.51*abs(sin(i*13))),.38,.39,i%3==0?COPPER:0x806058,k);
        }
        burst(floor.add(d.scale(.25)),dt,2.75,EMBER,17);
        if(dt>18)burst(actor.hand(),dt-20,1.1,GOLD,7);
    }
    void corridor(){
        Vec3 d=end.subtract(start);
        double len=d.length();
        if(len<.03)return;
        var section=along(d,base.x());
        var u=section.x();var v=section.z();
        double f=dt<0?ease(0,13,t):1-ease(3,17,dt);
        if(f<=0)return;
        Vec3 emitter=actor.hand().add(actor.shaft().scale(2.29));
        var muzzle=emitter.lerp(start.add(d.scale(min(1,2.56/len))),.32);
        if(dt<0){lane(.75);m.ray(start,end,.034,PALE,f);}
        for(int i=0;i<3;i++){
            var p=muzzle.add(d.normalize().scale(i*.35*f));
            double r=(1.08-.22*i)*f;
            m.sprite(Tile.SIGIL,p,polar(u,v,age*.07,r),polar(u,v,age*.07+PI/2,r),i==1?jewel:GOLD,f);
            for(int k=0;k<4;k++){
                double a=TAU*k/4+(i%2==0?1:-1)*t*.086;
                m.kite(p.add(polar(u,v,a,r)),polar(u,v,a,.26),polar(u,v,a+PI/2,.091),HOT,f);
            }
        }
        if(dt<0)return;
        m.beam(muzzle,end,1.36*f,PALE,f);
        int sparks=(int)ceil(len/2);
        for(int i=0;i<sparks;i++){
            double z=(i+dt%4*.25)/sparks;
            Vec3 p=muzzle.lerp(end,z);
            m.cross(Tile.BOLT,p,section,.94*f,min(1.6,len/sparks),i%2==0?jewel:HOT,f);
            m.flare(p.add(polar(u,v,i*PI/2,.5*f)),.21*f,GOLD,f);
        }
        m.flare(end,f*1.14,PALE,f);burst(end,dt,2,jewel,16);
    }
    void recall(){
        if(dt<0){
            lane(.5);
            for(int i=0;i<3;i++)m.arc(end,base.x(),Y,.52+.2*i,.049,t*.1+i*2.1,1.5,10,jewel,ease(0,10,t));
            return;
        }
        if(dt>=36){burst(actor.hand(),dt-36,1,PALE,9);return;}
        Vec3 axis=end.subtract(start).normalize();
        Vec3 embedded=end.subtract(axis.scale(2.22));
        Vec3 p=start.lerp(embedded,ease(0,3,dt)).lerp(actor.hand(),ease(31,36,dt));
        var direction=axis.lerp(actor.shaft(),ease(31,36,dt)).normalize();
        m.lance(p,direction,base.x(),1,jewel,1);
        burst(end,dt-2,1.36,GOLD,12);
        double warning=ease(21,32,dt);
        var draw=actor.hand();
        m.ray(draw,p,.026+.06*warning,PALE,.83);
        m.ray(draw,end,.04+.22*warning,jewel,.18+.47*warning);
        for(int i=0;i<12;i++){
            var v=draw.lerp(p,1-(i/12.+dt*.032)%1);
            m.kite(v,base.x().scale(.077),Y.scale(.135),i%2==0?GOLD:HOT,.81);
        }
    }

    void chariot(){
        if(t<13)return;
        if(t<179){
            double up=ease(13,31,t),fall=ease(136,148,t),pull=ease(166,179,t);
            Vec3 apex=hub.add(0,11.6,0);
            Vec3 h=actor.hand().lerp(apex,up).lerp(hub.add(0,3.31,0),fall).lerp(actor.hand(),pull);
            Vec3 shaft=base.z().scale(sin(up*PI)).add(0,cos(up*PI),0);
            if(pull>0)shaft=Y.scale(-cos(PI*pull)).add(base.z().scale(sin(PI*pull)));
            m.lance(h,shaft,base.x(),1.15,jewel,1);
            if(t<148){
                double f=up*(1-fall);
                for(int i=0;i<8;i++){
                    double a=TAU*i/8+t*.037;
                    Vec3 tip=h.add(LightMob.radial(a,2.4*f));
                    m.kite(tip,LightMob.radial(a,.72*f),LightMob.radial(a+PI/2,.22*f),i%2==0?PALE:jewel,f);
                }
                m.ring(h,2.17*f,.12,PALE,f);
                m.ray(h,hub.add(0,1,0),.14,PALE,.62*f);
            }
        }
        if(dt>=80){
            double remain=1-ease(80,100,dt);
            var ground=hub.add(0,.052,0);
            if(dt<=100){
                m.ring(ground,3,3,CRIMSON,.36);
                m.ring(ground,3,.09,EMBER,1);
                m.ring(ground,3*remain,.21,HOT,1);
                for(int k=0;k<8;k++)m.ray(ground.add(LightMob.radial(PI*k/4,3)),hub.add(0,1.1+9*remain,0),.054,PALE,.78);
            }
            if(dt>=100&&dt<118){
                burst(hub,dt-100,4,EMBER,27);
                m.ring(ground,3*ease(99,112,dt),.24,PALE,1-ease(100,118,dt));
            }
            return;
        }
        if(dt< -32)return;
        double turn=LightMob.wheelAngle(max(0,dt));
        Vec3 center=hub.add(0,.65,0);
        for(int k=0;k<8;k++){
            double a=k*PI/4+turn;
            var n=LightMob.radial(a,1);
            var side=LightMob.radial(a+PI/2,1);
            double len=clip.apply(LightMob.wheelSource(center,n),center.add(n.scale(22))).distanceTo(center);
            if(len<=3)continue;
            double grow=ease(-32+k*1.3,-10,dt);
            var a0=center.add(n.scale(3));var b=center.add(n.scale(3+(len-3)*grow));
            if(dt<0){
                m.ray(a0,b,.057,GOLD,.96);
                if(dt> -12)for(int j=0;j<3;j++){
                    var from=center.add(n.scale(4+j*2)).add(0,-.585,0);
                    var to=from.add(side.scale(.78));
                    m.ray(from,to,.06,PALE,1);
                    m.kite(to,side.scale(.32),n.scale(.17),jewel,1);
                }
            }else{
                m.beam(a0,b,.76,PALE,1);
                m.strip(a0,b,side.scale(.54),GOLD,.34);
                m.strip(a0,b,Y.scale(.26),EMBER,.31);
                for(int j=1;j<=2;j++){
                    var prev=LightMob.radial(a-j*.021,1);
                    m.ray(center.add(prev.scale(3)),center.add(prev.scale(len)),.072,jewel,.46/j);
                }
                m.flare(b,.64,PALE,1);
            }
            if(len>12&&dt>=-10){
                Vec3 low=hub.add(n.scale(12)),far=hub.add(n.scale(len));
                double h=dt<0?3*ease(-10,-1,dt):3;
                var offset=Y.scale(h);
                m.out.quad(low,far,far.add(offset),low.add(offset),GOLD,dt<0?.12:.32);
                m.ray(low.add(offset),far.add(offset),.086,PALE,.9);
                for(int j=13;j<len;j+=2){
                    var p=hub.add(n.scale(j));
                    m.kite(p.add(0,h*.5,0),n.scale(.21),Y.scale(h*.5),jewel,.74);
                }
            }
        }
        m.ring(hub.add(0,.06,0),3,.076,AZURE,.96);
        m.ring(hub.add(0,.063,0),12,.105,PALE,.88);
    }
    void rosefall(){
        for(int wave=0;wave<2;wave++){
            double tick=dt-wave*24;
            if(tick< -30||tick>=18)continue;
            boolean inner=wave==1;
            for(int i=0;i<(inner?3:6);i++){
                Vec3 p=hub.add(LightMob.rainOffset(inner,i)).add(0,.046,0);
                double f=ease(-30,-19,tick)*(1-ease(1,13,tick));
                int tint=inner?jewel:EMBER;
                m.ring(p,2.5,.086,tint,f);
                m.ring(p,2.39,2.39,tint,.17*f);
                if(tick<0)m.ring(p,2.4*ease(0,-24,tick),.062,HOT,f);
                for(int k=0;k<8;k++){
                    double a=TAU*k/8+tick*.022;
                    var n=LightMob.radial(a,1);
                    var cross=LightMob.radial(a+PI*.5,1);
                    m.kite(p.add(n.scale(1.2)),n.scale(1.1),cross.scale(.37),k%2==0?PALE:tint,f*.52);
                }
                double h=2.72+9*(1-ease(-7,0,tick));
                var window=p.add(0,h+.79,0);
                double open=f*(1-ease(-7,0,tick));
                if(open>0){
                    m.ring(window,1.52,.087,PALE,open);
                    for(int petal=0;petal<6;petal++){
                        double a=TAU*petal/6-tick*.06;
                        Vec3 v=LightMob.radial(a,1);
                        m.kite(window.add(v.scale(.82)),v.scale(.66),LightMob.radial(a+PI/2,.31),tint,.91*open);
                    }
                }
                m.lance(p.add(0,h,0),Y.scale(-1),LightMob.radial(tick*.08,1),1.16,tint,f);
                if(tick> -7&&tick<=4)m.ray(p,p.add(0,13,0),.24,PALE,.75*f);
                burst(p,tick,2.72,tint,9);
            }
        }
    }
    void benediction(){
        Vec3 heart=at(0,1.93,.84);
        double power=ease(0,38,t)*(1-ease(0,23,dt));
        for(int s:new int[]{-1,1}){
            for(int i=0;i<7;i++){
                double a=.8-i*.184;
                double span=power*(3.8-i*.273);
                var v=at(s*cos(a),sin(a),-.39);
                Vec3 root=at(.44*s,2.25-i*.119,-.25);
                var tip=root.add(v.scale(span));
                var edge=at(-s*sin(a),cos(a),0).scale(.23*power);
                m.ribbon(Tile.PLUME,root,tip,edge.scale(2.04),i%2==0?PALE:jewel,.95*power);
            }
        }
        m.flare(heart,.85*power,HOT,.95);
        if(dt<0){
            for(int i=0;i<18;i++){
                double a=TAU*i/18+age*.04;
                Vec3 p=heart.add(LightMob.radial(a,3*(1-power))).add(0,sin(3*a)*(1-power),0);
                m.flare(p,.118,PALE,.98);
            }
            m.ring(new Vec3(0,.037,0),16,.112,AZURE,.54*power);
        }else{
            for(int i=0;i<3;i++){
                double x=unit((dt-i*3)/19);
                if(x<=0||x>=1)continue;
                double r=16*(1-(1-x)*(1-x));
                m.ring(new Vec3(0,.052+i*.038,0),r,.24, i==0?AZURE:PALE,1-x);
                for(int k=0;k<14;k++)m.flare(LightMob.radial(TAU*k/14+i*.19,r).add(0,2*x,0),.22+i*.06,PALE,1-x);
            }
        }
    }
    void gates(){
        for(int i=0;i<4;i++){
            double tick=dt-27*i;
            if(tick< -27||tick>=27)continue;
            double gap=LightMob.gap(i);
            Vec3 axis=hub.add(LightMob.wallX(max(0,tick)),0,0);
            double f=tick<0?.34*ease(-27,-6,tick):1;
            for(int side:new int[]{-1,1}){
                double edge=gap+side*2.5;
                var a=axis.add(0,.046,edge);var b=axis.add(0,.046,21*side);
                var top=Y.scale(4);
                m.out.quad(a,b,b.add(top),a.add(top),INDIGO,.39*f);
                m.ray(a,b,.13,EMBER,f);m.ray(a.add(top),b.add(top),.095,GOLD,f);
                m.ray(a,a.add(top),.22,AZURE,f);
                if(tick<0){
                    // Safe lane projected onto the floor before the barrier leaves its arch.
                    m.ray(a,a.add(42,0,0),.052,AZURE,.69*f);
                }
                for(int k=0;k<6;k++){
                    var tile=a.lerp(b,k/6.);var next=a.lerp(b,(k+1)/6.);
                    var p=tile.lerp(next,.5).add(0,2,0);
                    m.ray(tile,tile.add(top),.067,PALE,f);
                    m.sprite(Tile.GLASS,p,Z.scale(1.2),Y.scale(1.83),i%2==0?EMBER:GOLD,f*.77);
                    m.kite(p,Z.scale(.24),Y.scale(.92),HOT,.62*f);
                }
            }
            m.arc(axis.add(0,4,gap),Z,Y,2.6,.124,0,PI,20,AZURE,f);
            m.kite(axis.add(0,6.58,gap),Y.scale(.82),Z.scale(.35),PALE,f);
        }
    }
    void eclipse(){
        double h=bell(t,0,55,89),a=t*.04;
        Vec3 p=at(0,3.4+3*h,-.76);
        for(int i=0;i<16;i++){
            double angle=i*PI/8+a;
            var v=polar(base.x(),Y,angle,1);
            var n=polar(base.x(),Y,angle+PI/2,1);
            var shard=p.add(v.scale(2.4*h+ease(58,87,t)*4.8));
            m.kite(shard,v.scale(.95*h),n.scale(.24*h),i%2==0?PALE:EMBER,h);
            m.ray(shard,shard.add(0,-2*h,0),.04,GOLD,h*.52);
        }
        m.arc(p,base.x(),Y,1.96*h,2,0,TAU,48,INK,.96*h);
        m.arc(p,base.x(),Y,2.11*h,.15,0,TAU,48,EMBER,h);
        for(int j=0;j<3;j++){
            double k=unit((t-5-j*30)/23);
            if(k>0&&k<1)m.ring(hub.add(0,.064,0),22*k,.28,GOLD,1-k);
        }
        if(t>=58){
            burst(at(.24,3.45,.92),t-58,4.7,HOT,32);
            for(int s:new int[]{-1,1}){
                Vec3 side=p.add(base.x().scale(s*8*ease(58,82,t)));
                m.arc(side,base.x(),Y,3.2,.23,s<0?PI/2:-PI/2,PI,32,PALE,1-ease(76,92,t));
            }
        }
    }
}
