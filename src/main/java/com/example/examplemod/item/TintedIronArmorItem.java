package com.example.examplemod.item;

import com.example.examplemod.client.renderer.ArmorTint;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;

import java.util.function.Consumer;

/** Uses the active resource pack's iron armor without changing material or dye recipes. */
public class TintedIronArmorItem extends ArmorItem {
    private final int tint;

    public TintedIronArmorItem(ArmorMaterial material, Type type, Properties properties, int tint) {
        super(material, type, properties);
        this.tint = tint;
    }

    public int tint() {
        return tint;
    }

    @Override
    public String getArmorTexture(ItemStack stack, Entity entity, EquipmentSlot slot, String type) {
        return slot == EquipmentSlot.LEGS ? "minecraft:textures/models/armor/iron_layer_2.png"
                : "minecraft:textures/models/armor/iron_layer_1.png";
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new ArmorTint());
    }
}
