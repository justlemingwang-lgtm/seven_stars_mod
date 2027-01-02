package com.example.examplemod.client.renderer;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.entity.SkillEffectEntity;
import com.example.examplemod.entity.TriangleShardProjectileEntity;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import static java.lang.Math.*;
import static com.example.examplemod.client.renderer.PixelArts.Glyph.*;

/** Local forward is +Z. All timed poses advance in whole game ticks. */
public final class PixelArts {
    enum Glyph {
        STAR, COMPASS, SWORD, ARC, ICE, SNOW, WIND, WING,
        PAW, RIP, WOLF, MOON, HORN, SPIKE, SHARD, SUN,
        AXE, FLASH, LEAF, ECHO, SHIELD, SCALE, FIST, BOWL,
        DIAL, MIST, CUT, LINK, SPARK, FEATHER, CRACK, SHADOW
    }
    static final ResourceLocation SHEET = ResourceLocation.fromNamespaceAndPath(ExampleMod.MODID,"textures/entity/star_glyphs.png");
    private static final RenderType LAYER = RenderType.entityTranslucentEmissive(SHEET, false);
    private static final int WHITE=0xffffff, RUBY=0xff5366, GOLD=0xffb850, SKY=0x83dfff, PURPLE=0xb680ff;
    private final PoseStack pose;
    private final VertexConsumer out;
    private final int t, beat;
    private final double f, fade, r;
    PixelArts(PoseStack pose, MultiBufferSource buffers, int t, int duration, int beat, double range) {
        this.pose=pose;
        out=buffers.getBuffer(LAYER);
        this.t=t;
        this.beat=beat;
        r=range;
        f=(t+1.)/duration;
        fade=min(1,(duration-t)/min(5.,duration*.55));
    }

