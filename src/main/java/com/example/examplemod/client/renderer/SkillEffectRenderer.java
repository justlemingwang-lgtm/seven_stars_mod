package com.example.examplemod.client.renderer;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.entity.SkillEffectEntity;
import com.example.examplemod.entity.GoldenFingerProjectileEntity;
import com.example.examplemod.entity.IceDipperProjectileEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import static java.lang.Math.*;

public final class SkillEffectRenderer extends EntityRenderer<SkillEffectEntity> {
    private static final ResourceLocation WHITE = ResourceLocation.fromNamespaceAndPath(ExampleMod.MODID,
            "textures/entity/spell_white.png");
    static final RenderType GLOW = RenderType.entityTranslucentEmissive(WHITE, false);
    private static final int GOLD = 0xffbe35, IVORY = 0xfffed5, JADE = 0x46ffda;

    public SkillEffectRenderer(EntityRendererProvider.Context context) { super(context); }
    @Override public ResourceLocation getTextureLocation(SkillEffectEntity effect) { return WHITE; }

    @Override
    public void render(SkillEffectEntity effect, float yaw, float partial, PoseStack stack, MultiBufferSource buffers, int light) {
        float age = effect.tickCount + partial;
        if (age >= effect.art().duration) return;
        stack.pushPose();
        stack.mulPose(Axis.YP.rotationDegrees(-effect.yaw()));
        Mesh mesh = new Mesh(stack, buffers.getBuffer(GLOW));
        if (effect.art() == SkillEffectEntity.Art.GOLD) {
            stack.mulPose(Axis.XP.rotationDegrees(-90));
            mesh.erupt(age, effect.reach());
        } else {
            stack.mulPose(Axis.XP.rotationDegrees(effect.pitch()));
            switch (effect.art()) {
                case LIGHT -> mesh.beam(age, effect.reach());
                case SWORDS -> mesh.volley(age, effect.reach());
                case CHOP -> mesh.chop(age, effect.reach());
                case DASH -> mesh.dash(age, effect.reach());
                case SHATTER -> mesh.shatter(age);
                case CLAW -> mesh.claw(age, effect.reach());
                case SUNBURST -> mesh.sunburst(age,effect.reach());
                case HEX -> mesh.taper(.1,.065,effect.reach(),.025,5,0xb76bff,1-age/6);
            }
        }
        stack.popPose();
    }

    public static final class GoldSeed extends EntityRenderer<GoldenFingerProjectileEntity> {
        public GoldSeed(EntityRendererProvider.Context context) { super(context); }
        @Override public ResourceLocation getTextureLocation(GoldenFingerProjectileEntity seed) { return WHITE; }

        @Override
        public void render(GoldenFingerProjectileEntity seed, float yaw, float partial, PoseStack stack,
                           MultiBufferSource buffers, int light) {
            stack.pushPose();
            var velocity = seed.getDeltaMovement();
            stack.mulPose(Axis.YP.rotation((float) atan2(velocity.x, velocity.z)));
            stack.mulPose(Axis.XP.rotation((float) -atan2(velocity.y, velocity.horizontalDistance())));
            Mesh mesh = new Mesh(stack, buffers.getBuffer(GLOW));
            mesh.box(0, 0, 0, 0.105, 0.105, 0.15, GOLD, 1);
            mesh.box(0, 0, 0.18, 0.065, 0.065, 0.05, IVORY, 1);
            for (int i = 1; i <= 4; i++) {
                mesh.box(0, 0, -0.15 * i, 0.07, 0.07, 0.06, GOLD, 1 - i * 0.18);
            }
            stack.popPose();
        }
    }

    public static final class Horn extends EntityRenderer<com.example.examplemod.entity.GoatHornSpikeProjectileEntity> {
        public Horn(EntityRendererProvider.Context context) { super(context); }
        @Override public ResourceLocation getTextureLocation(com.example.examplemod.entity.GoatHornSpikeProjectileEntity e) { return WHITE; }
        @Override public void render(com.example.examplemod.entity.GoatHornSpikeProjectileEntity e,float yaw,float partial,
                                     PoseStack pose,MultiBufferSource buffers,int light) {
            var v=e.getDeltaMovement();
            pose.pushPose();
            pose.mulPose(Axis.YP.rotation((float)atan2(v.x,v.z)));
            pose.mulPose(Axis.XP.rotation((float)-atan2(v.y,v.horizontalDistance())));
            pose.mulPose(Axis.ZP.rotationDegrees(e.getId()*137+e.tickCount*18));
            Mesh m=new Mesh(pose,buffers.getBuffer(GLOW));
            for(int k=0;k<7;k++){
                double w=(8-k)/64.;
                m.box(0,k*k/256.,-.35+k*.11,w,w,.055,k==1||k==3?GOLD:k<1?0x603932:k<5?0xd39962:IVORY,1);
            }
            for(int k=0;k<6;k++) m.box(0,0,-.49-k*.16,.045,.045,.078,k%2==0?0xff6934:GOLD,.78-k*.12);
            pose.popPose();
        }
    }

