package com.example.examplemod.disorder;

import com.example.examplemod.hunt.Hunt;
import java.util.Arrays;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.piston.PistonBaseBlock;
import net.minecraft.world.level.block.piston.PistonHeadBlock;
import net.minecraft.world.level.block.state.properties.*;
import static java.lang.Math.*;
import static net.minecraft.core.Direction.*;
import static net.minecraft.world.level.block.Blocks.*;

/** Local +X follows the freight line. The two halves of the station share a clock and pipework. */
final class PortPlan extends SitePlan {
    private static final Block RIB=POLISHED_DEEPSLATE,BRICK=DEEPSLATE_BRICKS,WOOD=SPRUCE_PLANKS,
            TIMBER=STRIPPED_DARK_OAK_LOG,COPPER=WAXED_EXPOSED_CUT_COPPER,PATINA=WAXED_WEATHERED_CUT_COPPER,
            ROOF=WARPED_PLANKS,ROOF_TRIM=STRIPPED_WARPED_HYPHAE,STRIPE=YELLOW_CONCRETE;
    private static final int[] BOTH={-1,1};
    static final int NONE=-100;
    static final int OFFICE=-38;
    private final int[] floors=new int[125*125];
    int floor(int x,int z){return floors[x+62+125*(z+62)];}
    private void level(int x,int h,int z){floors[x+62+125*(z+62)]=h;}
    private static int wear(int x,int z){return Math.floorMod(Archipelago.hash(72895,x,z),17);}

    PortPlan(FracturedPort.Levels h){
        super(62,-48,55);
        Arrays.fill(floors,NONE);
        platform(0,0,0,13,13);
        platform(-38,0,0,16,14);platform(38,-7,0,16,14);
        platform(0,h.hall(),-38,15,13);platform(38,h.mine(),-38,13,12);
        platform(-38,h.stores(),38,14,12);platform(0,h.quay(),38,12,11);
        footbridge(0,0,h.hall(),-1);footbridge(25,-7,h.mine(),-1);
        footbridge(-38,0,h.stores(),1);footbridge(7,0,h.quay(),1);
        line();bypass();
        station(-38,0,1);station(38,-7,-1);
        luggage(-38,0,1);luggage(38,-7,-1);
        locomotive();freight();
        gantry();gondola();
        hall(h.hall());mine(h.mine());stores(h.stores());pier(h.quay());
        surveyOffice(h.hall());
    }

