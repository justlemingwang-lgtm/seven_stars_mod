package com.example.examplemod.light;

import net.minecraft.world.phys.Vec3;
import static java.lang.Math.*;
import static com.example.examplemod.light.SunMotion.*;

/** Faceted armour and luminous ribbons. Coordinates relative to the interpolated entity. */
final class SunMesh {
    static final int GOLD=0xffb638,PALE=0xffe38a,HOT=0xfffbd8,COPPER=0xbf5824,INK=0x282132,
        CRIMSON=0x972835,AZURE=0x55ffe4,EMBER=0xff5527,INDIGO=0x684bb6;
    static final double TAU=PI*2;
    interface Faces {
        void quad(Vec3 a,Vec3 b,Vec3 c,Vec3 d,int tint,double alpha);
    }
    record Axes(Vec3 x,Vec3 y,Vec3 z){
        Vec3 offset(double a,double b,double c){
            return new Vec3(x.x*a+y.x*b+z.x*c,x.y*a+y.y*b+z.y*c,x.z*a+y.z*b+z.z*c);
        }
        Vec3 at(Vec3 base,double a,double b,double c){return base.add(offset(a,b,c));}
        Axes turn(double yaw,double tilt){
            double a=toRadians(yaw),b=toRadians(tilt);
            Vec3 side=offset(cos(a),0,-sin(a));
            Vec3 forward=offset(sin(a),0,cos(a));
            return new Axes(side,y.scale(cos(b)).add(forward.scale(sin(b))),forward.scale(cos(b)).subtract(y.scale(sin(b))));
        }
    }
    static final Axes WORLD=new Axes(X,Y,Z);
    final Faces out;
    SunMesh(Faces out){this.out=out;}
    static int shade(int c,double s){
        return (int)((c>>16&255)*s)<<16|(int)((c>>8&255)*s)<<8|(int)((c&255)*s);
    }
    static Axes along(Vec3 axis,Vec3 across){
        var y=axis.normalize();
        var z=across.cross(y);
        if(z.lengthSqr()<.0001)z=(abs(y.y)>.9?Z:Y).cross(y);
        z=z.normalize();
        return new Axes(y.cross(z),y,z);
    }
    static Vec3 polar(Vec3 u,Vec3 v,double a,double r){
        return u.scale(cos(a)*r).add(v.scale(sin(a)*r));
    }
    void box(Axes basis,Vec3 p,double w,double h,double depth,int c){
        tapered(basis,p,w,h,depth,1,c,1);
    }
    void tapered(Axes basis,Vec3 p,double w,double h,double depth,double tip,int c,double f){
        Vec3 x=basis.x.scale(w*.5),y=basis.y.scale(h*.5),z=basis.z.scale(depth*.5);
        Vec3 u=p.add(y),l=p.subtract(y),tx=x.scale(tip),tz=z.scale(tip);
        Vec3 a=l.subtract(x).subtract(z),b=l.add(x).subtract(z),d=l.subtract(x).add(z),e=l.add(x).add(z);
        Vec3 A=u.subtract(tx).subtract(tz),B=u.add(tx).subtract(tz),D=u.subtract(tx).add(tz),E=u.add(tx).add(tz);
        out.quad(A,D,E,B,c,f);
        out.quad(a,b,e,d,shade(c,.53),f);
        out.quad(d,e,E,D,shade(c,.94),f);
        out.quad(b,a,A,B,shade(c,.65),f);
        out.quad(a,d,D,A,shade(c,.79),f);
        out.quad(e,b,B,E,shade(c,.73),f);
    }
    void strip(Vec3 a,Vec3 b,Vec3 offset,int color,double alpha){
        out.quad(a.subtract(offset),a.add(offset),b.add(offset),b.subtract(offset),color,alpha);
    }
    void ray(Vec3 start,Vec3 end,double width,int color,double alpha){
        if(width<=0||alpha<=0||start.distanceToSqr(end)<.000001)return;
        Vec3 axis=end.subtract(start).normalize();
        Vec3 u=axis.cross(abs(axis.y)>.9?Z:Y).normalize(),v=axis.cross(u);
        strip(start,end,u.scale(width*.5),color,alpha);
        strip(start,end,v.scale(width*.5),color,alpha);
    }
    void arc(Vec3 p,Vec3 u,Vec3 v,double r,double width,double from,double angle,int count,int color,double alpha){
        if(alpha<=0||r<=0||width<=0)return;
        double inner=max(0,r-width);
        Vec3 a=p.add(polar(u,v,from,inner)),b=p.add(polar(u,v,from,r));
        for(int i=1;i<=count;i++){
            double at=from+i*angle/count;
            Vec3 c=p.add(polar(u,v,at,r)),d=p.add(polar(u,v,at,inner));
            out.quad(a,b,c,d,color,alpha);
            a=d;b=c;
        }
    }
    void ring(Vec3 p,double r,double w,int color,double f){
        arc(p,X,Z,r,w,0,TAU,r>6?64:32,color,f);
    }
    void kite(Vec3 p,Vec3 u,Vec3 v,int c,double f){
        out.quad(p.add(u),p.add(v),p.subtract(u),p.subtract(v),c,f);
    }
    void flare(Vec3 p,double r,int color,double f){
        if(f<=0||r<=0)return;
        kite(p,Y.scale(r),Z.scale(.2*r),color,f);
        kite(p,Y.scale(r),X.scale(.2*r),color,f);
        kite(p,X.scale(.68*r),Z.scale(.18*r),HOT,f);
    }
    // The same point on the grip anchors the hand, free flight and the embedded weapon.
    void lance(Vec3 grip,Vec3 aim,Vec3 across,double size,int accent,double f){
        if(size<=0||f<=0)return;
        var axis=along(aim,across);
        var y=axis.y.scale(size);
        tapered(axis,grip.add(y.scale(.18)),.092*size,2.48*size,.092*size,1,0x704033,f);
        tapered(axis,grip.add(y.scale(-1.04)),.19*size,.36*size,.19*size,.48,GOLD,f);
        tapered(axis,grip.add(y.scale(.96)),.124*size,.88*size,.124*size,1,GOLD,f);
        for(double t:new double[]{-.86,-.18,.21,.72,1.28})
            tapered(axis,grip.add(y.scale(t)),.15*size,.073*size,.15*size,1,PALE,f);
        var neck=grip.add(y.scale(1.44));
        tapered(axis,neck,.34*size,.26*size,.21*size,.8,COPPER,f);
        tapered(axis,grip.add(y.scale(1.96)),.37*size,.88*size,.14*size,.025,PALE,f);
        tapered(axis,grip.add(y.scale(1.91)),.116*size,.91*size,.175*size,.18,HOT,f);
        for(int k:new int[]{-1,1}){
            var side=axis.x.scale(size*k);
            var blade=along(y.add(side.scale(.48)),axis.x);
            tapered(blade,neck.add(side.scale(.24)).add(y.scale(.09)),.124*size,.61*size,.11*size,.14,GOLD,f);
            kite(neck.add(axis.z.scale(.12*k*size)),y.scale(.25),side.scale(.106),accent,f);
        }
    }
}