    public static final class Icicle extends EntityRenderer<IceDipperProjectileEntity> {
        public Icicle(EntityRendererProvider.Context context) { super(context); }
        @Override public ResourceLocation getTextureLocation(IceDipperProjectileEntity ice) { return WHITE; }

        @Override
        public void render(IceDipperProjectileEntity ice, float yaw, float partial, PoseStack stack,
                           MultiBufferSource buffers, int light) {
            stack.pushPose();
            var velocity = ice.getDeltaMovement();
            stack.mulPose(Axis.YP.rotation((float) atan2(velocity.x, velocity.z)));
            stack.mulPose(Axis.XP.rotation((float) -atan2(velocity.y, velocity.horizontalDistance())));
            Mesh mesh = new Mesh(stack, buffers.getBuffer(GLOW));
            mesh.icicle();
            stack.popPose();
        }
    }

    // Local +Z is the cast direction.
    record Mesh(PoseStack stack, VertexConsumer out) {
        void icicle() {
            for (int i = 0; i < 6; i++) {
                double w = (6 - i) / 32.0;
                box(0, 0, -0.69 + i * 0.18, w, w, 0.09, i < 2 ? 0x428bd6 : i < 4 ? 0x83d5ff : 0xe2ffff, 1);
                box(-w, w, -0.69 + i * 0.18, 0.029, 0.029, 0.09, 0xeaffff, 1);
            }
            for (int i = 0; i < 6; i++) {
                box((i % 3 - 1) * 0.125, i % 2 * 0.125, -0.96 - i * 0.17,
                        0.045, 0.045, 0.09, 0x93ebff, 0.85 - i * 0.13);
            }
        }

        void erupt(double age, double radius) {
            // Eight discrete courses; the footprint is a stepped octagon on a quarter-block grid.
            double fade = min(1, (13 - age) / 4);
            int rings = min(8, 1 + (int)(age * 2.6));
            double unit = radius / 6;
            for (int i = 0; i < rings; i++) {
                int width = 6 - (i * 5 + 3) / 7;
                double z = (i + 0.5) * 0.32 * fade;
                for (int row = -width; row < width; row++) {
                    int inset = max(0, (int) abs(row + 0.5) - width / 2);
                    double w = (width - inset) * unit;
                    double y = (row + 0.5) * unit;
                    int color = row < 0 ? (i % 2 == 0 ? 0xe88c17 : 0xffad1d) : 0xffcb32;
                    if (i >= 6) color = 0xffe871;
                    box(-unit / 2, y, z, w - unit / 2, unit / 2, 0.16 * fade, color, fade);
                    box(w - unit / 2, y, z, unit / 2, unit / 2, 0.16 * fade, IVORY, fade);
                }
            }
            for (int i = 0; i < 12; i++) {
                double a = i * PI / 6;
                double h = (age * 0.19 + i * 0.37) % 1.65;
                box(round(cos(a) * 6) * unit, round(sin(a) * 6) * unit, h, 0.07, 0.07, 0.07, GOLD, fade);
            }
        }

        void dash(double age, double reach) {
            double fade = min(1, (8 - age) / 6);
            int length = (int) ceil(reach * 3);
            for (int side : new int[]{-1, 1}) {
                for (int i = 0; i < length; i++) {
                    double z = reach * (i + 0.5) / length;
                    box(side * 0.34, -0.47, z, 0.055, 0.055, 0.14, 0x8bbfff, fade * 0.8);
                    if (i % 3 == 0) box(side * 0.52, 0.16 + 0.07 * age, z, 0.07, 0.07, 0.07, IVORY, fade);
                }
                // Paired feather fans open at the leading edge, leaving the centre clear.
                for (int i = 0; i < 6; i++) {
                    double x = side * (0.34 + i * (0.12 + age * 0.011));
                    double y = i * 0.13 - 0.08;
                    double z = reach * min(1, (age + 1) / 4) + min(1.1, age * 0.24);
                    box(x, y, z - 0.18, 0.085, 0.085, 0.18, i == 0 ? GOLD : 0xe4ffff, fade);
                    box(x, y, z - 0.59 - 0.075 * i, 0.075, 0.065, 0.23 + i * 0.075, 0x719bf8, fade);
                }
            }
        }

