package com.example.examplemod.disorder;

import com.example.examplemod.registry.ModStructures;
import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.mojang.serialization.Codec;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.vehicle.MinecartChest;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraftforge.registries.RegistryObject;
import static com.example.examplemod.disorder.Archipelago.*;
import static net.minecraft.world.level.block.Blocks.*;

/** Survey the fragments once, then save all the deck elevations in the structure start. */
public final class FracturedPort extends Structure {
    private static final Codec<FracturedPort> CODEC=simpleCodec(FracturedPort::new);
    private static final RegistryObject<StructureType<FracturedPort>> TYPE=
            ModStructures.STRUCTURES.register("fractured_port",()->()->CODEC);
    private static final RegistryObject<StructurePieceType> PIECE=ModStructures.PIECES.register("fractured_port",
            ()->(StructurePieceType.ContextlessType)Piece::new);
    private static final Cache<Island,Optional<Layout>> SITES=CacheBuilder.newBuilder().maximumSize(128).build();
    private static final Cache<Levels,PortPlan> PLANS=CacheBuilder.newBuilder().maximumSize(6).build();
    private static final int[][] YARDS={{0,0},{-38,0},{38,0},{0,-38},{38,-38},{-38,38},{0,38}};
    static void register(){}
    private FracturedPort(StructureSettings settings){super(settings);}
    @Override public StructureType<?> type(){return TYPE.get();}

    record Levels(int hall,int mine,int stores,int quay) {}
    record Layout(IslandSite.Site site,Levels levels){
        boolean reserved(int wx,int wz){
            var p=new BlockPos(wx-site.origin().getX(),0,wz-site.origin().getZ())
                    .rotate(Rotation.values()[(4-site.rotation().ordinal())%4]);
            int x=p.getX(),z=p.getZ();
            if(Math.abs(x)>63||Math.abs(z)>59)return false;
            if(x>=-52&&x<=-14&&z>=-51&&z<=-25)return true;
            for(var yard:YARDS)if(Math.abs(x-yard[0])<=19&&Math.abs(z-yard[1])<=18)return true;
            return Math.abs(z)<9||Math.abs(x)<9;
        }
    }
    static Optional<Layout> survey(Island a){
        if(a.kind!=Kind.SHARDS||a.radius<180)return Optional.empty();
        return SITES.asMap().computeIfAbsent(a,FracturedPort::choose);
    }

