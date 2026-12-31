package com.example.examplemod.balance;

import com.example.examplemod.light.Cathedral;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;
import net.minecraftforge.registries.*;
import java.util.*;

import com.mojang.serialization.*;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.templatesystem.*;

public final class RoadSite extends Structure {
    static final Codec<RoadSite> CODEC=RecordCodecBuilder.create(i->i.group(settingsCodec(i),
            Codec.STRING.fieldOf("site").forGetter(s->s.site)).apply(i,RoadSite::new));
    private final String site;
    RoadSite(StructureSettings settings,String site){super(settings);this.site=site;}
    public StructureType<?> type(){return Road.SITE.get();}
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext c) {
        var random=c.random();
        int x=c.chunkPos().getMiddleBlockX(), z=c.chunkPos().getMiddleBlockZ();
        boolean sea=site.equals("three_basin_sluice");
        int preferred=sea?32:48+random.nextInt(29), y=preferred, best=-100;
        var column=c.chunkGenerator().getBaseColumn(x,z,c.heightAccessor(),c.randomState());
        // Prefer a cavern floor over cutting into the ceiling. Fall back to a mined gallery.
        for(int h=sea?32:40;h<=90;h++){
            if(column.getBlock(h-1).isAir())continue;
            int score=0;
            while(score<24 && column.getBlock(h+score).isAir())score++;
            int value=score*2-Math.abs(preferred-h)/3+(sea && h==32?18:0);
            if(score>=4 && value>best){best=value;y=h;}
        }
        BlockPos anchor=new BlockPos(x,y,z);
        int variant=random.nextInt(3);
        Rotation rot=Rotation.getRandom(random);
        var manager=c.structureTemplateManager();
        var main = new Piece(manager,site+"_"+variant,anchor,rot);
        if (Cathedral.reserved(c,main.getBoundingBox()) || com.example.examplemod.ember.EmberNest.reserved(c,main.getBoundingBox())) return Optional.empty();
        return Optional.of(new GenerationStub(anchor,builder->{
            builder.addPiece(main);
            if(sea || site.equals("balance_foundry")){
                int count=1+random.nextInt(3);
                for(int i=0;i<count;i++){
                    Direction dir=rot.rotate(Direction.from2DDataValue(i));
                    var trace = new Piece(manager,sea?"buoy_trace":"chain_trace",
                        anchor.relative(dir,48+random.nextInt(40)).below(3),Rotation.values()[dir.get2DDataValue()]);
                    if (!Cathedral.reserved(c,trace.getBoundingBox()) && !com.example.examplemod.ember.EmberNest.reserved(c,trace.getBoundingBox())) builder.addPiece(trace);
                }
            }
        }));
    }
    public static final class Piece extends TemplateStructurePiece {
        private static StructurePlaceSettings settings(Rotation r){
            return new StructurePlaceSettings().setRotation(r).setIgnoreEntities(false).setFinalizeEntities(true)
                    .setKeepLiquids(false).addProcessor(BlockIgnoreProcessor.STRUCTURE_BLOCK);
        }
        Piece(StructureTemplateManager m,String id,BlockPos center,Rotation r){
            this(m,ResourceLocation.fromNamespaceAndPath("sevenstars",id),center,r);
        }
        Piece(StructureTemplateManager m,ResourceLocation id,BlockPos center,Rotation r){
            super(Road.PIECE.get(),0,m,id,id.toString(),settings(r),origin(m,id,center,r));
        }
        static BlockPos origin(StructureTemplateManager m,ResourceLocation id,BlockPos center,Rotation r){
            var size=m.getOrCreate(id).getSize();
            return center.offset(new BlockPos(-size.getX()/2,-Math.min(5,size.getY()/4),-size.getZ()/2).rotate(r));
        }
        Piece(StructureTemplateManager m,CompoundTag tag){
            super(Road.PIECE.get(),tag,m,n->settings(Rotation.valueOf(tag.getString("RoadRot"))));
        }
        protected void addAdditionalSaveData(StructurePieceSerializationContext c,CompoundTag tag){
            super.addAdditionalSaveData(c,tag);
            tag.putString("RoadRot",placeSettings.getRotation().name());
        }
        @Override public void postProcess(WorldGenLevel l,StructureManager structures,
                net.minecraft.world.level.chunk.ChunkGenerator generator,net.minecraft.util.RandomSource random,
                BoundingBox bounds,ChunkPos chunk,BlockPos origin){
            super.postProcess(l,structures,generator,random,bounds,chunk,origin);
            for(var block:template.filterBlocks(templatePosition,placeSettings,Road.SENTRY.get()))
                if(bounds.isInside(block.pos()))l.scheduleTick(block.pos(),Road.SENTRY.get(),10);
        }
        protected void handleDataMarker(String id,BlockPos pos,ServerLevelAccessor l,net.minecraft.util.RandomSource r,BoundingBox bounds){}
    }
}
