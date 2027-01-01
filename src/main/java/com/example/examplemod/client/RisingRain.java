package com.example.examplemod.client;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.disorder.Archipelago;
import com.example.examplemod.disorder.Disorder;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;

/** Upward rain in world coordinates. Only dense streams of short, lit, pixel-wide drops. */
@Mod.EventBusSubscriber(modid=ExampleMod.MODID,value=Dist.CLIENT)
public final class RisingRain {
    @SubscribeEvent public static void draw(RenderLevelStageEvent event) {
        if (event.getStage()!=RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        var world=Minecraft.getInstance().level;
        if (world==null || world.dimension()!=Disorder.DOMAIN) return;
        var camera=event.getCamera();
        var eye=camera.getPosition();
        if (!world.getBiome(BlockPos.containing(eye)).is(Disorder.RAIN)) return;
        double time=(world.getGameTime()%12000)+event.getPartialTick();
        float angle=camera.getYRot()*Mth.DEG_TO_RAD;
        float dx=Mth.cos(angle)*.022f, dz=Mth.sin(angle)*.022f;
        Matrix4f pose=event.getPoseStack().last().pose();
        var old=RenderSystem.getShader();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        try {
            RenderSystem.setShader(GameRenderer::getPositionColorShader);
            var b=Tesselator.getInstance().getBuilder();
            b.begin(VertexFormat.Mode.QUADS,DefaultVertexFormat.POSITION_COLOR);
            var pos=new BlockPos.MutableBlockPos();
            for (int i=-15;i<=15;i++) for (int k=-15;k<=15;k++) {
                int radius=i*i+k*k;
                if (radius>224) continue;
                int x=Mth.floor(eye.x)+i,z=Mth.floor(eye.z)+k;
                long h=Archipelago.hash(3827,x,z);
                float px=(float)(x+((h>>8)&255)/256.0-eye.x),pz=(float)(z+((h>>16)&255)/256.0-eye.z);
                double phase=time*(4+(h&3))/10.0+((h>>24)&2047)/64.0-eye.y;
                float y=(float)(Mth.positiveModulo(phase+12,24)-12);
                float distance=px*px+pz*pz+y*y;
                if (distance<1.5f) continue;
                if (!world.isEmptyBlock(pos.set(x,Mth.floor(eye.y+y),z))) continue;
                // Stop rain under a nearby roof, without hiding it below the island.
                int roof=world.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,x,z);
                if (roof>pos.getY()&&roof-pos.getY()<=42) continue;
                float tail=y-.24f-(h>>36&7)*.052f;
                int alpha=(int)((1-radius/225f)*Math.min(1,12-Math.abs(y))*Math.min(1,(distance-1.5f)/6)*195);
                b.vertex(pose,px-dx,tail,pz-dz).color(55,164,227,8).endVertex();
                b.vertex(pose,px+dx,tail,pz+dz).color(55,164,227,8).endVertex();
                b.vertex(pose,px+dx,y,pz+dz).color(173,255,255,alpha).endVertex();
                b.vertex(pose,px-dx,y,pz-dz).color(173,255,255,alpha).endVertex();
            }
            if (b.building()) {
                var buffer=b.endOrDiscardIfEmpty();
                if (buffer!=null) BufferUploader.drawWithShader(buffer);
            }
        } finally {
            RenderSystem.setShader(()->old);
            RenderSystem.enableCull();
            RenderSystem.depthMask(true);
            RenderSystem.disableBlend();
        }
    }
}
