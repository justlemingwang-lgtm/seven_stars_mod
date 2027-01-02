package com.example.examplemod.disorder;

import com.example.examplemod.light.Radiance;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CaveVines;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import static com.example.examplemod.disorder.Archipelago.*;

final class IslandFlora {
    private static final Block[] FLOWERS={Blocks.POPPY,Blocks.CORNFLOWER,Blocks.DANDELION,Blocks.OXEYE_DAISY,
            Blocks.ALLIUM,Blocks.ORANGE_TULIP,Blocks.PINK_TULIP,Blocks.BLUE_ORCHID};

    static void grow(Archipelago map,ChunkAccess chunk,boolean structures) {
        var cp=chunk.getPos();
        var region=map.region(cp.getMiddleBlockX(),cp.getMiddleBlockZ());
        var town=structures&&region.kind()==Kind.CANYON?IslandSite.survey(region.islands().get(0)).orElse(null):null;
        var shrine=structures&&region.kind()==Kind.FIRE?WildSite.survey(region.islands().get(0)).orElse(null):null;
        var foundry=structures&&region.kind()==Kind.RAIN?WildSite.survey(region.islands().get(0)).orElse(null):null;
        var port=structures&&region.kind()==Kind.SHARDS?FracturedPort.survey(region.islands().get(0)).orElse(null):null;
        var p=new BlockPos.MutableBlockPos();
        for (int x=cp.getMinBlockX(); x<=cp.getMaxBlockX(); x++) {
            for (int z=cp.getMinBlockZ(); z<=cp.getMaxBlockZ(); z++) {
                Column c=region.column(x,z);
                if (c==null) {
                    for (Island island:region.islands()) {
                        if (island.kind==Kind.CANYON) ledges(chunk,island,x,z,p);
                    }
                    continue;
                }
                long h=hash(c.island().salt+19,x,z);
                boolean gorge=c.biome()==Kind.CANYON;
                int chance=gorge ? 26 : c.biome()==Kind.RAIN ? 28 : c.biome()==Kind.LIFE ? 6 : 0;
                if ((h&1023)<chance) {
                    int length=2+(int)(h>>>12 & 7);
                    for (int k=1;k<=length;k++) {
                        var vine=k==length ? Blocks.CAVE_VINES : Blocks.CAVE_VINES_PLANT;
                        boolean glow=(hash(h,k,0)&7)==0 || gorge && k==length;
                        chunk.setBlockState(p.set(x,c.bottom()-k,z),vine.defaultBlockState()
                                .setValue(CaveVines.BERRIES,glow),false);
                    }
                }
                if (c.wet()) {
                    if (c.biome()!=Kind.FIRE && (h&(c.biome()==Kind.WETLAND?15:63))==0)
                        chunk.setBlockState(p.set(x,c.water()+1,z),Blocks.LILY_PAD.defaultBlockState(),false);
                    continue;
                }
                var ground=chunk.getBlockState(p.set(x,c.top(),z));
                Block cover=cover(c,ground,(int)(h&255),h);
                if (cover!=null) chunk.setBlockState(p.set(x,c.top()+1,z),
                        cover==Disorder.FLAME.get()?Disorder.Everfire.floor(ground):cover.defaultBlockState(),false);
            }
        }
        // Recompute adjacent tree centres, but only write the part of a crown in this chunk.
        for (int a=Math.floorDiv(cp.getMinBlockX()-4,5);a<=Math.floorDiv(cp.getMaxBlockX()+4,5);a++)
            for (int b=Math.floorDiv(cp.getMinBlockZ()-4,5);b<=Math.floorDiv(cp.getMaxBlockZ()+4,5);b++) {
                long h=hash(region.islands().get(0).salt+13,a,b);
                int x=a*5+1+(int)((h>>>9)%3), z=b*5+1+(int)((h>>>12)%3);
                Column c=region.column(x,z);
                if (c==null) continue;
                if(port!=null&&port.reserved(x,z))continue;
                boolean gorge=c.biome()==Kind.CANYON;
                // Cull the whole tree by its root, also when reproducing its crown across a seam.
                if(c.biome()==Kind.WETLAND){
                    if(c.wet()&&(h&127)<(c.patch()<-.38?13:c.band()>.16?91:65))
                        FloatingGrove.wild(chunk,x,c.water()+1,z,h);
                    continue;
                }
                if (gorge && ((h>>>35)&127)<(c.patch()>.3?102:77) && (town==null||!town.inApproach(x,z)))
                    tree(chunk,x,z,c,hash(h,42,3),true);
                int density=switch(c.biome()) {
                    case LIFE -> c.band()>.12 ? 74 : c.band()>-.2 ? 16 : 4;
                    case FIRE -> c.band()>.24 ? 86 : 65;
                    case RAIN -> c.patch()>.3 ? 63 : 34;
                    case SHARDS -> c.band()>=-.12 ? 22 : 0;
                    case CANYON -> c.patch()>.4 ? 28 : 57;
                    case WASTE, VOID, WETLAND -> 0;
                };
                if (!c.wet() && (h&127)<density && (town==null||!town.atWell(x,z))
                        && (foundry==null||!FoundryPlan.clearForRoad(x-foundry.origin().getX(),z-foundry.origin().getZ()))
                        && (shrine==null||Math.hypot(x-shrine.origin().getX(),z-shrine.origin().getZ())>13)) tree(chunk,x,z,c,h,false);
            }
    }

