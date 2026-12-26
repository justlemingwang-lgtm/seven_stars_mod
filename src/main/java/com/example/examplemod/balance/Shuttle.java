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
import net.minecraftforge.registries.*;
import java.util.*;


public class Shuttle extends Item {
    Shuttle(){super(Road.single());}
    public int getUseDuration(ItemStack s){return 72000;}
    static final Map<ServerPlayer,BlockPos> origins=new WeakHashMap<>();
    static String key(Level l,BlockPos q){return l.dimension().location()+"/"+q.asLong();}
    static void weave(ServerPlayer p,BlockPos q,boolean rescue){
        var l=p.serverLevel();
        if(!Road.allowed(p,l,q)||(!l.isEmptyBlock(q)&&!(l.getBlockState(q).getBlock() instanceof LiquidBlock)))return;
        BlockState state=Road.CLOUD.get().defaultBlockState();
        var off=p.getOffhandItem();
        if(!rescue&&off.getItem() instanceof BlockItem bi&&bi.getBlock().defaultBlockState().isCollisionShapeFullBlock(l,q)
                &&!bi.getBlock().defaultBlockState().hasBlockEntity()&&!off.hasTag()&&!off.is(Road.CLOUD.get().asItem())){
            var mat=bi.getBlock().defaultBlockState();
            if(mat.canSurvive(l,q)){
                state=mat;
                if(!p.isCreative()){
                    ItemStack supply=ItemStack.EMPTY;
                    for(var candidate:p.getInventory().items)if(ItemStack.isSameItemSameTags(candidate,off)){supply=candidate;break;}
                    if(supply.isEmpty()){
                        var pet=Pixiu.find(p);
                        if(!pet.isEmpty())supply=Pixiu.fetch(p,pet,off.getItem(),1);
                    }
                    if(supply.isEmpty())supply=off;
                    supply.shrink(1);
                }
            }
        }
        if(l.setBlockAndUpdate(q,state)&&state.is(Road.CLOUD.get())){
            var store=Cargo.get(l);
            store.data.putUUID(key(l,q),p.getUUID());store.setDirty();
        }
    }
    static void row(ServerPlayer p,BlockPos start,Vec3 delta,int n){
        double len=Math.max(1,Math.max(Math.abs(delta.x),Math.abs(delta.z)));
        BlockPos center=start.offset((int)Math.round(delta.x*n/len),(int)Math.round(Math.max(-1,Math.min(1,delta.y/len))*n),(int)Math.round(delta.z*n/len));
        Direction side=Math.abs(delta.x)>Math.abs(delta.z)?Direction.SOUTH:Direction.EAST;
        for(int i=-1;i<=1;i++)weave(p,center.relative(side,i),false);
    }
    static void reclaim(ServerPlayer p,BlockPos from){
        var l=p.serverLevel();var store=Cargo.get(l);
        Set<BlockPos> seen=new HashSet<>();var queue=new ArrayDeque<BlockPos>();queue.add(from);
        while(!queue.isEmpty() && seen.size()<6000){
            var q=queue.remove();
            if(!seen.add(q)||!Road.allowed(p,l,q)||!l.getBlockState(q).is(Road.CLOUD.get()))continue;
            String k=key(l,q);
            if(!store.data.hasUUID(k)||!p.getUUID().equals(store.data.getUUID(k)))continue;
            if(l.getEntitiesOfClass(LivingEntity.class,new AABB(q.above()).inflate(.55)).isEmpty()){
                l.removeBlock(q,false);store.data.remove(k);store.setDirty();
            }
            BlockPos.betweenClosedStream(q.offset(-1,-1,-1),q.offset(1,1,1)).map(BlockPos::immutable).filter(x->!seen.contains(x)).forEach(queue::add);
        }
    }
    public InteractionResult onItemUseFirst(ItemStack s,UseOnContext c){return c.getPlayer()==null?InteractionResult.PASS:use(c.getLevel(),c.getPlayer(),c.getHand()).getResult();}
    public InteractionResultHolder<ItemStack> use(Level l,Player u,InteractionHand h){
        var hit=(BlockHitResult)u.pick(80,1,false);
        var start=u.blockPosition().below();
        if(u.isShiftKeyDown()){
            if(u instanceof ServerPlayer p)reclaim(p,l.getBlockState(hit.getBlockPos()).is(Road.CLOUD.get())?hit.getBlockPos():start);
        }else if(!u.onGround()&&u.getLookAngle().y<-.5){
            if(u instanceof ServerPlayer p){
                for(int x=-2;x<=2;x++)for(int z=-2;z<=2;z++)weave(p,start.offset(x,0,z),true);
                p.resetFallDistance();p.setDeltaMovement(0,0,0);p.hurtMarked=true;
            }
        }else if(hit.getType()==HitResult.Type.BLOCK){
            if(u instanceof ServerPlayer p){
                var delta=Vec3.atCenterOf(hit.getBlockPos()).subtract(Vec3.atCenterOf(start));
                for(int n=0;n<=Math.max(Math.abs(delta.x),Math.abs(delta.z));n++)row(p,start,delta,n);
                Road.line(p.serverLevel(),p.getEyePosition(),hit.getLocation());
            }
        }else{
            if(u instanceof ServerPlayer p)origins.put(p,start);
            u.startUsingItem(h);
        }
        return InteractionResultHolder.sidedSuccess(u.getItemInHand(h),l.isClientSide);
    }
    public void onUseTick(Level l,LivingEntity e,ItemStack s,int left){
        if(e instanceof ServerPlayer p&&origins.containsKey(p)){
            var start=origins.get(p);
            Vec3 v=p.getLookAngle();
            if(v.horizontalDistance()<.01)return;
            row(p,start,v.scale(1/v.horizontalDistance()),72000-left);
        }
    }
}
