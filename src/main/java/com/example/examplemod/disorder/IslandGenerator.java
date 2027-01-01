package com.example.examplemod.disorder;

import com.mojang.serialization.Codec;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import static com.example.examplemod.disorder.Archipelago.*;

public final class IslandGenerator extends ChunkGenerator {
    public static final Codec<IslandGenerator> CODEC = IslandBiomes.CODEC.fieldOf("biomes")
            .xmap(IslandGenerator::new, g -> g.source).codec();
    private final IslandBiomes source;
    private IslandGenerator(IslandBiomes source) {
        super(source);
        this.source=source;
    }
    public Archipelago map() { return source.map(); }

    @Override public ChunkGeneratorStructureState createState(HolderLookup<StructureSet> sets, RandomState random, long seed) {
        source.seed(seed);
        return super.createState(sets,random,seed);
    }
    @Override protected Codec<? extends ChunkGenerator> codec() { return CODEC; }
    @Override public int getMinY() { return -64; }
    @Override public int getGenDepth() { return 384; }
    @Override public int getSeaLevel() { return -64; }
    @Override public void applyCarvers(WorldGenRegion level, long seed, RandomState random, BiomeManager manager,
                                        StructureManager structures, ChunkAccess chunk, GenerationStep.Carving step) {}
    @Override public void spawnOriginalMobs(WorldGenRegion level) {
        IslandLife.populate(level,map());
    }
    @Override public void applyBiomeDecoration(net.minecraft.world.level.WorldGenLevel level,ChunkAccess chunk,StructureManager structures){
        super.applyBiomeDecoration(level,chunk,structures);
        IslandLife.nest(level,map(),chunk.getPos());
    }
    @Override public void addDebugScreenInfo(List<String> lines, RandomState random, BlockPos pos) {
        var c=map().region(pos.getX(),pos.getZ()).column(pos.getX(),pos.getZ());
        if (c!=null) lines.add("Island " + Math.round(c.island().angle*10)/10.0 + "°  Y " + c.bottom() + " / " + c.top());
    }

    private static int surface(Column c) { return Math.max(c.top(),c.water()); }

