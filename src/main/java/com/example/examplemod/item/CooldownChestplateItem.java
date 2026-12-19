package com.example.examplemod.item;

import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterials;

public class CooldownChestplateItem extends ArmorItem {
    public CooldownChestplateItem(Properties properties) {
        super(ArmorMaterials.IRON, Type.CHESTPLATE, properties);
    }

    @Override
    public boolean canBeDepleted() {
        return false;
    }
}
