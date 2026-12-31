package com.example.examplemod.client;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.disorder.Disorder;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import java.util.SplittableRandom;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.joml.Matrix4f;

import static java.lang.Math.*;

/** Sky geometry is baked once. The horizon, torn star field and broken moon drift independently. */
@Mod.EventBusSubscriber(modid=ExampleMod.MODID,bus=Mod.EventBusSubscriber.Bus.MOD,value=Dist.CLIENT)
public final class DisorderSky extends DimensionSpecialEffects {
    private VertexBuffer dome, fractures, moon;

    private DisorderSky() { super(Float.NaN,false,SkyType.NONE,false,false); }

    @SubscribeEvent public static void register(RegisterDimensionSpecialEffectsEvent event) {
        event.register(ResourceLocation.fromNamespaceAndPath(ExampleMod.MODID,"disorder"),new DisorderSky());
    }

    @SuppressWarnings("removal")
    @SubscribeEvent public static void setup(FMLClientSetupEvent event) {
        // Both palettes use Minecraft's own animated floor and wall fire models.
        event.enqueueWork(()->ItemBlockRenderTypes.setRenderLayer(Disorder.FLAME.get(),RenderType.cutout()));
    }

    @Override public boolean isFoggyAt(int x,int z) { return false; }
    @Override public float[] getSunriseColor(float time,float fraction) { return null; }
    @Override public Vec3 getBrightnessDependentFogColor(Vec3 original,float sun) {
        return original.multiply(.20,.16,.27).add(.165,.116,.295).scale(.72+.28*sun);
    }

    @Override public boolean renderSky(ClientLevel world,int ticks,float partial,PoseStack stack,Camera camera,
                                        Matrix4f projection,boolean foggy,Runnable setupFog) {
        setupFog.run();
        if (foggy || camera.getFluidInCamera()!=FogType.NONE ||
                camera.getEntity() instanceof LivingEntity living &&
                (living.hasEffect(MobEffects.BLINDNESS) || living.hasEffect(MobEffects.DARKNESS))) return true;
        if (dome==null) {
            dome=bake(DisorderSky::stars);
            fractures=bake(DisorderSky::faults);
            moon=bake(DisorderSky::moon);
        }
        var view=stack.last().pose();
        double time=world.getGameTime()+partial;
        float light=.70f+.30f*world.getSkyDarken(partial);
        float[] oldColor=RenderSystem.getShaderColor().clone();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        try {
            RenderSystem.setShaderColor(light,light,light,1);
            draw(dome,view,projection,time/72000);
            RenderSystem.setShaderColor(.95f,.95f,1,.87f+.09f*(float)sin(time*.012));
            draw(fractures,view,projection,-time/138000);
            RenderSystem.setShaderColor(1,1,1,1);
            draw(moon,view,projection,time/34000);
        } finally {
            VertexBuffer.unbind();
            RenderSystem.setShaderColor(oldColor[0],oldColor[1],oldColor[2],oldColor[3]);
            RenderSystem.disableBlend();
            RenderSystem.enableCull();
            RenderSystem.depthMask(true);
        }
        return true;
    }

    private static void draw(VertexBuffer mesh,Matrix4f view,Matrix4f proj,double yaw) {
        mesh.bind();
        mesh.drawWithShader(new Matrix4f(view).rotateY((float)(yaw%(2*PI))),proj,GameRenderer.getPositionColorShader());
    }
    private static VertexBuffer bake(java.util.function.Consumer<BufferBuilder> fn) {
        var b=Tesselator.getInstance().getBuilder();
        b.begin(VertexFormat.Mode.TRIANGLES,DefaultVertexFormat.POSITION_COLOR);
        fn.accept(b);
        var v=new VertexBuffer(VertexBuffer.Usage.STATIC);
        v.bind();
        v.upload(b.end());
        VertexBuffer.unbind();
        return v;
    }

    private static void point(BufferBuilder b,Vec3 p,int rgb,int alpha) {
        b.vertex(p.x,p.y,p.z).color(rgb>>16&255,rgb>>8&255,rgb&255,alpha).endVertex();
    }
    private static void quad(BufferBuilder b,Vec3 a,Vec3 c,Vec3 d,Vec3 e,int rgb,int alpha) {
        point(b,a,rgb,alpha);point(b,c,rgb,alpha);point(b,d,rgb,alpha);
        point(b,d,rgb,alpha);point(b,e,rgb,alpha);point(b,a,rgb,alpha);
    }
    private static Vec3 sphere(double az,double el) {
        return new Vec3(sin(az)*cos(el),sin(el),cos(az)*cos(el)).scale(32);
    }
    private record Plane(Vec3 origin,Vec3 right,Vec3 up) {
        static Plane at(double az,double el,double twist) {
            Vec3 normal=sphere(az,el);
            Vec3 east=new Vec3(cos(az),0,-sin(az));
            Vec3 north=normal.cross(east).normalize();
            return new Plane(normal,east.scale(cos(twist)).add(north.scale(sin(twist))),
                    north.scale(cos(twist)).subtract(east.scale(sin(twist))));
        }
        Vec3 p(double x,double y) { return origin.add(right.scale(x)).add(up.scale(y)); }
        void tile(BufferBuilder b,double x,double y,double w,double h,int color,int alpha) {
            quad(b,p(x,y),p(x+w,y),p(x+w,y+h),p(x,y+h),color,alpha);
        }
    }

