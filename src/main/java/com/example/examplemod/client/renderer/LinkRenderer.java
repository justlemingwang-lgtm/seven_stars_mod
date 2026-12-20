package com.example.examplemod.client.renderer;

import com.example.examplemod.ExampleMod;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.HashMap;
import java.util.Map;

@Mod.EventBusSubscriber(modid=ExampleMod.MODID, value=Dist.CLIENT)
public final class LinkRenderer {
    private record Pair(int a, int b) {}
    private static final Map<Pair, Long> visible = new HashMap<>();

    public static void show(int a, int b) {
        var level = Minecraft.getInstance().level;
        if (level != null) visible.put(new Pair(a, b), level.getGameTime() + 6);
    }

    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut event) { visible.clear(); }

    @SubscribeEvent public static void render(RenderLevelStageEvent event) {
        var mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || mc.level == null || visible.isEmpty()) return;
        visible.values().removeIf(end -> end <= mc.level.getGameTime());
        var pose = event.getPoseStack();
        var buffers = mc.renderBuffers().bufferSource();
        var mesh = new SkillEffectRenderer.Mesh(pose, buffers.getBuffer(SkillEffectRenderer.GLOW));
        for (Pair pair : visible.keySet()) {
            Entity a = mc.level.getEntity(pair.a), b = mc.level.getEntity(pair.b);
            if (a == null || b == null) continue;
            Vec3 from = a.getPosition(event.getPartialTick()).add(0, a.getBbHeight() * .55, 0);
            Vec3 to = b.getPosition(event.getPartialTick()).add(0, b.getBbHeight() * .55, 0);
            Vec3 camera = event.getCamera().getPosition();
            links(pose, mesh, camera, from, to, 1);
        }
        buffers.endBatch(SkillEffectRenderer.GLOW);
    }

    static void links(PoseStack pose, SkillEffectRenderer.Mesh mesh, Vec3 camera, Vec3 from, Vec3 to, double slack) {
        Vec3 delta = to.subtract(from);
        if (delta.lengthSqr() > 48 * 48) return;
        Vec3 start = from.subtract(camera);
        int n = Math.max(1, (int) Math.ceil(delta.length() / .22));
        pose.pushPose();
        pose.translate(start.x, start.y, start.z);
        pose.mulPose(Axis.YP.rotation((float) Math.atan2(delta.x, delta.z)));
        for (int i = 0; i < n; i++) {
            double f = (i + .5) / n;
            pose.pushPose();
            pose.translate(0, delta.y * f - slack * 1.1 * f * (1 - f), delta.horizontalDistance() * f);
            pose.mulPose(Axis.XP.rotation((float) -Math.atan2(delta.y + slack * (2.2 * f - 1.1), delta.horizontalDistance())));
            pose.mulPose(Axis.ZP.rotationDegrees(i % 2 == 0 ? 25 : 115));
            for (int side : new int[]{-1, 1}) {
                mesh.box(.066 * side, 0, 0, .022, .023, .126, side > 0 ? 0xffc46a : 0x58667a, 1);
                mesh.box(0, 0, .12 * side, .082, .023, .021, 0xb4c5d6, 1);
            }
            pose.popPose();
        }
        pose.popPose();
    }
}
