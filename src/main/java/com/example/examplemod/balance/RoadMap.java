package com.example.examplemod.balance;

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
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.*;
import java.util.*;

import com.example.examplemod.codex.CodexProgress;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraftforge.event.TickEvent;

@Mod.EventBusSubscriber(modid="sevenstars")
public final class RoadMap {
    static final String[] SITES={"chain_waystation","balance_foundry","three_basin_sluice","tilted_depot"};
    static ResourceLocation id(String name){return ResourceLocation.fromNamespaceAndPath("sevenstars",name);}
    static String marker(String name,ChunkPos cp){return name+"@"+cp.toLong();}
    static BlockPos center(StructureStart start){
        return start.getPieces().get(0).getBoundingBox().getCenter();
    }
    public static BlockPos find(ServerLevel l,BlockPos origin,String name){
        var regs=l.registryAccess();
        var set=regs.registryOrThrow(Registries.STRUCTURE_SET).get(id(name));
        var site=regs.registryOrThrow(Registries.STRUCTURE).get(id(name));
        if(set==null||site==null||!(set.placement() instanceof RandomSpreadStructurePlacement grid))return null;
        var cp=new ChunkPos(origin);
        var candidates=new ArrayList<ChunkPos>();
        for(int dx=-4;dx<=4;dx++)for(int dz=-4;dz<=4;dz++)
            candidates.add(grid.getPotentialStructureChunk(l.getSeed(),cp.x+dx*grid.spacing(),cp.z+dz*grid.spacing()));
        candidates.sort(Comparator.comparingDouble(q->origin.distSqr(q.getMiddleBlockPosition(origin.getY()))));
        var taken=Cargo.get(l).data;
        for(var q:candidates){
            if(taken.contains(marker(name,q)))continue;
            var chunk=l.getChunk(q.x,q.z,ChunkStatus.STRUCTURE_STARTS);
            var start=chunk.getStartForStructure(site);
            if(start!=null&&start.isValid())return center(start);
        }
        return null;
    }
    static void taken(ServerLevel l,BlockPos q,boolean buoy){
        if(l.dimension()!=Level.NETHER)return;
        String name=SITES[buoy?2:1];
        var site=l.registryAccess().registryOrThrow(Registries.STRUCTURE).get(id(name));
        if(site==null)return;
        var start=l.structureManager().getStructureWithPieceAt(q,site);
        if(start.isValid()){
            var store=Cargo.get(l);
            store.data.putBoolean(marker(name,start.getChunkPos()),true);
            store.setDirty();
        }
    }
    @SubscribeEvent public static void visit(TickEvent.PlayerTickEvent e){
        if(e.phase!=TickEvent.Phase.END||!(e.player instanceof ServerPlayer p)||p.tickCount%40!=0||p.level().dimension()!=Level.NETHER)return;
        var l=p.serverLevel();
        for(String key:SITES){
            var site=l.registryAccess().registryOrThrow(Registries.STRUCTURE).get(id(key));
            if(site==null)continue;
            var start=l.structureManager().getStructureWithPieceAt(p.blockPosition(),site);
            if(!start.isValid()||!start.getPieces().get(0).getBoundingBox().isInside(p.blockPosition()))continue;
            var q=center(start);
            String prefix="road/"+key+"/";
            if(CodexProgress.getUnlocked(p).stream().noneMatch(s->s.startsWith(prefix))&&
                    CodexProgress.unlock(p,prefix+q.toShortString()))CodexProgress.sync(p,false);
        }
    }
}
