package com.example.examplemod.balance;

import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.*;
import java.util.*;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.vehicle.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.common.ForgeHooks;

@Mod.EventBusSubscriber(modid="sevenstars")
public final class Stamp extends Item {
    Stamp(){super(Road.single().fireResistant());}
    static ListTag loads(ServerPlayer p,ItemStack s){
        var store=Cargo.get(p.serverLevel());
        var data=store.of(s);
        if(!data.contains("Loads"))data.put("Loads",new ListTag());
        return data.getList("Loads",Tag.TAG_COMPOUND);
    }
    private static void refresh(ServerPlayer p,ItemStack s,ListTag list){
        Cargo.get(p.serverLevel()).setDirty();
        var t=s.getOrCreateTag();
        t.remove("Start");t.remove("End");t.remove("Place");
        t.putInt("Rotation",0);
        Road.msg(p,"cargo",list.size(),list.isEmpty()?"-":list.getCompound(0).getString("Title"));
    }
    @SubscribeEvent public static void ride(PlayerInteractEvent.EntityInteract e){
        var s=e.getItemStack();
        if(!s.is(Road.STAMP.get())||!(e.getTarget() instanceof Boat||e.getTarget() instanceof AbstractMinecart))return;
        e.setCanceled(true);e.setCancellationResult(InteractionResult.sidedSuccess(e.getLevel().isClientSide));
        if(!(e.getEntity() instanceof ServerPlayer p))return;
        var target=e.getTarget();
        if(!target.isAlive()||target.isPassenger()||!Road.allowed(p,p.serverLevel(),target.blockPosition())
                ||target.getSelfAndPassengers().anyMatch(x->x instanceof Player||!x.getType().canSerialize()))return;
        CompoundTag data=new CompoundTag(),entity=new CompoundTag();
        if(!target.save(entity))return;
        data.put("Entity",entity);data.putString("Title",target.getName().getString());
        var list=loads(p,s);
        list.add(0,data);refresh(p,s,list);
        // DISCARD destroys container vehicles and scatters a second copy of their cargo.
        target.getSelfAndPassengers().toList().forEach(x->x.remove(Entity.RemovalReason.CHANGED_DIMENSION));
    }
    private static BlockPos pos(CompoundTag t,String k){return NbtUtils.readBlockPos(t.getCompound(k));}
    private static void mark(CompoundTag t,String k,BlockPos q){t.put(k,NbtUtils.writeBlockPos(q));}
    static void frame(ServerPlayer p,BlockPos a,BlockPos b){
        var box=new AABB(a,b).expandTowards(1,1,1);
        for(int mask=0;mask<8;mask++){
            var v=new Vec3((mask&1)==0?box.minX:box.maxX,(mask&2)==0?box.minY:box.maxY,(mask&4)==0?box.minZ:box.maxZ);
            if((mask&1)==0)Road.line(p.serverLevel(),v,v.add(box.getXsize(),0,0));
            if((mask&2)==0)Road.line(p.serverLevel(),v,v.add(0,box.getYsize(),0));
            if((mask&4)==0)Road.line(p.serverLevel(),v,v.add(0,0,box.getZsize()));
        }
    }
    public static boolean pack(ServerPlayer p,ItemStack s,BlockPos a,BlockPos b){
        ServerLevel l=p.serverLevel();
        var min=new BlockPos(Math.min(a.getX(),b.getX()),Math.min(a.getY(),b.getY()),Math.min(a.getZ(),b.getZ()));
        if(!a.closerThan(p.blockPosition(),32)||!b.closerThan(p.blockPosition(),32)||a.distManhattan(b)>45)return false;
        var size=new BlockPos(Math.abs(a.getX()-b.getX()),Math.abs(a.getY()-b.getY()),Math.abs(a.getZ()-b.getZ()));
        if(Math.max(size.getX(),Math.max(size.getY(),size.getZ()))>=16)return false;
        var data=new CompoundTag();var blocks=new ListTag();
        var taken=new LinkedHashMap<BlockPos,BlockState>();
        for(var q:BlockPos.betweenClosed(a,b)){
            if(!Road.allowed(p,l,q))return false;
            var state=l.getBlockState(q);
            if(state.isAir())continue;
            var be=l.getBlockEntity(q);
            if(state.getDestroySpeed(l,q)<0 || state.is(Blocks.MOVING_PISTON)||state.is(Blocks.NETHER_PORTAL)
                    ||state.is(Blocks.SPAWNER)
                    ||be instanceof BaseContainerBlockEntity c&&!c.canOpen(p)
                    ||be instanceof RandomizableContainerBlockEntity r&&r.saveWithFullMetadata().contains("LootTable")
                    || ForgeHooks.onBlockBreakEvent(l,p.gameMode.getGameModeForPlayer(),p,q)<0)return false;
            if(state.getBlock() instanceof ChestBlock &&state.getValue(ChestBlock.TYPE)!=ChestType.SINGLE){
                var other=q.relative(ChestBlock.getConnectedDirection(state));
                if(!new AABB(min,min.offset(size).offset(1,1,1)).contains(Vec3.atCenterOf(other)))return false;
            }
            var entry=new CompoundTag();
            mark(entry,"Pos",q.subtract(min));
            entry.put("State",NbtUtils.writeBlockState(state));
            if(be!=null)entry.put("BE",be.saveWithFullMetadata());
            taken.put(q.immutable(),state);blocks.add(entry);
        }
        if(taken.isEmpty())return false;
        data.put("Blocks",blocks);mark(data,"Size",size);
        data.putString("Title",s.hasCustomHoverName()?s.getHoverName().getString():taken.values().iterator().next().getBlock().getName().getString()+" ×"+blocks.size());
        var list=loads(p,s);
        list.add(0,data);refresh(p,s,list);
        for(var q:taken.keySet()){
            l.removeBlockEntity(q);
            l.setBlock(q,Blocks.AIR.defaultBlockState(),2|16|32);
        }
        taken.forEach((q,state)->l.updateNeighborsAt(q,state.getBlock()));
        return true;
    }
    public static boolean place(ServerPlayer p,ItemStack s,BlockPos q,Rotation r){
        var l=p.serverLevel();
        var list=loads(p,s);
        if(list.isEmpty()||!Road.allowed(p,l,q))return false;
        var data=list.getCompound(0);
        if(data.contains("Entity")){
            var entity=EntityType.loadEntityRecursive(data.getCompound("Entity").copy(),l,x->{
                x.moveTo(q.getX()+.5,q.getY()+.1,q.getZ()+.5,x.getYRot()+90*r.ordinal(),0);return x;
            });
            if(entity==null||!l.noCollision(entity)||!l.tryAddFreshEntityWithPassengers(entity)){
                Road.msg(p,"collision",q.toShortString());return false;
            }
        }else{
            var map=new LinkedHashMap<BlockPos,BlockState>();
            var extras=new HashMap<BlockPos,CompoundTag>();
            for(var tag:data.getList("Blocks",Tag.TAG_COMPOUND)){
                var entry=(CompoundTag)tag;
                var at=q.offset(pos(entry,"Pos").rotate(r));
                var state=NbtUtils.readBlockState(l.holderLookup(Registries.BLOCK),entry.getCompound("State"));
                if(state.isAir() || !Road.allowed(p,l,at)||!l.getBlockState(at).canBeReplaced()
                        ||l.getBlockEntity(at)!=null||!l.isUnobstructed(state,at,net.minecraft.world.phys.shapes.CollisionContext.empty())){
                    Road.msg(p,"collision",at.toShortString());return false;
                }
                map.put(at,state.rotate(l,at,r));
                if(entry.contains("BE"))extras.put(at,entry.getCompound("BE").copy());
            }
            map.forEach((at,state)->l.setBlock(at,state,2|16|32));
            extras.forEach((at,nbt)->{
                var be=l.getBlockEntity(at);
                nbt.putInt("x",at.getX());nbt.putInt("y",at.getY());nbt.putInt("z",at.getZ());
                if(be!=null){be.load(nbt);be.setChanged();l.sendBlockUpdated(at,map.get(at),map.get(at),3);}
            });
            map.forEach((at,state)->l.updateNeighborsAt(at,state.getBlock()));
        }
        list.remove(0);refresh(p,s,list);return true;
    }
    public InteractionResult onItemUseFirst(ItemStack s,UseOnContext c){
        if(!(c.getPlayer() instanceof ServerPlayer p))return InteractionResult.SUCCESS;
        var t=s.getOrCreateTag();
        var q=c.getClickedPos();
        var list=loads(p,s);
        if(!Cargo.dim(p).equals(t.getString("Dim"))){refresh(p,s,list);t.putString("Dim",Cargo.dim(p));}
        if(p.isShiftKeyDown()){
            t.remove("Place");
            if(!t.contains("Start")){mark(t,"Start",q);Road.msg(p,"corner");}
            else if(!t.contains("End")){
                mark(t,"End",q);frame(p,pos(t,"Start"),q);Road.msg(p,"confirm");
            }else if(!pack(p,s,pos(t,"Start"),pos(t,"End")))Road.msg(p,"blocked");
        }else if(list.isEmpty()){
            var state=p.level().getBlockState(q);
            var other=state.getBlock() instanceof ChestBlock&&state.getValue(ChestBlock.TYPE)!=ChestType.SINGLE?
                    q.relative(ChestBlock.getConnectedDirection(state)):q;
            if(!pack(p,s,q,other))Road.msg(p,"blocked");
        }else{
            var at=q.relative(c.getClickedFace());
            var rot=Rotation.values()[t.getInt("Rotation")&3];
            var size=pos(list.getCompound(0),"Size");
            if(size.equals(BlockPos.ZERO)||t.contains("Place")&&pos(t,"Place").equals(at))place(p,s,at,rot);
            else{mark(t,"Place",at);frame(p,at,at.offset(size.rotate(rot)));Road.msg(p,"confirm");}
        }
        return InteractionResult.CONSUME;
    }
    public InteractionResultHolder<ItemStack> use(Level l,Player u,InteractionHand h){
        var s=u.getItemInHand(h);
        if(u instanceof ServerPlayer p){
            var list=loads(p,s);var t=s.getOrCreateTag();
            if(t.contains("Start")||p.isShiftKeyDown()){
                if(!t.contains("Start")&&!t.contains("Place")&&list.size()>1)list.add(list.remove(0));
                refresh(p,s,list);
            }else{
                int angle=(t.getInt("Rotation")+1)%4;
                t.putInt("Rotation",angle);t.remove("Place");Road.msg(p,"rot",angle*90);
            }
        }
        return InteractionResultHolder.sidedSuccess(s,l.isClientSide);
    }
}
