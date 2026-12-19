package com.example.examplemod.client.renderer;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.client.model.AzureDragonModel;
import com.example.examplemod.client.AzureCombatClient;
import com.example.examplemod.entity.AzureEchoEntity;
import com.example.examplemod.skill.SkillRank;
import com.example.examplemod.stage3.AzureDragonAttackType;
import com.example.examplemod.stage3.AzureDragonPose;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import static com.example.examplemod.entity.AzureEchoEntity.*;
import static com.example.examplemod.stage3.Stage3Constants.*;
import static java.lang.Math.*;

public final class AzureEchoRenderer extends EntityRenderer<AzureEchoEntity> {
    private static final ResourceLocation SKIN = ResourceLocation.fromNamespaceAndPath(ExampleMod.MODID, "textures/entity/azure_dragon.png");
    private static final RenderType GHOST = RenderType.entityTranslucentEmissive(SKIN, false);
    private final AzureDragonModel dragon;
    private final ModelPart sword;
    private final ModelPart[] tail = new ModelPart[11];

    public AzureEchoRenderer(EntityRendererProvider.Context context) {
        super(context);
        dragon = new AzureDragonModel(context.bakeLayer(AzureDragonModel.LAYER));
        ModelPart parts = context.bakeLayer(AzureDragonModel.LAYER).getChild("root");
        sword = parts.getAllParts().filter(p -> p.hasChild("right_sword")).findFirst().orElseThrow().getChild("right_sword");
        sword.setPos(0, 0, 0);
        sword.setRotation(0, 0, 0);
        for (int i = 0; i < tail.length; i++) {
            tail[i] = parts.getChild("tail_" + (i + 1));
            tail[i].setPos(0, 0, 4);
        }
    }

    @Override public ResourceLocation getTextureLocation(AzureEchoEntity echo) { return SKIN; }

    @Override public void render(AzureEchoEntity echo, float yaw, float partial, PoseStack stack,
                                 MultiBufferSource buffers, int light) {
        if (!(echo.owner() instanceof Player player)) return;
        float age = echo.tickCount + partial;
        if (age >= echo.duration()) return;
        Vec3 delta = player.getPosition(partial).subtract(echo.getPosition(partial));
        float facing = player.getViewYRot(partial);
        float pitch = player.getViewXRot(partial);
        boolean localView = Minecraft.getInstance().getCameraEntity() == player
                && Minecraft.getInstance().options.getCameraType().isFirstPerson();
        stack.pushPose();
        stack.translate(delta.x, delta.y, delta.z);
        if (echo.rank() == SkillRank.NORMAL || echo.rank() == SkillRank.MEDIUM && age < SLASH_END) {
            stack.mulPose(Axis.YP.rotationDegrees(-echo.initialYaw()));
            stack.translate(-0.33, 1.15, 0.3);
            stack.mulPose(Axis.ZP.rotationDegrees(-18));
            stack.pushPose();
            stack.mulPose(Axis.YP.rotationDegrees(-82 + 164 * smooth(age / 8)));
            stack.scale(1.24F, -1.24F, -1.24F);
            part(sword, stack, buffers.getBuffer(GHOST), fade(age, 9));
            stack.popPose();
            arc(stack, buffers, age / 8, CLEAVE_RANGE, 1);
        } else {
            if (echo.rank() == SkillRank.MEDIUM && age < SWEEP_TICKS) {
                stack.pushPose();
                // The first-person camera doesn't turn with the body. Keep the coiling tip in frame.
                float swing = AzureCombatClient.swing(age);
                float coil = smooth(min(1, (age - SLASH_END) / (TURN_END - SLASH_END)));
                stack.mulPose(Axis.YP.rotationDegrees(-echo.initialYaw()));
                if (localView) {
                    stack.translate(-0.45, 0.84, 0.48);
                    stack.mulPose(Axis.XP.rotationDegrees(pitch));
                    stack.mulPose(Axis.YP.rotationDegrees(-64 + 118 * swing + 4 * coil));
                } else {
                    stack.mulPose(Axis.YP.rotationDegrees(180 - 180 * coil - 360 * swing));
                    stack.translate(0, 0.88, 0);
                }
                float growth = 0.8F * (0.15F + 0.85F * smooth(min(1, (age - SLASH_END) / 9)));
                if (localView) growth *= 0.84F;
                stack.scale(growth, -growth, growth);
                VertexConsumer out = buffers.getBuffer(GHOST);
                for (int i = 0; i < tail.length; i++) {
                    stack.mulPose(Axis.YP.rotationDegrees((float)(12 + 2 * sin(age * .55F)) * (1 - min(1, swing * 6))));
                    stack.mulPose(Axis.XP.rotationDegrees((float) sin(age * 0.32 + i * 0.5) * (2 - swing)));
                    part(tail[i], stack, out, min(1, (SWEEP_TICKS - age) * 0.5F));
                    stack.translate(0, 0, 0.5);
                }
                stack.popPose();
            }
            stack.mulPose(Axis.YP.rotationDegrees(-facing));
            if (echo.transformed()) {
                float t = AzureCombatClient.ascent(age);
                float fireAge = age - BREATH_START;
                stack.translate(0, player.getEyeHeight(), 0);
                stack.pushPose();
                double scale = 0.46 * (0.20 + 0.80 * smooth(t));
                stack.translate(0, AzureCombatClient.jump(t), 0);
                stack.mulPose(Axis.XP.rotationDegrees(-22 * (1 - t)));
                stack.translate(0, -scale * AzureDragonPose.MOUTH_HEIGHT, -scale * AzureDragonPose.MOUTH_REACH);
                ghost(stack, buffers, AzureDragonAttackType.AZURE_BREATH, AZURE_BREATH_WINDUP * t + max(0, fireAge),
                        age, pitch, (float) scale, smooth(min(t * 1.8F, 1)) * min(1, (echo.duration() - age) / 4) * (localView ? 0.16F : 0.72F));
                stack.popPose();
                if (fireAge >= 0) {
                    stack.mulPose(Axis.XP.rotationDegrees(pitch));
                    Vec3 eye = player.getEyePosition(partial);
                    Vec3 end = breathEnd(player, eye, player.getViewVector(partial));
                    flame(stack, buffers, fireAge, eye.distanceTo(end), localView);
                }
            } else if (echo.rank() == SkillRank.ULTIMATE) {
                stack.pushPose();
                stack.translate(0, 0.65, -1.25);
                ghost(stack, buffers, AzureDragonAttackType.BULL_AZURE_SLASH, BULL_SLASH_WINDUP + age - FIRST_SLASH,
                        age, 0, 0.57F, fade(age, echo.duration()) * (localView ? 0.24F : 0.7F));
                stack.popPose();
                float beat = (age - FIRST_SLASH) / BULL_SLASH_INTERVAL + 0.5F;
                if (beat >= 0 && beat < BULL_SLASH_COUNT) {
                    int side = (int) beat % 2 == 0 ? 1 : -1;
                    stack.translate(0, 1.32, 0);
                    stack.mulPose(Axis.ZP.rotationDegrees(16 * side));
                    arc(stack, buffers, beat % 1, BULL_SLASH_RANGE, side);
                }
            }
        }
        stack.popPose();
    }

