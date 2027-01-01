package com.example.examplemod.light;

import com.example.examplemod.qi.QiManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import java.util.function.Predicate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import static com.example.examplemod.light.Radiance.*;

import com.mojang.serialization.Codec;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import static net.minecraft.world.level.block.Blocks.*;

public final class Cathedral extends Structure {
    static final Codec<Cathedral> CODEC=simpleCodec(Cathedral::new);
    // Offsets relative to the lamp. Used for both construction and activation.
    static final int[][] CAGES={{-42,10,-10},{0,0,-29},{33,3,0},{6,-8,23}};
    static final int[][] CHESTS={{-45,10,-8,0},{-43,10,9,1},{-10,0,-29,1},{8,0,-29,2},
            {38,3,4,3},{-6,-8,23,0},{-7,0,29,2},{-33,0,7,0}};
    Cathedral(StructureSettings s){super(s);}
    public StructureType<?> type(){return SITE.get();}
    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("sevenstars","holy_cathedral");
    private static final int FLOOR = 43;

    private static BoundingBox bounds(BlockPos p) {
        return new BoundingBox(p.getX()-52,p.getY()-14,p.getZ()-36,p.getX()+52,p.getY()+65,p.getZ()+36);
    }

    // Probe the same random-spread cells as the generator, without requesting any neighboring chunks.
    public static boolean nearby(GenerationContext c, StructureSet set, int radius, Predicate<ChunkPos> conflict) {
        if (set == null || !(set.placement() instanceof RandomSpreadStructurePlacement spread)) return false;
        int step = spread.spacing(), x = c.chunkPos().x, z = c.chunkPos().z;
        for (int i = Math.floorDiv(x-radius,step); i <= Math.floorDiv(x+radius,step); i++) {
            for (int k = Math.floorDiv(z-radius,step); k <= Math.floorDiv(z+radius,step); k++) {
                ChunkPos pos = spread.getPotentialStructureChunk(c.seed(),i*step,k*step);
                if (Math.abs(pos.x-x) <= radius && Math.abs(pos.z-z) <= radius && conflict.test(pos)) return true;
            }
        }
        return false;
    }

    // Road sites yield to the hall, including outlying markers up to 87 blocks from the site.
    public static boolean reserved(GenerationContext c, BoundingBox piece) {
        var hall = c.registryAccess().registryOrThrow(Registries.STRUCTURE).get(ID);
        var set = c.registryAccess().registryOrThrow(Registries.STRUCTURE_SET).get(ID);
        return hall != null && nearby(c,set,10,chunk -> {
            var p = chunk.getMiddleBlockPosition(FLOOR);
            return bounds(p).inflatedBy(2).intersects(piece) && hall.biomes().contains(c.biomeSource().getNoiseBiome(
                    QuartPos.fromBlock(p.getX()), QuartPos.fromBlock(FLOOR), QuartPos.fromBlock(p.getZ()), c.randomState().sampler()));
        });
    }

    public static boolean overlaps(GenerationContext c, StructureSet set, int radius, BoundingBox hall) {
        return nearby(c,set,radius,chunk -> {
            for (var entry : set.structures()) {
                Structure other = entry.structure().value();
                if (other instanceof Cathedral) continue;
                // Use a private random stream. Never advance the candidate hall's generation random.
                var probe = new GenerationContext(c.registryAccess(),c.chunkGenerator(),c.biomeSource(),c.randomState(),
                        c.structureTemplateManager(),c.seed(),chunk,c.heightAccessor(),other.biomes()::contains);
                var point = other.findValidGenerationPoint(probe);
                if (point.isPresent() && point.get().getPiecesBuilder().findCollisionPiece(hall) != null) return true;
            }
            return false;
        });
    }