    // Sample the nearest cliff instead of reading adjacent chunks during surface generation.
    // Reusing the anchor's coordinates keeps each projecting shelf connected to the wall.
    private static void ledges(ChunkAccess chunk,Island main,int x,int z,BlockPos.MutableBlockPos p) {
        if (Math.abs(x-main.x)>main.radius+4 || Math.abs(z-main.z)>main.radius+4) return;
        for (int reach=1;reach<=4;reach++) {
            for (var dir:net.minecraft.core.Direction.Plane.HORIZONTAL) {
                int ax=x+dir.getStepX()*reach, az=z+dir.getStepZ()*reach;
                Column wall=main.sample(ax,az);
                if (wall==null) continue;
                for (int i=0;i<3;i++) {
                    long salt=main.salt+93L*i;
                    double spread=noise(salt,ax,az,13);
                    if (reach>2+3.8*spread) continue;
                    int y=wall.top()-7-i*16+(int)(4*noise(salt+5,ax,az,17));
                    if (y<wall.bottom()+4) continue;
                    long h=hash(salt,x,z);
                    int depth=5-reach;
                    for(int j=0;j<depth;j++) {
                        Block rock=j==0 || j==depth-1?Blocks.MOSS_BLOCK:Blocks.ROOTED_DIRT;
                        chunk.setBlockState(p.set(x,y-j,z),rock.defaultBlockState(),false);
                    }
                    Block shrub=switch((int)(h&7)) {
                        case 0,1,2 -> Blocks.FLOWERING_AZALEA;
                        case 3 -> Blocks.AZALEA;
                        case 4 -> Blocks.PINK_TULIP;
                        case 5 -> Blocks.FERN;
                        default -> Blocks.MOSS_CARPET;
                    };
                    chunk.setBlockState(p.set(x,y+1,z),shrub.defaultBlockState(),false);
                    if ((h&48)==0) {
                        int length=2+(int)((h>>>10)%6);
                        for(int j=1;j<=length;j++) {
                            Block vine=j==length?Blocks.CAVE_VINES:Blocks.CAVE_VINES_PLANT;
                            chunk.setBlockState(p.set(x,y-depth-j+1,z),
                                    vine.defaultBlockState().setValue(CaveVines.BERRIES,j==length || j==2),false);
                        }
                    } else if ((h&48)==32) {
                        Block root=(h&512)==0?Blocks.HANGING_ROOTS:Blocks.SPORE_BLOSSOM;
                        chunk.setBlockState(p.set(x,y-depth,z),root.defaultBlockState(),false);
                    }
                }
                return;
            }
        }
    }

    private static Block cover(Column c,BlockState ground,int roll,long h) {
        boolean soil=ground.is(Blocks.MOSS_BLOCK) || ground.is(Blocks.GRASS_BLOCK);
        int flower=Math.min(FLOWERS.length-1,(int)((c.band()+1)*.5*FLOWERS.length));
        return switch(c.biome()) {
            case VOID -> null;
            case WETLAND -> !soil||roll>86?null:roll<8?Blocks.BLUE_ORCHID:roll<49?Blocks.FERN:Blocks.GRASS;
            case FIRE -> {
                if (!ground.is(Blocks.CRIMSON_NYLIUM) && !ground.is(Blocks.WARPED_NYLIUM)) yield null;
                if (roll<32) yield Disorder.FLAME.get();
                if (roll<45) yield c.warped()?Blocks.WARPED_FUNGUS:Blocks.CRIMSON_FUNGUS;
                if (roll<79) yield c.warped()?Blocks.WARPED_ROOTS:Blocks.CRIMSON_ROOTS;
                yield roll<90 && c.warped()?Blocks.NETHER_SPROUTS:null;
            }
            case LIFE -> {
                if (!soil || roll>103) yield null;
                if (roll<58 && c.patch()>.14) yield FLOWERS[flower];
                yield roll<14 && c.band()>.3 ? Blocks.FERN : Blocks.GRASS;
            }
            case RAIN -> roll<38 ? Blocks.FERN : roll<66 ? Blocks.GRASS :
                    roll<75 ? Blocks.BLUE_ORCHID : roll<81 ? Blocks.FLOWERING_AZALEA : null;
            case SHARDS -> soil && roll<40 ? Blocks.GRASS : null;
            case WASTE -> roll<3 ? Blocks.DEAD_BUSH : null;
            case CANYON -> {
                if (!soil || roll>=102) yield null;
                if (roll<10) yield c.patch()>.1 ? Blocks.FLOWERING_AZALEA : Blocks.AZALEA;
                if (roll<45) yield (h&1024)==0 ? FLOWERS[flower] : FLOWERS[(flower+3)%FLOWERS.length];
                yield c.patch()>0 ? Blocks.GRASS : Blocks.FERN;
            }
        };
    }

