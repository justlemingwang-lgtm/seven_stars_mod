package com.example.examplemod.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.IronGolemModel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.IronGolemRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.animal.IronGolem;

/** Keep the vanilla crack layers and attach a charged steel breastplate to the torso. */
public final class SpellGolemRenderer extends IronGolemRenderer {
    public SpellGolemRenderer(EntityRendererProvider.Context context) {
        super(context);
        addLayer(new RenderLayer<IronGolem, IronGolemModel<IronGolem>>(this) {
            @Override public void render(PoseStack pose, MultiBufferSource buffers, int light, IronGolem golem,
                                         float walk, float speed, float partial, float age, float yaw, float pitch) {
                if (golem.isInvisible()) return;
                pose.pushPose();
                getParentModel().root().getChild("body").translateAndRotate(pose);
                pose.scale(.0625F,.0625F,.0625F);
                pose.translate(0,4,-6.25);
                var mesh=new SkillEffectRenderer.Mesh(pose,buffers.getBuffer(SkillEffectRenderer.GLOW));
                mesh.box(0,0,0,9.15,2.2,.38,0x334961,1);
                for(int side:new int[]{-1,1}) {
                    mesh.box(side*6,0,-.43,2.7,.48,.18,0x63ede3,1);
                    mesh.box(side*8,0,-.55,.46,2.8,.25,0xbacbd0,1);
                }
                pose.mulPose(Axis.ZP.rotationDegrees(45));
                mesh.box(0,0,-.61,3,3,.55,0x638394,1);
                mesh.box(0,0,-1.2,2.35,2.35,.27,0x122f49,1);
                mesh.box(0,0,-1.52,1.65,1.65,.19,0x41dacc,1);
                mesh.box(0,0,-1.81,.87,.87,.17,0xe3fffd,.7+.3*Math.sin(age*.2));
                pose.popPose();
            }
        });
    }
}
