package com.example.examplemod.disorder;

import com.example.examplemod.registry.ModStructures;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.mojang.serialization.Codec;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraftforge.registries.RegistryObject;
import static com.example.examplemod.disorder.Archipelago.*;

/** One surveyed site per suitable main island. All parts share the same height datum. */
public final class IslandSite extends Structure {
    private static final Codec<IslandSite> CAMP_CODEC=simpleCodec(s->new IslandSite(s,false));
    private static final Codec<IslandSite> TOWN_CODEC=simpleCodec(s->new IslandSite(s,true));
    private static final RegistryObject<StructureType<IslandSite>> CAMP=ModStructures.STRUCTURES.register("collapsed_barracks",()->()->CAMP_CODEC);
    private static final RegistryObject<StructureType<IslandSite>> TOWN=ModStructures.STRUCTURES.register("inverted_village",()->()->TOWN_CODEC);
    private static final RegistryObject<StructurePieceType> PIECE=ModStructures.PIECES.register("island_site",()->(StructurePieceType.ContextlessType)Piece::new);
    private static final Cache<Island,Optional<Site>> SURVEYS=CacheBuilder.newBuilder().maximumSize(256).build();
    private final boolean village;

    static void register() { /* Load before structure registries freeze. */ }
    private IslandSite(StructureSettings settings,boolean village){super(settings);this.village=village;}
    @Override public StructureType<?> type(){return village?TOWN.get():CAMP.get();}

    public record Site(BlockPos origin,Rotation rotation,boolean village) {
        // Both packs of structure placements have a three-chunk grid, with no random offset.
        private static int grid(int pos){return Math.floorDiv(pos-8+24,48)*3;}
        public ChunkPos start(){
            var entry=village?at(HangingVillage.SHAFT,0,16):origin;
            return new ChunkPos(grid(entry.getX()),grid(entry.getZ()));
        }
        public BlockPos at(int x,int y,int z){return origin.offset(new BlockPos(x,village?-y:y,z).rotate(rotation));}
        private Rotation inverse(){return Rotation.values()[(4-rotation.ordinal())%4];}
        private BlockPos local(int x,int z){return new BlockPos(x-origin.getX(),0,z-origin.getZ()).rotate(inverse());}
        boolean inApproach(int x,int z){
            var p=local(x,z);
            return p.getZ()>=-19 && p.getZ()<64 && Math.abs(p.getX())<43-Math.max(0,p.getZ()-23)/3;
        }
        boolean atWell(int x,int z){
            var p=local(x,z);
            return Math.abs(p.getX()-HangingVillage.SHAFT)<=6&&Math.abs(p.getZ()-16)<=6;
        }
        BoundingBox bounds(){
            return village?BoundingBox.fromCorners(at(-56,-116,-32),at(56,42,41)):
                    BoundingBox.fromCorners(at(-48,-36,-30),at(48,36,30));
        }
    }