    // Carry the hall's apron over the break. This wing does not alter the original site survey.
    private void surveyOffice(int h){
        int c=OFFICE;
        platform(c,h,c,12,11);
        for(int x=-33;x<=-13;x++)for(int k=-2;k<=2;k++){
            int z=c+7+k;
            level(x,h,z);
            put(x,h,z,abs(k)==2?RIB:x%4==0?TIMBER:WOOD);
            if(x%4==0)put(x,h-1,z,BRICK);
            if(abs(k)==2&&x<-15&&x>-28){
                if(x%6==0)lamp(x,h+1,z);
                else if(wear(x,z)>3)put(x,h+1,z,DARK_OAK_FENCE);
            }
        }
        // A retaining wall has sheared off below the survey derrick. The fan widens
        // down to the flag. All four sides of the old drafting room are open to the sky.
        fill(c-9,h+1,c-8,19,15,15,AIR);
        for(int x=-8;x<=8;x++)for(int z=-7;z<=5;z++){
            int k=wear(x+1,z);
            put(c+x,h,c+z,k<4?GRAVEL:k<6?ROOTED_DIRT:k<9?COARSE_DIRT:masonry(x,h,z));
            if(k<4)put(c+x,h-1,c+z,TUFF);
        }
        for(int x=-8;x<=8;x++){
            int rise=max(1,(x<-1?6-abs(x+6):10-abs(x-5))+wear(x,37)%3-1);
            for(int y=1;y<=rise;y++){
                put(c+x,h+y,c-7,y%5==0?CRACKED_DEEPSLATE_BRICKS:masonry(x,y,c));
                if(y<rise-1)put(c+x,h+y,c-8,masonry(x,y,c+1));
            }
            if(x%4==0){
                post(c+x,h+1,c-6,rise,BRICK);
                put(c+x,h+rise,c-6,STRIPE);
                post(c+x,h+rise+1,c-6,1+wear(x,7)%2,IRON_BARS);
            }else if(wear(x,27)<11)slab(c+x,h+rise+1,c-7,STONE_BRICK_SLAB,false);
        }
        // Two teeth of the broken arch and a snapped lifting jib still rooted in the tall pier.
        for(int z=-6;z<=-2;z++)post(c-8,h+1,c+z,-z+wear(z,8)%2,CRACKED_STONE_BRICKS);
        post(c-7,h+1,c-4,5,RIB);
        stair(c-6,h+5,c-4,STONE_BRICK_STAIRS,WEST,true);
        fill(c-7,h+6,c-4,3,1,1,BRICK);
        post(c+6,h+1,c-5,12,RIB);
        post(c+7,h+1,c-5,11,TIMBER);
        for(int x=0;x<=7;x++){
            put(c+x,h+11,c-4,x%3==0?STRIPE:RIB);
            if(x>=3)put(c+x,h+12,c-4,x%2==0?DARK_OAK_FENCE:IRON_BARS);
            if(x>=4)put(c+x,h+5+x,c-4,TIMBER);
        }
        post(c+1,h+7,c-4,4,CHAIN);
        put(c+1,h+6,c-4,CHISELED_POLISHED_BLACKSTONE);
        post(c+4,h+9,c-4,2,CHAIN);
        hanging(c+4,h+8,c-4);
        for(int x=-8;x<=8;x++)for(int z=-6;z<=5;z++){
            int k=wear(z,x+19);
            int depth=(int)Math.floor(6.4-abs(x-2)*.54-(z+6)*.67+(k-8)*.115);
            if(abs(x)<=1&&z>=-1||depth<0||x>=5&&z<=-4||x<=-7&&z<=-2)continue;
            for(int y=1;y<=depth;y++){
                int tone=wear(x+y,z-y);
                put(c+x,h+y,c+z,tone<4?COBBLESTONE:tone<9?TUFF:tone<12?CRACKED_STONE_BRICKS:ANDESITE);
            }
            int top=h+depth+1;
            if(k%4==1)stair(c+x,top,c+z,COBBLESTONE_STAIRS,x<1?EAST:NORTH,false);
            else if(k%4==2)slab(c+x,top,c+z,k>9?WARPED_SLAB:ANDESITE_SLAB,false);
            else if(k%4==3)put(c+x,top,c+z,k==15?ROOF_TRIM:COBBLESTONE_WALL);
        }
        // The two halves of a shattered beam point at the pocket in the landslide.
        for(int i=0;i<6;i++){
            put(c+2+i,h+2+i/2,c+1-i,TIMBER.defaultBlockState().setValue(RotatedPillarBlock.AXIS,Direction.Axis.X));
            put(c-2-i,h+1+i/2,c-i,TIMBER.defaultBlockState().setValue(RotatedPillarBlock.AXIS,Direction.Axis.Z));
            if(i%2==0)put(c+2+i,h+1+i/2,c+1-i,CRACKED_STONE_BRICKS);
        }
        var loose=Disorder.RUBBLE.get().defaultBlockState();
        var low=loose.setValue(SurveyRubble.LOW,true);
        for(int dx=-1;dx<=1;dx++)for(int dz=-1;dz<=1;dz++){
            if(dx==0&&dz==0)continue;
            put(c+dx,h+1,c+dz,loose);
            if(dz<0||dx==1&&dz==0)put(c+dx,h+2,c+dz,low);
        }
        for(int dx=-1;dx<=1;dx++)put(c+dx,h+1,c+2,low);
        for(int s:BOTH)put(c+2*s,h+1,c+1,low);
        put(c-5,h+1,c+2,CARTOGRAPHY_TABLE);
        put(c-5,h+2,c+2,LANTERN);
        barrel(c-6,h+1,c+2,"port_records");
        put(c-4,h+1,c+1,CALCITE);
        put(c-5,h+1,c+1,AMETHYST_BLOCK);
        slab(c-6,h+1,c+3,SPRUCE_SLAB,false);
        post(c-3,h+1,c+4,4,DARK_OAK_FENCE);
        put(c-3,h+5,c+4,TIMBER);
        fill(c-5,h+5,c+4,2,1,1,YELLOW_WOOL);
        put(c-5,h+4,c+4,YELLOW_WOOL);
        put(c-3,h+6,c+4,LANTERN);
    }

