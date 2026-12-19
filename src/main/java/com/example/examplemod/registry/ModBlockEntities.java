package com.example.examplemod.registry;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.relic.*;
import com.example.examplemod.block.GoatHornAltarBlockEntity;
import com.example.examplemod.block.AzureSoulContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModBlockEntities {
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, ExampleMod.MODID);

    public static final RegistryObject<BlockEntityType<GoatHornAltarBlockEntity>> GOAT_HORN_ALTAR = BLOCK_ENTITIES.register("goat_horn_altar",
            () -> BlockEntityType.Builder.of(GoatHornAltarBlockEntity::new, ModBlocks.GOAT_HORN_ALTAR.get()).build(null));
    public static final RegistryObject<BlockEntityType<AzureSoulContainerBlockEntity>> AZURE_SOUL_CONTAINER = BLOCK_ENTITIES.register("azure_soul_container",
            () -> BlockEntityType.Builder.of(AzureSoulContainerBlockEntity::new, ModBlocks.AZURE_SOUL_CONTAINER.get()).build(null));

    public static final RegistryObject<BlockEntityType<BuriedClay.BrushSite>> SUSPICIOUS_CLAY = BLOCK_ENTITIES.register("suspicious_clay",
            () -> BlockEntityType.Builder.of(BuriedClay.BrushSite::new, ModBlocks.SUSPICIOUS_CLAY.get()).build(null));
    public static final RegistryObject<BlockEntityType<MagicKiln.Furnace>> MAGIC_KILN = BLOCK_ENTITIES.register("magic_kiln",
            () -> BlockEntityType.Builder.of(MagicKiln.Furnace::new, ModBlocks.MAGIC_KILN.get()).build(null));
    public static final RegistryObject<BlockEntityType<ShipTrial>> SHIP_SEAL = BLOCK_ENTITIES.register("ship_seal",
            () -> BlockEntityType.Builder.of(ShipTrial::new, ModBlocks.SHIP_SEAL.get()).build(null));

    public static void register(IEventBus eventBus) {
        BLOCK_ENTITIES.register(eventBus);
    }
}