        void shatter(double age) {
            for (int i = 0; i < 14; i++) {
                double a = i * 2.4, r = 0.15 + age * 0.095;
                box(cos(a) * r, sin(a) * r - 0.012 * age * age, (i % 3 - 1) * r,
                        0.055, 0.09, 0.055, i % 2 == 0 ? 0xeaffff : 0x66caff, 1 - age / 7);
            }
        }

        void claw(double age,double reach) {
            double t=floor(age)/9;
            stack.mulPose(Axis.ZP.rotationDegrees(-34));
            for(int lane=-1;lane<=1;lane++) for(int k=0;k<14;k++){
                double f=k/13., lag=t-.42*f-.07*(lane+1);
                if(lag<0 || lag>.54) continue;
                double x=(f-.5)*2.2, y=lane*.26+.32*(1-x*x);
                double z=min(reach,2.5)-.48*x*x;
                double fade=1-lag/.54;
                box(x,y,z,.094,.066,.04,0xb11d38,fade);
                box(x,y+.035,z-.055,.084,.026,.018,lag<.16?IVORY:0xff8749,fade);
            }
        }

        void sunburst(double age,double reach) {
            if(reach<.1) return;
            double t=floor(age), fade=min(1,(12-t)/8), near=min(.8,reach*.25);
            double offset=min(.23,reach*.15);
            stack.translate(0,-offset,0);
            stack.mulPose(Axis.XP.rotation((float)-atan2(offset,reach)));
            reach=hypot(reach,offset);
            double mid=(reach+near)*.5, half=(reach-near)*.5;
            box(0,0,mid,.115*fade,.115*fade,half,IVORY,fade);
            for(int i=0;i<4;i++){
                stack.mulPose(Axis.ZP.rotationDegrees(90));
                box(.24*fade,0,mid,.075*fade,.075*fade,half,GOLD,.8*fade);
            }
            for(int j=0;j<3;j++){
                double z=j==0?near:j==1?near+2*half*min(1,t/5):reach;
                double radius=(j==0?.44:.68)+t*.038;
                ring(radius,.07,z,12,GOLD,fade);
                ring(radius*.75,.035,z-.015,8,IVORY,fade);
                stack.mulPose(Axis.ZP.rotationDegrees((float)t*7));
                for(int i=0;i<8;i++){
                    stack.mulPose(Axis.ZP.rotationDegrees(45));
                    box(0,radius+.1,z,.055,i%2==0?.22:.11,.047,i%2==0?IVORY:0xff8a22,fade);
                }
            }
        }

        void beam(double age, double reach) {
            if (reach < 0.1) return;
            double fade = min(1, (7 - age) / 5);
            // Drop the near end below the crosshair while leaving the impact on the traced point.
            double offset = min(0.26, reach * 0.19);
            stack.translate(0, -offset, 0);
            stack.mulPose(Axis.XP.rotation((float) -atan2(offset, reach)));
            double end = hypot(reach, offset);
            taper(0, 0.095 * fade, end, 0.065 * fade, 10, 0x5abaff, 0.4 * fade);
            taper(0, 0.043 * fade, end, 0.022 * fade, 8, 0xffffff, fade);
            ring(0.16 + age * 0.018, 0.022, end - 0.02, 16, 0x9cffff, fade);
            ring(0.13, 0.02, end * min(1, age / 4), 8, IVORY, fade);
            taper(end - 0.09, 0, end, 0.085 * fade, 6, IVORY, fade);
        }

        void volley(double age, double reach) {
            for (int i = 0; i < SkillEffectEntity.COUNT; i++) {
                double travel = (age - i * SkillEffectEntity.INTERVAL) / SkillEffectEntity.FLIGHT;
                if (travel >= 1) continue;
                double progress = max(0, travel);
                double angle = (i / 2 * 60 + (i % 2) * 180 + 30) * PI / 180;
                double offset = (1 - progress) * 0.36;
                double fade = min(1, age * 1.4) * (travel < 0 ? 0.72 : 1);
                // Keep the waiting blades in front of the first-person near plane.
                double tip = reach * max(0.32, progress);
                stack.pushPose();
                stack.translate(cos(angle) * offset, sin(angle) * offset, tip);
                stack.mulPose(Axis.ZP.rotation((float)angle));
                stack.mulPose(Axis.YP.rotationDegrees(-13));
                stack.mulPose(Axis.ZP.rotationDegrees(45));
                stack.scale(1, 1, (float)min(1, 0.46 + progress));
                taper(-1.25, 0, -0.18, 0.085, 6, 0x21cace, 0.28 * fade);
                taper(-0.86, 0.035, -0.63, 0.035, 6, 0x4095ab, fade);
                taper(-0.91, 0, -0.83, 0.068, 4, GOLD, fade);
                stack.pushPose();
                stack.scale(1, 0.38F, 1);
                taper(-0.65, 0.19, -0.59, 0.13, 4, GOLD, fade);
                taper(-0.59, 0.084, -0.14, 0.065, 4, JADE, fade);
                taper(-0.14, 0.065, 0, 0, 4, IVORY, fade);
                stack.popPose();
                taper(-0.62, 0.035, 0, 0, 4, 0xffffff, fade);
                stack.popPose();
            }
        }

