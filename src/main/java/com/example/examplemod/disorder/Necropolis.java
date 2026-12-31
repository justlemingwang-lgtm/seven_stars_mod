package com.example.examplemod.disorder;

import net.minecraft.core.Direction;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import static net.minecraft.world.level.block.Blocks.*;
import static java.lang.Math.*;

final class Necropolis {
    static final String SEALED="SevenStarsBurial";
    static final SitePlan GRAVES=burialGround(),SHRINE=ring();

    private static SitePlan ring(){
        SitePlan b=new SitePlan();
        for(int x=-8;x<=8;x++)for(int z=-8;z<=8;z++){
            double r=hypot(x,z);
            if(r>8)continue;
            b.put(x,0,z,r<2?CHISELED_POLISHED_BLACKSTONE:r<2.9||r>6.8?GILDED_BLACKSTONE:
                    abs(x)==abs(z)||x*z==0?RED_NETHER_BRICKS:POLISHED_BLACKSTONE_BRICKS);
        }
        for(int[] p:new int[][]{{5,5},{-5,5},{5,-5},{-5,-5},{7,0},{-7,0},{0,7},{0,-7}}){
            int x=p[0],z=p[1],h=x*z==0?3:6;
            b.post(x,1,z,h,CHISELED_POLISHED_BLACKSTONE);
            b.put(x,2,z,SHROOMLIGHT);b.put(x,h,z,CRYING_OBSIDIAN);b.put(x,h+1,z,CinderMaze.WALL.get());
        }
        b.put(0,0,0,CinderMaze.SIGIL.get());
        return b;
    }
    private static SitePlan burialGround(){
        SitePlan b=new SitePlan();
        for(int x=-17;x<=17;x++)for(int z=-17;z<=17;z++){
            int edge=max(abs(x),abs(z));
            long h=Archipelago.hash(2027,x,z);
            if(edge==17&&!(z>0&&abs(x)<3)){
                int k=x==17||x==-17?z:x;
                boolean pier=k%4==0||abs(k)==17;
                if(!(x==-17&&z>=4&&z<9)&&!(x>8&&z==-17)){
                    b.put(x,1,z,h%3==0?MOSSY_STONE_BRICKS:DEEPSLATE_BRICKS);
                    if(pier)b.post(x,2,z,2,CHISELED_DEEPSLATE);
                    else if(h%4!=0)b.put(x,2,z,IRON_BARS.defaultBlockState()
                       .setValue(IronBarsBlock.EAST,abs(z)==17).setValue(IronBarsBlock.WEST,abs(z)==17)
                       .setValue(IronBarsBlock.NORTH,abs(z)!=17).setValue(IronBarsBlock.SOUTH,abs(z)!=17));
                    if(pier&&k%8==0)b.put(x,4,z,SOUL_LANTERN);
                }
            }else if(abs(x)<=1||abs(z-1)<=1)b.put(x,0,z,h%3==0?GRAVEL:COBBLESTONE);
            else if(edge<16&&h%11==0)b.put(x,1,z,h%7==0?COBWEB:DEAD_BUSH);
        }
        for(int i:new int[]{-3,3}){
            b.post(i,1,17,6,DEEPSLATE_BRICKS);b.put(i,6,17,CHISELED_DEEPSLATE);
            b.put(i,7,17,SOUL_LANTERN);b.fill(i<0?-2:1,5,17,2,1,1,DEEPSLATE_TILES);
        }
        b.fill(-2,6,17,5,1,1,DEEPSLATE_TILES);b.hanging(0,5,17);
        for(int x:new int[]{-13,-9,-5,5,9,13})for(int z:new int[]{-6,3,10}){
            if(x>5&&z==-6)continue;
            b.fill(x-1,1,z,3,1,4,AIR);
            b.put(x,0,z,STONE_BRICKS);
            b.put(x,1,z,CinderMaze.HEADSTONE.get());
            b.put(x,0,z+1,COARSE_DIRT);b.put(x,0,z+2,COARSE_DIRT);
            b.put(x,-1,z+1,PACKED_MUD);
            b.chest(x,-2,z+1,(x+z)%4==0?"burial_ancient":"burial_offerings",Direction.SOUTH);
            for(int side:new int[]{-1,1}){
                b.slab(x+side,1,z,MOSSY_STONE_BRICK_SLAB,false);
                b.put(x+side,0,z+1,MOSSY_STONE_BRICKS);
            }
            if((x+z)%3==0)b.put(x+1,1,z+2,POPPY);
            if(x==-13||x==13)b.put(x,1,z+2,SOUL_LANTERN);
        }
        // Fallen yews, broken branches and a stone funeral arch.
        for(int x:new int[]{-14,14}){
            b.post(x,1,8,8,DARK_OAK_LOG);
            b.fill(x-2,5,8,5,1,1,DARK_OAK_WOOD);
            b.post(x-2,6,8,2,DARK_OAK_LOG);b.fill(x,7,7,1,1,3,DARK_OAK_WOOD);
            b.put(x+2,4,8,COBWEB);
        }
        b.fill(-5,0,-16,11,1,9,MOSSY_STONE_BRICKS);
        for(int x:new int[]{-5,5})for(int z:new int[]{-16,-12,-8}){
            b.post(x,1,z,6,DEEPSLATE_BRICKS);b.put(x,4,z,CHISELED_STONE_BRICKS);
        }
        for(int x=-5;x<=5;x++){
            int h=10-abs(x);
            b.post(x,1,-16,h,abs(x)<=1?PURPLE_STAINED_GLASS:MOSSY_STONE_BRICKS);
            if(x>1||x< -1)b.post(x,1,-8,h,SitePlan.masonry(x,h,-8));
            if(x==0)b.fill(x,h,-16,1,1,9,DEEPSLATE_TILES);
            else for(int z=-16;z<=-8;z++)if(x<2||z>-10||z< -14)
                b.stair(x,h,z,DEEPSLATE_TILE_STAIRS,x<0?Direction.EAST:Direction.WEST,false);
        }
        for(int x:new int[]{-3,3}){
            b.put(x,1,-14,SOUL_LANTERN);b.fill(x-1,1,-11,3,1,1,DARK_OAK_STAIRS);
        }
        // A second entrance, from a robber's cut in the hillside.
        b.fill(-6,-9,-17,13,8,12,DEEPSLATE_BRICKS);b.fill(-5,-8,-16,11,8,10,AIR);
        b.fill(-5,0,-16,11,1,10,STONE_BRICKS);
        for(int i=0;i<9;i++)for(int x=-1;x<=1;x++){
            b.post(x,-i+1,-6-i,4,AIR);
            b.stair(x,-i,-6-i,STONE_BRICK_STAIRS,Direction.SOUTH,false);
        }
        for(int x:new int[]{-4,4}){
            b.fill(x-1,-8,-13,3,1,5,CHISELED_DEEPSLATE);
            b.put(x,-7,-11,SOUL_LANTERN);
            b.chest(x,-8,-15,"burial_ancient",Direction.SOUTH);
        }
        b.fill(6,-9,-13,10,6,5,TUFF);b.fill(6,-8,-12,9,4,3,AIR);
        b.fill(9,-9,-16,8,1,8,SPRUCE_PLANKS);b.fill(9,-8,-16,8,5,8,AIR);
        for(int x:new int[]{9,16})for(int z:new int[]{-16,-9}){
            b.post(x,-8,z,5,SPRUCE_LOG);b.put(x,-3,z,SPRUCE_PLANKS);
        }
        b.chest(10,-8,-15,"robber_cache",Direction.SOUTH);
        b.fill(9,-4,-16,8,1,1,STRIPPED_SPRUCE_WOOD);
        b.fill(9,-4,-10,8,1,1,STRIPPED_SPRUCE_WOOD);
        b.fill(13,-8,-16,3,2,1,BOOKSHELF);
        b.put(14,-6,-16,SKELETON_SKULL);
        b.put(13,-6,-16,LANTERN);
        b.fill(16,-8,-13,1,2,3,HAY_BLOCK);
        b.barrel(15,-8,-12,"robber_cache");
        b.put(15,-7,-12,FLOWER_POT);
        b.put(11,-8,-16,SMITHING_TABLE);
        b.fill(10,-8,-9,2,2,1,SPRUCE_PLANKS);
        b.put(11,-6,-9,SOUL_LANTERN);
        b.put(12,-4,-16,COBWEB);
        b.put(15,-5,-14,COBWEB);
        b.put(10,-8,-14,CRAFTING_TABLE);b.put(11,-8,-15,FURNACE);
        b.put(11,-7,-15,LANTERN);b.put(12,-8,-10,RED_WOOL);b.put(13,-8,-10,WHITE_WOOL);
        for(int x=13;x<=14;x++)for(int i=0;i<=8;i++){
            b.post(x,1-i,-3-i,4,AIR);
            b.stair(x,-i,-3-i,COBBLESTONE_STAIRS,Direction.SOUTH,false);
        }
        b.put(12,1,-4,LANTERN);b.fill(15,1,-6,1,1,4,ROOTED_DIRT);
        return b;
    }
    static void populate(WorldGenLevel w,IslandSite.Site site,BoundingBox clip){
        if(w.getLevel().getDifficulty()==Difficulty.PEACEFUL)return;
        int i=0;
        for(var type:java.util.List.of(IslandLife.ROBBER,IslandLife.ANCIENT,IslandLife.GHOST,IslandLife.BURNING,IslandLife.GHOST)){
            int[] q=new int[][]{{13,-8,-14},{-2,-8,-14},{-9,1,1},{7,1,1},{0,1,12}}[i++];
            var p=site.at(q[0],q[1],q[2]);
            if(!clip.isInside(p))continue;
            Mob mob=type.get().create(w.getLevel());
            if(mob!=null){mob.moveTo(p,0,0);mob.setPersistenceRequired();w.addFreshEntity(mob);}
        }
    }
}
