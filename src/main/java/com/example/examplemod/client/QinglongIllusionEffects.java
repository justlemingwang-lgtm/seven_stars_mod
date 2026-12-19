package com.example.examplemod.client;

import com.example.examplemod.ClientConfig;
import com.example.examplemod.ExampleMod;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.client.event.RenderGuiOverlayEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

import static com.example.examplemod.client.ClientQinglongIllusion.ritualTime;
import static com.example.examplemod.stage3.AzureDragonAscension.*;

@Mod.EventBusSubscriber(modid = ExampleMod.MODID, value = Dist.CLIENT)
public final class QinglongIllusionEffects {
    private QinglongIllusionEffects() {}

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Minecraft minecraft = Minecraft.getInstance();
        ClientArmorDisableData.tick();
        if (minecraft.player == null || minecraft.level == null) {
            ClientQinglongIllusion.clear();
            return;
        }
        if (minecraft.isPaused()) return;
        ClientQinglongIllusion.tick(minecraft.level);
        if (ClientQinglongIllusion.isActive() && minecraft.level.random.nextFloat() < lava(ritualTime(0))/3) {
            minecraft.level.addParticle(ParticleTypes.FLAME,
                    minecraft.player.getX() + (minecraft.level.random.nextDouble() - 0.5D) * 0.8D,
                    minecraft.player.getY() + minecraft.level.random.nextDouble() * 1.8D,
                    minecraft.player.getZ() + (minecraft.level.random.nextDouble() - 0.5D) * 0.8D,
                    0.0D, 0.025D, 0.0D);
        }
    }

    @SubscribeEvent
    public static void onSky(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY || !ClientQinglongIllusion.isActive()) return;
        double t = ritualTime(event.getPartialTick());
        float night = darkness(t);
        if (night <= 0) return;

        // Tint only the sky, before terrain draws. Do not change the world's clock or weather.
        Matrix4f pose = event.getPoseStack().last().pose();
        var previousShader = RenderSystem.getShader();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder buffer = Tesselator.getInstance().getBuilder();
        buffer.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        int alpha = (int)(night*223);
        int horizon = (int)(18+190*lava(t));
        for (int side = 0; side < 4; side++) {
            float x = side == 0 || side == 3 ? -1 : 1;
            float z = side < 2 ? -1 : 1;
            buffer.vertex(pose,x,1,z).color(5,5,21,alpha).endVertex();
            buffer.vertex(pose,-z,1,x).color(5,5,21,alpha).endVertex();
            buffer.vertex(pose,-z,-1,x).color(horizon,15,29,alpha).endVertex();
            buffer.vertex(pose,x,-1,z).color(horizon,15,29,alpha).endVertex();
        }
        for (int y = -1; y <= 1; y += 2) {
            int r = y == 1 ? 5 : horizon, g = y == 1 ? 5 : 15, b = y == 1 ? 21 : 29;
            buffer.vertex(pose,-1,y,-1).color(r,g,b,alpha).endVertex();
            buffer.vertex(pose,1,y,-1).color(r,g,b,alpha).endVertex();
            buffer.vertex(pose,1,y,1).color(r,g,b,alpha).endVertex();
            buffer.vertex(pose,-1,y,1).color(r,g,b,alpha).endVertex();
        }
        BufferUploader.drawWithShader(buffer.end());
        RenderSystem.setShader(() -> previousShader);
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }

    @SubscribeEvent
    public static void onDusk(RenderGuiEvent.Pre event) {
        if (!ClientQinglongIllusion.isActive()) return;
        int alpha = (int)(darkness(ritualTime(event.getPartialTick()))*80);
        if (alpha > 0) event.getGuiGraphics().fill(0, 0, event.getWindow().getGuiScaledWidth(),
                event.getWindow().getGuiScaledHeight(), (alpha << 24) | 0x090920);
    }

    @SubscribeEvent
    public static void onOverlay(RenderGuiOverlayEvent.Post event) {
        if (!ClientQinglongIllusion.isActive() || Minecraft.getInstance().options.hideGui) return;
        // Keep the established phase-three color and per-overlay opacity at the end of the fade.
        int alpha = Math.round(16*lava(ritualTime(event.getPartialTick())));
        if (alpha > 0) event.getGuiGraphics().fill(0, 0, event.getWindow().getGuiScaledWidth(),
                event.getWindow().getGuiScaledHeight(), (alpha << 24) | 0xD13B08);
    }

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        if (!ClientQinglongIllusion.isActive()) return;
        double t = ritualTime(event.getPartialTick());
        float dusk = darkness(t), heat = lava(t);
        event.setRed(Mth.lerp(heat, Mth.lerp(dusk,event.getRed(),0.06F), 0.48F));
        event.setGreen(Mth.lerp(heat, Mth.lerp(dusk,event.getGreen(),0.035F), 0.24F));
        event.setBlue(Mth.lerp(heat, Mth.lerp(dusk,event.getBlue(),0.095F), 0.16F));
    }

    @SubscribeEvent
    public static void onFog(ViewportEvent.RenderFog event) {
        if (!ClientQinglongIllusion.isActive()) return;
        double t = ritualTime(event.getPartialTick());
        float density = Math.max(0.6F*darkness(t), lava(t));
        if (density <= 0) return;
        event.setNearPlaneDistance(Mth.lerp(density,event.getNearPlaneDistance(),3.0F));
        event.setFarPlaneDistance(Mth.lerp(density,event.getFarPlaneDistance(),48.0F));
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onCamera(ViewportEvent.ComputeCameraAngles event) {
        if (!ClientQinglongIllusion.isActive() || ClientConfig.DISABLE_QINGLONG_CAMERA_SHAKE.get()) return;
        double t = ritualTime(event.getPartialTick());
        double idle = ClientQinglongIllusion.getVisualTicks() + event.getPartialTick();
        float scale = ClientConfig.QINGLONG_ILLUSION_SHAKE_SCALE.get().floatValue();
        float shock = tremor(t)*scale, drift = lava(t)*scale;
        event.setYaw(event.getYaw() + (float)(Math.sin(t*1.74)*0.95*shock + Math.sin(idle*0.13)*0.7*drift));
        event.setPitch(event.getPitch() + (float)(Math.cos(t*2.1)*1.25*shock + Math.cos(idle*0.11)*0.45*drift));
        event.setRoll(event.getRoll() + (float)(Math.sin(t*1.26)*1.45*shock + Math.sin(idle*0.09)*0.8*drift));
    }
}
