package com.example.examplemod.disorder;

import com.example.examplemod.registry.ModStructures;
import com.mojang.serialization.Codec;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.*;
import net.minecraftforge.registries.RegistryObject;
import static com.example.examplemod.disorder.Archipelago.*;
import static net.minecraft.world.level.block.Blocks.*;

public final class WildSite extends Structure {
    private static final Codec<WildSite> GRAVES=simpleCodec(s->new WildSite(s,Kind.WASTE)),
            FIRE=simpleCodec(s->new WildSite(s,Kind.FIRE)),RAIN=simpleCodec(s->new WildSite(s,Kind.RAIN));
    private static final RegistryObject<StructureType<WildSite>> FORGE_TYPE=ModStructures.STRUCTURES.register("sealed_foundry",()->()->RAIN);
    private static final RegistryObject<StructureType<WildSite>> GRAVE_TYPE=ModStructures.STRUCTURES.register("abandoned_graveyard",()->()->GRAVES);
    private static final RegistryObject<StructureType<WildSite>> FIRE_TYPE=ModStructures.STRUCTURES.register("witchfire_maze",()->()->FIRE);
    private static final RegistryObject<StructurePieceType> PART=ModStructures.PIECES.register("wild_site",()->(StructurePieceType.ContextlessType)Piece::new);
    private final Kind kind;
    static void register(){}
    private WildSite(StructureSettings s,Kind kind){super(s);this.kind=kind;}
    @Override public StructureType<?> type(){return kind==Kind.RAIN?FORGE_TYPE.get():kind==Kind.FIRE?FIRE_TYPE.get():GRAVE_TYPE.get();}

    // Use the contour at the same altitude as the barracks, well beyond its footprint.
    private static final com.google.common.cache.Cache<Island,Optional<IslandSite.Site>> SITES=
            com.google.common.cache.CacheBuilder.newBuilder().maximumSize(256).build();
    static Optional<IslandSite.Site> survey(Island a){
        if(a.kind!=Kind.RAIN&&(a.radius<150||a.kind!=Kind.WASTE&&a.kind!=Kind.FIRE))return Optional.empty();
        if(a.radius<128)return Optional.empty();
        return SITES.asMap().computeIfAbsent(a,WildSite::choose);
    }
    private static Optional<IslandSite.Site> choose(Island a){
        var r=Rotation.values()[(int)(a.salt&3)];
        for(int offset:a.kind!=Kind.WASTE?new int[]{0}:new int[]{137,-137,128,-128,116,-116}){
            int x=a.x-(int)Math.round(offset*a.uphillZ()),z=a.z+(int)Math.round(offset*a.uphillX());
            Column c=a.sample(x,z);
            if(c==null)continue;
            // Eroded undersides may expose the crypt, as in a vanilla dungeon.
            int height=a.kind==Kind.RAIN&&c.wet()?c.water():c.top();
            return Optional.of(new IslandSite.Site(new BlockPos(x,height,z),r,false));
        }
        return Optional.empty();
    }
    static boolean reserved(Island a,int x,int z){
        int size=a.kind==Kind.RAIN?57:35;
        return survey(a).filter(s->Math.abs(s.origin().getX()-x)<size&&Math.abs(s.origin().getZ()-z)<size).isPresent();
    }
    @Override protected Optional<GenerationStub> findGenerationPoint(GenerationContext c){
        if(!(c.chunkGenerator() instanceof IslandGenerator g))return Optional.empty();
        var a=g.map().region(c.chunkPos().getMiddleBlockX(),c.chunkPos().getMiddleBlockZ()).islands().get(0);
        if(a.kind!=kind)return Optional.empty();
        return survey(a).filter(s->s.start().equals(c.chunkPos())).map(s->new GenerationStub(s.origin(),b->b.addPiece(new Piece(s,kind==Kind.FIRE,kind==Kind.RAIN))));
    }

