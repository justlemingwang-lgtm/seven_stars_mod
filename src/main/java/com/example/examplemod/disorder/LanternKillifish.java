package com.example.examplemod.disorder;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.AbstractSchoolingFish;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Small wetland shoals. The light on the tail is emissive, not a light block. */
public final class LanternKillifish extends AbstractSchoolingFish {
    public LanternKillifish(EntityType<? extends LanternKillifish> type, Level level) {
        super(type,level);
    }

    @Override public int getMaxSchoolSize(){return 6;}
    @Override protected SoundEvent getFlopSound(){return SoundEvents.TROPICAL_FISH_FLOP;}
    @Override public ItemStack getBucketItemStack(){return new ItemStack(IslandLife.LANTERN_BUCKET.get());}
}