    public static Optional<Site> survey(Island island){
        if(island.kind!=Kind.WASTE&&island.kind!=Kind.CANYON||island.radius<150)return Optional.empty();
        return SURVEYS.asMap().computeIfAbsent(island,IslandSite::choose);
    }
    static boolean reserved(Island island,int x,int z){
        if(island.kind==Kind.SHARDS)return FracturedPort.survey(island).filter(s->s.reserved(x,z)).isPresent();
        if(WildSite.reserved(island,x,z))return true;
        return survey(island).filter(site->Math.abs(site.origin.getX()-x)<=66&&Math.abs(site.origin.getZ()-z)<=66).isPresent();
    }
    private static Optional<Site> choose(Island island){
        double ux=island.uphillX(),uz=island.uphillZ();
        Rotation rot=Math.abs(ux)>Math.abs(uz)?(ux<0?Rotation.NONE:Rotation.CLOCKWISE_180):
                (uz<0?Rotation.CLOCKWISE_90:Rotation.COUNTERCLOCKWISE_90);
        if(island.kind==Kind.WASTE)
            return Optional.of(new Site(new BlockPos(island.x,island.y-1,island.z),rot,false));

        // Local south faces the cleft. Try both banks, preferring the nearest complete ledge.
        for(int side:new int[]{1,-1})for(int v=59;v<=115;v+=7)for(int u:new int[]{0,-30,30,-52,52}){
            int x=island.x+(int)Math.round(ux*u-uz*v*side);
            int z=island.z+(int)Math.round(uz*u+ux*v*side);
            Column mid=island.sample(x,z);
            if(mid==null)continue;
            Rotation facing=side==1?rot:rot.getRotated(Rotation.CLOCKWISE_180);
            Site site=new Site(new BlockPos(x,mid.bottom(),z),facing,true);
            if(fits(island,site))return Optional.of(site);
        }
        return Optional.empty();
    }
    private static boolean fits(Island island,Site site){
        if(site.origin.getY()< -20||site.origin.getY()>281)return false;
        // Check the rim first. Then test every supporting column, including the lift shaft.
        for(int step:new int[]{8,1})for(int x=-40;x<=40;x+=step)for(int z=-16;z<=20;z+=step){
            var p=site.at(x,0,z);
            var c=island.sample(p.getX(),p.getZ());
            if(c==null||c.top()<site.origin.getY()-HangingVillage.street(x)+6)return false;
        }
        return true;
    }
    @Override protected Optional<GenerationStub> findGenerationPoint(GenerationContext c){
        if(!(c.chunkGenerator() instanceof IslandGenerator generator))return Optional.empty();
        var cp=c.chunkPos();
        var main=generator.map().region(cp.getMiddleBlockX(),cp.getMiddleBlockZ()).islands().get(0);
        if(main.kind!=(village?Kind.CANYON:Kind.WASTE))return Optional.empty();
        return survey(main).filter(s->s.start().equals(cp)).map(s->
                new GenerationStub(s.origin,b->b.addPiece(new Piece(s))));
    }
    public static final class Piece extends StructurePiece {
        private final Site site;
        public Piece(Site site){super(PIECE.get(),0,site.bounds());this.site=site;}
        public Piece(CompoundTag tag){
            super(PIECE.get(),tag);
            site=new Site(BlockPos.of(tag.getLong("Datum")),Rotation.valueOf(tag.getString("Facing")),tag.getBoolean("Town"));
        }
        @Override protected void addAdditionalSaveData(StructurePieceSerializationContext ctx,CompoundTag tag){
            tag.putLong("Datum",site.origin.asLong());tag.putString("Facing",site.rotation.name());tag.putBoolean("Town",site.village);
        }
        @Override public void postProcess(WorldGenLevel level,StructureManager sm,ChunkGenerator generator,RandomSource rng,
                                           BoundingBox clip,ChunkPos chunk,BlockPos pivot){
            if(!(generator instanceof IslandGenerator gen))return;
            var a=site.origin;
            var r=gen.map().region(a.getX(),a.getZ());
            var plan=site.village?HangingVillage.PLAN:BuriedFort.PLAN;
            var p=new BlockPos.MutableBlockPos();
            for(int wx=clip.minX();wx<=clip.maxX();wx++)for(int wz=clip.minZ();wz<=clip.maxZ();wz++){
                var offset=site.local(wx,wz);
                int x=offset.getX(),z=offset.getZ();
                if(Math.abs(x)>48||Math.abs(z)>30)continue;
                var c=r.column(wx,wz);
                if(c==null)continue;
                p.set(wx,a.getY(),wz);
                if(site.village)HangingVillage.terrain(level,site,p,c,x,z);
                else BuriedFort.terrain(level,site,p,c,x,z);
                for(int h=plan.low(x,z);h<=plan.high(x,z);h++){
                    BlockState b=plan.get(x,h,z);
                    if(b==null)continue;
                    p.setY(a.getY()+(site.village?-h:h));
                    level.setBlock(p.immutable(),b.rotate(site.rotation),SitePlan.BUILD_FLAGS);
                }
            }
            for(var entry:plan.loot.entrySet()){
                var e=entry.getKey();
                var pos=site.at(e.getX(),e.getY(),e.getZ());
                if(clip.isInside(pos)&&level.getBlockEntity(pos) instanceof RandomizableContainerBlockEntity chest){
                    chest.setLootTable(ResourceLocation.fromNamespaceAndPath("sevenstars","chests/"+entry.getValue()),
                            hash(level.getSeed(),pos.getX(),pos.getZ()));
                }
            }
            if(site.village)HangingVillage.populate(level,site,clip);
            else BuriedFort.populate(level,site,clip);
        }
    }
}