    private void platform(int cx,int h,int cz,int rx,int rz){
        for(int u=-rx;u<=rx;u++)for(int v=-rz;v<=rz;v++){
            int x=cx+u,z=cz+v,k=wear(x,z);
            int edge=min(min(rx-abs(u),rz-abs(v)),rx+rz-abs(u)-abs(v)-4);
            if(edge<0||edge<2&&k<4)continue;
            level(x,h,z);
            put(x,h,z,edge==0?RIB:k<2?CRACKED_STONE_BRICKS:k<6?ANDESITE:STONE_BRICKS);
            if(edge<=1||u%5==0||v%5==0)put(x,h-1,z,edge==0?BRICK:TUFF);
            if(u%5==0&&v%5==0){
                post(x,h-5,z,5,BRICK);
                put(x,h-4,z,COPPER);
            }else if(edge==0&&k%3==0)post(x,h-2-k%4,z,2+k%4,CRACKED_DEEPSLATE_BRICKS);
        }
    }
    private void lamp(int x,int h,int z){
        put(x,h,z,RIB);post(x,h+1,z,2,DARK_OAK_FENCE);
        put(x,h+3,z,SHROOMLIGHT);slab(x,h+4,z,WAXED_WEATHERED_CUT_COPPER_SLAB,false);
    }
    private void ladder(int x,int from,int top,int z){
        for(int y=from;y<=top;y++){
            put(x,y,z-1,TIMBER);
            put(x,y,z,LADDER.defaultBlockState().setValue(LadderBlock.FACING,SOUTH));
        }
        put(x,top+1,z,AIR);put(x,top+2,z,AIR);
    }
    private static int ramp(int from,int to,int start,int i){
        return from+(int)round((to-from)*min(29-start,max(0,i-start))/(29.-start));
    }
    private void footbridge(int cx,int from,int to,int dir){
        // The last landing is inside the destination apron. No vertical step exceeds a block.
        for(int i=4;i<=29;i++){
            int start=cx==0||cx==7?8:4;
            int z=dir*i,h=ramp(from,to,start,i);
            int step=h>ramp(from,to,start,i-1)?dir:h>ramp(from,to,start,i+1)?-dir:0;
            for(int u=-2;u<=2;u++){
                int x=cx+u;
                if(abs(u)==2&&i>=14&&i<=24&&wear(x,z)<8)continue;
                level(x,h,z);
                post(x,h+1,z,max(4,high(x,z)-h),AIR);
                if(abs(u)<2&&step!=0)stair(x,h,z,SPRUCE_STAIRS,step>0?SOUTH:NORTH,false);
                else put(x,h,z,abs(u)==2?RIB:i%5==0?DARK_OAK_PLANKS:WOOD);
                if(i%5==0||u==0)put(x,h-1,z,BRICK);
                if(abs(u)==2){
                    if(i%8==0)lamp(x,h+1,z);
                    else if(i%5!=0)put(x,h+1,z,SPRUCE_FENCE);
                }
                if(i%5==0&&abs(u)==2)post(x,h-4,z,4,TIMBER);
            }
        }
    }
    private void line(){
        for(int x=-59;x<=59;x++){
            int h=-max(0,min(7,x-13));
            if(x>=-21&&x<=-17){
                for(int z=-3;z<=3;z++){
                    level(x,-4,z);post(x,-3,z,7,AIR);
                    if(abs(z)==3&&wear(x,z)<5)put(x,-3,z,RIB);
                }
                continue;
            }
            for(int z=-3;z<=3;z++){
                if(abs(x)>54&&abs(z)>1&&wear(x,z)<10)continue;
                level(x,h,z);
                put(x,h,z,abs(z)==3?RIB:abs(z)==2?STRIPE:x%2==0?TIMBER:WOOD);
                if(abs(z)==2||x%4==0)put(x,h-1,z,BRICK);
                if(z==-3&&x%10==0&&x!=0&&abs(x)!=40)lamp(x,h+1,z);
                if(abs(z)==1&&x>=13&&x<20)stair(x,h,z,SPRUCE_STAIRS,WEST,false);
            }
            if(x>=14&&x<=20)put(x,h+1,0,RAIL.defaultBlockState().setValue(RailBlock.SHAPE,RailShape.ASCENDING_WEST));
            else if(x%9==0)put(x,h+1,0,Hunt.RAIL.get().defaultBlockState()
                    .setValue(PoweredRailBlock.SHAPE,RailShape.EAST_WEST));
            else put(x,h+1,0,RAIL.defaultBlockState().setValue(RailBlock.SHAPE,RailShape.EAST_WEST));
            if(x>=12&&x<=24||abs(x)>52){
                for(int z:new int[]{-3,3}){
                    if(x%4==0)post(x,h-5,z,5,RIB);
                    put(x,h-5,z,PATINA);
                    put(x,h-1-Math.floorMod(x,4),z,COPPER);
                }
            }
        }
        for(int x:new int[]{-22,-16}){
            for(int z:new int[]{-3,3}){
                post(x,-4,z,5,RIB);put(x,1,z,STRIPE);
                post(x,-7,z,3,CHAIN);
            }
            for(int z=-2;z<=2;z++)put(x,0,z,z%2==0?STRIPE:BLACK_CONCRETE);
        }
        for(int x:new int[]{-59,59})post(x,x<0?1:-6,0,2,RED_TERRACOTTA);
    }
    private void bypass(){
        // Maintenance footway folds down under the broken west span.
        for(int x=-29;x<=-9;x++){
            int h=-min(4,min(x+29,-9-x));
            for(int z=4;z<=6;z++){
                level(x,h,z);post(x,h+1,z,6,AIR);
                if(z!=6&&x<=-26)stair(x,h,z,SPRUCE_STAIRS,WEST,false);
                else if(z!=6&&x>=-12)stair(x,h,z,SPRUCE_STAIRS,EAST,false);
                else put(x,h,z,z==6?PATINA:SPRUCE_PLANKS);
                put(x,h-1,z,RIB);
                if(z==6&&x%4!=0)put(x,h+1,z,IRON_BARS);
            }
            if(h==-4&&x%4==0)put(x,h+1,6,LANTERN);
        }
    }

