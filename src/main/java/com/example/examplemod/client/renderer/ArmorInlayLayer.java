package com.example.examplemod.client.renderer;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.workshop.Workshop.Metal;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidArmorModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ArmorItem;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent.AddLayers;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/** Draw small metalwork details using the same pose and UVs as the equipped armor. */
@Mod.EventBusSubscriber(modid = ExampleMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ArmorInlayLayer<T extends LivingEntity>
        extends HumanoidArmorLayer<T, HumanoidModel<T>, HumanoidModel<T>> {
    private static final List<EquipmentSlot> SLOTS = List.of(EquipmentSlot.CHEST, EquipmentSlot.LEGS,
            EquipmentSlot.FEET, EquipmentSlot.HEAD);
    private static final ResourceLocation AZURE = texture(Metal.AZURE, 1);
    private static final ResourceLocation AZURE_LEGS = texture(Metal.AZURE, 2);
    private static final ResourceLocation STEEL = texture(Metal.STEEL_ARMOR, 1);
    private static final ResourceLocation STEEL_LEGS = texture(Metal.STEEL_ARMOR, 2);
    private final HumanoidModel<T> inner, outer;

    private static ResourceLocation texture(Metal material, int layer) {
        return ResourceLocation.fromNamespaceAndPath(ExampleMod.MODID,
                "textures/models/armor/" + material.id + "_inlay_" + layer + ".png");
    }

    private ArmorInlayLayer(RenderLayerParent<T, HumanoidModel<T>> parent, HumanoidModel<T> inner,
                            HumanoidModel<T> outer, AddLayers event) {
        super(parent, inner, outer, event.getContext().getModelManager());
        this.inner = inner;
        this.outer = outer;
    }

    @SubscribeEvent
    public static void register(AddLayers event) {
        for (String skin : event.getSkins()) {
            var renderer = event.getPlayerSkin(skin);
            attach(event, renderer, ModelLayers.PLAYER_INNER_ARMOR, ModelLayers.PLAYER_OUTER_ARMOR);
        }
        attach(event, event.getEntityRenderer(EntityType.ARMOR_STAND),
                ModelLayers.ARMOR_STAND_INNER_ARMOR, ModelLayers.ARMOR_STAND_OUTER_ARMOR);
        for (var type : List.of(EntityType.ZOMBIE, com.example.examplemod.registry.ModEntities.ARCANE_ZOMBIE.get(), EntityType.HUSK, EntityType.SKELETON,
                EntityType.STRAY, EntityType.WITHER_SKELETON)) {
            attach(event, event.getEntityRenderer(type), ModelLayers.PLAYER_INNER_ARMOR, ModelLayers.PLAYER_OUTER_ARMOR);
        }
        for (var type : List.of(EntityType.PIGLIN, EntityType.PIGLIN_BRUTE, EntityType.ZOMBIFIED_PIGLIN)) {
            attach(event, event.getEntityRenderer(type), ModelLayers.PIGLIN_INNER_ARMOR, ModelLayers.PIGLIN_OUTER_ARMOR);
        }
        attach(event, event.getEntityRenderer(EntityType.DROWNED), ModelLayers.DROWNED_INNER_ARMOR, ModelLayers.DROWNED_OUTER_ARMOR);
        attach(event, event.getEntityRenderer(EntityType.ZOMBIE_VILLAGER),
                ModelLayers.ZOMBIE_VILLAGER_INNER_ARMOR, ModelLayers.ZOMBIE_VILLAGER_OUTER_ARMOR);
    }

    @SuppressWarnings("unchecked")
    private static <T extends LivingEntity> void attach(AddLayers event, EntityRenderer<T> renderer,
                                                       ModelLayerLocation inner, ModelLayerLocation outer) {
        if (!(renderer instanceof LivingEntityRenderer<?, ?> living)
                || !(living.getModel() instanceof HumanoidModel<?>)) return;
        var humanoid = (LivingEntityRenderer<T, HumanoidModel<T>>) living;
        humanoid.addLayer(new ArmorInlayLayer<>(humanoid,
                new HumanoidArmorModel<>(event.getEntityModels().bakeLayer(inner)),
                new HumanoidArmorModel<>(event.getEntityModels().bakeLayer(outer)), event));
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, T wearer, float limbSwing,
                       float amount, float partial, float age, float yaw, float pitch) {
        for (EquipmentSlot slot : SLOTS) {
            var stack = wearer.getItemBySlot(slot);
            if (!(stack.getItem() instanceof ArmorItem armor) || armor.getEquipmentSlot() != slot
                    || !(armor.getMaterial() instanceof Metal metal) || metal == Metal.MAGE || metal == Metal.ARCHMAGE) continue;
            boolean leggings = slot == EquipmentSlot.LEGS;
            HumanoidModel<T> model = leggings ? inner : outer;
            getParentModel().copyPropertiesTo(model);
            setPartVisibility(model, slot);
            ResourceLocation inlay = metal == Metal.AZURE ? (leggings ? AZURE_LEGS : AZURE)
                    : (leggings ? STEEL_LEGS : STEEL);
            model.renderToBuffer(pose, buffers.getBuffer(RenderType.armorCutoutNoCull(inlay)),
                    light, OverlayTexture.NO_OVERLAY, 1, 1, 1, 1);
        }
    }
}
