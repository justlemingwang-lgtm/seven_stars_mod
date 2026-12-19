package com.example.examplemod.client.renderer;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.client.model.AzureDragonModel;
import com.example.examplemod.entity.AzureDragonEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BeaconRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import static com.example.examplemod.stage3.AzureDragonAscension.*;
import static com.example.examplemod.stage3.AzureDragonPose.*;
import static com.example.examplemod.stage3.Stage3Constants.*;

final class AzureDragonEffects extends RenderLayer<AzureDragonEntity, AzureDragonModel> {
    private static final RenderType MARKINGS = RenderType.eyes(ResourceLocation.fromNamespaceAndPath(
            ExampleMod.MODID, "textures/entity/azure_dragon_emissive.png"));
    private static final RenderType RIBBON = RenderType.entityTranslucentEmissive(ResourceLocation.fromNamespaceAndPath(
            ExampleMod.MODID, "textures/entity/azure_dragon_ribbon.png"), false);
    private static final RenderType SEAL = RenderType.entityTranslucentEmissive(ResourceLocation.fromNamespaceAndPath(
            ExampleMod.MODID, "textures/entity/azure_dragon_seal.png"), false);
    private static final RenderType STARS = RenderType.entityTranslucentEmissive(ResourceLocation.fromNamespaceAndPath(
            ExampleMod.MODID, "textures/entity/azure_dragon_stars.png"), false);

    AzureDragonEffects(AzureDragonRenderer renderer) {
        super(renderer);
    }

    // Draw before the model's yaw and inverted axes are applied, in world-space block units.
    static void renderAscension(PoseStack stack, MultiBufferSource buffers, AzureDragonEntity dragon, float partial) {
        double t = dragon.getAttackTick() + partial;
        float formation = circle(t);
        if (formation <= 0) return;
        float heat = lava(t);
        float power = beam(t);
        float radius = 10.5F * (float)smooth((t-CIRCLE_START)/39);
        double entityY = Mth.lerp(partial, dragon.yOld, dragon.getY());
        stack.pushPose();
        stack.translate(0, dragon.ritualGroundY()-entityY+0.065, 0);
        int ember = 0xff0000 | ((int)(255-148*heat) << 8) | (int)(255-194*heat);
        plate(stack, buffers.getBuffer(SEAL), radius, -0.009*t, ember, Math.sqrt(formation));
        stack.translate(0,0.045,0);
        plate(stack, buffers.getBuffer(STARS), radius*0.59F, 0.019*t, ember, formation);

        if (power > 0) {
            // A white-hot column rises through an expanding sleeve of light.
            int height = Math.max(1,(int)(320*smooth((t-BEAM_START)/10)));
            float width = power*(0.72F+0.06F*Mth.sin((float)t*0.46F)+0.38F*tremor(t));
            float[] color = {0.58F+0.42F*heat, 1-0.58F*heat, 0.93F-0.8F*heat};
            stack.pushPose();
            stack.translate(-0.5,0,-0.5);
            BeaconRenderer.renderBeaconBeam(stack,buffers,BeaconRenderer.BEAM_LOCATION,partial,1.0F,
                    dragon.tickCount,0,height,color,width,2.1F*width);
            stack.popPose();
            helix(stack,buffers.getBuffer(RIBBON),t,power,Math.min(height,36),ember);
        }
        stack.popPose();
    }

    private static void plate(PoseStack stack, VertexConsumer out, double radius, double rotation,
                              int color, double opacity) {
        stack.pushPose();
        stack.mulPose(Axis.YP.rotation((float)rotation));
        vertex(stack,out,-radius,0,-radius,0,0,color,opacity);
        vertex(stack,out,-radius,0,radius,0,1,color,opacity);
        vertex(stack,out,radius,0,radius,1,1,color,opacity);
        vertex(stack,out,radius,0,-radius,1,0,color,opacity);
        stack.popPose();
    }