    private void station(int cx,int h,int side){
        // Offices with a cutaway end, an upper dispatch gallery and a stepped warped-wood roof.
        for(int u=-11;u<=11;u++)for(int z=-13;z<=-5;z++){
            int x=cx+u*side;
            if(u>=9&&z<-9&&wear(x,z)%3!=0)continue;
            level(x,h,z);put(x,h,z,WOOD);
            boolean frame=u==-11||u==10||u==-5||u==1||u==7;
            boolean edge=z==-13||z==-5||u==-11||u==10;
            if(edge&&u<=10){
                post(x,h+1,z,9,BRICKS);
                if(frame&&(z==-13||z==-5)||z==-9&&abs(u)>=10)
                    post(x,h+1,z,10,TIMBER);
                else for(int k:new int[]{2,7})post(x,h+k,z,2,LIGHT_BLUE_STAINED_GLASS);
                put(x,h+5,z,COPPER);
                if(z==-5&&abs(u+2)<=1||u==10&&abs(z+8)<=1)post(x,h+1,z,4,AIR);
            }else if(u<10)put(x,h+5,z,SPRUCE_PLANKS);
            if(u<8||wear(x,z)>7){
                int y=h+10+min(z+13,-5-z);
                put(x,y,z,z==-13||z==-5||u%6==0?ROOF_TRIM:ROOF);
                if(u%5==0||u==-11||u==7)put(x,y-1,z,TIMBER);
                if(z==-9)slab(x,y+1,z,WARPED_SLAB,false);
            }
        }
        for(int u=-12;u<=8;u++){
            int x=cx+side*u;
            put(x,h+5,-4,ROOF_TRIM);
            if(u%6==0){
                post(x,h+1,-4,4,TIMBER);
                hanging(x+side,h+4,-4);
            }
        }
        for(int u=-9;u<=5;u++){
            int x=cx+side*u;
            put(x,h+1,-11,u%4==0?CARTOGRAPHY_TABLE:DARK_OAK_PLANKS);
            if(u%4==1)put(x,h+2,-11,LEVER.defaultBlockState().setValue(LeverBlock.FACE,AttachFace.FLOOR));
            if(u%3==0){put(x,h+9,-9,COPPER);hanging(x,h+8,-9);}
        }
        ladder(cx-8*side,h+1,h+5,-8);
        post(cx-10*side,h+6,-11,3,BOOKSHELF);
        put(cx-5*side,h+6,-9,LECTERN);
        chest(cx+4*side,h+1,-7,side>0?"port_records":"port_freight",SOUTH);
        barrel(cx-6*side,h+6,-11,"port_records");
        barrel(cx+2*side,h+6,-7,"port_gear");
        for(int u=-10;u<=5;u++){
            int x=cx+side*u;
            if(u!=-5&&u!=1){
                slab(x,h+6,-4,WARPED_SLAB,false);
                stair(x,h+9,-4,DEEPSLATE_BRICK_STAIRS,NORTH,true);
            }
            if(u==-5||u==1){
                post(x,h+6,-4,4,STRIPPED_SPRUCE_LOG);put(x,h+10,-4,ROOF_TRIM);
                put(x,h+3,-5,SHROOMLIGHT);
            }
        }
        // Broken eaves and a jagged fissure through the gallery beside the missing clock face.
        for(int u=3;u<=7;u++){
            int x=cx+u*side;
            int breach=-7-u/2;
            post(x,h+10,breach,6,AIR);
            if(u!=4)put(x,h+5,breach,AIR);
            if(u==6)post(x,h+6,-5,3,AIR);
        }
        put(cx+5*side,h+2,-5,AIR);put(cx+6*side,h+3,-5,AIR);
        put(cx-3*side,h+2,-10,LANTERN);put(cx-3*side,h+1,-10,CRAFTING_TABLE);
        put(cx-4*side,h+6,-10,LANTERN);
        clock(cx+10*side,h,-6,side);
    }
    private void luggage(int cx,int h,int side){
        // A collapsed loading shed, benches, split pallets and a semaphore on the outbound side.
        for(int i=3;i<=13;i++){
            int x=cx-side*i;
            if(i==3||i==9||i==13){
                int tall=i==13?2:5;
                post(x,h+1,10,tall,TIMBER);
                put(x,h+tall,10,ROOF_TRIM);
                if(tall==5){fill(x,h+5,6,1,1,5,DARK_OAK_LOG);hanging(x,h+4,7);}
            }
            if(i<=10){
                for(int z=6;z<=11;z++){
                    if(i>=8&&wear(x,z)<i-5)continue;
                    int y=h+6+(z-6)/3;
                    put(x,y,z,z==6||z==11?ROOF_TRIM:ROOF);
                }
            }else{
                int lip=h+14-i;
                for(int z=8;z<=10;z++)if(wear(x,z)>3)put(x,lip,z,ROOF);
            }
            if(i>=4&&i<=8)stair(x,h+1,9,SPRUCE_STAIRS,SOUTH,false);
            if(i%2==0)put(x,h,5,COPPER);
        }
        for(int i=5;i<=11;i++){
            int x=cx+side*i;
            if(i%3==0||i==7){
                post(x,h+1,9,1+wear(x,6)%3,i==7?HAY_BLOCK:OAK_WOOD);
                put(x,h+1,10,i==7?LOOM:SPRUCE_WOOD);
            }
            if(i<10)slab(x,h+1,8,SPRUCE_SLAB,false);
            int z=5+(i-5)/2;
            put(x,h,z,CRACKED_DEEPSLATE_BRICKS);
            if(i==7||i==10)put(x,h,z,COBBLED_DEEPSLATE_SLAB);
        }
        int x=cx-13*side;
        post(x,h+1,4,7,RIB);put(x,h+5,4,STRIPE);
        put(x,h+8,4,REDSTONE_LAMP);put(x,h+8,5,REDSTONE_TORCH);
        for(int u=1;u<=4;u++)put(x+u*side,h+7,4,u==3?WHITE_CONCRETE:RED_CONCRETE);
        put(x,h+9,4,DAYLIGHT_DETECTOR);
        put(x,h+7,5,COPPER);
    }
    private void clock(int cx,int h,int z,int side){
        int y=h+17;
        for(int u=-6;u<=0;u++){
            int x=cx+side*u;
            if(u==-6||u==0)post(x,h+10,z-2,13,RIB);
            for(int v=-6;v<=6;v++){
                double radius=hypot(u,v);
                if(radius>6.45||u==0&&(v==-5||v==-1||v==4))continue;
                Block b=radius>5.45?PATINA:radius>4.75?COPPER:
                        ((v==0||u==0||abs(v)==abs(u))&&radius>3.5)?BLACKSTONE:
                        (u==0||v==u*side&&radius<4)?DEEPSLATE_TILES:SMOOTH_SANDSTONE;
                put(x,y+v,z,b);
                if(radius>5.5&&v%3==0)put(x,y+v,z+1,SHROOMLIGHT);
            }
            put(x,y-7,z-1,COPPER);
        }
        for(int i=0;i<3;i++){
            int x=cx+side*(i+1);
            put(x,y-7,z-1,i==2?WAXED_COPPER_BLOCK:COPPER);
            post(x,y-10-i,z-1,3+i,CHAIN);
        }
        put(cx,y,z+1,SEA_LANTERN);
    }
    private void locomotive(){
        int h=-7;
        for(int x=29;x<=43;x++)for(int z=-1;z<=1;z++){
            put(x,h+2,z,z==0?RIB:RED_NETHER_BRICKS);
            if(x<39){
                post(x,h+3,z,z==0?3:2,x%4==0?COPPER:BLACKSTONE);
                if(z!=0&&x%3==0)put(x,h+1,z,CHISELED_DEEPSLATE);
            }else{
                if(z!=0&&x!=41)post(x,h+3,z,4,DARK_OAK_LOG);
                put(x,h+7,z,ROOF);
            }
        }
        post(31,h+6,0,3,CHISELED_POLISHED_BLACKSTONE);put(31,h+9,0,COPPER);
        put(28,h+3,0,SHROOMLIGHT);put(28,h+4,0,IRON_BARS);
        put(40,h+3,0,BLAST_FURNACE);barrel(42,h+3,0,"port_gear");
        for(int s:BOTH){
            for(int x=30;x<=40;x+=3)put(x,h+2,2*s,SMOOTH_STONE);
            for(int x=29;x<=42;x++)put(x,h+3,2*s,WAXED_WEATHERED_CUT_COPPER_SLAB);
        }
    }
    private void freight(){
        // The end of this wagon is pitched up above the severed rails.
        for(int x=-29;x<=-21;x++){
            int y=x<-25?1:x+26;
            for(int z=-1;z<=1;z++){
                put(x,y,z-3,SPRUCE_PLANKS);
                if(z!=0)post(x,y+1,z-3,2,x%3==0?TIMBER:RED_TERRACOTTA);
            }
            if(x%2==0)put(x,y+1,-3,COAL_ORE);
        }
        barrel(-27,2,-3,"port_freight");
    }
    private void gantry(){
        // Two battered A frames and a counterweighted boom over the open cargo shaft.
        for(int side:BOTH)for(int z:new int[]{-9,8}){
            for(int y=1;y<=17;y++){
                int x=side*(9-y/5);
                fill(x-1,y,z,3,1,2,y%5==1?COPPER:RIB);
                put(x,y,z+(z<0?-1:2),y%5==1?SHROOMLIGHT:STRIPE);
            }
            fill(-7,16,z,15,2,2,BRICK);
            for(int x=-7;x<=7;x++)put(x,16,z+(z<0?-1:2),x%3==0?BLACK_CONCRETE:STRIPE);
        }
        for(int z=-14;z<=24;z++){
            for(int x:new int[]{-2,2}){
                put(x,17,z,COPPER);put(x,21,z,PATINA);
                for(int h=1;h<=3;h++)if(z%4==0||Math.floorMod(z,4)==h)
                    put(x,17+h,z,z%4==0?RIB:STRIPE);
            }
            if(z%4==0)fill(-2,17,z,5,1,1,RIB);
            put(0,21,z,z%8==0?SEA_LANTERN:WAXED_WEATHERED_CUT_COPPER);
            if(z%4==0)fill(-2,21,z,5,1,1,PATINA);
        }
        fill(-2,13,-14,5,4,4,DEEPSLATE_TILES);
        for(int x=-2;x<=2;x+=2)post(x,13,-15,4,COPPER);
        fill(-3,18,-3,7,5,5,DARK_OAK_PLANKS);
        for(int y=19;y<=20;y++){
            fill(-3,y,1,7,1,1,CYAN_STAINED_GLASS);
            fill(-2,y,-3,5,1,1,CYAN_STAINED_GLASS);
        }
        fill(-4,23,-4,9,1,7,ROOF);fill(-2,19,-2,5,3,3,AIR);
        for(int side:BOTH)fill(3*side,19,-2,1,2,3,CYAN_STAINED_GLASS);
        put(0,21,0,SHROOMLIGHT);barrel(1,19,-1,"port_gear");
        ladder(-2,8,18,-1);
        // The catwalk ends one block short of the drop shaft. A powered lever feeds the
        // extended piston through a full cube. Retraction removes the vanilla anvil's support.
        fill(-7,7,-7,6,1,7,PATINA);fill(-1,7,-3,4,1,3,SPRUCE_PLANKS);
        for(int z=-7;z<=-1;z++)put(-7,8,z,IRON_BARS);
        ladder(-5,1,7,-3);
        put(-2,7,-5,STRIPE);
        put(-2,8,-5,LEVER.defaultBlockState().setValue(LeverBlock.FACE,AttachFace.FLOOR)
                .setValue(LeverBlock.FACING,EAST).setValue(LeverBlock.POWERED,true));
        put(-1,7,-5,PISTON.defaultBlockState().setValue(PistonBaseBlock.FACING,EAST).setValue(PistonBaseBlock.EXTENDED,true));
        put(0,7,-5,PISTON_HEAD.defaultBlockState().setValue(PistonHeadBlock.FACING,EAST));
        put(0,8,-5,ANVIL.defaultBlockState());
        for(int x:new int[]{-1,1})post(x,9,-5,8,CHAIN);
        fill(-1,9,-5,3,1,1,COPPER);
        for(int x=-2;x<=2;x++)for(int z=-7;z<=-3;z++){
            if(abs(x)==2)post(x,1,z,4,AIR);
            put(x,0,z,max(abs(x),abs(z+5))==2?((x+z)%2==0?STRIPE:BLACK_CONCRETE):POLISHED_BASALT);
        }
        post(0,2,-5,5,AIR);
        put(0,1,-5,ResonancePress.BLOCK.get());
        put(-6,1,-6,ANVIL);
        barrel(-6,1,-5,"port_records");
        put(6,1,-5,SMITHING_TABLE);barrel(6,1,-6,"port_gear");
        for(int x:new int[]{-4,4}){post(x,13,-7,4,CHAIN);hanging(x,12,-7);}
    }

