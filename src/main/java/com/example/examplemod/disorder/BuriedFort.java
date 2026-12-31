package com.example.examplemod.disorder;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import static com.example.examplemod.disorder.SitePlan.*;
import static net.minecraft.world.level.block.Blocks.*;
import static java.lang.Math.*;

final class BuriedFort {
    static final SitePlan PLAN=build();

    // Keep the terrace fixed. Feather the banks into the unmodified terrain outside it.
    static void terrain(WorldGenLevel level,IslandSite.Site site,BlockPos.MutableBlockPos p,Archipelago.Column c,int x,int z){
        int base=site.origin().getY();
        int margin=max(0,max(abs(x)-38,max(z-21,-24-z)));
        double blend=min(1,margin/(z < -24?6.:9.));
        if(blend>=1)return;
        double drift=3.6*exp(-pow((x+4)/8.,2)-pow((z-17)/7.,2))+1.9*exp(-pow((x+25)/10.,2)-pow((z+9)/8.,2));
        double sand=-.296*x-.074*z+1.3+drift+.85*sin(.22*x+.09*z)+.49*cos(.45*z-.06*x);
        double grade=max(-margin,sand);
        if(x>=12&&x<=32&&z>=16){
            int erosion=min(6,min(x-12,32-x));
            grade=min(grade,-erosion);
            if(z<=26&&x>=17&&x<=27){grade=-6;blend=0;}
        }
        int h=base+(int)round(grade*(1-blend)+(c.top()-base)*blend);
        for(int y=min(c.top()-1,h-3);y<=max(h,c.top()+1);y++){
            Block block=y>h?AIR:y<h-2?TERRACOTTA:y<h?ORANGE_TERRACOTTA:
                    (y==base&&abs(x)<32&&abs(z)<16?COARSE_DIRT:Archipelago.hash(c.island().salt,x,z)%5==0?YELLOW_TERRACOTTA:RED_SANDSTONE);
            surface(level,p,y,block);
        }
        if(x<=-14&&x>=-27&&z>=-2&&z<=5&&Archipelago.hash(8,x,z)%8==0)
            surface(level,p,h+1,DARK_PRISMARINE_SLAB);
        if(x>12&&x<=16&&z>=20&&z<25&&Archipelago.hash(74,x,z)%3==0)surface(level,p,h+1,COBBLESTONE_SLAB);
    }

