package com.example.examplemod.disorder;

import com.example.examplemod.ExampleMod;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class Disorder {
    private static final String MOD=ExampleMod.MODID;
    public static final ResourceKey<Level> DOMAIN=ResourceKey.create(Registries.DIMENSION, id("disorder"));
    public static final ResourceKey<Biome> RAIN=ResourceKey.create(Registries.BIOME, id("reverse_rain"));
    public static final ResourceKey<Biome> VOID_BIOME=ResourceKey.create(Registries.BIOME, id("disorder_void"));
    public static final ResourceKey<Biome> WETLAND=ResourceKey.create(Registries.BIOME, id("disorder_wetland"));
    private static ResourceLocation id(String name) { return ResourceLocation.fromNamespaceAndPath(MOD,name); }
    private static final DeferredRegister<Block> BLOCKS=DeferredRegister.create(ForgeRegistries.BLOCKS,MOD);
    private static final DeferredRegister<Item> ITEMS=DeferredRegister.create(ForgeRegistries.ITEMS,MOD);
    private static final DeferredRegister<Codec<? extends ChunkGenerator>> GENERATORS=DeferredRegister.create(Registries.CHUNK_GENERATOR,MOD);
    private static final DeferredRegister<Codec<? extends BiomeSource>> SOURCES=DeferredRegister.create(Registries.BIOME_SOURCE,MOD);
    public static final RegistryObject<Block> PORTAL=BLOCKS.register("disorder_portal",DomainPortal::new);
    public static final RegistryObject<Block> FLAME=BLOCKS.register("everfire",Everfire::new);
    public static final RegistryObject<Block> RUBBLE=BLOCKS.register("survey_rubble",SurveyRubble::new);
    public static final RegistryObject<Item> STONE=ITEMS.register("blazing_stone",DomainPortal.Igniter::new);
    public static final RegistryObject<Item> SEISMIC_CORE=ITEMS.register("seismic_core",()->new Item(new Item.Properties()));
    public static final RegistryObject<Item> SURVEYOR=ITEMS.register("geological_surveyor",GeologicalSurveyor::new);
    public static final RegistryObject<Item> QUAKE_SCROLL=ITEMS.register("earthquake_scroll",()->
            new com.example.examplemod.item.SpellScrollItem(QuakeArt.FISSURE.id(),new Item.Properties().stacksTo(16)));

    public static void register(IEventBus bus) {
        IslandSite.register();
        WildSite.register();
        FracturedPort.register();
        ResonancePress.register(BLOCKS,ITEMS);
        CinderMaze.register(bus,BLOCKS,ITEMS);
        DisorderCombat.register(bus,BLOCKS,ITEMS);
        IslandLife.register(bus,ITEMS);
        IslandGoods.register(bus,BLOCKS,ITEMS);
        IslandMaterials.register(BLOCKS,ITEMS);
        InvertedMerchant.register(bus);
        Geologist.register(bus);
        GENERATORS.register("islands",()->IslandGenerator.CODEC);
        SOURCES.register("islands",()->IslandBiomes.CODEC);
        GENERATORS.register(bus);
        SOURCES.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
    }

    /** Independent of vanilla fire ticks. Only the native forest floor carries it. */
    static final class Everfire extends Block {
        static final BooleanProperty WARPED=BooleanProperty.create("warped");
        static final DirectionProperty FACE=BlockStateProperties.FACING_HOPPER;
        Everfire() {
            super(Properties.copy(Blocks.FIRE).noCollission().randomTicks().lightLevel(s->12).noLootTable());
            registerDefaultState(defaultBlockState().setValue(WARPED,false).setValue(FACE,Direction.DOWN));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder) {
            builder.add(WARPED,FACE);
        }
        static BlockState floor(BlockState soil) {
            return FLAME.get().defaultBlockState().setValue(WARPED,soil.is(Blocks.WARPED_NYLIUM));
        }
        private static boolean substrate(BlockState state) {
            return state.is(Blocks.CRIMSON_NYLIUM) || state.is(Blocks.WARPED_NYLIUM);
        }
        @Override public BlockState updateShape(BlockState state, Direction dir, BlockState neighbor, LevelAccessor level,
                                                 BlockPos pos, BlockPos other) {
            Direction face=state.getValue(FACE);
            if (dir==Direction.DOWN) {
                if (face==Direction.DOWN) return substrate(neighbor)?floor(neighbor):Blocks.AIR.defaultBlockState();
                if (!neighbor.is(this) || neighbor.getValue(FACE)!=Direction.DOWN) return Blocks.AIR.defaultBlockState();
                return state.setValue(WARPED,neighbor.getValue(WARPED));
            }
            if (dir==face && !isStem(neighbor)) return Blocks.AIR.defaultBlockState();
            return state;
        }
        private static boolean isStem(BlockState state) {
            return state.is(Blocks.CRIMSON_STEM) || state.is(Blocks.WARPED_STEM);
        }
        @Override public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
            if (!level.isClientSide && !entity.fireImmune()) entity.hurt(level.damageSources().inFire(),1);
        }
        @Override public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (level.dimension()!=DOMAIN || state.getValue(FACE)!=Direction.DOWN || !level.isAreaLoaded(pos,2)) return;
            Direction dir=Direction.Plane.HORIZONTAL.getRandomDirection(random);
            BlockPos next=pos.relative(dir);
            if (isStem(level.getBlockState(next.above())) && level.isEmptyBlock(pos.above())) {
                level.setBlockAndUpdate(pos.above(),state.setValue(FACE,dir));
                return;
            }
            if (random.nextInt(6)!=0) return;
            for (int i=1;i>=-1;i--) {
                BlockPos target=next.above(i);
                BlockState soil=level.getBlockState(target.below());
                if (level.isEmptyBlock(target) && substrate(soil) && random.nextFloat()<.45F) {
                    level.setBlockAndUpdate(target,floor(soil));
                    break;
                }
            }
        }
    }
}