    private void gondola(){
        // Leave a complete air pocket even when the natural fissure bends through the hold.
        fill(-5,-14,14,11,14,11,AIR);
        for(int x=-4;x<=4;x++)for(int z=15;z<=23;z++){
            level(x,-14,z);
            put(x,-13,z,WOOD);put(x,-6,z,ROOF);
            if(abs(x)==4||z==15||z==23){
                post(x,-12,z,6,RED_TERRACOTTA);
                if((x+z)%3!=0)post(x,-10,z,2,ORANGE_STAINED_GLASS);
                put(x,-7,z,TIMBER);
                put(x,-14,z,RIB);
            }
        }
        for(int s:BOTH)for(int z:new int[]{15,23}){
            int x=s*4;
            post(x,-13,z,8,TIMBER);post(x,-5,z,22,CHAIN);
            fill(-4,17,z,9,1,1,RIB);put(x,17,z,COPPER);
            put(x,-5,z,STRIPE);put(x,-14,z,SHROOMLIGHT);
        }
        for(int s:BOTH){
            for(int i=-3;i<=3;i++){
                put(i,-11,19+4*s,i%2==0?COPPER:RIB);
                put(4*s,-11,19+i,i%2==0?COPPER:RIB);
                put(i,-6,19+4*s,ROOF_TRIM);put(4*s,-6,19+i,ROOF_TRIM);
                if(i!=0)put(i,-6,19,ORANGE_STAINED_GLASS);
            }
            fill(-4,-14,19+s*3,9,1,1,RIB);
            post(s*2,-12,23,5,TIMBER);
        }
        for(int z=11;z<=19;z++){
            fill(-2,0,z,5,1,1,SPRUCE_PLANKS);
            post(-2,1,z,1,DARK_OAK_FENCE);
            if(z!=15&&z!=18)put(2,1,z,IRON_BARS);
        }
        ladder(0,-12,0,18);
        chest(-2,-12,21,"port_gear",NORTH);
        barrel(2,-12,21,"port_provisions");barrel(-3,-12,17,"port_freight");
        fill(2,-12,16,2,2,2,HAY_BLOCK);
        post(0,-7,21,1,SHROOMLIGHT);
        hanging(-2,-7,18);hanging(2,-7,19);
        post(0,-12,23,3,AIR);
        fill(-1,-13,24,3,1,2,SPRUCE_SLAB);
        for(int s:BOTH)post(s*2,-19,23,6,CHAIN);
    }

