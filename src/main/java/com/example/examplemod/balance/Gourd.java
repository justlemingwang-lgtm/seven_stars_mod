package com.example.examplemod.balance;

import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.*;
import java.util.*;

import net.minecraft.world.level.material.*;
import net.minecraftforge.fluids.*;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.event.level.BlockEvent;
import static net.minecraftforge.fluids.capability.IFluidHandler.FluidAction.*;

@Mod.EventBusSubscriber(modid="sevenstars")
public final class Gourd extends Item {
    Gourd(){super(Road.single().fireResistant());}
    public int getUseDuration(ItemStack s){return 72000;}
    private static final Map<ServerPlayer,Pump> pumps=new WeakHashMap<>();
    private static final class Pump{
        final ArrayDeque<BlockPos> next=new ArrayDeque<>();
        final Set<BlockPos> visited=new HashSet<>();
        final Fluid fluid;
        final BlockPos origin;
        Pump(BlockPos q,Fluid f){origin=q;fluid=f;next.add(q);visited.add(q);}
    }
    @SubscribeEvent public static void freeze(BlockEvent.CreateFluidSourceEvent e){
        pumps.forEach((p,pump)->{
            if(p.level()==e.getLevel() && p.isUsingItem() && pump.visited.contains(e.getPos()))
                e.setResult(net.minecraftforge.eventbus.api.Event.Result.DENY);
        });
    }
    private static CompoundTag contents(ItemStack s){return s.getOrCreateTagElement("Fluids");}
    private static String key(Fluid f){return ForgeRegistries.FLUIDS.getKey(f).toString();}
    private static Fluid selected(ItemStack s){
        return ForgeRegistries.FLUIDS.getValue(ResourceLocation.tryParse(s.getOrCreateTag().getString("Selected")));
    }
    private static void report(Player p,ItemStack s){
        Fluid f=selected(s);
        Road.msg(p,s.getTag().getBoolean("Pour")?"pour":"pump",f==null?"-":f.getFluidType().getDescription(),f==null?0:contents(s).getInt(key(f)));
    }
    public static void transfer(ItemStack s,IFluidHandler tank){
        var tag=contents(s);
        if(s.getTag().getBoolean("Pour")){
            var f=selected(s);
            if(f==null || tag.getInt(key(f))<=0)return;
            int n=tag.getInt(key(f));
            tag.putInt(key(f),n-tank.fill(new FluidStack(f,n),EXECUTE));
        }else{
            var sample=tank.drain(Integer.MAX_VALUE,SIMULATE);
            if(sample.isEmpty() || sample.hasTag())return;
            String k=key(sample.getFluid());
            int n=tag.getInt(k);
            sample.setAmount(Math.min(sample.getAmount(),Integer.MAX_VALUE-n));
            if(sample.isEmpty())return;
            var got=tank.drain(sample,EXECUTE);
            tag.putInt(k,n+got.getAmount());
            s.getTag().putString("Selected",k);
        }
    }
    public InteractionResult onItemUseFirst(ItemStack s,UseOnContext c){
        var p=c.getPlayer();
        if(p==null)return InteractionResult.PASS;
        var tank=FluidUtil.getFluidHandler(c.getLevel(),c.getClickedPos(),c.getClickedFace()).resolve();
        if(tank.isPresent()&&!p.isShiftKeyDown()){
            if(p instanceof ServerPlayer sp && Road.allowed(sp,sp.serverLevel(),c.getClickedPos())){
                transfer(s,tank.get());report(p,s);
            }
            return InteractionResult.sidedSuccess(c.getLevel().isClientSide);
        }
        return use(c.getLevel(),p,c.getHand()).getResult();
    }
    public InteractionResultHolder<ItemStack> use(Level l,Player p,InteractionHand h){
        var s=p.getItemInHand(h);
        if(p.isShiftKeyDown()){
            if(!l.isClientSide){
                var t=s.getOrCreateTag();
                boolean pour=!t.getBoolean("Pour");
                t.putBoolean("Pour",pour);
                if(!pour){
                    var keys=contents(s).getAllKeys().stream().filter(k->contents(s).getInt(k)>0).sorted().toList();
                    if(!keys.isEmpty())t.putString("Selected",keys.get((keys.indexOf(t.getString("Selected"))+1)%keys.size()));
                }
                report(p,s);
            }
        }else p.startUsingItem(h);
        return InteractionResultHolder.sidedSuccess(s,l.isClientSide);
    }
    public boolean shouldCauseReequipAnimation(ItemStack a,ItemStack b,boolean slot){return slot||a.getItem()!=b.getItem();}
    public boolean canContinueUsing(ItemStack a,ItemStack b){return a.is(b.getItem());}
    public void releaseUsing(ItemStack s,Level l,LivingEntity e,int left){pumps.remove(e);}
    public void onUseTick(Level l,LivingEntity e,ItemStack s,int left){
        if(!(e instanceof ServerPlayer p))return;
        var level=p.serverLevel();
        boolean pour=s.getOrCreateTag().getBoolean("Pour");
        var hit=(BlockHitResult)p.pick(32,1,!pour);
        var q=hit.getBlockPos();
        var t=contents(s);
        if(pour){
            Fluid f=selected(s);
            if(!(f instanceof FlowingFluid flow) || t.getInt(key(f))<1000 || hit.getType()==HitResult.Type.MISS)return;
            q=q.relative(hit.getDirection());
            if(!Road.allowed(p,level,q)||!l.getBlockState(q).canBeReplaced()||l.getFluidState(q).isSource())return;
            var state=flow.getSource(false).createLegacyBlock();
            if(!state.isAir() && !(l.dimensionType().ultraWarm()&&f==Fluids.WATER)&&l.setBlockAndUpdate(q,state))
                t.putInt(key(f),t.getInt(key(f))-1000);
        }else{
            Pump a=pumps.get(p);
            if(a==null || a.next.isEmpty() || !p.position().closerThan(Vec3.atCenterOf(a.origin),40)){
                if(!(l.getFluidState(q).getType() instanceof FlowingFluid f))return;
                a=new Pump(q,f.getSource());pumps.put(p,a);
            }
            String k=key(a.fluid);
            for(int n=0;n<384&&!a.next.isEmpty()&&t.getInt(k)<=Integer.MAX_VALUE-1000;n++){
                BlockPos b=a.next.removeFirst();
                if(!Road.allowed(p,level,b)||!b.closerThan(a.origin,32))continue;
                var fs=l.getFluidState(b);
                if(!fs.getType().isSame(a.fluid)||!(l.getBlockState(b).getBlock() instanceof LiquidBlock))continue;
                if(!l.setBlock(b,Blocks.AIR.defaultBlockState(),3))continue;
                if(fs.isSource())t.putInt(k,t.getInt(k)+1000);
                s.getTag().putString("Selected",k);
                for(Direction d:Direction.values())if(a.visited.add(b.relative(d)))a.next.addLast(b.relative(d));
            }
            if(!a.next.isEmpty() && left%5==0)Road.line(level,p.getEyePosition(),Vec3.atCenterOf(a.next.peek()));
        }
        if(left%4==0)report(p,s);
    }
}
