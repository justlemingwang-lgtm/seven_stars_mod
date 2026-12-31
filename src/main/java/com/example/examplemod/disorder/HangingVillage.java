package com.example.examplemod.disorder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import static com.example.examplemod.disorder.SitePlan.*;
import static net.minecraft.world.level.block.Blocks.*;
import static java.lang.Math.*;

/** Old-village heights increase downwards. Visitors and the access shaft use ordinary gravity. */
final class HangingVillage {
    static final int SHAFT=31, LANE=13;
    static final int[] MARKETS={-16,0,24};
    static final SitePlan PLAN=build();
    static int street(int x){
        for(int market:MARKETS)if(abs(x-market)<=2)return (int)round(market*.30);
        return (int)round(x*.30);
    }
    static void terrain(WorldGenLevel w,IslandSite.Site s,BlockPos.MutableBlockPos p,Archipelago.Column c,int x,int z){
        int edge=max(0,max(abs(x)-39,max(-15-z,z-20)));
        if(edge>=9)return;
        int h=s.origin().getY()-street(x);
        int lip=h+(int)round((c.bottom()-h)*edge/9.);
        if(lip>=c.top()-2)return;
        for(int y=min(c.bottom(),lip)-28;y<lip;y++)if(y>=w.getMinBuildHeight()&&!w.isEmptyBlock(p.setY(y)))
            surface(w,p,y,AIR);
        for(int y=lip;y<=max(lip,c.bottom());y++)surface(w,p,y,y==lip?MOSS_BLOCK:y<lip+3?DIRT:TUFF);
        if(abs(x-SHAFT)<=3&&abs(z-16)<=3)well(w,s,p,x,z,h,c.top());
    }
    private static void well(WorldGenLevel w,IslandSite.Site s,BlockPos.MutableBlockPos p,int x,int z,int streetY,int top){
        var center=s.at(SHAFT,0,16);
        var gen=(IslandGenerator)w.getLevel().getChunkSource().getGenerator();
        int y0=gen.map().region(center.getX(),center.getZ()).column(center.getX(),center.getZ()).top();
        int dx=abs(x-SHAFT),dz=abs(z-16),r=max(dx,dz);
        for(int y=min(top,y0);y<=max(top+12,y0+6);y++)surface(w,p,y,y>y0?AIR:COBBLESTONE);
        if(r==3)return;
        surface(w,p,y0,SMOOTH_STONE);
        if(r==2){
            if(dx==2&&dz==2)for(int y=1;y<=4;y++)surface(w,p,y0+y,SPRUCE_LOG);
            else if(dx!=0&&dz!=0)surface(w,p,y0+1,STONE_BRICK_SLAB);
        }else if(r==1){
            for(int y=streetY;y<=y0;y++)surface(w,p,y,y%8==0&&z<16?OCHRE_FROGLIGHT:STONE_BRICKS);
        }else{
            for(int y=streetY-3;y<=y0;y++)
                w.setBlock(p.setY(y).immutable(),LADDER.defaultBlockState().setValue(LadderBlock.FACING,s.rotation().rotate(Direction.SOUTH)),BUILD_FLAGS);
        }
        int roof=y0+6-dx;
        surface(w,p,roof,DARK_PRISMARINE);
        if(r==0)surface(w,p,roof-1,SHROOMLIGHT);
    }
    private static SitePlan build(){
        SitePlan b=new SitePlan();
        for(int x=-36;x<=36;x++){
            int y=street(x);
            b.fill(x,y,11,1,1,4,abs(x)<=5?SMOOTH_SANDSTONE:PACKED_MUD);
            b.fill(x,y,-3,1,1,3,PACKED_MUD);
            if(x%6==0){b.put(x,y,11,STRIPPED_SPRUCE_WOOD);b.put(x,y,14,MUD_BRICKS);}
        }
        house(b,-29,4,4,4,false,true);house(b,-15,5,5,4,true,false);
        house(b,-29,-9,4,3,true,false);house(b,-14,-9,4,3,false,true);
        house(b,17,5,4,4,false,false);house(b,29,3,4,4,true,true);house(b,10,-9,5,4,true,true);
        bell(b);stall(b,-7,RED_WOOL);stall(b,7,CYAN_WOOL);
        // A small inverted well and the fruit loft.
        int a=street(24);
        b.fill(22,a,7,5,1,5,STONE_BRICKS);b.fill(23,a+1,8,3,1,3,CYAN_STAINED_GLASS);
        for(int x:new int[]{22,26})for(int z:new int[]{7,11})b.post(x,a+1,z,4,SPRUCE_FENCE);
        b.fill(22,a+5,7,5,1,5,SPRUCE_PLANKS);b.fill(23,a+6,8,3,1,3,SPRUCE_PLANKS);
        for(int x:new int[]{-24,-11,4,16,28}){
            int h=street(x);
            b.post(x,h+1,10,3,DARK_OAK_FENCE);b.fill(x,h+4,10,2,1,1,DARK_OAK_LOG);b.put(x+1,h+5,10,SHROOMLIGHT);
        }
        tree(b,-36,5,true);tree(b,36,4,false);tree(b,29,-10,true);tree(b,-2,-10,false);
        tree(b,-22,-6,false);tree(b,9,3,true);
        backStreet(b);
        walkway(b);
        return b;
    }
    private static void backStreet(SitePlan b){
        // Three sheltered galleries lead through the front rooms to the back houses.
        for(int x:new int[]{-29,-15,17}){
            int h=street(x);
            for(int z=-3;z<=5;z++){
                b.fill(x-1,h+5,z,3,1,1,BIRCH_PLANKS);
                b.fill(x-1,h+2,z,3,3,1,AIR);
            }
        }
        for(int x=-30;x<=18;x++){
            int h=street(x);
            b.fill(x,h+5,-3,1,1,2,STRIPPED_SPRUCE_WOOD);
            b.fill(x,h+2,-3,1,3,2,AIR);
            if(street(x-1)<h)b.fill(x,h+4,-3,1,1,2,BIRCH_SLAB);
            if(x%6==0){b.put(x,h+6,-3,SPRUCE_PLANKS);b.hanging(x,h+7,-3);}
        }
        for(int x:new int[]{-29,-14,10}){
            int h=street(x);
            b.fill(x-1,h+5,-10,3,1,7,BIRCH_PLANKS);
            b.fill(x-1,h+1,-10,3,4,7,AIR);
            b.fill(x-3,h+5,-10,7,1,3,SPRUCE_PLANKS);
            b.chest(x+2,h+4,-9,x==10?"hanging_weaver":"hanging_attic",Direction.SOUTH);
            b.put(x-2,h+4,-8,LANTERN);b.put(x-2,h+4,-10,x==10?LOOM:BOOKSHELF);
            b.put(x+1,h+1,-11,x==10?MAGENTA_WOOL:CRAFTING_TABLE);
        }
        for(int x:new int[]{-29,-15,17,29}){
            int h=street(x),z=x==29?3:x==-29?4:5;
            b.chest(x+2,h+4,z,x==-15||x==29?"hanging_weaver":"hanging_fruit",Direction.SOUTH);
            b.put(x-2,h+4,z+1,LANTERN);b.put(x+3,h+1,z-1,BOOKSHELF);
            b.put(x+2,h+1,z-1,x<0?RED_WOOL:CYAN_WOOL);
            b.put(x-2,h+1,z+2,STRIPPED_OAK_WOOD);
            b.put(x-2,h+2,z+2,SPRUCE_FENCE);
        }
        b.chest(2,4,5,"hanging_attic",Direction.WEST);
        b.put(-2,4,4,CARTOGRAPHY_TABLE);b.put(-2,3,4,LANTERN);
    }
    private static void walkway(SitePlan b){
        for(int x=-34;x<=34;x++){
            int h=street(x);
            boolean platform=abs(x)<=4||abs(x+16)<=4||abs(x-24)<=4;
            int edge=platform?14:15;
            for(int z=edge;z<=18;z++){
                b.put(x,h+5,z,z==18?STRIPPED_SPRUCE_LOG:BIRCH_PLANKS);
                if(z<18)b.post(x,h+1,z,4,AIR);
            }
            b.put(x,h+4,18,SPRUCE_FENCE.defaultBlockState()
                    .setValue(FenceBlock.EAST,x<34).setValue(FenceBlock.WEST,x> -34));
            if(street(x-1)<h)for(int z=15;z<=17;z++)b.slab(x,h+4,z,BIRCH_SLAB,false);
            if(x%5==0){
                b.post(x,h+1,18,3,CHAIN);b.put(x,h+6,18,SPRUCE_PLANKS);b.hanging(x,h+7,18);
            }
            if(x==-34||x==34)b.fill(x,h+4,15,1,1,3,SPRUCE_FENCE);
        }
        // Keep the last rungs supported down to the landing.
        int y=street(SHAFT);
        b.post(SHAFT,y+1,15,4,STONE_BRICKS);
        for(int i=1;i<=4;i++)b.put(SHAFT,y+i,16,LADDER.defaultBlockState().setValue(LadderBlock.FACING,Direction.SOUTH));
        b.put(SHAFT,y+5,16,SHROOMLIGHT);
        // The fruit landing demonstrates a working upward transfer.
        int h=street(-25);
        b.fill(-27,h+5,11,5,1,5,BIRCH_PLANKS);
        b.barrel(-25,h+4,12,"hanging_fruit");
        b.put(-25,h+3,12,IslandGoods.HOPPER.get());b.put(-25,h+2,12,BARREL);
        b.put(-26,h+4,12,LOOM);
    }
    private static void tree(SitePlan b,int x,int z,boolean pink){
        int h=street(x);
        b.post(x,h+1,z,8,pink?CHERRY_LOG:SPRUCE_LOG);
        for(int i=-3;i<=3;i++)for(int k=-3;k<=3;k++)for(int j=0;j<4;j++)
            if(i*i+k*k+(j-1)*(j-1)<10 && (i!=0||k!=0||j>1))
                b.put(x+i,h+7+j,z+k,(pink?CHERRY_LEAVES:AZALEA_LEAVES).defaultBlockState().setValue(LeavesBlock.PERSISTENT,true));
    }
    private static void house(SitePlan b,int x,int z,int w,int d,boolean red,boolean tall){
        int h=street(x),e=tall?9:6;
        var roof=red?RED_NETHER_BRICK_STAIRS:DARK_PRISMARINE_STAIRS;
        var ridge=red?NETHER_BRICKS:DARK_PRISMARINE;
        for(int i=-w;i<=w;i++)for(int j=-d;j<=d;j++){
            int u=x+i,v=z+j;
            b.post(u,min(street(u),h),v,abs(street(u)-h)+1,SPRUCE_PLANKS);
            boolean wall=abs(i)==w||abs(j)==d;
            for(int k=1;k<=e;k++){
                Block m=AIR;
                if(wall){
                    boolean window=(abs(i)==w&&abs(j)==1||abs(j)==d&&abs(i)==w-2)&&(k==2||k==3||k==6||k==7);
                    m=abs(i)==w&&abs(j)==d||k==e||k==5?DARK_OAK_LOG:window?YELLOW_STAINED_GLASS:k==1?STONE_BRICKS:SMOOTH_SANDSTONE;
                    if(j==d&&i==0&&k<=3)m=AIR;
                }else if(tall&&k==5)m=SPRUCE_PLANKS;
                b.put(u,h+k,v,m);
            }
        }
        for(int i=-w-1;i<=w+1;i++){
            int rise=w+1-abs(i);
            for(int j=-d-1;j<=d+1;j++){
                int u=x+i,v=z+j;
                if(abs(j)==d)b.post(u,h+e+1,v,rise,i==0?STRIPPED_DARK_OAK_LOG:SMOOTH_SANDSTONE);
                if(i==0)b.put(u,h+e+rise+1,v,ridge);
                else b.stair(u,h+e+rise+1,v,roof,i<0?Direction.EAST:Direction.WEST,true);
            }
        }
        b.post(x+w-1,h+e,z-d+1,w+3,BRICKS);
        for(int side:new int[]{-1,1}){
            b.put(x+side*(w-1),h+e,z+d,SHROOMLIGHT);
            b.put(x+side*(w-2),h+3,z+d-1,OCHRE_FROGLIGHT);
            b.put(x+side*w,h+e+1,z+d+1,OCHRE_FROGLIGHT);
        }
        b.put(x,h+e-1,z-d+1,SHROOMLIGHT);b.put(x+2,h+3,z+1,OCHRE_FROGLIGHT);
        b.fill(x-w+1,h+1,z-2,2,1,1,RED_WOOL);b.put(x-w+1,h+1,z-1,WHITE_WOOL);
        b.put(x+w-1,h+1,z+1,red?LOOM:BOOKSHELF);
        b.barrel(x-w+1,h+1,z+1,red?"hanging_weaver":"hanging_fruit");
        b.fill(x-1,h+4,z+d+1,3,1,1,SPRUCE_PLANKS);
        // An accessible side hatch through the old gable, with a normal floor below.
        if(z>0){
            int sign=x<0?-1:1;
            b.fill(x+sign*w,h+2,z,1,3,2,AIR);
            b.fill(x+sign*w,h+5,z,1,1,2,BIRCH_PLANKS);
            b.fill(x-w+1,h+5,z,2*w-1,1,2,SPRUCE_PLANKS);
            b.fill(x-1,h+1,z,3,4,d+1,AIR);
            b.fill(x-1,h+5,z,3,1,16-z,BIRCH_PLANKS);
        }
    }
    private static void bell(SitePlan b){
        b.fill(-4,0,0,9,1,9,STONE_BRICKS);
        for(int i=-4;i<=4;i++)for(int j=-4;j<=4;j++){
            if(max(abs(i),abs(j))!=4)continue;
            for(int h=1;h<=10;h++)b.put(i,h,4+j,abs(i)<=1&&j==4&&h<5?AIR:
                    abs(i)==2&&h>3&&h<9?OCHRE_FROGLIGHT:
                    h%4==0?SMOOTH_SANDSTONE:abs(i)==4&&abs(j)==4?DEEPSLATE_BRICKS:STONE_BRICKS);
        }
        b.fill(-5,11,-1,11,1,11,DARK_PRISMARINE);b.fill(-4,12,0,9,1,9,WARPED_PLANKS);
        for(int x:new int[]{-3,3})for(int z:new int[]{1,7})b.post(x,13,z,6,STRIPPED_SPRUCE_LOG);
        b.fill(-1,13,3,3,3,3,YELLOW_TERRACOTTA);b.fill(-1,16,3,3,1,3,YELLOW_CONCRETE);
        b.put(0,17,4,RAW_GOLD_BLOCK);b.put(0,16,5,SHROOMLIGHT);
        for(int sx:new int[]{-3,3})for(int sz:new int[]{1,7})b.put(sx,18,sz,OCHRE_FROGLIGHT);
        for(int i=0;i<=4;i++)b.fill(-5+i,19+i,-1+i,11-2*i,1,11-2*i,i==0?WARPED_PLANKS:DARK_PRISMARINE);
        b.put(0,24,4,OCHRE_FROGLIGHT);
        b.put(0,25,4,LIGHTNING_ROD.defaultBlockState().setValue(LightningRodBlock.FACING,Direction.DOWN));
        b.fill(-2,5,2,5,1,12,SPRUCE_PLANKS);
        b.post(0,1,8,2,CHAIN);b.put(0,3,8,BELL.defaultBlockState().setValue(BellBlock.ATTACHMENT,
                net.minecraft.world.level.block.state.properties.BellAttachType.CEILING));
    }
    private static void stall(SitePlan b,int x,Block color){
        int h=street(x);
        for(int k:new int[]{-2,2})b.post(x+k,h+1,10,3,SPRUCE_FENCE);
        for(int k=-2;k<=2;k++)b.fill(x+k,h+4,9,1,1,3,k%2==0?color:WHITE_WOOL);
        b.fill(x-2,h+1,10,5,1,1,OAK_PLANKS);
    }
    static void populate(WorldGenLevel w,IslandSite.Site s,BoundingBox clip){
        for(int i=0;i<MARKETS.length;i++){
            int x=MARKETS[i];
            var ceiling=s.at(x,street(x),LANE);
            if(!clip.isInside(ceiling))continue;
            var trader=InvertedMerchant.TYPE.get().create(w.getLevel());
            if(trader!=null){trader.setMarket(ceiling,s.rotation().rotate(Direction.EAST),i);w.addFreshEntity(trader);}
        }
    }
}
