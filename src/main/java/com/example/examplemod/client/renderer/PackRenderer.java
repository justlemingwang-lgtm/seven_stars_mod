package com.example.examplemod.client.renderer;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.workshop.Workshop;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.CuriosRendererRegistry;
import top.theillusivec4.curios.api.client.ICurioRenderer;

@Mod.EventBusSubscriber(modid = ExampleMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class PackRenderer implements ICurioRenderer {
    private static final ResourceLocation SKIN = ResourceLocation.fromNamespaceAndPath(ExampleMod.MODID, "textures/entity/qi_jetpack.png");
    private final ModelPart model;

    @SubscribeEvent public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> CuriosRendererRegistry.register(Workshop.PACK.get(), PackRenderer::new));
    }

    public PackRenderer() {
        MeshDefinition mesh = new MeshDefinition();
        var shape = CubeListBuilder.create().texOffs(0, 0).addBox(-4, 1, 2.8F, 8, 10, 3)
                .texOffs(24, 0).addBox(-2, 2, 5.8F, 4, 8, 3)
                .texOffs(24, 14).addBox(-1, 3, 8.8F, 2, 4, 1);
        for (int side : new int[]{-4, 4}) {
            shape.texOffs(0, 14).addBox(side - 2, 1, 4, 4, 10, 4)
                    .texOffs(40, 0).addBox(side - 2.5F, 1, 3.5F, 5, 2, 5)
                    .texOffs(40, 0).addBox(side - 2.5F, 9, 3.5F, 5, 2, 5)
                    .texOffs(40, 9).addBox(side - 1.5F, 11, 4.5F, 3, 2, 3)
                    .texOffs(40, 15).addBox(side - 2, 13, 4, 4, 1, 4);
        }
        mesh.getRoot().addOrReplaceChild("pack", shape, PartPose.ZERO);
        model = LayerDefinition.create(mesh, 64, 32).bakeRoot();
    }

    @Override public <T extends LivingEntity, M extends EntityModel<T>> void render(ItemStack item, SlotContext slot,
            PoseStack pose, RenderLayerParent<T, M> parent, MultiBufferSource buffers, int light, float limbSwing,
            float amount, float partial, float age, float yaw, float pitch) {
        if (!(parent.getModel() instanceof HumanoidModel<?> body)) return;
        pose.pushPose();
        body.body.translateAndRotate(pose);
        model.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(SKIN)), light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }
}