    private void hall(int h){
        // Missing roof bays reveal the paired riveting hammers and the trial bell.
        for(int z=-49;z<=-28;z++){
            int k=z+49;
            for(int s:BOTH){
                int x=s*11;
                if(k%5==0){
                    fill(x-1,h+1,z,3,13,1,RIB);
                    for(int y=2;y<=12;y+=4){
                        put(x-s*2,h+y,z,COPPER);put(x+s*2,h+y,z,STRIPE);
                    }
                    for(int i=1;i<=9;i++){
                        int roof=h+12+(i+1)/2;
                        if(s>0&&k==15&&i>=4)break;
                        put(x-s*i,roof,z,BRICK);
                        put(x-s*i,roof-1,z,ROOF_TRIM);
                    }
                    fill(-2,h+17,z,5,1,1,ROOF_TRIM);
                }else{
                    int wall=k>12&&s>0?1+wear(x,z)%6:11;
                    post(x,h+1,z,wall,BRICKS);
                    if(wall>8)post(x,h+4,z,5,LIGHT_BLUE_STAINED_GLASS);
                }
                for(int i=0;i<=11;i++){
                    if(k%5!=0&&(k>11&&s>0||k<7&&i>4&&s<0||wear(i,z)<2))continue;
                    int y=h+13+(i+1)/2;
                    put(x-s*i,y,z,i>9?TINTED_GLASS:(k%5==0||i==0?ROOF_TRIM:ROOF));
                }
            }
        }
        for(int x=-10;x<=10;x++){
            post(x,h+1,-49,abs(x)>4?11:14,BRICKS);
            if(abs(x)%4!=0)post(x,h+4,-49,5,ORANGE_STAINED_GLASS);
            if(abs(x)>5)post(x,h+1,-28,9,BRICK);
            put(x,h+10,-28,x%3==0?STRIPE:COPPER);
            if(abs(x)<4)fill(x,h,-48,1,1,19,POLISHED_ANDESITE);
        }
        for(int s:BOTH){
            int x=s*6;
            for(int z=-44;z<=-34;z+=5){
                fill(x-1,h+1,z-1,3,2,3,BRICK);
                post(x,h+3,z,5,CHISELED_POLISHED_BLACKSTONE);
                fill(x-1,h+8,z-1,3,2,3,COPPER);
                put(x-s,h+5,z,SHROOMLIGHT);
                post(x,h+10,z,4,CHAIN);
            }
            put(s*9,h+1,-32,BLAST_FURNACE);
            barrel(s*9,h+1,-33,"port_gear");
            post(s*8,h+9,-39,4,CHAIN);hanging(s*8,h+8,-39);
        }
        // Broken hammer arm across the far axle, with a service crawlspace under it.
        fill(-7,h+3,-46,9,2,2,TIMBER);
        fill(0,h+1,-47,5,5,4,RIB);
        for(int x:new int[]{0,4})fill(x,h+1,-47,1,5,4,COPPER);
        fill(0,h+1,-46,5,2,2,AIR);
        barrel(2,h+1,-46,"port_vault");
        post(0,h+1,-33,1,POLISHED_ANDESITE);
        put(0,h+2,-33,BELL.defaultBlockState());
        for(int x:new int[]{-13,13}){
            int tall=x<0?23:15;
            fill(x-1,h+1,-48,3,tall,3,BRICKS);
            for(int y=4;y<tall;y+=6)fill(x-1,h+y,-48,3,1,3,BRICK);
            fill(x-1,h+tall,-48,3,1,3,RIB);
            post(x,h+2,-47,tall,AIR);
            put(x,h+2,-47,CAMPFIRE);
        }
    }