    private static Optional<Layout> choose(Island a){
        int best=Integer.MAX_VALUE;
        Layout choice=null;
        // The fracture lattice is 38 blocks across. Try both sides of the contour and
        // favour wide building pads, a natural break under the track and an open crane pit.
        for(Rotation r:Rotation.values())for(int dx=-4;dx<=4;dx+=2)for(int dz=-4;dz<=4;dz+=2){
            var probe=new IslandSite.Site(new BlockPos(a.x+dx,0,a.z+dz),r,false);
            int[] y=new int[YARDS.length];
            int score=0;
            for(int i=0;i<YARDS.length;i++){
                var pad=probe.at(YARDS[i][0],0,YARDS[i][1]);
                int total=0,count=0;
                for(int x=-6;x<=6;x+=6)for(int z=-6;z<=6;z+=6){
                    var col=a.sample(pad.getX()+x,pad.getZ()+z);
                    if(col!=null){total+=col.top();count++;}
                }
                if(count<3){score=Integer.MAX_VALUE;break;}
                y[i]=Math.round((float)total/count);
                score+=(9-count)*3;
            }
            if(score==Integer.MAX_VALUE)continue;
            var center=a.sample(probe.origin().getX(),probe.origin().getZ());
            if(center==null)continue;
            int datum=Math.round((2*y[0]+y[1]+y[2]+7)/4f);
            score+=Math.abs(y[1]-datum)*3+Math.abs(y[0]-datum)*3+Math.abs(y[2]+7-datum)*2;
            for(var gap:new BlockPos[]{probe.at(-19,0,0),probe.at(0,0,19),probe.at(19,0,0)})
                if(a.sample(gap.getX(),gap.getZ())!=null)score+=15;
            if(score>=best)continue;
            best=score;
            var levels=new Levels(grade(y[3]-datum),Mth.clamp(y[4]-datum,-21,18),grade(y[5]-datum),grade(y[6]-datum));
            choice=new Layout(new IslandSite.Site(probe.origin().above(datum),r,false),levels);
        }
        return Optional.ofNullable(choice);
    }
    private static int grade(int h){return Mth.clamp(h,-21,21);}
    @Override protected Optional<GenerationStub> findGenerationPoint(GenerationContext c){
        if(!(c.chunkGenerator() instanceof IslandGenerator g))return Optional.empty();
        var cp=c.chunkPos();
        var main=g.map().region(cp.getMiddleBlockX(),cp.getMiddleBlockZ()).islands().get(0);
        return survey(main).filter(layout->layout.site.start().equals(cp)).map(layout->
                new GenerationStub(layout.site.origin(),builder->builder.addPiece(new Piece(layout))));
    }
    static final class Piece extends StructurePiece {
        private final Layout layout;
        Piece(Layout layout){
            super(PIECE.get(),0,BoundingBox.fromCorners(layout.site.at(-62,-48,-62),layout.site.at(62,55,62)));
            this.layout=layout;
        }
        Piece(CompoundTag n){
            super(PIECE.get(),n);
            layout=new Layout(new IslandSite.Site(BlockPos.of(n.getLong("Anchor")),Rotation.valueOf(n.getString("Turn")),false),
                    new Levels(n.getInt("Hall"),n.getInt("Mine"),n.getInt("Stores"),n.getInt("Quay")));
        }
        @Override protected void addAdditionalSaveData(StructurePieceSerializationContext c,CompoundTag n){
            n.putLong("Anchor",layout.site.origin().asLong());n.putString("Turn",layout.site.rotation().name());
            n.putInt("Hall",layout.levels.hall);n.putInt("Mine",layout.levels.mine);
            n.putInt("Stores",layout.levels.stores);n.putInt("Quay",layout.levels.quay);
        }
        @Override public void postProcess(WorldGenLevel w,StructureManager sm,ChunkGenerator cg,RandomSource random,
                                          BoundingBox clip,ChunkPos cp,BlockPos pivot){
            if(!(cg instanceof IslandGenerator generator))return;
            var plan=PLANS.asMap().computeIfAbsent(layout.levels,PortPlan::new);
            var site=layout.site;
            var base=site.origin();
            var island=generator.map().region(base.getX(),base.getZ()).islands().get(0);
            var inverse=Rotation.values()[(4-site.rotation().ordinal())%4];
            var cursor=new BlockPos.MutableBlockPos();
            for(int wx=clip.minX();wx<=clip.maxX();wx++)for(int wz=clip.minZ();wz<=clip.maxZ();wz++){
                var local=new BlockPos(wx-base.getX(),0,wz-base.getZ()).rotate(inverse);
                int x=local.getX(),z=local.getZ();
                if(Math.abs(x)>62||Math.abs(z)>62||plan.low(x,z)>plan.high(x,z))continue;
                int floor=plan.floor(x,z);
                var c=island.sample(wx,wz);
                cursor.set(wx,base.getY(),wz);
                if(c!=null&&floor!=PortPlan.NONE){
                    int ground=base.getY()+floor;
                    for(int y=ground+1;y<=c.top()+2;y++)SitePlan.surface(w,cursor,y,AIR);
                    // Only pier columns extend to the island. Never put a stone skirt under the void.
                    boolean pier=Math.floorMod(x,5)==0&&Math.floorMod(z,5)==0;
                    if(pier||ground-c.top()<=3)
                        for(int y=c.top();y<ground;y++)SitePlan.surface(w,cursor,y,pier?DEEPSLATE_BRICKS:ANDESITE);
                }
                for(int dy=plan.low(x,z);dy<=plan.high(x,z);dy++){
                    var state=plan.get(x,dy,z);
                    if(state==null)continue;
                    var pos=cursor.setY(base.getY()+dy).immutable();
                    if(clip.isInside(pos))w.setBlock(pos,state.rotate(site.rotation()),SitePlan.BUILD_FLAGS);
                }
            }
            plan.loot.forEach((local,name)->{
                var p=site.at(local.getX(),local.getY(),local.getZ());
                if(clip.isInside(p)&&w.getBlockEntity(p) instanceof RandomizableContainerBlockEntity box)
                    box.setLootTable(loot(name),hash(w.getSeed()+p.getY(),p.getX(),p.getZ()));
            });
            var office=site.at(PortPlan.OFFICE,layout.levels.hall+1,PortPlan.OFFICE);
            if(clip.isInside(office)){
                var survivor=Geologist.TYPE.get().create(w.getLevel());
                if(survivor!=null){
                    float yaw=site.rotation().rotate(net.minecraft.core.Direction.SOUTH).toYRot();
                    survivor.moveTo(office.getX()+.5,office.getY(),office.getZ()+.5,yaw,0);
                    survivor.setYBodyRot(yaw);
                    survivor.setYHeadRot(yaw);
                    w.addFreshEntity(survivor);
                }
            }
            var cart=site.at(-32,1,0);
            if(clip.isInside(cart)){
                var wagon=new MinecartChest(w.getLevel(),cart.getX()+.5,cart.getY()+.1,cart.getZ()+.5);
                wagon.setLootTable(loot("port_freight"),hash(w.getSeed(),cart.getX(),cart.getZ()));
                w.addFreshEntity(wagon);
            }
        }
        private static ResourceLocation loot(String name){
            return ResourceLocation.fromNamespaceAndPath("sevenstars","chests/"+name);
        }
    }
}
