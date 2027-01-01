package com.example.examplemod.disorder;

import net.minecraft.core.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import static net.minecraft.world.level.block.Blocks.*;
import static java.lang.Math.*;

/** Four factory wings around a high crucible. Each gallery has two doors into every bay.
 * The stair landings connect adjacent wings, so both upper levels form walkable circuits. */
final class FoundryPlan {
    static final int RADIUS=42;
    static final int EAVES=RADIUS+4;
    static final int ROAD=74;
    static boolean clearForRoad(int dx,int dz){
        int radial=max(abs(dx),abs(dz));
        return radial<=EAVES+4 || radial<=ROAD+4&&min(abs(dx),abs(dz))<=10;
    }
    static int roadGrade(Archipelago.Island island,BlockPos center,int dx,int dz){
        int r=max(abs(dx),abs(dz));
        if(r<=EAVES)return center.getY();
        int endX=abs(dx)>abs(dz)?Integer.signum(dx)*ROAD:0;
        int endZ=endX==0?Integer.signum(dz)*ROAD:0;
        var edge=island.sample(center.getX()+endX,center.getZ()+endZ);
        if(edge==null)return center.getY();
        int rise=(edge.wet()?edge.water():edge.top())-center.getY();
        int distance=ROAD-EAVES;
        return center.getY()+(int)round((r-EAVES)*max(-1.0,min(1.0,rise/(double)distance)));
    }
    private static final Block COPPER=WAXED_CUT_COPPER, PATINA=WAXED_OXIDIZED_CUT_COPPER,
            VERDIGRIS=WAXED_WEATHERED_CUT_COPPER, MASON=DEEPSLATE_BRICKS, RIB=POLISHED_DEEPSLATE,
            TILE=DEEPSLATE_TILES, GOLD=WAXED_EXPOSED_CUT_COPPER;
    private final SitePlan plan=new SitePlan();
    private Rotation rotation;
    private int wing;
    private BlockPos p(int u,int y,int v){return new BlockPos(u,y,v).rotate(rotation);}
    private void set(int u,int y,int v,BlockState state){
        var pt=p(u,y,v);
        plan.put(pt.getX(),y,pt.getZ(),state.rotate(rotation));
    }
    private void set(int u,int y,int v,Block block){set(u,y,v,block.defaultBlockState());}
    private void span(int u,int h,int v,int width,int height,int depth,Block block){
        for(int i=u;i<u+width;i++)for(int j=h;j<h+height;j++)for(int k=v;k<v+depth;k++)set(i,j,k,block);
    }
    private void lamp(int x,int y,int z,int length){
        span(x,y-length+1,z,1,length,1,CHAIN);
        var q=p(x,y-length,z);plan.hanging(q.getX(),q.getY(),q.getZ());
    }
    static SitePlan build(){
        var forge=new FoundryPlan();
        forge.shell();
        for(var side:Rotation.values()){
            forge.rotation=side;forge.wing=side.ordinal();
            forge.facade();forge.porch();forge.galleries();
            for(int floor=0;floor<3;floor++){
                for(int sign:new int[]{-1,1})forge.room(floor,sign);
            }
            forge.stairs();
            forge.stack();
        }
        forge.dome();
        return forge.plan;
    }
    private void shell(){
        for(int x=-RADIUS;x<=RADIUS;x++)for(int z=-RADIUS;z<=RADIUS;z++){
            int a=abs(x),b=abs(z),r=max(a,b),m=min(a,b),d=(int)round(hypot(x,z));
            Block tile=r==RADIUS||r==20?RIB:TILE;
            if(r<=19){
                tile=d%5==0?MASON:POLISHED_BLACKSTONE;
                if(d==4||d==13||d==17||a+b==11)tile=GOLD;
                if(a==b||m==0)tile=d%4==1?SEA_LANTERN:PATINA;
                // The bright floor suppresses ordinary hostile spawning without insulating the wings.
                if(a%6==3&&b%6==3)tile=SEA_LANTERN;
            }else if(r==22||m==3||r==41)tile=PATINA;
            else if((r+1)%6==0||m%6==0)tile=RIB;
            plan.put(x,0,z,tile);
            if(r>=19){
                for(int y:new int[]{7,14})
                    plan.put(x,y,z,r==19||r==24||m%7==0?GOLD:y==7?DARK_OAK_PLANKS:MASON);
                plan.put(x,21,z,r%5==0||m%7==0?RIB:TILE);
            }
            if(r>=21){
                // Stepped copper roofs with light strips, ridge seams and stone eaves.
                int rise=min(6,min((RADIUS-r+1)/2,(r-20)/2));
                int h=22+rise;
                Block roof=m%7==0||m==23?TILE:m==0||m==1?CYAN_STAINED_GLASS:
                        (r%3==0||m%7==1?VERDIGRIS:PATINA);
                plan.put(x,h,z,roof);
                if(rise>0)plan.put(x,h-1,z,roof);
                if(m<=1&&r>24&&r<41){
                    for(int y=21;y<=h;y++)plan.put(x,y,z,CYAN_STAINED_GLASS);
                }
            }
        }
        plan.put(0,0,0,DisorderCombat.ANVIL.get());
    }
    private void facade(){
        for(int x=-42;x<=42;x++){
            int u=abs(x);
            for(int y=1;y<=21;y++){
                int j=y%7;
                boolean post=u%6==0||u==5||u==23||u>=40;
                Block stone=post?POLISHED_BASALT:j<=1||j==6?MASON:u%6==3?COPPER:CYAN_STAINED_GLASS;
                if(j==0||j==1)stone=post?GOLD:RIB;
                if(u<=3&&y<=6-u/2)stone=AIR;
                else if(u<=4&&y<=7)stone=u==4?CHISELED_DEEPSLATE:COPPER;
                set(x,y,42,stone);
            }
            if(u==5||u%6==0&&u>=6){
                span(x,1,41,1,21,1,POLISHED_BASALT);
                for(int y:new int[]{1,7,14,20})set(x,y,41,GOLD);
            }
            if(u==6||u==18||u==30||u==40){
                span(x-1,1,40,3,2,2,RIB);span(x-1,19,40,3,2,2,RIB);
            }
        }
        for(int x=-5;x<=5;x++){
            int h=23+(5-abs(x));
            span(x,21,40,1,h-20,3,MASON);
            set(x,h,42,COPPER);set(x,h,41,GOLD);
            if(abs(x)<3)set(x,h-2,42,abs(x)==1?SEA_LANTERN:PATINA);
        }
        for(int y:new int[]{8,15})for(int s:new int[]{-1,1}){
            set(s*3,y+2,42,SEA_LANTERN);set(s*3,y+3,42,LIGHT_BLUE_STAINED_GLASS);
            span(s*4,y,41,1,6,1,PATINA);
        }
        for(int u:new int[]{-4,4}){
            span(u,1,25,1,19,17,MASON);
            for(int z:new int[]{28,36})for(int y:new int[]{1,8,15})
                span(u,y,z,1,4,3,AIR);
            for(int y:new int[]{5,12,19})for(int z=26;z<=40;z+=4)set(u,y,z,SEA_LANTERN);
        }
        for(int y:new int[]{7,14,21})for(int v:new int[]{26,33,40}){
            span(-4,y-1,v,9,1,1,RIB);lamp(0,y-2,v,1);
        }
    }
    /** Projecting condenser pipes, masonry ribs and a sheltered entrance below the copper gable. */
    private void porch(){
        for(int sign:new int[]{-1,1}){
            for(int u:new int[]{6,12,18,24,30,36,41}){
                int x=sign*u;
                for(int h=-9;h<=21;h++){
                    int width=h<3||h==7||h==14||h>=20?3:1;
                    span(x-width/2,h,43,width,1,1,h<0?MASON:h==7||h==14||h==20?COPPER:RIB);
                    if(h<=3||h>=19||u%12==0)set(x,h,44,h==3||h==19?GOLD:h<4?MASON:PATINA);
                }
                for(int y:new int[]{5,12,19}){
                    set(x,y,43,COPPER);
                    if(u%12==0){
                        set(x,y-1,44,GOLD);set(x,y,44,SEA_LANTERN);set(x,y+1,44,GOLD);
                    }
                }
                if(u%12==0){
                    span(x-1,22,41,3,2,4,MASON);
                    span(x-1,24,41,3,1,4,PATINA);
                    span(x,25,42,1,2,2,COPPER);
                    set(x,27,43,SOUL_LANTERN);
                }
            }
            for(int y:new int[]{7,14,21})span(sign<0?-41:4,y,43,38,1,1,y==21?TILE:VERDIGRIS);
            int x=sign*5;
            span(x-1,-10,43,3,13,3,RIB);
            span(x,3,44,1,5,2,POLISHED_BASALT);
            span(x-1,7,43,3,1,3,COPPER);
            set(x,4,45,SEA_LANTERN);
            for(int k=0;k<5;k++){
                int y=13-k;
                span(sign*k,y-1,43,1,2,4,k==0?COPPER:VERDIGRIS);
                set(sign*k,y,46,GOLD);
                if(k!=0)span(sign*k,y-2,43,1,1,3,RIB);
            }
            lamp(sign*3,7,45,2);
        }
        for(int x=-4;x<=4;x++){
            int top=19-abs(x);
            span(x,14,43,1,top-13,1,MASON);
            set(x,top,43,COPPER);
            if(abs(x)<3)set(x,15,43,GOLD);
        }
        for(int y=15;y<=18;y++)set(0,y,43,SEA_LANTERN);
    }
    private void galleries(){
        for(int x=-24;x<=24;x++){
            int u=abs(x);
            for(int y=1;y<=20;y++){
                if(y%7==0)continue;
                int local=y%7;
                boolean door=(u<=2||abs(u-11)<=1||abs(u-20)<=1)&&local<=4;
                if(!door)set(x,y,24,u%5==0?POLISHED_BASALT:local==1||local>=5?MASON:
                        u%2==0?IRON_BARS:CHISELED_DEEPSLATE);
                if(u>19)continue;
                if(y<7&&u>3)set(x,y,20,local>1&&local<5&&u%5!=0?LIGHT_BLUE_STAINED_GLASS:MASON);
                if(y>7&&local==1)set(x,y,19,u%4==0?CHISELED_DEEPSLATE:POLISHED_DEEPSLATE_WALL);
            }
            if(u>19)continue;
            if(u==4||u==10||u==16||u==19){
                span(x,1,19,1,21,2,POLISHED_BASALT);
                for(int y:new int[]{1,6,8,13,15,20})span(x,y,19,1,1,2,GOLD);
                for(int y:new int[]{3,10,17})set(x,y,19,SEA_LANTERN);
            }
            if(u==0||u==7||u==13||u==18)for(int y:new int[]{7,14,21}){
                span(x,y-1,19,1,1,5,VERDIGRIS);lamp(x,y-2,22,1);
            }
        }
        for(int y:new int[]{7,14}){
            // Full-width cross passage from the inner ring to each staircase.
            for(int x=19;x<=23;x++)for(int z=19;z<=23;z++)
                if(x%2==1&&z%2==1)set(x,y,z,GOLD);
        }
    }
    private void stairs(){
        for(int v=25;v<=41;v++)for(int sign:new int[]{1,-1}){
            span(sign*24,1,v,1,20,1,v%4==0?POLISHED_BASALT:MASON);
            if(v>=27&&v<=30||v>=34&&v<=37)
                for(int y:new int[]{1,8,15})span(sign*24,y,v,1,4,1,AIR);
        }
        for(int i=0;i<7;i++)for(int run=0;run<2;run++){
            int x=run==0?26+i:32-i,z=run==0?28:34,h=run*7;
            for(int j=0;j<3;j++){
                set(x,h+7,z+j,AIR);
                if(i>0)span(x,h+1,z+j,1,i,1,i%3==0?RIB:TILE);
                set(x,h+1+i,z+j,POLISHED_DEEPSLATE_STAIRS.defaultBlockState().setValue(StairBlock.FACING,run==0?Direction.EAST:Direction.WEST));
            }
            for(int edge:new int[]{-1,3}){
                span(x,h+1,z+edge,1,i+1,1,RIB);
                set(x,h+2+i,z+edge,i%3==0?SEA_LANTERN:WAXED_CUT_COPPER);
            }
        }
        for(int y:new int[]{1,8,15}){
            for(int x:new int[]{26,35})for(int z:new int[]{25,39}){
                span(x,y,z,1,6,1,POLISHED_BASALT);set(x,y+2,z,SEA_LANTERN);
            }
            span(36,y,27,1,3,10,CHISELED_DEEPSLATE);
            for(int i=0;i<4;i++)set(36,y+2,28+i*2,i%2==0?PATINA:GOLD);
            lamp(31,y+5,32,1);
        }
    }
    private void stack(){
        for(int x=27;x<=41;x++)for(int z=27;z<=41;z++){
            int r=max(abs(x-34),abs(z-34));
            span(x,22,z,1,5,1,r==7&&x%3!=0&&z%3!=0?CYAN_STAINED_GLASS:MASON);
            set(x,27,z,r==7?GOLD:RIB);
            set(x,28,z,r==7?POLISHED_DEEPSLATE_WALL:PATINA);
        }
        for(int i=0;i<2;i++){
            int x=31+i*6,z=32+4*i,h=39-i*5;
            for(int y=29;y<=h;y++){
                int r=y<=30||y==h-1?2:1;
                span(x-r,y,z-r,2*r+1,1,2*r+1,y%4==0||y==h-1?GOLD:y%3==0?MASON:TILE);
                if(y==h)for(int s:new int[]{-1,1}){
                    set(x+s,y,z,SEA_LANTERN);set(x,y,z+s,SEA_LANTERN);
                }
            }
            set(x,h+1,z,SOUL_CAMPFIRE);
        }
    }
    // The open north/south aisles at u=11,20 and the cross aisles at v=28,36 link every bay.
    private void room(int floor,int sign){
        int y=1+floor*7;
        int theme=(wing*2+(sign==1?1:0)+floor*3)%8;
        for(int u:new int[]{7,15,22})for(int v:new int[]{26,33,39}){
            span(sign*u,y,v,1,6,1,POLISHED_BASALT);
            set(sign*u,y,v,GOLD);set(sign*u,y+4,v,GOLD);
        }
        for(int u:new int[]{10,19})for(int v:new int[]{28,37}){
            set(sign*u,y+5,v,TILE);
            lamp(sign*u,y+4,v,1);
        }
        for(int z:new int[]{26,32,38})for(int x:new int[]{8,16}){
            // Machinery, furniture and distinct materials identify each shop from its door.
            switch(theme){
                case 0 -> {
                    for(int i=0;i<3;i++){
                        set(sign*(x+i),y,z,BLAST_FURNACE.defaultBlockState().setValue(BlastFurnaceBlock.FACING,Direction.SOUTH));
                        set(sign*(x+i),y+1,z,i==1?SHROOMLIGHT:RIB);
                        set(sign*(x+i),y+2,z,GOLD);
                    }
                    span(sign*(x+1),y+3,z,1,3,1,CHISELED_DEEPSLATE);
                    set(sign*(x+1),y,z+1,z==32?ANVIL:CAULDRON);
                }
                case 1 -> {
                    for(int i=0;i<3;i++){
                        set(sign*(x+i),y,z,STRIPPED_DARK_OAK_LOG);
                        set(sign*(x+i),y+1,z,i==2?WHITE_CARPET:CYAN_CARPET);
                        set(sign*(x+i),y+3,z,DARK_OAK_SLAB);
                        if(i!=1)span(sign*(x+i),y+1,z-1,1,3,1,DARK_OAK_FENCE);
                    }
                }
                case 2 -> {
                    for(int i=0;i<3;i++)span(sign*(x+i),y,z,1,i==2?3:4,1,BOOKSHELF);
                    set(sign*x,y,z+1,z==32?CARTOGRAPHY_TABLE:LECTERN);
                    set(sign*(x+1),y+4,z,CANDLE);
                }
                case 3 -> {
                    for(int i=0;i<3;i++){
                        set(sign*(x+i),y,z,MASON);
                        span(sign*(x+i),y+1,z,1,3,1,i==1?LIGHT_BLUE_STAINED_GLASS:PATINA);
                        set(sign*(x+i),y+4,z,GOLD);
                    }
                    set(sign*(x+1),y+1,z,SEA_LANTERN);
                    set(sign*(x+1),y+5,z,POLISHED_BASALT);
                    set(sign*x,y,z+1,WATER_CAULDRON);
                }
                case 4 -> {
                    for(int i=0;i<3;i++){
                        set(sign*(x+i),y,z,i==1?SMITHING_TABLE:POLISHED_ANDESITE);
                        set(sign*(x+i),y+1,z,i==1?GRINDSTONE.defaultBlockState().setValue(GrindstoneBlock.FACE,
                                net.minecraft.world.level.block.state.properties.AttachFace.FLOOR):
                                (i==0?CHIPPED_ANVIL:STONECUTTER).defaultBlockState());
                    }
                    span(sign*(x+1),y+3,z,1,3,1,CHAIN);
                }
                case 5 -> {
                    for(int i=0;i<3;i++){
                        int h=1+floorMod(x*z+i*7+wing,3);
                        span(sign*(x+i),y,z,1,h,1,i==0?HAY_BLOCK:i==1?STRIPPED_SPRUCE_LOG:DARK_OAK_PLANKS);
                        set(sign*(x+i),y+h,z,i==0?COMPOSTER:i==1?SPRUCE_TRAPDOOR:CRAFTING_TABLE);
                    }
                }
                case 6 -> {
                    for(int i=0;i<3;i++){
                        set(sign*(x+i),y,z,MOSS_BLOCK);
                        set(sign*(x+i),y+1,z,i==1?FLOWERING_AZALEA:i==2?AZALEA:FERN);
                        span(sign*(x+i),y+3,z,1,2,1,MOSSY_STONE_BRICKS);
                    }
                    set(sign*(x+1),y+2,z,CAVE_VINES.defaultBlockState().setValue(CaveVines.BERRIES,true));
                    set(sign*x,y+5,z,CHAIN);
                }
                case 7 -> {
                    for(int i=0;i<3;i++){
                        span(sign*(x+i),y,z,1,2,1,i==1?COPPER:POLISHED_BASALT);
                        set(sign*(x+i),y+2,z,i==1?AMETHYST_CLUSTER:AMETHYST_BLOCK);
                    }
                    set(sign*x,y,z+1,LODESTONE);
                    set(sign*(x+1),y+5,z,AMETHYST_BLOCK);
                }
            }
        }
        for(int u=6;u<=22;u++)if(u%3==0)set(sign*u,y,40,theme==2?BOOKSHELF:CRACKED_DEEPSLATE_TILES);
        var loot=p(sign*13,y,39);
        if(theme==0||theme==4||theme==5||theme==7)plan.chest(loot.getX(),y,loot.getZ(),
                theme==7?"foundry_vault":"foundry_crate",rotation.rotate(Direction.NORTH));
        if(theme==2||theme==1)plan.barrel(loot.getX(),y,loot.getZ(),theme==2?"foundry_archive":"foundry_locker");
    }
    private void dome(){
        // A continuous octagonal lantern over a square drum. The skylights are glazed all the way up.
        for(int x=-20;x<=20;x++)for(int z=-20;z<=20;z++){
            int a=abs(x),b=abs(z),m=min(a,b),d=max(max(a,b),(a+b)*7/10);
            int height=d>18?25:d>15?28:d>12?31:d>8?33:d>4?35:37;
            int foot=d>18?21:d>15?25:d>12?28:d>8?31:d>4?33:35;
            boolean spoke=a==b||m<=1;
            Block roof=spoke?GOLD:d<=4?LIGHT_BLUE_STAINED_GLASS:
                    (m+2*d)%7==0?VERDIGRIS:PATINA;
            if(d>=19&&max(a,b)==20)plan.post(x,21,z,5,spoke?COPPER:MASON);
            if(d==18||d==15||d==12||d==8||d==4){
                plan.post(x,foot,z,height-foot,spoke?RIB:d==18||d==12?CYAN_STAINED_GLASS:VERDIGRIS);
                roof=spoke?COPPER:GOLD;
            }
            plan.put(x,height,z,roof);
            if(d==18&&m%4==0)plan.put(x,24,z,SEA_LANTERN);
        }
        for(int s:new int[]{-1,1})for(int q:new int[]{-1,1}){
            for(int i=0;i<14;i++){
                int x=s*(18-i),z=q*(18-i),y=15+min(5,i/2);
                plan.fill(x-1,y,z-1,3,2,3,i%3==0?COPPER:RIB);
                plan.put(x,y-1,z,SEA_LANTERN);
            }
            plan.post(s*5,15,q*5,6,CHAIN);
            plan.fill(s*5-1,14,q*5-1,3,1,3,PATINA);
            plan.put(s*5,13,q*5,SEA_LANTERN);
            plan.post(s*5,10,q*5,3,CHAIN);
            plan.hanging(s*5,9,q*5);
        }
        for(int i:new int[]{-1,1})for(int k=-5;k<=5;k++){
            plan.put(k,14,i*5,PATINA);plan.put(i*5,14,k,PATINA);
        }
        plan.fill(-4,14,-3,9,1,7,CHISELED_DEEPSLATE);
        plan.fill(-4,13,-2,9,1,5,GOLD);
        plan.fill(-2,11,-1,5,2,3,TILE);
        plan.fill(-4,10,-2,10,1,5,POLISHED_BLACKSTONE);
        plan.fill(-5,9,-2,12,1,5,MASON);
        plan.fill(-3,9,-1,7,1,3,SEA_LANTERN);
        plan.post(0,15,0,22,CHAIN);
        plan.put(0,38,0,SEA_LANTERN);
        plan.put(0,39,0,LIGHTNING_ROD);
    }
}
