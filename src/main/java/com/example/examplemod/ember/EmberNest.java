package com.example.examplemod.ember;

import com.example.examplemod.light.Cathedral;
import com.mojang.serialization.Codec;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import static com.example.examplemod.ember.Embers.*;
import static net.minecraft.world.level.block.Blocks.*;

public final class EmberNest extends Structure {
    static final Codec<EmberNest> CODEC=simpleCodec(EmberNest::new);
    static final int FLOOR=52;
    static final ResourceLocation SITE_ID=id("blazing_dragon_nest");
    static final int[][] ROOMS={{0,45},{-54,0},{54,0},{0,-45}};
    static final int[][] GUARDS={{0,0,0,1},{1,1,4,4},{2,2,2,2,0},{3,4,4,4,0}};
    static BlockPos guardPosition(BlockPos room, Direction inward, int slot) {
        return room.relative(inward.getClockWise(),(slot-2)*2).relative(inward,slot%2==0?1:-1).above();
    }
    EmberNest(StructureSettings s){super(s);}
    public StructureType<?> type(){return SITE.get();}
    static BoundingBox bounds(BlockPos center){
        return new BoundingBox(center.getX()-72,center.getY()-22,center.getZ()-59,center.getX()+72,center.getY()+32,center.getZ()+59);
    }
    public static boolean reserved(GenerationContext c,BoundingBox box){
        var set=c.registryAccess().registryOrThrow(Registries.STRUCTURE_SET).get(SITE_ID);
        var nest=c.registryAccess().registryOrThrow(Registries.STRUCTURE).get(SITE_ID);
        return nest!=null && Cathedral.nearby(c,set,12,chunk->{
            var p=chunk.getMiddleBlockPosition(FLOOR);
            return bounds(p).inflatedBy(2).intersects(box)&&nest.biomes().contains(c.biomeSource().getNoiseBiome(
                    QuartPos.fromBlock(p.getX()),QuartPos.fromBlock(FLOOR),QuartPos.fromBlock(p.getZ()),c.randomState().sampler()));
        });
    }
    @Override protected Optional<GenerationStub> findGenerationPoint(GenerationContext c){
        var pos=c.chunkPos().getMiddleBlockPosition(FLOOR);
        if(!c.validBiome().test(c.biomeSource().getNoiseBiome(QuartPos.fromBlock(pos.getX()),13,
                QuartPos.fromBlock(pos.getZ()),c.randomState().sampler())))return Optional.empty();
        var box=bounds(pos).inflatedBy(3);
        if(Cathedral.reserved(c,box))return Optional.empty();
        var sets=c.registryAccess().registryOrThrow(Registries.STRUCTURE_SET);
        if(Cathedral.overlaps(c,sets.get(BuiltinStructureSets.NETHER_COMPLEXES),15,box)
                || Cathedral.overlaps(c,sets.get(BuiltinStructureSets.RUINED_PORTALS),8,box.inflatedBy(12))
                || Cathedral.overlaps(c,sets.get(BuiltinStructureSets.NETHER_FOSSILS),7,box))return Optional.empty();
        return Optional.of(new GenerationStub(pos,b->b.addPiece(new Roost(pos))));
    }
    public static final class Roost extends StructurePiece {
        public Roost(BlockPos pos){super(PIECE.get(),0,bounds(pos));}
        Roost(CompoundTag tag){super(PIECE.get(),tag);}
        protected void addAdditionalSaveData(StructurePieceSerializationContext ctx,CompoundTag tag){}
        @Override public void postProcess(WorldGenLevel l,StructureManager sm,ChunkGenerator gen,RandomSource r,
                BoundingBox clip,ChunkPos chunk,BlockPos pivot){
            var o=boundingBox.getCenter().atY(boundingBox.minY()+22);
            for(int x=Math.max(-72,clip.minX()-o.getX());x<=Math.min(72,clip.maxX()-o.getX());x++)
                for(int z=Math.max(-59,clip.minZ()-o.getZ());z<=Math.min(59,clip.maxZ()-o.getZ());z++)
                    column(l,o,x,z);
            if(clip.isInside(o))l.setBlock(o,ALTAR.get().defaultBlockState(),2);
            for(int side:new int[]{-1,1}){
                Direction inward=side<0?Direction.EAST:Direction.WEST;
                device(l,clip,o.offset(15*side,0,0),GRATE.get(),inward);
                device(l,clip,o.offset(41*side,2,0),VALVE.get(),inward);
            }
            var types=List.of(SENTINEL.get(),PLATE.get(),WHELP.get(),MAGUS.get(),NOVICE.get());
            for(int i=0;i<4;i++){
                var p=o.offset(ROOMS[i][0],0,ROOMS[i][1]);
                Direction in=i==0?Direction.NORTH:i==1?Direction.EAST:i==2?Direction.WEST:Direction.SOUTH;
                var right=in.getClockWise();
                device(l,clip,p.relative(in,7),HAMMER.get(),in);
                device(l,clip,p.relative(in,5).relative(right,-3).above(),MAW.get(),right);
                var cage=p.above().relative(in,-4);
                if(clip.isInside(cage)){
                    l.setBlock(cage,SPAWNER.defaultBlockState(),2);
                    if(l.getBlockEntity(cage) instanceof SpawnerBlockEntity sp){
                        var tag=new CompoundTag();var data=new CompoundTag();var entity=new CompoundTag();
                        entity.putString("id",List.of(SENTINEL,NOVICE,WHELP,NOVICE).get(i).getId().toString());
                        entity.putBoolean("PersistenceRequired",false);
                        data.put("entity",entity);tag.put("SpawnData",data);
                        tag.putShort("Delay",(short)160);tag.putShort("SpawnCount",(short)2);
                        tag.putShort("MinSpawnDelay",(short)400);tag.putShort("MaxSpawnDelay",(short)700);
                        tag.putShort("MaxNearbyEntities",(short)4);tag.putShort("RequiredPlayerRange",(short)12);
                        tag.putShort("SpawnRange",(short)4);sp.getSpawner().load(null,cage,tag);
                    }
                }
                for(int side:new int[]{-1,1}){
                    var chest=p.relative(right,7*side).relative(in,-3).above();
                    if(!clip.isInside(chest))continue;
                    l.setBlock(chest,CHEST.defaultBlockState().setValue(ChestBlock.FACING,in),2);
                    RandomizableContainerBlockEntity.setLootTable(l,r,chest,id("chests/dragon_nest_"+i));
                }
                for(int k=0;k<GUARDS[i].length;k++){
                    var at=guardPosition(p,in,k);
                    if(!clip.isInside(at))continue;
                    var mob=types.get(GUARDS[i][k]).create(l.getLevel());
                    if(mob==null)continue;
                    mob.moveTo(at.getX()+.5,at.getY(),at.getZ()+.5,in.toYRot(),0);
                    mob.setPersistenceRequired();l.addFreshEntity(mob);
                }
            }
        }
        private static void device(WorldGenLevel l, BoundingBox clip,BlockPos p,Block b,Direction face){
            if(!clip.isInside(p))return;
            if(b==VALVE.get())l.setBlock(p.below(),CHISELED_POLISHED_BLACKSTONE.defaultBlockState(),2);
            l.setBlock(p,b.defaultBlockState().setValue(NestTrap.FACE,face),2);
            if(b!=VALVE.get())l.scheduleTick(p,b,10);
        }
    }
    // Independent, deterministic columns avoid neighbor chunk reads and seam artifacts.
    static void column(WorldGenLevel l,BlockPos o,int x,int z){
        int ax=Math.abs(x),az=Math.abs(z);
        int hash=Math.floorMod((x*31337+z*1777)^(z*x*179),113);
        double r=Math.hypot(x,z),angle=Math.atan2(z,x);
        int wing=ax>az?(x>0?2:1):(z>0?0:3);
        int u=wing==1||wing==2?z:x,v=wing==1||wing==2?ax-54:az-45;
        double room=Math.hypot(u,v);
        boolean bridge=Math.min(ax,az)<=4 && (ax<=55&&az<=45);
        int size=wing==1||wing==2?16:13;
        boolean hall=r<=32.8+1.55*Math.sin(angle*12),nest=room<size+.75*Math.sin(u*.8);
        if(!hall&&!nest&&!bridge)return;
        var p=o.offset(x,0,z);
        int clearance=hall?30:nest?16:10;
        for(int y=1;y<=clearance;y++)l.setBlock(p.above(y),AIR.defaultBlockState(),2);
        // Cover exposed lava pockets above the fight without roofing over open caverns.
        var cap=p.above(clearance+1);
        if(l.getFluidState(cap).is(net.minecraft.tags.FluidTags.LAVA))
            l.setBlock(cap,CHAR.get().defaultBlockState(),2);
        boolean pier=hall&&r>28||nest&&room>size-3||bridge&&Math.max(ax,az)%9<3;
        int depth=pier?22:hall?(int)(4+12*(1-r/35)):3+hash%4;
        for(int y=1;y<=depth;y++)l.setBlock(p.below(y),(pier?BASALT:(hash+y)%9==0?CHAR.get():BLACKSTONE).defaultBlockState(),2);
        Block top=hash<6?COAL_BLOCK:hash<28?BASALT:hash<39?CHAR.get():BLACKSTONE;
        if(hall){
            if(r<6||Math.abs(r-10)<.55||Math.abs(r-20)<.6||Math.abs(r-28)<.7)top=POLISHED_BLACKSTONE_BRICKS;
            if(r<5.5&&((ax==az)||ax==0||az==0))top=GILDED_BLACKSTONE;
            if(r>7&&r<27&&Math.abs(Math.sin(angle*6))*r<.54)top=POLISHED_BASALT;
            if((int)r==23&&Math.min(ax,az)>6 && Math.abs(Math.cos(angle*6))<.8)top=MAGMA_BLOCK;
            if(r>29&&hash%3==0)top=ASH.get();
        }
        if(nest)top=wing==2&&hash%3!=0?ASH.get():room>size-3?BASALT:hash%3==0?CHAR.get():POLISHED_BLACKSTONE_BRICKS;
        if(bridge&&Math.min(ax,az)==4)top=GILDED_BLACKSTONE;
        l.setBlock(p,top.defaultBlockState(),2);
        if(hall && ax==az && ax==4)
            l.setBlock(p,CHISELED_POLISHED_BLACKSTONE.defaultBlockState(),2);
        if(hall && Math.min(ax,az)==3 && Math.max(ax,az)==25){
            for(int y=1;y<=12;y++)
                l.setBlock(p.above(y),(y==1?CHISELED_POLISHED_BLACKSTONE:y==12?GILDED_BLACKSTONE:CHAIN).defaultBlockState(),2);
        }
        if(hall && Math.max(ax,az)==25 && Math.min(ax,az)<=4){
            int height=12+(4-Math.min(ax,az))/2;
            for(int y=12;y<=height;y++)
                l.setBlock(p.above(y),(y==height?POLISHED_BASALT:y==12?GILDED_BLACKSTONE:BLACKSTONE).defaultBlockState(),2);
            if(Math.min(ax,az)==0){
                for(int y=9;y<12;y++)l.setBlock(p.above(y),CHAIN.defaultBlockState(),2);
                l.setBlock(p.above(8),SHROOMLIGHT.defaultBlockState(),2);
            }
        }
        if(hall&&r>=23&&Math.min(ax,az)>4){
            double sector=Math.rint(angle*8/Math.PI)*Math.PI/8;
            double across=Math.abs(Math.sin(angle-sector)*r);
            if(across<2){
                int peak=16+(int)(5*Math.abs(Math.sin(sector*3)));
                for(int y=1;y<=peak;y++){
                    double width=2.65-1.7*y/peak;
                    double rib=30+1.3*Math.sin(y*.25)-6*Math.pow((double)y/peak,4);
                    if(Math.abs(r-rib)<width && across<width)
                        l.setBlock(p.above(y),(y>=peak-1?MAGMA_BLOCK:across<.87?POLISHED_BASALT:BLACKSTONE).defaultBlockState(),2);
                }
            }
            if(r<26&&r>24&&Math.abs(Math.cos(angle*2))<.12)
                for(int y=1;y<=4+hash%3;y++)l.setBlock(p.above(y),BASALT.defaultBlockState(),2);
        }
        if(!hall&&bridge&&!nest&&Math.min(ax,az)==4){
            int high=Math.max(ax,az)%5==0?3:1;
            for(int y=1;y<=high;y++)l.setBlock(p.above(y),(high==y&&high==3?SHROOMLIGHT:POLISHED_BLACKSTONE_BRICKS).defaultBlockState(),2);
        }
        if(nest){
            int roof=(int)(7+(1-room/size)*6);
            boolean door=Math.abs(u)<=4;
            if(room>size-2&&!door||Math.abs(u)==9&&Math.abs(v)<=5&&v%5==0)
                for(int y=1;y<=roof;y++)if(y<3||y>5||Math.abs(u)%4<2)
                    l.setBlock(p.above(y),(y==3&&hash%4==0?SHROOMLIGHT:hash%2==0?POLISHED_BASALT:POLISHED_BLACKSTONE_BRICKS).defaultBlockState(),2);
            if(room>4)l.setBlock(p.above(roof),(hash%6==0?MAGMA_BLOCK:CHAR.get()).defaultBlockState(),2);
            if(room>size-1&&hash%3==0)l.setBlock(p.above(roof+1),BASALT.defaultBlockState(),2);
            // Keep the four central approaches open. Furnish each side of the roost differently.
            int side=Math.abs(u);
            if(side==6&&v>=5&&v<=7){
                if(wing==0){
                    l.setBlock(p.above(),(v==6?FLETCHING_TABLE:BARREL).defaultBlockState(),2);
                    if(v==7)l.setBlock(p.above(2),LANTERN.defaultBlockState(),2);
                }else if(wing==1){
                    l.setBlock(p.above(),(v==6?BLAST_FURNACE:POLISHED_BLACKSTONE_BRICKS).defaultBlockState(),2);
                    for(int y=2;y<roof;y++)l.setBlock(p.above(y),(v==6?BASALT:IRON_BARS).defaultBlockState(),2);
                }else if(wing==2){
                    l.setBlock(p.above(),(v==6?MAGMA_BLOCK:BONE_BLOCK).defaultBlockState(),2);
                    if(v==5)l.setBlock(p.above(2),BONE_BLOCK.defaultBlockState(),2);
                }else{
                    for(int y=1;y<=(v==6?3:2);y++)l.setBlock(p.above(y),BOOKSHELF.defaultBlockState(),2);
                    if(v==6)l.setBlock(p.above(4),SOUL_LANTERN.defaultBlockState(),2);
                }
            }
            // The 1.2-block-wide whelps occupy part of the adjacent column.
            if(side==(wing==2?6:5) && v>=-1 && v<=1){
                if(wing==2){
                    for(int y=1;y<=2+Math.abs(v);y++)l.setBlock(p.above(y),BONE_BLOCK.defaultBlockState(),2);
                }else if(wing==3)l.setBlock(p.above(),RED_NETHER_BRICK_SLAB.defaultBlockState(),2);
            }
            if(side==7 && v==-4){
                for(int y=5;y<roof;y++)l.setBlock(p.above(y),CHAIN.defaultBlockState(),2);
                l.setBlock(p.above(4),SHROOMLIGHT.defaultBlockState(),2);
            }
            if(Math.abs(u)==6&&v==3){
                Block prop=switch(wing){case 0->BARREL;case 1->SMITHING_TABLE;case 2->MAGMA_BLOCK;default->LECTERN;};
                l.setBlock(p.above(),prop.defaultBlockState(),2);
            }
            if(Math.abs(u)==5&&v==-6)l.setBlock(p.above(),(wing==1?ANVIL:wing==2?BONE_BLOCK:SHROOMLIGHT).defaultBlockState(),2);
        }
    }
}