    public static final class Piece extends StructurePiece {
        private final IslandSite.Site site;
        private final boolean maze,foundry;
        Piece(IslandSite.Site s,boolean m){this(s,m,false);}
        Piece(IslandSite.Site s,boolean m,boolean forge){
            super(PART.get(),0,forge?BoundingBox.fromCorners(s.at(-FoundryPlan.ROAD,-40,-FoundryPlan.ROAD),s.at(FoundryPlan.ROAD,46,FoundryPlan.ROAD)):
                    BoundingBox.fromCorners(s.at(-28,-26,-28),s.at(28,m?62:30,28)));
            site=s;maze=m;foundry=forge;
        }
        Piece(CompoundTag tag){
            super(PART.get(),tag);maze=tag.getBoolean("Maze");foundry=tag.getBoolean("Foundry");
            site=new IslandSite.Site(BlockPos.of(tag.getLong("Base")),Rotation.valueOf(tag.getString("Rot")),false);
        }
        @Override protected void addAdditionalSaveData(StructurePieceSerializationContext c,CompoundTag tag){
            tag.putLong("Base",site.origin().asLong());tag.putBoolean("Maze",maze);tag.putString("Rot",site.rotation().name());
            tag.putBoolean("Foundry",foundry);
        }
        @Override public void postProcess(WorldGenLevel w,StructureManager sm,ChunkGenerator cg,RandomSource random,
                                            BoundingBox clip,ChunkPos cp,BlockPos pivot){
            if(!(cg instanceof IslandGenerator g))return;
            var plan=foundry?ForgeSeal.plan():maze?Necropolis.SHRINE:Necropolis.GRAVES;
            var a=site.origin();
            var island=g.map().region(a.getX(),a.getZ()).islands().get(0);
            int inner=foundry?FoundryPlan.RADIUS:maze?8:18,outer=inner+(foundry?11:maze?5:10);
            var pos=new BlockPos.MutableBlockPos();
            var inverse=Rotation.values()[(4-site.rotation().ordinal())%4];
            for(int wx=clip.minX();wx<=clip.maxX();wx++)for(int wz=clip.minZ();wz<=clip.maxZ();wz++){
                var point=new BlockPos(wx,a.getY(),wz);
                var local=point.subtract(a).rotate(inverse);
                int x=local.getX(),z=local.getZ();
                int lane=Math.min(Math.abs(x),Math.abs(z));
                boolean approach=foundry&&lane<=9;
                var c=island.sample(point.getX(),point.getZ());
                double dist=maze?Math.hypot(x,z):Math.max(Math.abs(x),Math.abs(z));
                if(dist>(approach?FoundryPlan.ROAD:outer))continue;
                if(c==null){
                    // Keep the masonry itself continuous where the bank has eroded.
                    if(dist<=(foundry?FoundryPlan.EAVES:inner))paint(w,plan,x,z,point);
                    continue;
                }
                double t=Math.min(1,Math.max(0,(dist-inner)/(outer-inner)));
                int h=(int)Math.round(a.getY()+(c.top()-a.getY())*t);
                pos.set(point);
                if(foundry){
                    int surface=c.wet()?c.water():c.top();
                    boolean porch=dist<=FoundryPlan.EAVES&&dist>inner;
                    if(approach&&dist>inner){
                        int road=FoundryPlan.roadGrade(island,a,wx-a.getX(),wz-a.getZ());
                        h=road+(int)Math.round((h-road)*Math.max(0,lane-4)/5.0);
                    }
                    for(int y=Math.min(h-3,c.top());y<=Math.max(surface+1,h);y++)
                        SitePlan.surface(w,pos,y,y>h?AIR:y<h?COBBLED_DEEPSLATE:POLISHED_BASALT);
                    if(approach&&dist>inner&&lane<=3)
                        SitePlan.surface(w,pos,h,lane==3?((int)dist%6==0?SEA_LANTERN:WAXED_WEATHERED_CUT_COPPER):
                                lane==0?WAXED_OXIDIZED_CUT_COPPER:POLISHED_DEEPSLATE);
                    if(dist<=inner){
                        for(int y=h+1;y<=Math.max(surface,h)+14;y++)
                            if(!w.isEmptyBlock(pos.setY(y)))SitePlan.surface(w,pos,y,AIR);
                        paint(w,plan,x,z,point);
                    }else if(porch){
                        // Seat exterior piers on the graded slope. Never bury a gateway or leave a hanging foot.
                        for(int y=Math.max(plan.low(x,z),h-a.getY());y<=plan.high(x,z);y++){
                            var tile=plan.get(x,y,z);
                            if(tile!=null)w.setBlock(point.above(y),tile.rotate(site.rotation()),SitePlan.BUILD_FLAGS);
                        }
                    }
                    continue;
                }
                for(int y=Math.min(c.top(),h-2);y<=Math.max(c.top()+1,h);y++)
                    SitePlan.surface(w,pos,y,y>h?AIR:maze?(y==h?BLACKSTONE:BASALT):
                          y<h?DIRT:hash(island.salt,x,z)%3==0?COARSE_DIRT:ROOTED_DIRT);
                if(dist<=inner){
                    for(int y=h+1;y<=Math.max(c.top(),h)+17;y++)if(!w.isEmptyBlock(pos.setY(y)))SitePlan.surface(w,pos,y,AIR);
                    paint(w,plan,x,z,point);
                }
            }
            for(var e:plan.loot.entrySet()){
                var l=e.getKey();var p=site.at(l.getX(),l.getY(),l.getZ());
                if(clip.isInside(p)&&w.getBlockEntity(p) instanceof RandomizableContainerBlockEntity chest){
                    chest.setLootTable(ResourceLocation.fromNamespaceAndPath("sevenstars","chests/"+e.getValue()),hash(w.getSeed(),p.getX(),p.getZ()));
                    if(e.getValue().startsWith("burial_"))chest.getPersistentData().putBoolean(Necropolis.SEALED,true);
                }
            }
            if(!maze&&!foundry)Necropolis.populate(w,site,clip);
        }
        private void paint(WorldGenLevel w,SitePlan plan,int x,int z,BlockPos point){
            for(int y=plan.low(x,z);y<=plan.high(x,z);y++){
                var block=plan.get(x,y,z);
                if(block!=null)w.setBlock(point.above(y),block.rotate(site.rotation()),SitePlan.BUILD_FLAGS);
            }
        }
    }
}
