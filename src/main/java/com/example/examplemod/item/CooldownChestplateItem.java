package com.example.examplemod.item;

import net.minecraft.world.item.ArmorMaterials;

public class CooldownChestplateItem extends TintedIronArmorItem {
    public CooldownChestplateItem(Properties properties) {
        super(ArmorMaterials.IRON, Type.CHESTPLATE, properties, 0xFFD080);
    }

    @Override
    public boolean canBeDepleted() {
        return false;
    }
}
