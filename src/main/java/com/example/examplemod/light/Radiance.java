package com.example.examplemod.light;

import com.example.examplemod.qi.QiManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import static com.example.examplemod.light.Radiance.*;

import com.example.examplemod.registry.ModStructures;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.*;
import java.util.function.Supplier;

public final class Radiance {
    static final DeferredRegister<Block> BLOCKS=DeferredRegister.create(ForgeRegistries.BLOCKS,"sevenstars");
    static final DeferredRegister<Item> ITEMS=DeferredRegister.create(ForgeRegistries.ITEMS,"sevenstars");
    static final DeferredRegister<EntityType<?>> TYPES=DeferredRegister.create(ForgeRegistries.ENTITY_TYPES,"sevenstars");
    static final DeferredRegister<BlockEntityType<?>> TILES=DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES,"sevenstars");
    static final DeferredRegister<Feature<?>> FEATURES=DeferredRegister.create(ForgeRegistries.FEATURES,"sevenstars");
    static final RegistryObject<StructureType<Cathedral>> SITE=ModStructures.STRUCTURES.register("cathedral",()->()->Cathedral.CODEC);
    static final RegistryObject<StructurePieceType> PIECE=ModStructures.PIECES.register("cathedral_hall",()->(StructurePieceType.ContextlessType)Cathedral.Hall::new);

    static RegistryObject<Block> block(String id,Supplier<Block> supplier){
        var ref=BLOCKS.register(id,supplier);
        ITEMS.register(id,()->id.equals("sanctuary_lamp")?new GameMasterBlockItem(ref.get(),new Item.Properties().fireResistant()):
                new BlockItem(ref.get(),new Item.Properties().fireResistant()));
        return ref;
    }
    static RegistryObject<Block> solid(String id, Block base,int light){
        return block(id,()->new Block(Properties.copy(base).lightLevel(s->light)));
    }
    static RegistryObject<Item> material(String id){
        return ITEMS.register(id,()->new Item(new Item.Properties().fireResistant()));
    }
    static RegistryObject<EntityType<LightMob>> mob(String id,float w,float h,int color){
        var ref=TYPES.register(id,()->EntityType.Builder.of(LightMob::new,MobCategory.MONSTER)
                .sized(w,h).fireImmune().clientTrackingRange(12).build("sevenstars:"+id));
        ITEMS.register(id+"_spawn_egg",()->new ForgeSpawnEggItem(ref,color,0xffc849,new Item.Properties()));
        return ref;
    }
    static void cuts(String id,RegistryObject<Block> base, Block material){
        block(id+"_stairs",()->new StairBlock(()->base.get().defaultBlockState(),Properties.copy(material).lightLevel(s->base.get().defaultBlockState().getLightEmission())));
        block(id+"_slab",()->new SlabBlock(Properties.copy(material).lightLevel(s->base.get().defaultBlockState().getLightEmission())));
        if(material!=Blocks.CRIMSON_PLANKS)block(id+"_wall",()->new WallBlock(Properties.copy(material).lightLevel(s->base.get().defaultBlockState().getLightEmission())));
    }
    public static final RegistryObject<Block> ROCK=solid("holy_netherrack",Blocks.NETHERRACK,9),
        BRICKS=solid("holy_nether_bricks",Blocks.NETHER_BRICKS,5), CARVED=solid("chiseled_holy_nether_bricks",Blocks.NETHER_BRICKS,5),
        STONE=solid("dawnstone",Blocks.CALCITE,0), ASHLAR=solid("dawnstone_bricks",Blocks.QUARTZ_BRICKS,0),
        PILLAR=block("dawnstone_pillar",()->new RotatedPillarBlock(Properties.copy(Blocks.QUARTZ_PILLAR))),
        BUDDING=block("budding_prism",Garden.Prism::new),
        SMALL=bud("small_prism_bud",3,4,3), MEDIUM=bud("medium_prism_bud",4,3,6),
        LARGE=bud("large_prism_bud",5,3,9), CLUSTER=bud("prism_cluster",7,3,13),
        FLOWER=block("glow_bloom",Garden.Bloom::new),
        LOG=block("holy_log",()->new Garden.Trunk(false)), STRIPPED=block("stripped_holy_log",()->new Garden.Trunk(true)),
        PLANKS=solid("holy_planks",Blocks.CRIMSON_PLANKS,0),
        LEAVES=block("holy_leaves",()->new LeavesBlock(Properties.copy(Blocks.AZALEA_LEAVES).lightLevel(s->4))),
        SAPLING=block("holy_sapling",Garden.Seed::new),
        FRUIT=block("lantern_fruit",Garden.Fruit::new),
        ALTAR=block("sanctuary_lamp",()->new Lamp(true)), LAMP=block("holy_lamp",()->new Lamp(false));
    static RegistryObject<Block> bud(String id,int h,int i,int light){
        return block(id,()->new AmethystClusterBlock(h,i,Properties.copy(Blocks.AMETHYST_CLUSTER).lightLevel(s->light)));
    }
    public static final RegistryObject<Block> FLARE=BLOCKS.register("morning_flare",()->new AirBlock(Properties.copy(Blocks.AIR).lightLevel(s->14)){
        public void tick(BlockState s,ServerLevel l,BlockPos p,RandomSource r){l.removeBlock(p,false);}
    });
    static final RegistryObject<BlockEntityType<Lamp.Heart>> HEART=TILES.register("holy_lamp",()->
        BlockEntityType.Builder.of(Lamp.Heart::new,ALTAR.get(),LAMP.get()).build(null));
    public static final RegistryObject<Item> SHARD=material("dawn_shard"),BRICK=material("holy_nether_brick"),
        OIL=ITEMS.register("clear_oil",()->new Item(new Item.Properties().craftRemainder(Items.GLASS_BOTTLE))),
        BLANK=material("solar_blank"),INGOT=material("solar_ingot"),LENS=material("sun_lens"),
        CORE=material("corona_core"),TRIM=material("corona_armor_trim_smithing_template"),
        GUARD_SPEAR=ITEMS.register("guard_spear",()->new Arsenal.Lance(false)),
        SWORD=ITEMS.register("dawn_sword",Arsenal.Blade::new),SPEAR=ITEMS.register("sun_spear",Arsenal.Lance::new),
        BOW=ITEMS.register("morning_bow",Arsenal.Shortbow::new),SHIELD=ITEMS.register("vesper_shield",Arsenal.Vesper::new),
        BOAT=ITEMS.register("magma_boat",()->new Skiff(false)),CARGO=ITEMS.register("magma_chest_boat",()->new Skiff(true));
    public static final RegistryObject<EntityType<LightMob>> MAGE=mob("lost_sorcerer",.65f,1.92f,0x542438),
        GUARD=mob("light_guard",.8f,2.26f,0xfff4d7), BOSS=mob("phaethon",1.1f,2.96f,0xb37939);
    public static final RegistryObject<EntityType<Skiff.Hull>> HULL=TYPES.register("magma_boat",()->
        EntityType.Builder.<Skiff.Hull>of(Skiff.Hull::new,MobCategory.MISC).fireImmune().sized(1.375f,.5625f).clientTrackingRange(10).build("sevenstars:magma_boat"));
    public static final RegistryObject<EntityType<Skiff.Cargo>> HOLD=TYPES.register("magma_chest_boat",()->
        EntityType.Builder.<Skiff.Cargo>of(Skiff.Cargo::new,MobCategory.MISC).fireImmune().sized(1.375f,.5625f).clientTrackingRange(10).build("sevenstars:magma_chest_boat"));
    public static final java.util.Map<DyeColor,RegistryObject<Block>> WINDOWS=new java.util.EnumMap<>(DyeColor.class);

    public static void register(IEventBus bus){
        cuts("holy_nether_brick",BRICKS,Blocks.NETHER_BRICKS);
        cuts("dawnstone",STONE,Blocks.CALCITE);
        cuts("holy",PLANKS,Blocks.CRIMSON_PLANKS);
        for(var color:DyeColor.values()) WINDOWS.put(color,block(color.getName()+"_rose_window",()->new Garden.Window(color)));
        bus.addListener((net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent event)->event.enqueueWork(Garden::autoHarvest));
        Garden.woodwork();
        HolySigns.register();
        FEATURES.register("sun_garden",Garden::new);
        BLOCKS.register(bus); ITEMS.register(bus); TYPES.register(bus); TILES.register(bus); FEATURES.register(bus);
    }
    public static void display(CreativeModeTab.Output output){ITEMS.getEntries().stream().filter(e->!e.getId().equals(ALTAR.getId())).forEach(e->output.accept(e.get()));}
}

