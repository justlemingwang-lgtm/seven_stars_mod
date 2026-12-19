package com.example.examplemod.item;

import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;

public class QiHelmetItem extends ArmorItem {
    public QiHelmetItem(Properties properties) {
        super(ArmorMaterials.IRON, Type.HELMET, properties);
    }

    @Override
    public boolean canBeDepleted() {
        return false;
    }
}