    private void mine(int h){
        // Pass outside the lower ticket hall, then turn onto the mine apron.
        for(int x=24;x<=32;x++)for(int z=-31;z<=-29;z++){
            level(x,h,z);
            post(x,h+1,z,4,AIR);
            put(x,h,z,z==-31?RIB:SPRUCE_PLANKS);
            if(z==-31)put(x,h+1,z,SPRUCE_FENCE);
            if(x%4==0)put(x,h-1,z,TIMBER);
        }
        // A cutaway adit with timber sets. Its mouth can also be reached from the broken underside.
        for(int x=33;x<=43;x++)for(int z=-47;z<=-32;z++){
            level(x,h,z);put(x,h,z,x==33||x==43?RIB:COBBLED_DEEPSLATE);
            if(x>=36&&x<=40&&z>=-41&&z<=-36)put(x,h,z,AIR);
        }
        fill(35,h-12,-47,7,6,22,TUFF);
        fill(36,h-11,-47,5,4,22,AIR);
        fill(36,h-11,-41,5,12,6,AIR);
        for(int z=-46;z<=-26;z++){
            if(z%4==0){
                for(int x:new int[]{36,40})post(x,h-11,z,4,DARK_OAK_LOG);
                if(z<-41||z>-36)fill(36,h-7,z,5,1,1,DARK_OAK_LOG);
            }
            if(z<-41||z>-36)put(38,h-11,z,RAIL);
            if(z%5==0){put(39,h-7,z,TIMBER);hanging(39,h-8,z);}
            if(wear(35,z)<4)put(35,h-10,z,IslandMaterials.DEEP.get());
        }
        for(int x:new int[]{34,42}){
            post(x,h+1,-39,11,TIMBER);post(x,h+1,-42,11,RIB);
            post(x,h+8,-40,3,COPPER);
            barrel(x,h+1,-34,"port_freight");
        }
        fill(33,h+11,-42,11,1,4,ROOF);
        post(38,h+3,-39,8,CHAIN);
        fill(37,h+2,-40,3,1,3,COPPER);
        ladder(37,h-11,h,-36);
        chest(39,h-11,-44,"port_vault",SOUTH);
        put(39,h-11,-42,BLAST_FURNACE);
        fill(44,h+1,-44,3,3,5,COAL_ORE);
        for(int z=-44;z<=-40;z++)put(44,h+2,z,IslandMaterials.ORE.get());
        lamp(32,h+1,-34);
    }

