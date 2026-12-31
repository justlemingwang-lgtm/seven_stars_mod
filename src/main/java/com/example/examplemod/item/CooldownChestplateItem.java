package com.example.examplemod.item;

import net.minecraft.world.item.ArmorMaterials;

public class CooldownChestplateItem extends TintedIronArmorItem {
    public CooldownChestplateItem(Properties properties) {
        super(ArmorMaterials.IRON, Type.CHESTPLATE, properties, 0xFFD080);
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