    @Override public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState random) {
        Column c=map().region(x,z).column(x,z);
        if (c==null) return level.getMinBuildHeight();
        return (c.wet() && type.isOpaque().test(Blocks.WATER.defaultBlockState()) ? c.water() : c.top())+1;
    }
    @Override public NoiseColumn getBaseColumn(int x,int z,LevelHeightAccessor level,RandomState random) {
        Column c=map().region(x,z).column(x,z);
        if (c==null) return new NoiseColumn(getMinY(),new BlockState[0]);
        BlockState[] states=new BlockState[surface(c)-c.bottom()+1];
        for (int i=0;i<states.length;i++) states[i]=block(c,x,c.bottom()+i,z).defaultBlockState();
        return new NoiseColumn(c.bottom(),states);
    }

    private static Block block(Column c,int x,int y,int z) {
        return IslandMaterials.deposit(c,x,y,z,substrate(c,x,y,z));
    }
    private static Block substrate(Column c,int x,int y,int z) {
        if (y>c.top()) return Blocks.WATER;
        Kind kind=c.biome();
        int d=c.top()-y;
        long h=hash(c.island().salt,x,z);
        if (d==0 && !c.wet()) {
            return switch(kind) {
                case VOID -> throw new IllegalStateException("Void cannot have a surface");
                case LIFE -> c.edge()>.88 && c.band()<-.3 ? Blocks.ANDESITE : Blocks.GRASS_BLOCK;
                case RAIN -> c.band()<.25 ? Blocks.MOSS_BLOCK : Blocks.GRASS_BLOCK;
                case WETLAND -> c.patch()<-.23?Blocks.MUD:c.band()>.2?Blocks.GRASS_BLOCK:Blocks.MOSS_BLOCK;
                case SHARDS -> c.band()>-.12 ? Blocks.GRASS_BLOCK : c.patch()>.35?Blocks.CALCITE:Blocks.TUFF;
                case CANYON -> c.edge()>.85 && c.patch()<-.4 ? Blocks.CALCITE :
                        c.patch()<-.14 ? Blocks.MOSS_BLOCK : Blocks.GRASS_BLOCK;
                case FIRE -> c.band()<-.63 && c.edge()>.58 ? Blocks.BLACKSTONE :
                        c.warped()?Blocks.WARPED_NYLIUM:Blocks.CRIMSON_NYLIUM;
                case WASTE -> c.band()<-.26?Blocks.TERRACOTTA:c.band()>.33?Blocks.COARSE_DIRT:
                        (h&7)==0?Blocks.BROWN_TERRACOTTA:Blocks.ORANGE_TERRACOTTA;
            };
        }
        if (d<4) return switch(kind) {
            case WETLAND -> c.wet()&&d==0?(c.patch()>.35?Blocks.CLAY:Blocks.MUD):Blocks.DIRT;
            case LIFE, RAIN, CANYON -> c.wet() ? Blocks.CLAY : Blocks.DIRT;
            case WASTE -> Blocks.TERRACOTTA;
            case FIRE -> Blocks.NETHERRACK;
            default -> Blocks.STONE;
        };
        if ((kind==Kind.RAIN || kind==Kind.CANYON) && y==c.bottom()) return Blocks.MOSS_BLOCK;
        int layer=Math.floorMod(d+(int)(c.band()*6),17);
        if (kind==Kind.WASTE) return layer<3?Blocks.YELLOW_TERRACOTTA:Blocks.RED_SANDSTONE;
        if (kind==Kind.FIRE) return layer<4?Blocks.BASALT:Blocks.BLACKSTONE;
        if (kind==Kind.SHARDS) return layer<3?Blocks.CALCITE:Blocks.DEEPSLATE;
        if (kind==Kind.CANYON) {
            // Exposed cliff bands thin and break up before reaching the next grove.
            int vein=Math.floorMod(layer+(int)(c.patch()*4),17);
            if (vein<=1 && c.patch()>-.35) return Blocks.CALCITE;
            if (vein<5 && c.patch()<.20) return Blocks.TERRACOTTA;
            if (c.patch()+.22*Math.sin(d*.55)>.18) return Blocks.MOSS_BLOCK;
            return c.band()>0 ? Blocks.TUFF : Blocks.MOSSY_COBBLESTONE;
        }
        return layer<3?Blocks.ANDESITE:y<c.bottom()+5?Blocks.TUFF:Blocks.STONE;
    }

    @Override public CompletableFuture<ChunkAccess> fillFromNoise(Executor executor, Blender blender, RandomState random,
                                                                   StructureManager structures, ChunkAccess chunk) {
        var origin=chunk.getPos();
        Region region=map().region(origin.getMiddleBlockX(),origin.getMiddleBlockZ());
        var ocean=chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR_WG);
        var sky=chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG);
        var pos=new BlockPos.MutableBlockPos();
        for (int x=origin.getMinBlockX(); x<=origin.getMaxBlockX(); x++) {
            for (int z=origin.getMinBlockZ(); z<=origin.getMaxBlockZ(); z++) {
                Column c=region.column(x,z);
                if (c==null) continue;
                int top=surface(c);
                for (int y=c.bottom(); y<=top; y++) {
                    BlockState state=block(c,x,y,z).defaultBlockState();
                    chunk.setBlockState(pos.set(x,y,z),state,false);
                    if (y==c.water() && c.edge()>.53 && c.biome()!=Kind.WETLAND) chunk.markPosForPostprocessing(pos);
                    if (y==c.top() || y==top) {
                        ocean.update(x&15,y,z&15,state);
                        sky.update(x&15,y,z&15,state);
                    }
                }
            }
        }
        return CompletableFuture.completedFuture(chunk);
    }
    @Override public void buildSurface(WorldGenRegion level,StructureManager structures,RandomState random,ChunkAccess chunk) {
        IslandFlora.grow(map(),chunk,structures.shouldGenerateStructures());
    }
}