    private static SitePlan build(){
        SitePlan b=new SitePlan();
        // One air pocket per usable room. The rest of the buried courtyard stays solid.
        for(int x=-33;x<=33;x++)for(int z:new int[]{-21,15}){
            if(z>0&&abs(x)<=6)continue;
            int h=8;
            if(z>0&&x>10&&x<23)h=min(8,abs(x-16)+floorMod(x,3));
            if(z>0&&x<-12&&x>-20)h=abs(x+16)+2;
            if(z<0&&x>-8)h=x>8&&x<16?0:3+floorMod(x*x+3*x,5);
            wall(b,x,z,h,false);
        }
        for(int z=-20;z<=16;z++){
            wall(b,-34,z,8,true);
            wall(b,32,z,z<6?min(8,abs(z+5)/2+abs(z)%3):8,true);
        }
        for(int x:new int[]{-33,33}){
            tower(b,x,16,true);tower(b,x,-20,false);
        }
        for(int x=-6;x<=6;x++){
            int i=abs(x),top=x>0&&x<5?5+x:11;
            for(int y=1;y<=top;y++){
                if(i<=3&&y<8-max(0,i-1))continue;
                b.fill(x,y,14,1,1,5,y==11||y==4||y==8-max(0,i-1)?SMOOTH_SANDSTONE:masonry(x,y,16));
            }
            if(i%3!=0&&top==11)b.put(x,12,18,STONE_BRICKS);
        }
        flag(b,-5,12,16);
        b.put(-5,8,19,SPRUCE_PLANKS);b.hanging(-5,7,19);
        b.fill(1,2,13,3,4,7,AIR);
        for(int i=0;i<4;i++){
            int x=5+i*5;
            b.put(x,1,3,OAK_FENCE);b.put(x,2,3,TARGET);
            b.put(x,3,3,HAY_BLOCK);
        }
        room(b,-20,-9,7);room(b,0,-10,8);room(b,21,-9,7);
        // A crawlway behind the high wall connects the buried tower and barracks.
        b.fill(-33,0,-8,14,1,2,STONE_BRICKS);b.fill(-33,1,-8,14,3,2,AIR);
        b.fill(-33,0,-8,2,1,24,STONE_BRICKS);b.fill(-33,1,-8,2,3,24,AIR);
        b.put(-33,1,-1,LANTERN);b.put(-26,1,-8,LANTERN);
        // The broken roof can be excavated without burying the loot.
        b.fill(-25,7,-9,2,4,2,AIR);
        b.fill(-25,11,-9,2,1,2,COARSE_DIRT);
        vault(b);
        archives(b);
        return b;
    }
    private static void archives(SitePlan b){
        // An old records hall under the yard, entered through the stores or a sunken hatch.
        b.fill(1,-6,6,14,7,10,DEEPSLATE_BRICKS);
        b.fill(2,-5,7,12,5,8,AIR);
        b.fill(13,-5,13,4,3,2,AIR);
        b.fill(2,-5,7,11,3,1,BOOKSHELF);
        for(int x:new int[]{3,8,12}){
            b.post(x,-5,10,5,STRIPPED_SPRUCE_LOG);
            b.fill(x,-1,8,1,1,7,SPRUCE_PLANKS);b.hanging(x,-2,11);
        }
        b.fill(5,-5,12,5,1,1,SPRUCE_PLANKS);
        b.put(6,-4,12,LANTERN);b.put(4,-5,12,CARTOGRAPHY_TABLE);
        b.put(10,-5,12,LOOM);b.put(12,-5,8,LECTERN);
        b.chest(3,-5,8,"barracks_scout",Direction.SOUTH);
        b.chest(10,-5,8,"barracks_archives",Direction.SOUTH);
        for(int y=-5;y<=0;y++)b.put(12,y,14,LADDER.defaultBlockState().setValue(LadderBlock.FACING,Direction.NORTH));
        b.put(12,1,14,SPRUCE_TRAPDOOR.defaultBlockState().setValue(TrapDoorBlock.FACING,Direction.NORTH));
        for(int x:new int[]{-33,33}){
            b.fill(x-2,1,18,4,2,1,HAY_BLOCK);
            b.put(x-2,8,15,FLETCHING_TABLE);b.put(x-2,8,14,CRAFTING_TABLE);
            b.chest(x-2,8,18,"barracks_scout",Direction.NORTH);
        }
        b.fill(-25,1,-12,10,2,1,SPRUCE_PLANKS);
        b.chest(-23,3,-12,"barracks_dorm",Direction.SOUTH);
        b.put(-19,3,-12,LANTERN);b.put(-16,3,-12,FLOWER_POT);
        b.fill(23,1,-6,4,1,1,SPRUCE_PLANKS);
        b.put(26,2,-6,LANTERN);b.put(23,2,-6,FLOWER_POT);
        b.chest(23,1,-12,"barracks_arms",Direction.SOUTH);
        b.put(27,-5,13,ANVIL);b.put(28,-5,13,BLAST_FURNACE);
        b.chest(27,-5,15,"barracks_arms",Direction.NORTH);
    }
    private static void wall(SitePlan b,int x,int z,int height,boolean side){
        for(int i=0;i<3;i++){
            int u=side?x+i:x,v=side?z:z+i;
            for(int y=0;y<=height;y++)b.put(u,y,v,y==0?DEEPSLATE_BRICKS:y==4?SMOOTH_SANDSTONE:masonry(u,y,v));
            if(height==8&&i!=1&&(side?z:x)%3!=0)b.put(u,9,v,STONE_BRICKS);
        }
    }
    private static void flag(SitePlan b,int x,int y,int z){
        b.post(x,y,z,6,DARK_OAK_FENCE);
        b.fill(x+1,y+3,z,4,3,1,RED_WOOL);
        b.put(x+2,y+4,z,YELLOW_WOOL);b.put(x+4,y+3,z,AIR);
    }
    private static void tower(SitePlan b,int x,int z,boolean front){
        for(int i=-4;i<=4;i++)for(int j=-4;j<=4;j++){
            int r=max(abs(i),abs(j)),h=front?16:3+floorMod(i*i+j*7,5)+(i<0?5:0);
            for(int y=0;y<=h;y++){
                if(r<4){
                    b.put(x+i,y,z+j,y==0||y==7||y==15?SPRUCE_PLANKS:AIR);
                }else{
                    boolean slit=(abs(i)==2||abs(j)==2)&&(y==5||y==6||y==10||y==11);
                    b.put(x+i,y,z+j,slit?IRON_BARS:y==4||y==9||y==15?SMOOTH_SANDSTONE:masonry(x+i,y,z+j));
                }
            }
        }
        if(!front)return;
        for(int i=-5;i<=5;i++)for(int j=-5;j<=5;j++)if(max(abs(i),abs(j))==5){
            b.put(x+i,15,z+j,DEEPSLATE_BRICKS);b.put(x+i,16,z+j,SMOOTH_SANDSTONE);
            if((i+j)%2!=0&&floorMod(i*j,7)!=6)b.put(x+i,17,z+j,STONE_BRICKS);
        }
        b.fill(x-1,8,z+5,3,7,1,RED_WOOL);b.post(x,9,z+5,5,YELLOW_WOOL);b.fill(x-1,11,z+5,3,1,1,YELLOW_WOOL);
        flag(b,x-2,16,z);
        // The back opening and the buried patrol passage both cut through the north wall.
        for(int y=1;y<=15;y++)b.put(x+3,y,z,LADDER.defaultBlockState().setValue(LadderBlock.FACING,Direction.WEST));
        b.fill(x-1,1,z-4,2,3,1,AIR);
        b.put(x+2,8,z+1,LANTERN);b.barrel(x+2,8,z-1,"barracks_scout");
    }
    private static void room(SitePlan b,int x,int z,int w){
        boolean collapsed=x==0;
        b.fill(x-w,0,z-4,w*2+1,1,9,SPRUCE_PLANKS);
        b.fill(x-w+1,1,z-3,2*w-1,6,7,AIR);
        for(int i=-w;i<=w;i++)for(int j=-4;j<=4;j++){
            if(abs(i)!=w&&abs(j)!=4)continue;
            int h=collapsed?min(7,1+abs(i)):7;
            for(int y=1;y<=h;y++){
                boolean beam=abs(i)==w&&abs(j)==4||i%4==0||y==6;
                b.put(x+i,y,z+j,beam?DARK_OAK_LOG:y<=2?STONE_BRICKS:
                        abs(i)%4==2&&y<6?ORANGE_STAINED_GLASS:SMOOTH_SANDSTONE);
            }
        }
        for(int i=-w-1;i<=w+1;i++)for(int j=-5;j<=5;j++){
            if(collapsed&&i<5+abs(j)%2&&i>-6)continue;
            int top=12-abs(j);
            if(abs(i)==w)for(int y=7;y<top;y++)b.put(x+i,y,z+j,SPRUCE_PLANKS);
            if(j==0)b.put(x+i,top,z,DARK_PRISMARINE);
            else b.stair(x+i,top,z+j,DARK_PRISMARINE_STAIRS,j>0?Direction.NORTH:Direction.SOUTH,false);
        }
        b.fill(x-1,1,z+4,3,3,1,AIR);
        if(!collapsed){
            b.put(x,5,z+5,DARK_OAK_PLANKS);b.hanging(x,4,z+5);
            b.put(x,5,z-3,SHROOMLIGHT);
        }
        if(x<0){
            for(int i=-5;i<=4;i+=3)for(int j:new int[]{-2,1}){
                b.put(x+i,1,z+j,WHITE_WOOL);b.put(x+i+1,1,z+j,RED_WOOL);
                b.slab(x+i,2,z+j,SMOOTH_QUARTZ_SLAB,false);
            }
            b.barrel(x+4,1,z+3,"barracks_dorm");b.barrel(x-5,1,z+3,"barracks_dorm");
        }else if(collapsed){
            b.fill(x-4,1,z-1,7,1,2,STRIPPED_DARK_OAK_LOG);
            for(int i=-3;i<=3;i++)b.slab(i,2,z-1,DARK_PRISMARINE_SLAB,false);
            b.put(x+4,1,z+1,GRINDSTONE);b.barrel(x+5,1,z+2,"barracks_arms");
        }else{
            b.fill(x+3,1,z-2,3,2,2,HAY_BLOCK);b.put(x-3,1,z+1,SMOKER);
            b.barrel(x-4,1,z-2,"barracks_dorm");b.barrel(x-4,2,z-2,"barracks_arms");
        }
    }
    private static void vault(SitePlan b){
        b.fill(15,-6,8,15,7,10,STONE_BRICKS);
        b.fill(16,-5,9,13,5,7,AIR);
        for(int x:new int[]{19,25}){
            b.fill(x-1,-5,16,3,3,3,AIR);b.fill(x,-2,16,1,1,3,AIR);
            b.fill(x-1,-6,18,3,1,7,SMOOTH_SANDSTONE);
            b.hanging(x,-1,14);b.barrel(x,-5,11,x==19?"barracks_dorm":"barracks_arms");
        }
        for(int n=0;n<6;n++)for(int x=21;x<=22;x++){
            b.stair(x,n-5,15-n,STONE_BRICK_STAIRS,Direction.NORTH,false);
            b.post(x,n-4,15-n,5-n,AIR);
        }
        b.fill(16,-5,9,2,2,5,HAY_BLOCK);
        b.put(27,-5,12,IslandGoods.RACK.get());
        b.put(27,-5,10,SMITHING_TABLE);
    }
    static void populate(WorldGenLevel w,IslandSite.Site s,BoundingBox clip){
        if(w.getLevel().getDifficulty()==Difficulty.PEACEFUL)return;
        for(int i=0;i<4;i++){
            var p=i==0?s.at(34,8,16):i==1?s.at(26,-5,14):s.at(12+(i-2)*9,1,7);
            if(!clip.isInside(p)||!w.isEmptyBlock(p)||!w.isEmptyBlock(p.above()))continue;
            Mob mob=i==0?EntityType.PILLAGER.create(w.getLevel()):EntityType.HUSK.create(w.getLevel());
            if(mob==null)continue;
            mob.setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(i==0?Items.CROSSBOW:Items.IRON_SWORD));
            mob.moveTo(p.getX()+.5,p.getY(),p.getZ()+.5,0,0);
            mob.setPersistenceRequired();w.addFreshEntity(mob);
        }
    }
}
