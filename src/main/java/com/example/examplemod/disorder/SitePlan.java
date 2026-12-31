package com.example.examplemod.disorder;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import static net.minecraft.world.level.block.Blocks.*;

/** Sparse per-column blueprint. Null preserves terrain, explicit air protects interior rooms. */
final class SitePlan {
    // A neighboring support (notably the well shaft wall) may belong to the next chunk.
    static final int BUILD_FLAGS=Block.UPDATE_CLIENTS|Block.UPDATE_KNOWN_SHAPE;
    private static final int N=97*61, OFFSET=16;
    private final BlockState[][] columns=new BlockState[N][];
    private final int[] low=new int[N],high=new int[N];
    final Map<BlockPos,String> loot=new LinkedHashMap<>();
    SitePlan(){Arrays.fill(low,100);Arrays.fill(high,-100);}
    private static int index(int x,int z){return x+48+97*(z+30);}
    int low(int x,int z){return low[index(x,z)];}
    int high(int x,int z){return high[index(x,z)];}
    BlockState get(int x,int h,int z){return columns[index(x,z)][h+OFFSET];}
    void put(int x,int y,int z,BlockState state){
        int i=index(x,z);
        if(columns[i]==null)columns[i]=new BlockState[64];
        columns[i][y+OFFSET]=state;low[i]=Math.min(low[i],y);high[i]=Math.max(high[i],y);
    }
    void put(int x,int y,int z,Block b){put(x,y,z,b.defaultBlockState());}
    void fill(int x,int y,int z,int w,int h,int d,Block block){
        for(int i=x;i<x+w;i++)for(int j=y;j<y+h;j++)for(int k=z;k<z+d;k++)put(i,j,k,block);
    }
    void post(int x,int y,int z,int h,Block block){fill(x,y,z,1,h,1,block);}
    void barrel(int x,int y,int z,String name){
        put(x,y,z,BARREL.defaultBlockState().setValue(BarrelBlock.FACING,Direction.SOUTH));
        loot.put(new BlockPos(x,y,z),name);
    }
    void chest(int x,int y,int z,String name,Direction facing){
        put(x,y,z,CHEST.defaultBlockState().setValue(ChestBlock.FACING,facing));
        loot.put(new BlockPos(x,y,z),name);
    }
    void stair(int x,int y,int z,Block b,Direction facing,boolean inverted){
        put(x,y,z,b.defaultBlockState().setValue(StairBlock.FACING,facing).setValue(StairBlock.HALF,inverted?Half.TOP:Half.BOTTOM));
    }
    void slab(int x,int y,int z,Block b,boolean top){
        put(x,y,z,b.defaultBlockState().setValue(SlabBlock.TYPE,top?SlabType.TOP:SlabType.BOTTOM));
    }
    void hanging(int x,int y,int z){put(x,y,z,LANTERN.defaultBlockState().setValue(LanternBlock.HANGING,true));}
    static Block masonry(int x,int y,int z){
        return switch(Math.floorMod(Archipelago.hash(3343+y,x,z),13)){
            case 0,1 -> CRACKED_STONE_BRICKS;
            case 2 -> ANDESITE;
            case 3 -> COBBLESTONE;
            default -> STONE_BRICKS;
        };
    }
    static void surface(net.minecraft.world.level.WorldGenLevel w,BlockPos.MutableBlockPos p,int y,Block b){
        if(y>=w.getMinBuildHeight()&&y<w.getMaxBuildHeight())w.setBlock(p.setY(y).immutable(),b.defaultBlockState(),BUILD_FLAGS);
    }
}
