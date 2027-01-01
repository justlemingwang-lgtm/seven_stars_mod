package com.example.examplemod.client;

import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import static java.lang.Math.*;

/** Local +Y is up, +Z faces the victim. Keep each face inside its 16 px atlas cell. */
final class RiftMesh {
    static final ResourceLocation TEXTURE=ResourceLocation.fromNamespaceAndPath("sevenstars","textures/entity/disorder_arms.png");
    private static final RenderType LAYER=RenderType.entityTranslucent(TEXTURE);
    private final PoseStack stack;
    private final VertexConsumer vertices;
    private final int overlay,light;
    private final float opacity;
    private int shade,brightness,r,g,b,a;
    private float u,v;
    RiftMesh(PoseStack stack,MultiBufferSource source,int light,boolean hurt,float opacity){
        this.stack=stack;vertices=source.getBuffer(LAYER);this.light=light;
        overlay=hurt?OverlayTexture.pack(0,3):OverlayTexture.NO_OVERLAY;
        this.opacity=opacity;
    }
    void push(){stack.pushPose();}
    void pop(){stack.popPose();}
    void at(double x,double y,double z){push();stack.translate(x,y,z);}
    void turn(double deg){stack.mulPose(Axis.YP.rotationDegrees((float)deg));}
    void roll(double deg){stack.mulPose(Axis.ZP.rotationDegrees((float)deg));}
    void pitch(double deg){stack.mulPose(Axis.XP.rotationDegrees((float)deg));}
    void face(Vec3 dir){
        if(dir.lengthSqr()>.00001)stack.mulPose(new Quaternionf().rotationTo(0,0,1,(float)dir.x,(float)dir.y,(float)dir.z));
    }
    void scale(double s){stack.scale((float)s,(float)s,(float)s);}
    private void tile(int tex,int tint,double alpha,boolean bright){
        r=tint>>16&255;g=tint>>8&255;b=tint&255;a=(int)(opacity*255*min(1,max(0,alpha)));
        brightness=bright?LightTexture.FULL_BRIGHT:light;
        u=(tex%4)*.25f+.001f;v=(tex/4)*.25f+.001f;
    }
    private void point(float x,float y,float z,float du,float dv){
        vertices.vertex(stack.last().pose(),x,y,z).color(r*shade>>8,g*shade>>8,b*shade>>8,a)
                .uv(u+du,v+dv).overlayCoords(overlay).uv2(brightness).normal(0,1,0).endVertex();
    }
    private void wall(float x,float z,float xx,float zz,float y,float yy,int amount){
        shade=amount;
        point(x,y,z,0,.248f);point(xx,y,zz,.248f,.248f);point(xx,yy,zz,.248f,0);point(x,yy,z,0,0);
    }
    private void cap(float x,float z,float xx,float zz,float y,int amount){
        shade=amount;
        point(x,y,z,0,0);point(xx,y,z,.248f,0);point(xx,y,zz,.248f,.248f);point(x,y,zz,0,.248f);
    }
    void veil(int texture,int color,double width,double height,double opacity){
        tile(texture,color,opacity,true);
        wall((float)-width/2,0,(float)width/2,0,0,(float)height,256);
    }
    void block(int tex,int tint,double x,double y,double z,double w,double h,double d){
        cuboid(tex,tint,x,y,z,w,h,d,1,false);
    }
    void glow(int tint,double x,double y,double z,double w,double h,double d,double alpha){
        cuboid(0,tint,x,y,z,w,h,d,alpha,true);
    }
    void cuboid(int tex,int tint,double x,double y,double z,double w,double h,double d,double alpha,boolean bright){
        if(alpha<=.01||w<=0||h<=0||d<=0)return;
        tile(tex,tint,alpha,bright);
        float l=(float)(x-w/2),r=(float)(x+w/2),lo=(float)(y-h/2),hi=(float)(y+h/2);
        float f=(float)(z+d/2),b=(float)(z-d/2);
        wall(l,f,r,f,lo,hi,bright?256:237);wall(r,b,l,b,lo,hi,bright?217:183);
        wall(l,b,l,f,lo,hi,bright?241:203);wall(r,f,r,b,lo,hi,bright?224:161);
        cap(l,b,r,f,hi,256);cap(l,f,r,b,lo,bright?189:138);
    }
    /** Horizontal segmented ring with gaps, for target marks and the lips of the bell. */
    void band(double y,double radius,double width,int count,int color,double alpha){
        double length=2*radius*tan(PI/count)*.94;
        push();
        for(int i=0;i<count;i++){
            glow(color,0,y,radius,length,width,width,alpha);turn(360d/count);
        }
        pop();
    }
}