    private static void helix(PoseStack stack, VertexConsumer out, double t, float power, int height, int color) {
        for (int strand = 0; strand < 3; strand++) {
            for (int i = 0; i < 48; i++) {
                for (int corner = 0; corner < 4; corner++) {
                    double f = (i+(corner == 1 || corner == 2 ? 1 : 0))/48.0;
                    double y = height*f;
                    double angle = strand*Mth.TWO_PI/3 + y*0.39 - t*0.17;
                    double r = power*(1.7 + 3.4*Math.exp(-y*0.27) + (corner < 2 ? -0.5 : 0.5));
                    vertex(stack,out,Math.cos(angle)*r,y,Math.sin(angle)*r,f*4-t*0.09,
                            corner < 2 ? 0 : 1,color,power*(1-f*f));
                }
            }
        }
    }

    @Override
    public void render(PoseStack stack, MultiBufferSource buffers, int light, AzureDragonEntity dragon,
                       float swing, float stride, float partial, float age, float yaw, float pitch) {
        if (dragon.isInvisible()) return;
        float glow = dragon.isDefeated() ? 1 - dragon.getAttackTick()/(float)DEFEAT_SEQUENCE_TICKS
                : 0.75F + 0.2F*(float)Math.sin(0.16*age);
        getParentModel().renderToBuffer(stack, buffers.getBuffer(MARKINGS), LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY, glow, glow, glow, 1);
        double t = dragon.getAttackTick()+partial;
        stack.pushPose();
        stack.translate(0, 1.501, 0);
        switch (dragon.getAttackType()) {
            case PHYSICAL_BREATH -> breath(stack, buffers, t, dragon.attackPitch(), false);
            case AZURE_BREATH -> breath(stack, buffers, t, dragon.attackPitch(), true);
            default -> {}
        }
        stack.popPose();
    }

    private void breath(PoseStack stack, MultiBufferSource buffers, double t, float pitch, boolean azure) {
        int windup = azure ? AZURE_BREATH_WINDUP : PHYSICAL_BREATH_WINDUP;
        int active = azure ? AZURE_BREATH_ACTIVE : PHYSICAL_BREATH_ACTIVE;
        double range = azure ? AZURE_BREATH_RANGE : PHYSICAL_BREATH_RANGE;
        int color = azure ? 0x2fffea : 0xff531b;
        if (t < windup || t >= windup+active) return;
        stack.translate(0,-MOUTH_HEIGHT,-MOUTH_REACH);
        stack.mulPose(Axis.XP.rotationDegrees(pitch));

        // Two crossed cores plus two spiralling outer wisps. Twist about the actual aim axis.
        VertexConsumer out = buffers.getBuffer(RIBBON);
        for (int strand = 0; strand < 4; strand++) {
            boolean core = strand < 2;
            int tint = core ? (azure ? 0xcaffff : 0xffe790) : color;
            for (int i = 0; i < 36; i++) {
                for (int corner = 0; corner < 4; corner++) {
                    double f = (i + (corner == 1 || corner == 2 ? 1 : 0))/36.0;
                    double az = strand*Math.PI/2 + (core ? 0.13*t : f*11-0.37*t+strand*Math.PI/2);
                    double r = (0.3+2.7*f)*(1+0.16*Math.sin(23*f-t*0.67));
                    double edge = corner < 2 ? -1 : 1;
                    double offset = r*(core ? edge*0.72 : 0.74+edge*0.88);
                    vertex(stack,out,Math.cos(az)*offset,Math.sin(az)*offset,-range*f,
                            f*5-t*0.18,edge<0 ? 0 : 1,tint,0.97*(1-smooth((f-0.72)/0.28)));
                }
            }
        }
    }

    private static void vertex(PoseStack stack, VertexConsumer out, double x, double y, double z,
                               double u, double v, int color, double alpha) {
        out.vertex(stack.last().pose(),(float)x,(float)y,(float)z)
                .color(color >> 16, color >> 8 & 255, color & 255, (int)(255*alpha))
                .uv((float)u,(float)v).overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(LightTexture.FULL_BRIGHT).normal(stack.last().normal(),0,-1,0).endVertex();
    }
}
