package com.example.examplemod.client.renderer;

import com.example.examplemod.registry.ModBlocks;
import com.example.examplemod.relic.ChainPost;
import com.example.examplemod.relic.ChainWarden;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class ChainPostRenderer extends EntityRenderer<ChainPost> {
    private static final ResourceLocation POST = ResourceLocation.fromNamespaceAndPath("sevenstars", "textures/block/mooring_post.png");

    public ChainPostRenderer(EntityRendererProvider.Context context) { super(context); }

    @Override public ResourceLocation getTextureLocation(ChainPost post) { return POST; }

    @Override public boolean shouldRender(ChainPost post, Frustum frustum, double x, double y, double z) {
        Entity victim = post.level().getEntity(post.targetId());
        return super.shouldRender(post, frustum, x, y, z) || victim != null
                && frustum.isVisible(new AABB(post.position(), victim.position()).inflate(1.4));
    }

    @Override public void render(ChainPost post, float yaw, float partial, PoseStack pose,
                                 MultiBufferSource buffers, int light) {
        float age = post.age() + partial;
        float rise = Mth.clamp(age / 5, .04F, 1);
        float tension = Mth.clamp(age / ChainWarden.WINCH_TICKS, 0, 1);
        pose.pushPose();
        pose.scale(.86F, 1.2F * rise, .86F);
        pose.translate(-.5, 0, -.5);
        for (int i = 0; i < 2; i++) {
            Minecraft.getInstance().getBlockRenderer().renderSingleBlock(ModBlocks.MOORING_POST.get().defaultBlockState(),
                    pose, buffers, light, OverlayTexture.NO_OVERLAY);
            pose.translate(0, 1, 0);
        }
        pose.popPose();

        var mesh = new SkillEffectRenderer.Mesh(pose, buffers.getBuffer(SkillEffectRenderer.GLOW));
        int color = tension < .72F ? 0xffc85d : 0xff4321;
        for (int i = 0; i < 3; i++) {
            double y = (.15 + 1.05 * i) * rise;
            mesh.box(0, y, 0, .5, .135 * rise, .5, 0x354155, 1);
            mesh.box(0, y, 0, .505, .043 * rise, .505, color, 1);
        }
        Entity victim = post.level().getEntity(post.targetId());
        if (victim != null) {
            Vec3 origin = post.getPosition(partial);
            Vec3 end = victim.getPosition(partial).add(0, victim.getBbHeight() * .55, 0);
            LinkRenderer.links(pose, mesh, origin, origin.add(0, 1.2 * rise, 0), end, 1 - tension);
        }
    }
}
