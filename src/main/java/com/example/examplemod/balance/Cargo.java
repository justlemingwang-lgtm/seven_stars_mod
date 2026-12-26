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
import net.minecraftforge.registries.*;
import java.util.*;

import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.registries.Registries;

final class Cargo extends SavedData {
    final CompoundTag data;
    final Map<UUID,SimpleContainer> bags=new HashMap<>();
    Cargo(CompoundTag tag){data=tag;}
    public CompoundTag save(CompoundTag out){return data.copy();}
    static Cargo get(ServerLevel l){
        return l.getServer().overworld().getDataStorage().computeIfAbsent(Cargo::new,()->new Cargo(new CompoundTag()),"sevenstars_cargo");
    }
    CompoundTag of(ItemStack s){
        var t=s.getOrCreateTag();
        if(!t.hasUUID("Cargo"))t.putUUID("Cargo",UUID.randomUUID());
        String key=t.getUUID("Cargo").toString();
        if(!data.contains(key)){data.put(key,new CompoundTag());setDirty();}
        return data.getCompound(key);
    }
    static ServerLevel target(ServerPlayer p,CompoundTag t){
        return p.getServer().getLevel(ResourceKey.create(Registries.DIMENSION,ResourceLocation.parse(t.getString("Dim"))));
    }
    static String dim(ServerPlayer p){return p.level().dimension().location().toString();}
    static void pin(ServerLevel l,BlockPos q){
        l.getChunkSource().addRegionTicket(TicketType.PORTAL,new ChunkPos(q),2,q);
        l.getChunkAt(q);
    }
}