    private void ghost(PoseStack stack, MultiBufferSource buffers, AzureDragonAttackType type,
                       float tick, float age, float pitch, float scale, float alpha) {
        stack.scale(1.6F * scale, -1.6F * scale, -1.6F * scale);
        part(dragon.echoPose(type, tick, age, pitch), stack, buffers.getBuffer(GHOST), alpha);
    }

    private static void part(ModelPart part, PoseStack stack, VertexConsumer out, float alpha) {
        part.render(stack, out, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 0.63F, 1, 0.94F, alpha);
    }

    private static float smooth(float f) { return (float) AzureDragonPose.smooth(f); }
    private static float fade(float age, float end) { return min(1, min((age + 1) / 3, (end - age) / 3)); }

    private static void arc(PoseStack stack, MultiBufferSource buffers, float progress, double reach, int side) {
        var mesh = new SkillEffectRenderer.Mesh(stack, buffers.getBuffer(SkillEffectRenderer.GLOW));
        for (int i = 0; i < 16; i++) {
            float t = progress - i * 0.025F;
            if (t <= 0) break;
            double fade = (1 - i / 16.0) * sin(PI * t);
            stack.pushPose();
            stack.mulPose(Axis.YP.rotationDegrees(side * (smooth(t) * 146 - 73)));
            mesh.box(0, 0, reach - 0.25, reach * 0.065, 0.055, 0.24, 0x68ffed, fade);
            mesh.box(0, 0, reach - 0.04, reach * 0.065, 0.03, 0.052, 0xffffca, fade);
            mesh.box(0, 0, reach * 0.67, reach * 0.05, 0.035, reach * 0.25, 0x1ddbbf, fade * 0.45);
            stack.popPose();
        }
    }

    private static void flame(PoseStack stack, MultiBufferSource buffers, float age, double reach, boolean local) {
        var mesh = new SkillEffectRenderer.Mesh(stack, buffers.getBuffer(SkillEffectRenderer.GLOW));
        double start = local ? 0.82 : 0.05;
        if (reach <= start) return;
        double opacity = fade(age, BREATH_TICKS);
        mesh.taper(start, 0.12, reach, 0.20 + reach * 0.055, 8, 0xaffff5, opacity * (local ? 0.09 : 0.42));
        for (int i = 0; i < 60; i++) {
            double z = (i * 2.27 + age * 0.48) % BREATH_RANGE;
            if (z < start || z > reach) continue;
            double a = i * 2.4 + age * 0.27, r = (0.31 + z * 0.105) * (0.77 + 0.2 * sin(i));
            double w = 0.06 + z * 0.012;
            mesh.box(cos(a) * r, sin(a) * r, z, w, w, min(w * 2, reach - z),
                    i % 4 == 0 ? 0xffef9b : i % 2 == 0 ? 0x42edd6 : 0x23b6cc, opacity * 0.73);
        }
    }
}