    private enum Tree { OAK, BIRCH, CHERRY, GOLD, BLOOM, SPRUCE, WARPED, CRIMSON }

    private static Tree species(Column c,long h,boolean down) {
        if (!down && c.biome()==Kind.FIRE) return c.warped()?Tree.WARPED:Tree.CRIMSON;
        if (down || c.biome()==Kind.CANYON) {
            // Group by hillside, breaking up the colour at the margins of each grove.
            double mix=c.patch()+(((h>>>16)&255)-128)*.003;
            if (mix<-.48) return Tree.SPRUCE;
            if (mix<-.12) return Tree.BLOOM;
            if (mix<.23) return Tree.CHERRY;
            if (mix<.62) return Tree.GOLD;
            return Tree.BIRCH;
        }
        if (c.biome()==Kind.RAIN && c.patch()>.22) return Tree.BLOOM;
        if (c.biome()==Kind.LIFE && c.patch()>.5) return Tree.CHERRY;
        return (h&256)==0?Tree.BIRCH:Tree.OAK;
    }

    private static void tree(ChunkAccess chunk,int x,int z,Column c,long h,boolean down) {
        if(!down&&c.biome()!=Kind.FIRE&&((h>>>26)&7)==0){
            IslandMaterials.growWild(chunk,x,c.top()+1,z,h);
            return;
        }
        Tree type=species(c,h,down);
        boolean fungus=type==Tree.CRIMSON || type==Tree.WARPED;
        int base=down?c.bottom():c.top(), sign=down?-1:1;
        int height=(fungus?8:down?8:type==Tree.SPRUCE?7:5)+(int)(h>>>20&3);
        Block trunk=switch(type) {
            case GOLD -> Radiance.LOG.get();
            case CHERRY -> Blocks.CHERRY_LOG;
            case BIRCH -> Blocks.BIRCH_LOG;
            case SPRUCE -> Blocks.SPRUCE_LOG;
            case WARPED -> Blocks.WARPED_STEM;
            case CRIMSON -> Blocks.CRIMSON_STEM;
            default -> Blocks.OAK_LOG;
        };
        Block leaves=switch(type) {
            case GOLD -> Radiance.LEAVES.get();
            case CHERRY -> Blocks.CHERRY_LEAVES;
            case BLOOM -> Blocks.FLOWERING_AZALEA_LEAVES;
            case BIRCH -> Blocks.BIRCH_LEAVES;
            case SPRUCE -> Blocks.SPRUCE_LEAVES;
            case WARPED -> Blocks.WARPED_WART_BLOCK;
            case CRIMSON -> Blocks.NETHER_WART_BLOCK;
            default -> Blocks.OAK_LEAVES;
        };
        var p=new BlockPos.MutableBlockPos();
        var cp=chunk.getPos();
        for (int dx=-4;dx<=4;dx++) for (int dz=-4;dz<=4;dz++) {
            if (((x+dx)>>4)!=cp.x || ((z+dz)>>4)!=cp.z) continue;
            boolean middle=dx==0 && dz==0;
            if (middle) {
                for (int i=1;i<=height;i++)
                    chunk.setBlockState(p.set(x,base+sign*i,z),trunk.defaultBlockState(),false);
            }
            long branch=hash(h,dx,dz);
            int d2=dx*dx+dz*dz;
            for (int i=-4;i<=2;i++) {
                if (middle && i<=0) continue;
                int radius=switch(type) {
                    case SPRUCE -> i<0 ? (i%2==0?3:2) : i==0?2:1;
                    case CHERRY -> i< -1?0:i==2?2:i==1?3:4;
                    case WARPED, CRIMSON -> i< -1?0:i==2?2:3;
                    case GOLD -> i< -3?0:i< -1?2:i==2?1:3;
                    default -> i< -2?0:i==2?1:i>=1 || i==-2?2:3;
                };
                if (radius==0 || d2>radius*radius+((branch>>>25)&1)) continue;
                if (fungus && i<1 && d2<5 || type==Tree.SPRUCE && i==2 && !middle) continue;
                p.set(x+dx,base+sign*(height+i),z+dz);
                if (!chunk.getBlockState(p).isAir()) continue;
                BlockState state=leaves.defaultBlockState();
                if (fungus) {
                    if (i<=0 && (branch&7)==0) state=Blocks.SHROOMLIGHT.defaultBlockState();
                } else {
                    int dist=Math.abs(dx)+Math.abs(dz)+Math.max(0,i);
                    state=state.setValue(LeavesBlock.DISTANCE,Math.min(6,dist));
                }
                chunk.setBlockState(p,state,false);
            }
        }
    }
}
