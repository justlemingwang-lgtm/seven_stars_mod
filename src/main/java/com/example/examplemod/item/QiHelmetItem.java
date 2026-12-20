package com.example.examplemod.item;

import net.minecraft.world.item.ArmorMaterials;

public class QiHelmetItem extends TintedIronArmorItem {
    public QiHelmetItem(Properties properties) {
        super(ArmorMaterials.IRON, Type.HELMET, properties, 0xB3F4E6);
    }

    @Override
    public boolean canBeDepleted() {
        return false;
    }
}