        void chop(double age, double range) {
            double fade = min(1, (10 - age) / 4);
            double swing = min(1, age / 3.5);
            double angle = -64 + 96 * sin(swing * PI / 2);
            stack.pushPose();
            stack.translate(-0.32, 1.47, 0.12);
            stack.mulPose(Axis.ZP.rotationDegrees(17));
            for (int i = 0; i < 18; i++) {
                double a = angle - i * 4;
                if (a < -65) break;
                stack.pushPose();
                stack.mulPose(Axis.XP.rotationDegrees((float)a));
                double opacity = fade * (1 - i / 18.0);
                box(0, 0, 2.08, 0.035, 0.085, 0.66, 0xe42b29, opacity * 0.4);
                box(0, 0, 2.78, 0.04, 0.11, 0.045, 0xffab62, opacity);
                stack.popPose();
            }
            stack.mulPose(Axis.XP.rotationDegrees((float)angle));
            taper(0.28, 0.07, 1.28, 0.09, 8, 0x602231, fade);
            taper(1.18, 0.15, 1.32, 0.15, 8, GOLD, fade);
            box(0, -0.19, 1.97, 0.075, 0.34, 0.67, 0xa52330, fade);
            box(0, 0.135, 2, 0.085, 0.048, 0.7, 0xff9650, fade);
            box(0, -0.53, 1.97, 0.055, 0.04, 0.69, IVORY, fade);
            box(0, -0.585, 1.97, 0.021, 0.02, 0.69, 0xff3428, fade);
            stack.popPose();
            if (age < 2) return;
            double r = range * min(1, (age - 2) / 2.5);
            for (int i = -15; i <= 15; i++) {
                stack.pushPose();
                stack.mulPose(Axis.YP.rotationDegrees(3 * i));
                box(0, 0.085, r, r * 0.027, 0.035, 0.045, 0xff5441, fade);
                stack.popPose();
            }
        }

        void box(double x, double y, double z, double w, double h, double d, int rgb, double alpha) {
            double x0 = x - w, x1 = x + w, y0 = y - h, y1 = y + h, z0 = z - d, z1 = z + d;
            for (double face : new double[]{z0, z1}) {
                point(x0,y0,face,rgb,alpha);
                point(x1,y0,face,rgb,alpha);
                point(x1,y1,face,rgb,alpha);
                point(x0,y1,face,rgb,alpha);
            }
            int side = (rgb & 0xfefefe) >> 1;
            side += (rgb & 0xfcfcfc) >> 2;
            for (double face : new double[]{x0, x1}) {
                point(face,y0,z0,side,alpha);
                point(face,y0,z1,side,alpha);
                point(face,y1,z1,side,alpha);
                point(face,y1,z0,side,alpha);
            }
            for (double face : new double[]{y0, y1}) {
                point(x0,face,z0,rgb,alpha);
                point(x1,face,z0,rgb,alpha);
                point(x1,face,z1,rgb,alpha);
                point(x0,face,z1,rgb,alpha);
            }
        }

        void ring(double radius, double width, double z, int n, int rgb, double alpha) {
            taper(z, radius - width, z, radius, n, rgb, alpha);
        }

        void taper(double z0, double r0, double z1, double r1, int n, int rgb, double alpha) {
            for (int i = 0; i < n; i++) {
                double a = i * PI * 2 / n, b = (i + 1) * PI * 2 / n;
                vertex(a, r0, z0, rgb, alpha);
                vertex(b, r0, z0, rgb, alpha);
                vertex(b, r1, z1, rgb, alpha);
                vertex(a, r1, z1, rgb, alpha);
            }
        }

        void vertex(double angle, double r, double z, int rgb, double alpha) {
            point(cos(angle) * r, sin(angle) * r, z, rgb, alpha);
        }

        void point(double x, double y, double z, int rgb, double alpha) {
            out.vertex(stack.last().pose(), (float)x, (float)y, (float)z)
                    .color(rgb >> 16, rgb >> 8 & 255, rgb & 255, (int)(255 * Mth.clamp(alpha, 0, 1)))
                    .uv(0.5F, 0.5F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT)
                    .normal(stack.last().normal(), 0, 1, 0).endVertex();
        }
    }
}