    protected Optional<GenerationStub> findGenerationPoint(GenerationContext c){
        var pos=c.chunkPos().getMiddleBlockPosition(FLOOR);
        if (!c.validBiome().test(c.biomeSource().getNoiseBiome(QuartPos.fromBlock(pos.getX()), QuartPos.fromBlock(FLOOR),
                QuartPos.fromBlock(pos.getZ()), c.randomState().sampler()))) return Optional.empty();
        var sets = c.registryAccess().registryOrThrow(Registries.STRUCTURE_SET);
        var hall = bounds(pos).inflatedBy(2);
        if (overlaps(c, sets.get(BuiltinStructureSets.NETHER_COMPLEXES), 13, hall)
                || overlaps(c, sets.get(BuiltinStructureSets.RUINED_PORTALS), 6, hall.inflatedBy(12))
                || overlaps(c, sets.get(BuiltinStructureSets.NETHER_FOSSILS), 5, hall)) return Optional.empty();
        return Optional.of(new GenerationStub(pos,b->b.addPiece(new Hall(pos))));
    }
    static final class Hall extends StructurePiece{
        Hall(BlockPos p){super(PIECE.get(),0,Cathedral.bounds(p));}
        Hall(CompoundTag tag){super(PIECE.get(),tag);}
        protected void addAdditionalSaveData(StructurePieceSerializationContext c,CompoundTag tag){}
        public void postProcess(WorldGenLevel l, StructureManager m, ChunkGenerator gen, RandomSource r,BoundingBox clip,ChunkPos chunk,BlockPos pivot){
            BlockPos o=boundingBox.getCenter().atY(boundingBox.minY()+14);
            // Use a local writer, as different chunks of this piece may generate concurrently.
            for(int x=Math.max(-52,clip.minX()-o.getX());x<=Math.min(52,clip.maxX()-o.getX());x++)
                for(int z=Math.max(-36,clip.minZ()-o.getZ());z<=Math.min(36,clip.maxZ()-o.getZ());z++)
                    new Column(l,o,x,z).build();
            for(int i=0;i<CAGES.length;i++){
                var a=CAGES[i];var p=o.offset(a[0],a[1],a[2]);
                if(!clip.isInside(p))continue;
                l.setBlock(p,SPAWNER.defaultBlockState(),2);
                if(l.getBlockEntity(p) instanceof SpawnerBlockEntity sp)
                    configure(sp,p,o,i);
            }
            for(var a:CHESTS){
                var p=o.offset(a[0],a[1],a[2]);
                if(!clip.isInside(p))continue;
                l.setBlock(p,CHEST.defaultBlockState(),2);
                RandomizableContainerBlockEntity.setLootTable(l,r,p,ResourceLocation.fromNamespaceAndPath("sevenstars","chests/cathedral_"+a[3]));
            }
            if(clip.isInside(o))l.setBlock(o,ALTAR.get().defaultBlockState(),2);
        }
    }

