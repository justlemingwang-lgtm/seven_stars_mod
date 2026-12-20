package com.example.examplemod.registry;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.relic.*;
import com.example.examplemod.block.FirstStarSiteBlock;
import com.example.examplemod.block.GoatHornAltarBlock;
import com.example.examplemod.block.QiSappingTriangleTileBlock;
import com.example.examplemod.block.SoulCalmingLampBlock;
import com.example.examplemod.block.WritingTableBlock;
import com.example.examplemod.block.AzureSealChainBlock;
import com.example.examplemod.block.AzureSoulContainerBlock;
import com.example.examplemod.block.AzureButcherSpawnRuneBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModBlocks {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, ExampleMod.MODID);

    public static final RegistryObject<Block> SUSPICIOUS_CLAY = BLOCKS.register("suspicious_clay", BuriedClay::new);
    public static final RegistryObject<Block> MAGIC_KILN = BLOCKS.register("magic_kiln", MagicKiln::new);
    public static final RegistryObject<Block> SEALED_HULL = BLOCKS.register("sealed_hull", () -> new SealedBlock(0));
    public static final RegistryObject<Block> SEALED_RIB = BLOCKS.register("sealed_rib", () -> new SealedBlock(0));
    public static final RegistryObject<Block> SEALED_LAMP = BLOCKS.register("sealed_lamp", () -> new SealedBlock(15));
    public static final RegistryObject<Block> DUEL_BELL = BLOCKS.register("duel_bell", () -> new DuelFixture(true));
    public static final RegistryObject<Block> MOORING_POST = BLOCKS.register("mooring_post", () -> new DuelFixture(false));
    public static final RegistryObject<Block> TRIAL_ALTAR = BLOCKS.register("trial_altar", TrialAltar::new);
    public static final RegistryObject<Block> SHIP_SEAL = BLOCKS.register("ship_seal", ShipSeal::new);
    public static final RegistryObject<Block> SHIP_HATCH = BLOCKS.register("ship_hatch", ShipHatch::new);

    public static final RegistryObject<Block> WRITING_TABLE = BLOCKS.register("writing_table",
            () -> new WritingTableBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.0F, 3.0F)));
    public static final RegistryObject<Block> QI_CRYSTAL_ORE = BLOCKS.register("qi_crystal_ore",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(3.0F, 3.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> DEEPSLATE_QI_CRYSTAL_ORE = BLOCKS.register("deepslate_qi_crystal_ore",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE).strength(4.5F, 3.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> QI_CRYSTAL_BLOCK = BLOCKS.register("qi_crystal_block",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).strength(3.0F, 6.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> QI_CRYSTAL_LAMP = BLOCKS.register("qi_crystal_lamp",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).strength(1.5F, 3.0F).lightLevel(state -> 14).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> QI_CRYSTAL_BRICKS = BLOCKS.register("qi_crystal_bricks",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN).strength(3.0F, 6.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> STAR_HOOF_CHARM_BLOCK = BLOCKS.register("star_hoof_charm_block",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.GOLD).strength(1.0F, 2.0F).lightLevel(state -> 4)));
    public static final RegistryObject<Block> FROST_MARROW_CANDLE = BLOCKS.register("frost_marrow_candle",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.ICE).strength(0.8F).lightLevel(state -> 10)));
    public static final RegistryObject<Block> CLAW_TROPHY_RACK = BLOCKS.register("claw_trophy_rack",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.5F, 2.0F)));
    public static final RegistryObject<Block> STAR_CURSED_BRICKS = BLOCKS.register("star_cursed_bricks",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(35.0F, 1200.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> CRACKED_STAR_CURSED_BRICKS = BLOCKS.register("cracked_star_cursed_bricks",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(28.0F, 900.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> STAR_RUNE_TILES = BLOCKS.register("star_rune_tiles",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PURPLE).strength(6.0F, 12.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> GOAT_HORN_ALTAR = BLOCKS.register("goat_horn_altar",
            () -> new GoatHornAltarBlock(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(50.0F, 1200.0F).lightLevel(state -> 4).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> GOAT_HORN_PEDESTAL = BLOCKS.register("goat_horn_pedestal",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(4.5F, 9.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> SOUL_CALMING_LAMP = BLOCKS.register("soul_calming_lamp",
            () -> new SoulCalmingLampBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(4.0F, 12.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> TRIANGLE_STONE_BRICKS = BLOCKS.register("triangle_stone_bricks",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(4.5F, 9.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> TRIANGLE_RUNE_TILES = BLOCKS.register("triangle_rune_tiles",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(4.5F, 9.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> QI_SAPPING_TRIANGLE_TILE = BLOCKS.register("qi_sapping_triangle_tile",
            () -> new QiSappingTriangleTileBlock(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(4.5F, 9.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> CRACKED_TRIANGLE_STONE_BRICKS = BLOCKS.register("cracked_triangle_stone_bricks",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(4.0F, 8.0F).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> TRIANGLE_CORE_PILLAR = BLOCKS.register("triangle_core_pillar",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.STONE).strength(5.0F, 10.0F).lightLevel(state -> 3).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> CHOPPING_STUMP = BLOCKS.register("chopping_stump",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.0F, 3.0F)));
    public static final RegistryObject<Block> CLEAVER_RACK = BLOCKS.register("cleaver_rack",
            () -> new Block(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(2.5F, 4.0F)));
    public static final RegistryObject<Block> ABANDONED_STABLE = BLOCKS.register("abandoned_stable",
            () -> new FirstStarSiteBlock("abandoned_stable", BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.5F)));
    public static final RegistryObject<Block> FROZEN_OBSERVATORY = BLOCKS.register("frozen_observatory",
            () -> new FirstStarSiteBlock("frozen_observatory", BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.5F)));
    public static final RegistryObject<Block> ABANDONED_KENNEL = BLOCKS.register("abandoned_kennel",
            () -> new FirstStarSiteBlock("abandoned_kennel", BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(1.5F)));
    public static final RegistryObject<Block> AZURE_SEAL_CHAIN = BLOCKS.register("azure_seal_chain",
            () -> new AzureSealChainBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL)
                    .strength(-1.0F, 3600000.0F).noOcclusion().lightLevel(state -> state.getValue(AzureSealChainBlock.BROKEN) ? 2 : 7)));
    public static final RegistryObject<Block> AZURE_SOUL_CONTAINER = BLOCKS.register("azure_soul_container",
            () -> new AzureSoulContainerBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLUE)
                    .strength(-1.0F, 3600000.0F).lightLevel(state -> 12)));
    public static final RegistryObject<Block> AZURE_BUTCHER_SPAWN_RUNE = BLOCKS.register("azure_butcher_spawn_rune",
            () -> new AzureButcherSpawnRuneBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_CYAN)
                    .strength(4.0F, 12.0F).lightLevel(state -> 6).requiresCorrectToolForDrops()));

    public static void register(IEventBus eventBus) {
        BLOCKS.register(eventBus);
    }
}
