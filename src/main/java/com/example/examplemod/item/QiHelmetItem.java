package com.example.examplemod.item;

import net.minecraft.world.item.ArmorMaterials;

public class QiHelmetItem extends TintedIronArmorItem {
    public QiHelmetItem(Properties properties) {
        super(ArmorMaterials.IRON, Type.HELMET, properties, 0xB3F4E6);
    }

    @Override
    public boolean canEquip(net.minecraft.world.item.ItemStack stack, net.minecraft.world.entity.EquipmentSlot slot,
                            net.minecraft.world.entity.Entity entity) {
        return entity instanceof net.minecraft.world.entity.player.Player player && player.isCreative()
                && super.canEquip(stack, slot, entity);
    }

    @Override
    public boolean canBeDepleted() {
        return false;
    }
}
