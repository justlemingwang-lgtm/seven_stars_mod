package com.example.examplemod.event;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.relic.ChainLinks;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ExampleMod.MODID)
public final class BossMountEvents {
    // Boat collision pickup and forced riding both pass through this event before a seat is assigned.
    @SubscribeEvent
    public static void preventBoarding(EntityMountEvent event) {
        if (event.isMounting() && event.getEntityBeingMounted() instanceof Boat
                && event.getEntityMounting() instanceof LivingEntity rider && ChainLinks.boss(rider)) {
            event.setCanceled(true);
        }
    }
}