    private void point(double x,double y,float u,float v,int color,double alpha) {
        out.vertex(pose.last().pose(),(float)x,(float)y,0)
                .color(color>>16,color>>8&255,color&255,(int)(255*min(1,alpha*fade)))
                .uv(u,v).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT)
                .normal(pose.last().normal(),0,0,1).endVertex();
    }

    private void sprite(Glyph g,double x,double y,double z,double w,double h,
                        double yaw,double pitch,double roll,int tint,double opacity) {
        if(opacity<=0 || w==0 || h==0) return;
        pose.pushPose();
        pose.translate(x,y,z);
        if(yaw!=0) pose.mulPose(Axis.YP.rotation((float)yaw));
        if(pitch!=0) pose.mulPose(Axis.XP.rotation((float)pitch));
        if(roll!=0) pose.mulPose(Axis.ZP.rotation((float)roll));
        float u=(g.ordinal()%8*16+.1f)/128, v=(g.ordinal()/8*16+.1f)/64;
        float right=u+15.8f/128, bottom=v+15.8f/64;
        point(-w/2,h/2,u,v,tint,opacity);
        point(-w/2,-h/2,u,bottom,tint,opacity);
        point(w/2,-h/2,right,bottom,tint,opacity);
        point(w/2,h/2,right,v,tint,opacity);
        pose.popPose();
    }
    private void face(Glyph g,double x,double y,double z,double size,double tilt,int color) {
        sprite(g,x,y,z,size,size,0,0,tilt,color,1);
    }
    private void cross(Glyph g,double x,double y,double z,double size,double tilt,int color) {
        face(g,x,y,z,size,tilt,color);
        sprite(g,x,y,z,size,size,PI/2,0,tilt,color,.92);
    }
    private void floorMark(Glyph g,double x,double y,double z,double size,double angle,int color) {
        sprite(g,x,y,z,size,size,angle,PI/2,0,color,.9);
    }
    private void orbit(Glyph g,int n,double radius,double y,double size,double angle,int color) {
        for(int i=0;i<n;i++) {
            double a=i*2*PI/n+angle;
            sprite(g,sin(a)*radius,y,cos(a)*radius,size,size,a,0,0,color,1);
        }
    }
    private void burst(Glyph g,int n,double size,int tint) {
        for(int i=0;i<n;i++) {
            double a=i*2.4+beat*.8, reach=r*sqrt(f)*(.6+.17*(i%4));
            cross(g,cos(a)*reach,.1+f*(i%4+.4)-2.1*f*f,sin(a)*reach,size*(1.3-f),a+f*4,tint);
        }
    }
    private void aim(SkillEffectEntity e) {
        pose.translate(0,1.38,0);
        pose.mulPose(Axis.XP.rotationDegrees(e.pitch()));
    }

    void paint(SkillEffectEntity e) {
        double side=beat%2==0?1:-1;
        double open=min(1,f*3);
        switch(e.art()) {
            case FISSURE, FAULT, EARTHQUAKE -> {
                boolean big=e.art()==SkillEffectEntity.Art.EARTHQUAKE;
                int tint=e.art()==SkillEffectEntity.Art.FAULT?0xb7fffa:big?0xffda73:0xff9968;
                for(int i=0;i<ceil(r);i++){
                    double x=(2*i+1-ceil(r))*r/ceil(r);
                    floorMark(CRACK,x,.06,0,1.7,(beat+i)*.67,tint);
                    if(big)cross(SPARK,x,2.7*sin(PI*f),.12,1-f,i,tint);
                }
            }
            case GOLD -> {
                floorMark(COMPASS,0,.035,0,r*2.7*open,t*.07,WHITE);
                orbit(STAR,8,r,1.6*f,.54,t*.08,WHITE);
            }
            case LIGHT, RAY, AIM, SUNBURST -> {
                pose.mulPose(Axis.XP.rotationDegrees(e.pitch()));
                if(r<.1) return;
                boolean sun=e.art()==SkillEffectEntity.Art.RAY || e.art()==SkillEffectEntity.Art.SUNBURST;
                boolean aim=e.art()==SkillEffectEntity.Art.AIM;
                double size=e.art()==SkillEffectEntity.Art.SUNBURST?1.55:aim?.27:.67;
                int tint=sun?GOLD:aim?RUBY:SKY;
                int n=min(72,1+(int)(r*3));
                for(int i=1;i<=n;i++) {
                    double q=i/(double)n;
                    double d=aim?.085:size*(.22+.055*((t+i)%3));
                    sprite(SPARK,0,-.23*(1-q),q*r,d,.98,0,PI/2,0,tint,.95);
                    if(!aim && i%3==1) face(SPARK,0,-.23*(1-q),q*r,.29,.16*t,WHITE);
                    if(!aim) sprite(SPARK,0,-.23*(1-q),q*r,.98,d,PI/2,0,0,WHITE,.94);
                }
                if(aim) return;
                face(sun?SUN:ECHO,0,0,r-.025,size*1.65,t*.16,WHITE);
                face(DIAL,0,-.23*(1-f),r*f,size,t*.22,tint);
                if(sun) for(int i=0;i<6;i++) {
                    double a=i*PI/3+.2*t;
                    face(STAR,cos(a)*size*.65,sin(a)*size*.65,r-.06,size*.4,-a,WHITE);
                }
            }
            case SWORDS -> {
                pose.mulPose(Axis.XP.rotationDegrees(e.pitch()));
                for (int i=0;i<6;i++) {
                    double progress=(t-i*SkillEffectEntity.INTERVAL+1.)/SkillEffectEntity.FLIGHT;
                    if(progress>1) continue;
                    double a=(i/2*60+(i%2)*180+30)*PI/180;
                    double spread=(1-max(0,progress))*.55;
                    pose.pushPose();
                    pose.translate(cos(a)*spread,sin(a)*spread,max(.65,r*progress));
                    pose.mulPose(Axis.ZP.rotation((float)a));
                    sprite(SWORD,0,0,0,.57,1.12,0,progress<=0?.62:1.28,0,WHITE,1);
                    sprite(SWORD,0,0,0,.46,1.12,PI/2,0,-PI/2,WHITE,.93);
                    pose.popPose();
                }
            }
            case STARS, REFILL -> {
                boolean gather=e.art()==SkillEffectEntity.Art.STARS;
                double radius=r*(gather?1-.64*f:.3+f);
                floorMark(COMPASS,0,.05,0,r*1.6,t*.07,beat==1?GOLD:WHITE);
                for(int i=0;i<7;i++) {
                    double a=i*2*PI/7+t*.14;
                    cross(STAR,cos(a)*radius,.24+f*1.8+.32*sin(a*2),sin(a)*radius,.5,a,WHITE);
                }
            }
            case ORBIT -> {
                for(int j=0;j<2;j++) {
                    double radius=r*(.35+.65*open)*(1-j*.31);
                    int color=j==0?GOLD:SKY;
                    for(int i=0;i<7;i++) {
                        double a=i*2*PI/7+t*.27*(1-2*j)*side;
                        double h=1.24+sin(a)*.94*(1-2*j);
                        cross(STAR,radius*cos(a),h,radius*sin(a),1.24-j*.23,a,j==0?WHITE:SKY);
                        for(int k=1;k<=3;k++) {
                            double b=a-k*.135*(1-2*j)*side;
                            cross(SPARK,radius*cos(b),1.24+sin(b)*.94*(1-2*j),radius*sin(b),.72-k*.12,b,color);
                        }
                    }
                }
            }
            case NOVA -> {
                floorMark(COMPASS,0,.08,0,r*2*open,-t*.075,WHITE);
                for(int i=0;i<7;i++) {
                    double a=2*PI*i/7;
                    double x=cos(a)*r*sqrt(f), z=sin(a)*r*sqrt(f);
                    cross(SUN,x,1,z,2.1-f,t*.3,WHITE);
                    sprite(SPARK,x,1.1,z,.6,5*fade,PI/2-a,0,0,GOLD,.8);
                }
                orbit(STAR,14,r*open,.3,.65,t*.03,WHITE);
            }
            case LEAP -> {
                // Two banks of wind climb away from the takeoff point.
                floorMark(COMPASS,0,.07,0,r*1.7*sqrt(f),t*.1,SKY);
                for(int sideSign:new int[]{-1,1}) for(int i=0;i<5;i++) {
                    double q=(i+f)/5, x=sideSign*(.86+1.44*q), y=.1+q*q*3.45;
                    sprite(WIND,x,y,1.64*q,sideSign*(2.23-q),1.68,0,0,sideSign*q,WHITE,1);
                    face(FEATHER,x+sideSign*.58,y-.16,1.83*q,.93,sideSign*(q+.2),WHITE);
                }
                orbit(SPARK,10,2.35*sqrt(f),.5+f,.54,t*.19,SKY);
            }
            case SKY -> {
                for(int s : new int[]{-1,1}) {
                    sprite(WING,s*1.62,1.68+.42*sin(f*PI),-.27,s*3.5,2.1, s*.5,0,s*(.34-.74*f),WHITE,1);
                    for(int i=0;i<6;i++)
                        sprite(FEATHER,s*(.95+i*.44),1.3+sin(i*.38)-f*1.5,i*.27,.64*s,.86,0,0,s*(i*.37+f),WHITE,.88);
                }
                floorMark(DIAL,0,.07,0,r*1.9*sqrt(f),t*.1,SKY);
                orbit(WIND,12,r*sqrt(f),-2*f,1.6,t*.08,WHITE);
            }
            case SPRAY -> {
                aim(e);
                for(int i=0;i<18;i++) {
                    double q=(i%6+f)/6, a=beat*1.9+i*2.4+t*.3;
                    double x=sin(a)*q*2.2, y=cos(a)*q*1.3;
                    cross(i%3==0?SNOW:MIST,x,y,.28+q*(r-.3),q*1.26+.37,a,WHITE);
                }
                for(int k=-2;k<=2;k++)
                    sprite(ICE,k*f*1.1,.42*cos(k),max(.6,r*f),.62,1.26,0,1.18,-k*.28,WHITE,1);
            }
            case BLIZZARD -> {
                double a=beat*.5+f*.9;
                floorMark(SNOW,0,.06,0,r*1.85*open,a,WHITE);
                for(int i=0;i<14;i++) {
                    double angle=i*PI/7+a, radius=r*open, height=1.85+(i%2)*.96;
                    for(int sideIndex=0;sideIndex<2;sideIndex++)
                        sprite(ICE,radius*sin(angle),height*.46,radius*cos(angle),1.68,height,
                                angle+sideIndex*PI/2,-.22,.07,WHITE,1);
                }
                orbit(SNOW,11,r*(1-f*.6),.25+2*f,1.02,-a,WHITE);
            }
            case FROST_LOCK -> {
                for(int i=0;i<6;i++) {
                    double a=i*PI/3, d=max(.45,r*.6);
                    sprite(ICE,d*sin(a),.72*open,d*cos(a),.95,1.85*open,a,-.31,.12*side,WHITE,1);
                }
                floorMark(SNOW,0,.05,0,2.1*max(r,1),0,WHITE);
            }
            case SHATTER -> burst(ICE,10,.49,WHITE);
            case CLAWS, ECLIPSE -> {
                boolean eclipse=e.art()==SkillEffectEntity.Art.ECLIPSE;
                if(!eclipse) aim(e);
                int n=eclipse?5:1;
                for(int i=0;i<n;i++) {
                    double a=i*2*PI/n+ (eclipse?beat*.8:0);
                    pose.pushPose();
                    pose.mulPose(Axis.YP.rotation((float)a));
                    double z=eclipse?2.65:1.7+f;
                    for(int k=-1;k<=1;k++)
                        sprite(RIP,side*(f-.5)*1.15+k*.68,eclipse?1.27:.05,z+.03*k,
                                side*2.05,2.69,0,0,side*(.47-f*.7),eclipse?0xff84c1:WHITE,1);
                    if(eclipse) face(WOLF,0,1.33,z+.61,1.6,0,WHITE);
                    else face(PAW,side*1.15,.82,z+.18,1.2,side*.24,WHITE);
                    pose.popPose();
                }
            }
            case MOON -> {
                // The shadow travels across the disc over the seven pulses.
                pose.pushPose();
                pose.translate(0,2.85+min(t,7)*.11,3.8);
                // Keep the lunar layers parallel to the screen so they never bisect each other.
                pose.mulPose(Axis.YP.rotationDegrees(e.yaw()));
                pose.mulPose(net.minecraft.client.Minecraft.getInstance().getEntityRenderDispatcher().cameraOrientation());
                double amount=min(1,t/30.);
                face(MOON,0,0,0,2.83,0,WHITE);
                face(SHADOW,-1.42*(1-amount),0,.05,2.85*amount,0,WHITE);
                face(WOLF,0,-.07,.11,2.3*amount,0,WHITE);
                pose.popPose();
                orbit(RIP,14,r*.8,.83,1.72,t*.08,0xed6699);
            }
            case CUT, CLEAVE, MINE -> {
                aim(e);
                boolean mine=e.art()==SkillEffectEntity.Art.MINE;
                boolean sword=e.art()==SkillEffectEntity.Art.CUT;
                double z=(sword?5:2.2)*(.38+.62*open);
                double tilt=side*(sword?-.81:.66);
                sprite(sword?SWORD:AXE,side*(f-.45)*3,1.4-2.3*f,z-.34,
                        (sword?1.37:2.4)*side,mine?4.4:sword?3.8:2.9,0,0,
                        sword?side*(1.7*f-.3):tilt-1.5*side*f,WHITE,1);
                for (int i=0;i<3;i++)
                    sprite(i==0?ARC:CUT,0,.26*i,z+.14*i,side*(mine?5:3.75),2.85,0,0,tilt,
                            sword?SKY:mine?WHITE:RUBY,(sword?.72:1)-.24*i);
                if(mine) face(CRACK,0,0,z+.42,3.8*open,0,RUBY);
            }
            case RAIN -> {
                for(int i=0;i<6;i++) {
                    double x=(i-2.5)*1.32,z=3.3+((i*7+beat*3)%6);
                    double y=5.2-4.6*min(1,(t+i%3)/6.);
                    sprite(SWORD,x,y,z,1.22,2.65,0,0,PI+side*.21,WHITE,1);
                    floorMark(ECHO,x,.09,z,1.38,0,WHITE);
                }
            }
            case SWORD_DROP -> {
                cross(SWORD,0,(1-open)*3.8+.78,0,2.32,PI,WHITE);
                floorMark(CRACK,0,.08,0,1.82*open,beat,SKY);
            }
            case GILD, CROWN, SPIRES -> {
                boolean line=e.art()==SkillEffectEntity.Art.GILD;
                boolean horns=e.art()==SkillEffectEntity.Art.SPIRES;
                int n=line?6:horns?10:12;
                double radius=r*(horns?.35+.27*beat:.68);
                for(int i=0;i<n;i++) {
                    double a=line?0:2*PI*i/n+beat*.33;
                    double h=min(1,max(0,(t+1-(line?i:i%3))*.52))*fade;
                    double x=sin(a)*radius,z=line?(i+1)*r/n:cos(a)*radius;
                    double height=(horns?2.4:line?2.15:3.35)*h;
                    floorMark(horns?CRACK:DIAL,x,.07,z,1.96*h,a, horns?RUBY:WHITE);
                    for(int j=0;j<2;j++)
                        sprite(horns?HORN:SPIKE,x,height*.5,z,1.85,height,a+j*PI/2,0,0,WHITE,1);
                }
                if(!line) orbit(horns?ARC:STAR,n,radius,.54,1.32,t*.05, horns?RUBY:WHITE);
            }
            case RAM, HORN_CAST -> {
                boolean ram=e.art()==SkillEffectEntity.Art.RAM;
                aim(e);
                for(int s:new int[]{-1,1})
                    sprite(HORN,s*(ram?.91:.47),.04,ram?.6+f*r:1.25,s*(ram?2.15:1.05),ram?2.3:1.03,0,0,s*.32,WHITE,1);
                if(ram) {
                    face(FLASH,0,0,.5+f*r,2.3*open,0,GOLD);
                    for(int k=0;k<5;k++) for(int sign:new int[]{-1,1})
                        face(SPARK,sign*(1.32+k*.12),-.48+.13*k,.52+f*r-.37*k,.66-.09*k,.4*t,GOLD);
                }
            }
            case FACET_CAST, FAN, STORM -> {
                boolean storm=e.art()==SkillEffectEntity.Art.STORM;
                if (!storm) aim(e);
                int n=storm?16:8;
                for(int i=0;i<n;i++){
                    double a=(i-(n-1)/2.)*(storm?2*PI/n:.238)+beat*.13;
                    double z=storm?r*sqrt(f):r*(.48+.52*f);
                    sprite(SHARD,sin(a)*z,storm?1+sin(3*a+3*f)*.72:.44*sin(i*1.5+beat),
                            cos(a)*z,1.18,1.58,a,.38,side*(f*PI+i),WHITE,1);
                    if(e.art()==SkillEffectEntity.Art.FAN) for(int k=1;k<=3;k++) {
                        double radius=z-k*.46;
                        face(SHARD,sin(a)*radius,.44*sin(i*1.5+beat),cos(a)*radius,.82-k*.18,side*(f*PI+i),SKY);
                    }
                    if(storm) for(int k=1;k<=3;k++) {
                        double b=a-k*.082*side, radius=z-k*.29;
                        face(SPARK,sin(b)*radius,1+sin(3*b+3*f)*.72,cos(b)*radius,.76-.16*k,b,SKY);
                    }
                }
                if(storm) floorMark(ECHO,0,.06,0,r*1.75*open,t*.15,WHITE);
            }
            case HORN_BREAK, FACET_BREAK -> {
                boolean horn=e.art()==SkillEffectEntity.Art.HORN_BREAK;
                burst(horn?RIP:SHARD,7,.52,horn?GOLD:WHITE);
                cross(FLASH,0,0,0,.94*fade,t*.14,horn?GOLD:SKY);
            }
            case SUN -> {
                floorMark(DIAL,0,.08,0,2*r*sqrt(f),t*.025,WHITE);
                orbit(SUN,12,r*sqrt(f),.5+f,1.52,t*.05,WHITE);
                cross(SUN,0,3.3,0,3.42*open,t*.08,WHITE);
                orbit(STAR,8,1.5,3.3,.56,-t*.15,WHITE);
            }
            case SUN_WIND -> orbit(STAR,7,r,0,.54,t*.16,WHITE);
            case LAMP -> burst(ECHO,9,.66,WHITE);
            case FIST -> {
                pose.mulPose(Axis.XP.rotationDegrees(e.pitch()));
                face(FIST,0,-.24,.72+open*(r-.72),2.41*open,0,WHITE);
                for(int i=1;i<=4;i++) face(i%2==0?ECHO:DIAL,0,-.21,i*r*open/4,1.67+f,t*.23,WHITE);
            }
            case PARRY -> orbit(SHIELD,beat==0?4:8,r*.85,1,1.26,t*.083,beat==0?WHITE:0xffe580);
            case SCALE -> {
                orbit(SCALE,3,.99,1.14,1.38,t*.08,WHITE);
                floorMark(DIAL,0,.07,0,2.2,0,WHITE);
            }
            case BREAK, IMPACT -> {
                pose.translate(0,1,0);
                burst(e.art()==SkillEffectEntity.Art.BREAK?SHARD:SPARK,10,.68,WHITE);
                cross(CRACK,0,0,0,1.8,t*.09,beat==0?GOLD:RUBY);
            }
            case BOWL -> {
                orbit(BOWL,4,.97,.66+.6*f,1.02,t*.12,WHITE);
                if(beat>0) orbit(STAR,beat,.84,1.97,.73,-t*.22,WHITE);
                floorMark(COMPASS,0,.045,0,2.3*open,t*.08,WHITE);
            }
            case ECHO -> {
                for(int i=0;i<3;i++) {
                    double size=.87+f*.6;
                    sprite(ECHO,0,0,0,size,size,i==1?PI/2:0,i==2?PI/2:0,0,WHITE,1);
                }
            }
            case CINDER, RED_SLAM -> {
                boolean slam=e.art()==SkillEffectEntity.Art.RED_SLAM;
                floorMark(CRACK,0,.085,0,r*2.14*open,.31,GOLD);
                for(int i=0;i<16;i++){
                    double a=i*PI/8,radius=r*(slam?sqrt(f):.73),h=(i%3+1)*(1-f)*open;
                    sprite(SPIKE,sin(a)*radius,h/2,cos(a)*radius,.95,h,a,0,0,i%2==0?RUBY:GOLD,1);
                }
                burst(SPARK,12,.8,GOLD);
            }
            case EMBER_MARK -> {
                for(int i=0;i<28;i++){
                    double a=i*PI/14;
                    floorMark(i%2==0?CUT:CRACK,r*sin(a),.08,r*cos(a),.38+r*.21,a,RUBY);
                }
            }
            case RING -> {
                for(int i=0;i<96;i++){
                    double a=i*PI/48;
                    if(abs(cos(a-beat*.76))>.94)continue;
                    double rad=r*f;
                    sprite(SPIKE,rad*sin(a),.41,rad*cos(a),.56+rad*.068,.87,a,0,0,i%2==0?GOLD:RUBY,1);
                    floorMark(CRACK,rad*sin(a),.075,rad*cos(a),1.74,a,0xff6421);
                }
            }
            case SCORCH -> {
                for(double z=.35;z<=r;z+=.75){
                    floorMark(CRACK,0,0,z,1.75,.31,RUBY);
                    if(t>7)cross(SPIKE,0,.55,z,1.62,0,GOLD);
                }
            }
            case EMBER_QUILL -> {
                pose.mulPose(Axis.XP.rotationDegrees(e.pitch()));
                for(int i=0;i<3;i++){
                    pose.pushPose();
                    pose.mulPose(Axis.ZP.rotation((float)(i*PI/3)));
                    sprite(SHARD,0,0,r*.57,.72,r,0,PI/2,0,0xff612d,1);
                    sprite(SPIKE,0,0,r*.56,.32,r*.91,0,PI/2,0,GOLD,1);
                    pose.popPose();
                }
                face(SPARK,0,0,r,.6,.24,WHITE);
            }
            case MAW, JAWS -> {
                pose.mulPose(Axis.XP.rotationDegrees(e.pitch()));
                if(e.art()==SkillEffectEntity.Art.JAWS) {
                    for(int s:new int[]{-1,1})for(int k=-2;k<=2;k++)
                        sprite(HORN,k*.41,s*(.36+1.32*(1-open)),max(.75,r*.72-.16*abs(k)),
                                .87*s,-1.3*s,0,0,k*.15,0xff995f,1);
                    face(FLASH,0,0,r*.75,2.4*open,.32,GOLD);
                } else for(double z=.42;z<r;z+=.36){
                    double a=z*1.4-t*.45;
                    cross(SPIKE,sin(a)*.33,cos(a)*.33,z,.71+z*.085,a,(int)(z*3)%2==0?GOLD:RUBY);
                }
            }
            case POUNCE -> {
                for(int s:new int[]{-1,1}){
                    sprite(WING,s*1.48,1.67+.35*sin(f*PI),-.27,s*3.24,2.45,s*.34,0,s*(.52-f),0xff571f,1);
                    sprite(HORN,s*.52,2.11,.57,s*1.39,1.69,0,0,0,RUBY,1);
                }
                orbit(SPARK,12,r*open,.5,.69,t*.16,GOLD);
            }
            case STONE_CHIPS -> {
                cross(CRACK,0,0,0,1.27*open,beat*.7,GOLD);
                burst(SHARD,4,.33,WHITE);
            }
            case REAP -> burst(LEAF,5,.76,WHITE);
            case DASH -> {
                pose.mulPose(Axis.XP.rotationDegrees(e.pitch()));
                for(int s:new int[]{-1,1})
                    sprite(WING,s*1.08,.34,r*open,s*2.24,1.48,s*.45,0,s*(.6-f),WHITE,1);
            }
            case CHOP -> floorMark(CRACK,0,.07,min(r,2.3),r*open,.5,RUBY);
            case CLAW -> {
                pose.mulPose(Axis.XP.rotationDegrees(e.pitch()));
                face(PAW,.2,0,min(r,2.25),1.1*open,-.47,RUBY);
            }
            case WARNING -> {
                // The rim and both sides mark the same sector as the butcher's hit test.
                for(int i=-8;i<=8;i++) {
                    double a=toRadians(beat*i/8.);
                    floorMark(CUT,sin(a)*r,.06,cos(a)*r,.72,a+.76,RUBY);
                    if(abs(i)==8 || i==0) for(double z=.62;z<r;z+=.68)
                        floorMark(SPARK,sin(a)*z,.055,cos(a)*z,.59,a,RUBY);
                }
            }
            case CHAIN_CUT -> {
                sprite(ARC,0,0,0,2*r,r,0,0,.45-f,0xffb47b,1);
                for(int k=-3;k<=3;k++)
                    face(LINK,k*.44,(f-.5)*k*.32,.2-.04*k*k,.54,PI/2-f*.6,WHITE);
            }
            case CHAIN_FIRE -> {
                floorMark(CRACK,0,.04,0,2*r*open,t*.08,RUBY);
                orbit(LINK,8,r,.1+1.15*open,1.5,t*.02,0xff9e54);
                burst(SPARK,12,.63,GOLD);
            }
            case MIRAGE -> {
                orbit(SHADOW,6,r,1.6,.88,t*.16,PURPLE);
                orbit(ECHO,6,r+.32,1.6,1.1,t*.16,PURPLE);
            }
            case WISP -> orbit(beat>0?ECHO:MIST,3,r,.35+1.3*f,.38,t*.28,beat>0?SKY:PURPLE);
            case RUSH -> {
                for(int s:new int[]{-1,1})
                    sprite(WIND,s*.55,.65,-f,.8,1.4,PI/2,0,-PI/2,RUBY,.93);
            }
            case FOCUS -> {
                Glyph motif=switch(beat) {
                    case 0 -> SNOW;
                    case 1 -> COMPASS;
                    case 2 -> SCALE;
                    case 3 -> FIST;
                    default -> FLASH;
                };
                orbit(motif,4,r*(1.42-f),.84+.67*f,.62,t*.19,beat>=2?GOLD:WHITE);
            }
            case HEX -> {
                pose.mulPose(Axis.XP.rotationDegrees(e.pitch()));
                for(double z=.64;z<r;z+=.8)
                    face(ECHO,0,0,z,.45+.17*sin(z*2-t),z+t*.21,PURPLE);
            }
        }
    }

    public static final class Bolt<T extends net.minecraft.world.entity.projectile.Projectile> extends EntityRenderer<T> {
        private final boolean ice;
        public Bolt(EntityRendererProvider.Context c, boolean ice) { super(c); this.ice=ice; }
        @Override public ResourceLocation getTextureLocation(T e) { return SHEET; }
        @Override public void render(T e,float yaw,float partial,PoseStack pose,MultiBufferSource b,int light) {
            var art=new PixelArts(pose,b,0,1,0,1);
            Vec3 v=e.getDeltaMovement();
            pose.pushPose();
            pose.mulPose(Axis.YP.rotation((float)atan2(v.x,v.z)));
            pose.mulPose(Axis.XP.rotation((float)-atan2(v.y,v.horizontalDistance())));
            art.face(ice?SNOW:COMPASS,0,0,0,.81,e.tickCount*.27,WHITE);
            for(int k=0;k<2;k++)
                art.sprite(ice?ICE:FLASH,0,0,0,.54,1.04,k*PI/2,PI/2,0,ice?WHITE:SKY,1);
            for(int i=1;i<=3;i++)
                art.cross(ice?SHARD:SPARK,.12*sin(e.tickCount-i),.09*cos(e.tickCount-i),-.31*i,
                        .53-i*.1,e.tickCount*.17,ice?SKY:GOLD);
            pose.popPose();
        }
    }

    public static final class Shard extends EntityRenderer<TriangleShardProjectileEntity> {
        public Shard(EntityRendererProvider.Context c) { super(c); }
        @Override public ResourceLocation getTextureLocation(TriangleShardProjectileEntity e) { return SHEET; }
        @Override public void render(TriangleShardProjectileEntity e,float yaw,float partial,PoseStack pose,MultiBufferSource b,int light) {
            var art=new PixelArts(pose,b,0,1,0,1);
            Vec3 v=e.getDeltaMovement();
            pose.pushPose();
            pose.mulPose(Axis.YP.rotation((float)atan2(v.x,v.z)));
            pose.mulPose(Axis.XP.rotation((float)-atan2(v.y,v.horizontalDistance())));
            for(int i=0;i<4;i++) {
                double size=.72-i*.115;
                art.sprite(SHARD,0,0,-.24*i,size,size,0,0,e.tickCount*.51-i*.3,WHITE,1-.23*i);
            }
            art.sprite(SHARD,0,0,0,.62,.88,0,PI/2,0,WHITE,1);
            pose.popPose();
        }
    }
}
