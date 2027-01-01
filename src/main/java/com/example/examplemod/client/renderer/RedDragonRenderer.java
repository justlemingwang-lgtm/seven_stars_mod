package com.example.examplemod.client.renderer;

import com.example.examplemod.ember.*;
import com.example.examplemod.ember.RedDragon.Move;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import java.util.*;
import static java.lang.Math.*;

/** One articulated, scale-plated rig. Local +Z points towards the jaws. */
public final class RedDragonRenderer<T extends Mob> extends EntityRenderer<T> {
    private static final ResourceLocation SKIN=Embers.id("textures/entity/red_dragon.png");
    private final ModelPart[] plates=new ModelPart[12];
    private static final int RED=0, ORANGE=1, BREAST=2, HORN=3, DARK=4, CLAW=5,
            GLOW=6, WEB=7, SCALE=8, EYE=9, IRON=10, BRASS=11;
    public RedDragonRenderer(EntityRendererProvider.Context c,boolean small){
        super(c);shadowRadius=small?.6f:2.8f;
        for(int i=0;i<plates.length;i++)plates[i]=new ModelPart(List.of(new ModelPart.Cube(
                i%4*32,i/4*16,-4,-4,-4,8,8,8,0,0,0,false,128,64,EnumSet.allOf(Direction.class))),Map.of());
    }
    public ResourceLocation getTextureLocation(T e){return SKIN;}
    @Override public void render(T e,float yaw,float partial,PoseStack p,MultiBufferSource buffers,int light){
        RedDragon dragon=e instanceof RedDragon d?d:null;
        Move move=dragon==null?Move.IDLE:dragon.move();
        double t=dragon==null?e.tickCount:dragon.clock();
        p.pushPose();
        p.mulPose(Axis.YP.rotationDegrees(-Mth.rotLerp(partial,e.yRotO,e.getYRot())));
        if(dragon==null)p.scale(.24f,.24f,.24f);
        new Frame(p,buffers.getBuffer(RenderType.entityCutoutNoCull(SKIN)),light,e.hurtTime>0,plates)
                .draw(move,t,dragon==null?1:dragon.phase(),e.tickCount,e.walkAnimation.speed(),e.deathTime);
        p.popPose();
        super.render(e,yaw,partial,p,buffers,light);
    }
    record Frame(PoseStack p,VertexConsumer v,int light,boolean hurt,ModelPart[] plates) {
        void box(int material,double x,double y,double z,double w,double h,double d){
            p.pushPose();p.translate(x,y,z);p.scale((float)w*2,(float)h*2,(float)d*2);
            plates[material].render(p,v,material==GLOW||material==EYE?LightTexture.FULL_BRIGHT:light,
                    OverlayTexture.pack(0,hurt));p.popPose();
        }
        void x(double a){p.mulPose(Axis.XP.rotation((float)a));}
        void y(double a){p.mulPose(Axis.YP.rotation((float)a));}
        void z(double a){p.mulPose(Axis.ZP.rotation((float)a));}
        static double clamp(double a){return min(1,max(0,a));}
        static double pulse(double t,double at,double before,double after){
            return clamp(t<at?1-(at-t)/before:1-(t-at)/after);
        }
        void draw(Move move,double t,int phase,int ticks,double walk,int death){
            double fall=move==Move.LOCKED?clamp((t-6)/18)*clamp((148-t)/24):
                    move==Move.STUN?clamp(t/10)*clamp((com.example.examplemod.qi.QiCollapse.TICKS-t)/12):move==Move.RISE?clamp(1-t/78):0;
            fall=max(fall,clamp(death/13.));
            double rear=move==Move.STOMP?RedDragon.stompRise(t):0;
            double impact=move==Move.STOMP?RedDragon.stompImpact(t):0;
            double kick=move==Move.CLAW?pulse(t,13,5,12):0;
            double snap=move==Move.BITE?pulse(t,17,4,14):0;
            double escape=move==Move.RETREAT?RedDragon.retreatLift(t):0;
            double hover=move==Move.AIR_BREATH?RedDragon.airLift(t):0;
            double spit=move==Move.QUILL?pulse(t,15,12,8):0;
            double flare=move==Move.BREATH?min(clamp(t/25),clamp((Move.BREATH.length-t)/12)):hover;
            double rise=move==Move.NOVA?pulse(t,55,52,8):move==Move.RISE?pulse(t,88,32,26):
                    move==Move.MOLT?pulse(t,45,40,32):0;
            double air=move==Move.DIVE?sin(PI*clamp(t/30)):hover+escape;
            double flap=air*(.62+.42*cos(t*.39))+.69*rise+.83*rear-.2*impact;
            double struggle=move==Move.LOCKED?sin(t*1.55)*(.5*pulse(t,12,12,12)+.25*pulse(t,131,9,10)):0;
            double bob=.065*sin(ticks*.17)+.12*walk*cos(ticks*.42);
            double base=2.33-1.18*fall+.63*rise+bob+.45*rear-.26*impact;
            p.pushPose();p.translate(0,base,0);
            z(.23*kick+struggle*.28);x(-rise*.29+.17*air-.43*escape+.13*hover-.36*rear+.12*impact);
            box(DARK,0,-.14,0,2.96,2.06,4.55);
            box(RED,0,.24,.36,3.2,2.16,3.9);
            for(int i=0;i<6;i++){
                double w=2.76-.12*abs(i-3);
                box(BREAST,0,-1.1,-1.96+i*.77,w,.51,.73);
                box(phase==3?GLOW:SCALE,0,1.39,-1.9+i*.76,1.17,.26,.7);
                box(HORN,0,1.73,-1.9+i*.76,.46,.75-.065*i,.51);
            }
            for(int s:new int[]{-1,1}){
                for(int j=0;j<5;j++){
                    box(j%2==0?SCALE:RED,s*1.61,.36-j*.13,1.66-j*.78,.34,1.35,.73);
                    box(phase==1?ORANGE:GLOW,s*1.8,.59-j*.13,1.66-j*.78,.07,.15,.64);
                }
                leg(s,true,walk*sin(ticks*.42)*s,s==1?kick:0,fall,rise+rear,air);
                leg(s,false,-walk*sin(ticks*.42)*s,0,fall,0,air);
                wing(s,flap,fall,struggle,phase,ticks);
            }
            double turn=RedDragon.tailAngle(move,move==Move.IDLE?ticks:t);
            p.pushPose();p.translate(0,.13,-1.94);y(turn*.84);
            for(int i=0;i<8;i++){
                double w=1.84-.18*i;
                y(turn*.04+.038*sin(.18*ticks-.41*i));
                x((i<3?-.135:.07)*(1-fall)+.036*sin(ticks*.23-i*.5));
                box(i%2==0?RED:SCALE,0,0,-.47,w,w*.83,1.06);
                box(i==7?GLOW:HORN,0,w*.47,-.57,.34,.66,.39);
                p.translate(0,0,-.86);
            }
            p.popPose();
            p.translate(0,.32,1.89);y((move==Move.BREATH?RedDragon.breathAngle(t):-.46*kick)+.1*struggle);
            x(.56*fall-.22*rise-.19*flare+.34*snap+.54*hover+.18*escape-.3*spit);
            for(int i=0;i<3;i++){
                box(i%2==0?SCALE:RED,0,.12,.36,1.85-.12*i,1.7-.11*i,.92);
                box(flare>.55?GLOW:BREAST,0,-.66,.36,1.36,.37,.86);
                p.translate(0,.14,.57+snap*.27);
            }
            x(-.35*fall+.23*flare);
            box(RED,0,.19,.32,2.28,1.7,1.8);
            box(SCALE,0,.13,1.5,1.77,.75,1.37);
            box(DARK,0,.14,2.17,1.67,.42,.25);
            for(int s:new int[]{-1,1}){
                box(EYE,s*.88,.49,1.237,.49,.29,.1);
                box(GLOW,s*1.157,.47,.92,.08,.22,.53);
                box(DARK,s*.67,.55,1.94,.3,.16,.36);
                box(HORN,s*.84,.81,1.13,.81,.25,.54);
                box(CLAW,s*.74,-.36,1.77,.22,.61,.29);
                for(int k=0;k<5;k++){
                    double b=.66-.096*k;
                    box(k<3?HORN:CLAW,s*(.8+.18*k),1.01+.24*k,-.15-.4*k,b,b,.71);
                }
                box(ORANGE,s*1.16,-.16,.02,.43,.61,.96);
            }
            p.translate(0,-.46,.65);
            x(.09+flare*.62+rise*.53+.38*rear+.49*spit+(move==Move.BITE?.84*pulse(t,12,12,5):0));
            box(BREAST,0,-.16,.68,1.65,.45,1.68);
            box(GLOW,0,.08,.48,1.12,.09,.91);
            for(int s:new int[]{-1,1})box(CLAW,s*.61,.12,1.34,.18,.38,.22);
            p.popPose();
            if(move==Move.LOCKED)chains(t,base);
        }
        void leg(int s,boolean front,double step,double kick,double fold,double rear,double air){
            p.pushPose();p.translate(s*1.44,.29,front?1.36:-1.53);
            x(step*.63-kick*1.03-rear*.95+.62*air);
            box(SCALE,s*.26,-.4,0,1.19,1.56,1.46);
            box(HORN,s*.66,.31,-.14,.52,.58,.78);
            p.translate(s*.35,-1.02,.1);
            x(fold*1.25+.33*air-.5*kick);
            box(RED,0,-.62,0,.83,1.3,.88);
            box(DARK,0,-1.28,.18,1.08,.59,1.2);
            for(int i=-1;i<=1;i++)box(CLAW,i*.35,-1.43,.82,.23,.32,.73-.18*abs(i));
            p.popPose();
        }
        void wing(int s,double flap,double fall,double jerk,int phase,int ticks){
            p.pushPose();p.translate(s*1.1,1.08,.97);
            z(s*(.72+flap*.35+.03*sin(ticks*.15)-.79*fall+jerk));
            y(s*(.65-.56*flap));
            box(HORN,1.98*s,0,0,4.35,.45,.54);
            for(int k=0;k<5;k++)box(WEB,(k+.55)*.8*s,-.17,-1.09,.84,.16,2.52+.23*k);
            p.translate(3.96*s,0,0);
            z(s*(-1.04+.59*flap+.51*fall));
            y(s*(.58-.46*flap));
            for(int k=0;k<8;k++){
                double depth=4.25-.46*k;
                box(k%3==0?RED:WEB,s*(k+.5)*.73,-.09,-depth/2,.75,.13,depth);
                box(phase==3?GLOW:ORANGE,s*(k+.5)*.73,-.07,-depth,.73,.19,.26);
                box(HORN,s*(k+.5)*.73,0,0,.77,.4-.031*k,.47);
            }
            box(CLAW,s*.12,.41,.16,.31,.9,.31);p.popPose();
        }
        void chains(double t,double base){
            double q=min(clamp(t/7),clamp((148-t)/15));
            for(int sx:new int[]{-1,1})for(int sz:new int[]{-1,1}){
                double dx=-sx*3.76,dz=-sz*3.85,dy=base+.83;
                p.pushPose();p.translate(sx*5.46,.03,sz*5.26);
                box(BRASS,0,.06,0,.84,.39,.84);y(atan2(dx,dz));x(-atan2(dy,hypot(dx,dz)));
                double length=sqrt(dx*dx+dy*dy+dz*dz);
                for(int i=0;i<=14*q;i++){
                    p.pushPose();p.translate(0,0,length*i/14);z(i%2*PI/2);
                    int c=i%4==0?BRASS:IRON;
                    for(int s:new int[]{-1,1}){
                        box(c,s*.128,0,0,.09,.095,.51);
                        box(c,0,0,s*.255,.34,.095,.09);
                    }
                    p.popPose();
                }
                p.popPose();
            }
        }
    }
}