    // A Level callback would request this same chunk from the generation worker.
    static void configure(SpawnerBlockEntity sp,BlockPos p,BlockPos center,int index){
        var tag=new CompoundTag();
        var entry=new CompoundTag();
        var entity=new CompoundTag();
        entity.putString("id",(index==0||index==3?MAGE:GUARD).getId().toString());
        entity.putLong("Hub",center.asLong());
        entity.putLong("Post",p.asLong());
        entity.putBoolean("PersistenceRequired",true);
        entry.put("entity",entity);
        tag.put("SpawnData",entry);
        tag.putShort("Delay",(short)40);
        tag.putShort("MinSpawnDelay",(short)280);
        tag.putShort("MaxSpawnDelay",(short)401);
        tag.putShort("SpawnCount",(short)1);
        tag.putShort("MaxNearbyEntities",(short)2);
        tag.putShort("RequiredPlayerRange",(short)16);
        tag.putShort("SpawnRange",(short)4);
        sp.getSpawner().load(null,p,tag);

    }
    record Column(WorldGenLevel level,BlockPos base,int x,int z){
        void set(int h,Block b){level.setBlock(base.offset(x,h,z),b.defaultBlockState(),2);}
        void fill(int a,int b,Block block){for(int i=a;i<=b;i++)set(i,block);}
        Block glass(int u,int v){
            double r=Math.hypot(u,v);
            if(r<1)return GLOWSTONE;
            if(Math.abs(r-4)<.5||Math.abs(r-7)<.5)return YELLOW_CONCRETE;
            double ray=Math.cos(8*Math.atan2(v,u));
            return WINDOWS.get(ray>.6?DyeColor.ORANGE:ray<-.55?DyeColor.LIGHT_BLUE:DyeColor.YELLOW).get();
        }
        void build(){
            int a=Math.abs(x),b=Math.abs(z),t=Math.max(Math.abs(x+42),Math.abs(b-10));
            boolean tower=t<=5, crossing=a<=22&&b<=22, choir=x>22&&Math.hypot(x-30,z)<=13;
            boolean aisle=x>=-47&&x<=30&&b<=13,trans=a<=13&&b<=32;
            Block stone=Radiance.STONE.get(),brick=Radiance.BRICKS.get(),rib=PILLAR.get(),gold=YELLOW_CONCRETE;
            // The quay meets the lava sea at y=32. Keep its access tunnel sealed from overhead springs.
            if(x>=43&&x<=52&&b<=6){
                fill(-14,-12,brick);set(-11,PLANKS.get());fill(-10,-4,AIR);
                if(b==6){fill(-10,-4,rib);if(x%3==0)set(-7,GLOWSTONE);}
                fill(-3,-2,brick);
                if(x>=49&&b<=2){fill(-14,-13,brick);fill(-12,-11,LAVA);}
                return;
            }
            if(!(tower||crossing||choir||aisle||trans)){
                if(x>=-52&&x<=-48&&b<=6){fill(-11,-2,brick);set(-1,stone);fill(0,12,AIR);}
                if((a==22&&b<=26||b==22&&a<=26)&&Math.min(a,b)%6==0){
                    fill(-12,4,brick);fill(5,18,rib);
                }
                if((a>=23&&a<=28&&b==18)||(b>=23&&b<=28&&a==18)){
                    int d=Math.max(a,b)-22;
                    if(d>=5)fill(-12,16,rib);
                    fill(19-d,21-d,brick);
                }
                return;
            }
            boolean sideWall=(a==22&&b>=13&&b<=22)||(b==22&&a>=13&&a<=22)
                    ||a==13&&b>22||b==32||x<-22&&b==13||x==-47
                    ||x>=23&&(x<=30?b==13:Math.hypot(x-30,z)>12);
            int roof=crossing?44-Math.max(a,b):trans?34-a:34-b;
            if(choir)roof=34-(int)Math.hypot(Math.max(0,x-30),z);
            if(tower)roof=(z<0?62-t*3:34+(x+z&3));
            fill(-13,-2,brick);
            fill(0,roof-1,AIR);
            double dist=Math.hypot(x,z);
            boolean circle=Math.abs(dist-16)<.5||Math.abs(dist-8)<.5;
            set(-1,circle?gold:a==b||a==0||b==0?CARVED.get():(a+b)%4==0?ASHLAR.get():stone);
            if(choir&&x>=25)fill(0,Math.min(2,x-25),ASHLAR.get());
            boolean ridge=crossing?a==b||a==0||b==0:trans?b%6==0:a%6==0;
            fill(roof,roof+1,ridge?gold:brick);
            if(ridge)fill(roof-2,roof-1,rib);
            if(sideWall||tower&&t==5){
                fill(0,roof-1,stone);
                int u=b==32?x:x==-47?z:b==22?x:a==22?z:((a==13?b:a)+4)%9-4;
                int center=b==32||x==-47?16:12;
                for(int y=4;y<Math.min(roof-1,26);y++)
                    if(Math.hypot(u,y-center)<(center==16?8:3.8)||Math.abs(u)<=2&&y<=center)
                        set(y,glass(u,y-center));
                if(x==-47&&b<=4)fill(0,9-b,AIR);
                if(b==32&&a<=2)fill(0,6-a,AIR);
                if(tower&&x==-37&&b>=8&&b<=11){fill(0,5,AIR);fill(10,14,AIR);}
                if(tower&&t==5&&x==-42)fill(19,27,WINDOWS.get(DyeColor.ORANGE).get());
            }
            if(tower){
                fill(9,9,PLANKS.get());
                if(x==-38&&b==10)for(int i=0;i<=10;i++)
                    level.setBlock(base.offset(x,i,z),LADDER.defaultBlockState().setValue(LadderBlock.FACING,Direction.EAST),2);
                if(x==-39&&b==10)fill(0,10,rib);
                if(x==-43&&b==12)set(10,BELL);
                if(x==-42&&b==8)fill(12,roof-1,CHAIN);
            }
            if((Math.abs(a-18)<=1&&Math.abs(b-9)<=1||Math.abs(a-9)<=1&&Math.abs(b-18)<=1)){
                fill(0,roof,rib);fill(0,1,brick);fill(18,19,gold);set(17,GLOWSTONE);
            }
            if(b>=25&&b<=29&&z<0&&a==11){fill(0,3,BOOKSHELF);set(4,PLANKS.get());}
            if(b>=24&&b<=29&&z>0&&a==10){fill(0,2,BOOKSHELF);set(3,GLOWSTONE);}
            if(a<=2&&b<=2){fill(roof,roof+4,glass(x,z));set(roof+5,brick);}
            if(x>=24&&x<=43&&z>=-3&&z<=-1){
                int floor=Math.max(-11,23-x);
                fill(-13,floor,brick);
                fill(floor+1,floor+5,AIR);
                if(x<=38&&x>=31&&z==-3&&x%3==0)set(floor+4,GLOWSTONE);
            }
            if(x<=-24&&x>=-35&&b>=3&&b<=8&&a%3==0)set(0,PLANKS.get());
            if(x<-22&&b>=10&&!tower)fill(9,9,PLANKS.get());
            // A stair in the southern transept opens onto the crypt and its second escape shaft.
            if(a<=10&&z>=17&&z<=30){
                fill(-8,-2,AIR);
                if(x%4==0&&z%5==0){set(-8,ASHLAR.get());set(-7,BUDDING.get());}
                if(a<=1&&z<=25){int step=z-17;fill(-9,-1-step,stone);fill(-step,0,AIR);}
                if(x==-9&&z>=20&&z<=26)set(-9,LAVA);
            }
        }
    }
}
