package com.example.examplemod.client.renderer;

import com.example.examplemod.item.TintedIronArmorItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

public final class ArmorTint implements IClientItemExtensions {
    @Override
    public Model getGenericArmorModel(LivingEntity wearer, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
        if (!(stack.getItem() instanceof TintedIronArmorItem armor)) return original;
        int tint = armor.tint();
        // Forge requests a model per armor piece. Only the first pass is the metal.
        // The vanilla trim and enchantment passes must retain their own colors.
        return new Model(original::renderType) {
            private boolean base = true;

            @Override
            public void renderToBuffer(PoseStack pose, VertexConsumer vertices, int light, int overlay,
                                       float r, float g, float b, float alpha) {
                if (base) {
                    base = false;
                    r *= (tint >> 16 & 255) / 255F;
                    g *= (tint >> 8 & 255) / 255F;
                    b *= (tint & 255) / 255F;
                }
                original.renderToBuffer(pose, vertices, light, overlay, r, g, b, alpha);
            }
        };
    }
}