    private static void stars(BufferBuilder b) {
        double[] heights={-PI/2,-.75,-.34,-.10,0,.14,.42,.86,PI/2};
        int[] colors={0x070818,0x161938,0x352660,0x523779,0x514372,0x303365,0x151c42,0x0b102e,0x06091c};
        for(int k=1;k<heights.length;k++) for(int s=0;s<64;s++) {
            double a=s*PI/32,d=(s+1)*PI/32;
            Vec3 p=sphere(a,heights[k-1]), q=sphere(d,heights[k-1]);
            Vec3 r=sphere(d,heights[k]), t=sphere(a,heights[k]);
            int lo=colors[k-1],hi=colors[k];
            point(b,p,lo,255);point(b,q,lo,255);point(b,r,hi,255);
            point(b,r,hi,255);point(b,t,hi,255);point(b,p,lo,255);
        }
        var rng=new SplittableRandom(20262026L);
        // A broken, pixelated nebula spans the sky both above and below the islands.
        for (int i=0;i<4800;i++) {
            double a=rng.nextDouble(2*PI);
            double scatter=rng.nextDouble(-1,1);
            double h=.76*sin(a+.3)+.12*sin(a*4)+scatter*abs(scatter)*.37;
            var face=Plane.at(a,h,0);
            double w=.13*(1+rng.nextInt(6));
            face.tile(b,0,0,w,w,rng.nextBoolean()?0x7664e4:0x37b8d6,(int)(8+23*(1-abs(scatter))));
        }
        int[] tints={0xabeaff,0xdad9ff,0xf4cada,0xffedbf};
        for(int i=0;i<2550;i++) {
            var f=Plane.at(rng.nextDouble(2*PI),asin(rng.nextDouble(-1,1)),0);
            double size=.034+pow(rng.nextDouble(),5)*.113;
            int color=tints[rng.nextInt(tints.length)];
            f.tile(b,-size/2,-size/2,size,size,color,rng.nextInt(115,256));
            if (i%43==0) {
                f.tile(b,-.25,-.037,.50,.074,color,155);
                f.tile(b,-.037,-.30,.074,.60,color,155);
            }
        }
    }

    private static void faults(BufferBuilder b) {
        var rng=new SplittableRandom(135659);
        for(int n=0;n<9;n++) {
            var f=Plane.at(n*2.4,n%3==0?-.5:n%3==1?.49:.9,rng.nextDouble(-.92,.92));
            int tint=n%3==0?0xf78fc9:n%3==1?0x66edff:0xb1a0ff;
            double x=-22,y=0;
            for (int s=0;s<12;s++) {
                double nx=x+rng.nextDouble(1.8,5.1),ny=y+rng.nextDouble(-2.7,2.7);
                double w=.2+sin(PI*s/12)*rng.nextDouble(.3,1.7);
                // Dark cuts reveal a bright bevel on just one side of the split.
                for(int l=4;l>=1;l--){
                    double glow=.14*l*l;
                    quad(b,f.p(x,y),f.p(nx,ny),f.p(nx,ny+glow),f.p(x,y+glow),tint,l==1?195:17);
                }
                quad(b,f.p(x,y),f.p(nx,ny),f.p(nx,ny-.35*w),f.p(x,y-w),0x080722,226);
                if (s%3==1) {
                    point(b,f.p(x,y),tint,187);
                    point(b,f.p(x+.20,y+.02),tint,177);
                    point(b,f.p(x-2,y+5),tint,0);
                }
                for(int i=0;i<3;i++) {
                    double px=x+rng.nextDouble(-1,1),py=y-rng.nextDouble(1,5),r=rng.nextDouble(.15,1.17);
                    quad(b,f.p(px,py),f.p(px+r,py-.1),f.p(px+r*.43,py-r),f.p(px-.17*r,py-r*.75),0x15102e,216);
                    quad(b,f.p(px,py),f.p(px+r,py-.1),f.p(px+r,py),f.p(px,py+.1),tint,198);
                }
                x=nx;y=ny;
            }
        }
    }

    private static void moon(BufferBuilder b) {
        var f=Plane.at(.27,.43,-.17);
        for (int i=14;i>0;i--) f.tile(b,-5-i*.33,-5-i*.33,10+i*.66,10+i*.66,0x87b8fa,4);
        int[] lunar={0xf7f5e2,0xbacff0,0x89a4d1,0xe6f2ff};
        var rng=new SplittableRandom(991);
        for (int x=-8;x<8;x++) for(int y=-8;y<8;y++) {
            boolean left=x<floor(y*.37+sin(y*.64)), high=y>floor(-x*.32+sin(x*.8));
            int group=(left?1:0)+(high?2:0);
            double px=x*.55+(left?-.5:.23),py=y*.55+(high?.36:-.20);
            if (group==1) {px-=.51;py-=.68;}
            if (group==2) {px+=.55;py+=.44;}
            int color=lunar[rng.nextDouble()<.08?2:sin(x*.83)+cos(y*1.4)>.78?1:group==1?3:0];
            if (x==-8 || y==-8) color=0x94b2ed;
            f.tile(b,px,py,.553,.553,color,255);
        }
        for (int i=0;i<48;i++) {
            double x=rng.nextDouble(-11,12), y=-.35*x+rng.nextDouble(-1.6,1.6);
            if (abs(x)<5.3) continue;
            double r=rng.nextDouble(.08,.53);
            f.tile(b,x,y,r,r,lunar[i%4],220);
        }
    }
}