    private void stores(int h){
        for(int x=-50;x<=-26;x++)for(int z=30;z<=47;z++){
            boolean frame=(x+50)%6==0;
            boolean wall=z==30||z==47||x==-50||x==-26;
            put(x,h,z,WOOD);
            if(wall){
                int height=x<-42&&z>40?1+wear(x,z)%8:9;
                post(x,h+1,z,height,(frame||z%5==0)?TIMBER:RED_TERRACOTTA);
                if(!frame&&height>7&&z%5!=0)post(x,h+3,z,3,IRON_BARS);
                if(abs(x+38)<3&&z==30||x==-26&&abs(z-38)<3)post(x,h+1,z,5,AIR);
            }
            if(z<=44&&z>=33&&x>=-45&&x<=-31){
                if(z==34||z==38||z==42)put(x,h+1,z,RAIL.defaultBlockState().setValue(RailBlock.SHAPE,RailShape.EAST_WEST));
                if(x<-40&&z>=39)fill(x,h+1,z,1,1+wear(x,z)%3,1,HAY_BLOCK);
            }
            if(z>=34&&z<=45&&x>=-34&&x<=-27)put(x,h+6,z,DARK_OAK_PLANKS);
            if(x<-41&&z>36||wear(x,z)<2&&!frame)continue;
            int y=h+10+min(z-30,47-z)/2;
            put(x,y,z,frame?RIB:(z==30||z==47||z==38||z==39?ROOF_TRIM:ROOF));
            if(frame)put(x,y-1,z,TIMBER);
        }
        for(int z=32;z<=44;z+=4){
            post(-34,h+1,z,5,TIMBER);
            post(-38,h+7,z,5,CHAIN);put(-38,h+12,z,ROOF_TRIM);hanging(-38,h+6,z);
            barrel(-28,h+1,z,z==32?"port_provisions":"port_freight");
        }
        ladder(-31,h+1,h+6,36);
        chest(-29,h+7,43,"port_records",WEST);
        barrel(-30,h+7,43,"port_provisions");
        put(-32,h+7,41,CRAFTING_TABLE);
        fill(-49,h+1,31,3,2,5,MELON);
        chest(-47,h+1,36,"port_provisions",SOUTH);
    }
    private void pier(int h){
        for(int x=-11;x<=10;x++){
            if(x%4==0){
                post(x,h+1,42,5,TIMBER);put(x,h+6,42,ROOF_TRIM);
                post(x,h-6,46,6,TIMBER);
            }
            for(int z=36;z<=41;z++)put(x,h,z,abs(z-38)==2?STRIPE:SPRUCE_PLANKS);
            put(x,h+1,38,RAIL.defaultBlockState().setValue(RailBlock.SHAPE,RailShape.EAST_WEST));
            if((x<-4||x>1)&&x%4!=0)put(x,h+6,42,ROOF);
        }
        for(int x:new int[]{-8,8}){
            fill(x-2,h+1,44,5,2,3,SPRUCE_PLANKS);
            fill(x-1,h+3,44,3,1,3,IRON_BARS);
            barrel(x,h+3,44,"port_freight");
            lamp(x,h+1,34);
        }
        for(int x=-23;x<-11;x++){
            if(x>=-19&&x<=-16)continue;
            for(int z=37;z<=39;z++)put(x,h,z,TIMBER);
            put(x,h+1,38,RAIL.defaultBlockState().setValue(RailBlock.SHAPE,RailShape.EAST_WEST));
            if(x%3==0)post(x,h-5,38,5,CHAIN);
        }
        fill(-4,h+1,43,7,1,4,SPRUCE_SLAB);
        barrel(0,h+1,42,"port_gear");
    }
}
