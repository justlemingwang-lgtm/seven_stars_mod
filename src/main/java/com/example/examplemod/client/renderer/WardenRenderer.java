package com.example.examplemod.client.renderer;

import com.example.examplemod.client.model.CreatureModel.Rig;
import com.example.examplemod.relic.ChainWarden;
import com.example.examplemod.relic.ChainWarden.Move;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Ground warnings belong to the caster, independently of chain packets and ship fixtures. */
public final class WardenRenderer extends SimpleMobRenderers<ChainWarden> {
    public WardenRenderer(EntityRendererProvider.Context context) { super(context, Rig.WARDEN); }

    private static boolean groundEffect(Move move) {
        return move == Move.PYRE || move == Move.ERUPT;
    }

    @Override public boolean shouldRender(ChainWarden guard, Frustum frustum, double x, double y, double z) {
        return super.shouldRender(guard, frustum, x, y, z) || groundEffect(guard.moveType())
                && frustum.isVisible(AABB.ofSize(guard.impact().add(0, 1, 0), 6, 3, 6));
    }

    @Override public void render(ChainWarden guard, float yaw, float partial, PoseStack pose,
                                 MultiBufferSource buffers, int light) {
        super.render(guard, yaw, partial, pose, buffers, light);
        Move move = guard.moveType();
        if (!groundEffect(move)) return;
        Vec3 delta = guard.impact().subtract(guard.getPosition(partial));
        var mesh = new SkillEffectRenderer.Mesh(pose, buffers.getBuffer(SkillEffectRenderer.GLOW));
        pose.pushPose();
        pose.translate(delta.x, delta.y + .045, delta.z);
        float age = guard.elapsed() + partial;
        if (move == Move.ERUPT) {
            float t = Mth.clamp(age / ChainWarden.ERUPT_TICKS, 0, 1);
            double height = .15 + 1.5 * Math.sin(t * Math.PI);
            for (int i = 0; i < 8; i++) {
                mesh.box(0, height, 2.2, .16, height, .16, 0xff4b24, .86 * (1 - t));
                mesh.box(0, height * .75, 2.2, .19, height * .75, .19, 0xffc64c, .62 * (1 - t));
                pose.mulPose(Axis.YP.rotationDegrees(45));
            }
        } else {
            double radius = ChainWarden.PYRE_RADIUS;
            double progress = Math.min(1, age / ChainWarden.PYRE_TICKS);
            pose.mulPose(Axis.XP.rotationDegrees(90));
            mesh.ring(radius, .085, 0, 32, 0xff3928, .92);
            mesh.ring(Math.max(.06, radius * progress), .06, -.01, 32, 0xffda72, .8);
            pose.mulPose(Axis.ZP.rotationDegrees(age * 2));
            for (int i = 0; i < 8; i++) {
                mesh.box(0, 2.32, 0, .085, .28, .03, 0xff6624, .9);
                mesh.box(0, 2.12, 0, .23, .06, .03, 0xffc64c, .94);
                pose.mulPose(Axis.ZP.rotationDegrees(45));
            }
        }
        pose.popPose();
    }
}
