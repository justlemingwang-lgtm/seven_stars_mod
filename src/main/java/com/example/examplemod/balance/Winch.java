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

import com.example.examplemod.skill.*;
import net.minecraft.tags.*;
import net.minecraft.world.entity.monster.Strider;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;

@Mod.EventBusSubscriber(modid="sevenstars")
public class Winch extends CrossbowItem {
    Winch(){super(new Item.Properties().durability(465));}
    public InteractionResultHolder<ItemStack> use(Level l,Player p,InteractionHand hand){
        var s=p.getItemInHand(hand);
        if(!isCharged(s)){
            if(p.isShiftKeyDown()){
                if(!l.isClientSide){
                    boolean hook=!s.getOrCreateTag().getBoolean("Hook");
                    s.getTag().putBoolean("Hook",hook);
                    Road.msg(p,hook?"hook_on":"hook_off");
                }
                return InteractionResultHolder.sidedSuccess(s,l.isClientSide);
            }
            if(s.hasTag()&&s.getTag().getBoolean("Hook")){
                if(p instanceof ServerPlayer sp && p.pick(24,1,false) instanceof BlockHitResult hit && hit.getType()==HitResult.Type.BLOCK){
                    BlockPos pos=hit.getBlockPos();
                    BlockState state=l.getBlockState(pos);
                    if((state.is(BlockTags.WOODEN_BUTTONS)||state.is(Road.SWITCH.get()))&&Road.allowed(sp,sp.serverLevel(),pos)
                            && !net.minecraftforge.common.ForgeHooks.onRightClickBlock(p,hand,pos,hit).isCanceled()){
                        state.use(l,p,hand,hit);
                        Road.line(sp.serverLevel(),p.getEyePosition(),hit.getLocation());
                        s.hurtAndBreak(1,p,e->e.broadcastBreakEvent(hand));
                    }
                }
                return InteractionResultHolder.sidedSuccess(s,l.isClientSide);
            }
        }
        return super.use(l,p,hand);
    }
    @SubscribeEvent public static void compass(PlayerInteractEvent.RightClickBlock ev){
        Player p=ev.getEntity();
        var s=ev.getItemStack(); var l=p.level(); var pos=ev.getPos();
        if(l.dimension()!=Level.NETHER || !s.is(Items.COMPASS) || !p.isShiftKeyDown()
                || s.hasTag()&&s.getTag().contains("LodestonePos")&&!s.getTag().contains("Road"))return;
        if(!l.getBlockState(pos).is(Road.DOCK.get()) && !(l.getBlockState(pos).is(Blocks.OBSIDIAN)
                && BlockPos.betweenClosedStream(pos.offset(-1,-1,-1),pos.offset(1,1,1)).anyMatch(q->l.getBlockState(q).is(Blocks.NETHER_PORTAL))))return;
        ev.setCanceled(true);
        ev.setCancellationResult(InteractionResult.sidedSuccess(l.isClientSide));
        if(!(p instanceof ServerPlayer sp) || !(p.isCreative()||SkillManager.getData(sp).map(d->d.isSeriesUnlocked(SkillSeries.IRON_CHAIN)).orElse(false)))return;
        if(p.getCooldowns().isOnCooldown(Items.COMPASS))return;
        p.getCooldowns().addCooldown(Items.COMPASS,30);
        boolean water=s.getOrCreateTag().getBoolean("Road");
        String id=water?"three_basin_sluice":"balance_foundry";
        var target=RoadMap.find(sp.serverLevel(),pos,id);
        if(target==null){Road.msg(p,"no_road");return;}
        ItemStack result=s.getCount()==1?s:s.split(1);
        var tag=result.getOrCreateTag();
        tag.putBoolean("Road",!water);
        tag.putString("LodestoneDimension","minecraft:the_nether");
        tag.putBoolean("LodestoneTracked",false);
        tag.put("LodestonePos",NbtUtils.writeBlockPos(target));
        if(result!=s)net.minecraftforge.items.ItemHandlerHelper.giveItemToPlayer(p,result);
        Road.msg(p,id,target.getY());
    }
    @SubscribeEvent public static void ferry(TickEvent.PlayerTickEvent e){
        if(e.phase!=TickEvent.Phase.END || !(e.player instanceof ServerPlayer p))return;
        var data=p.getPersistentData();
        if(!(p.getVehicle() instanceof Strider) || !p.getItemBySlot(EquipmentSlot.FEET).is(Road.BOOTS.get())){
            if(data.getLong("Disembark")>p.level().getGameTime() && p.isShiftKeyDown()&&!p.isPassenger()&&!p.getCooldowns().isOnCooldown(Road.BOOTS.get())){
                Vec3 v=p.getLookAngle().multiply(1,0,1).normalize().scale(.64);
                p.setDeltaMovement(v.x,.69,v.z);
                p.hurtMarked=true;
                p.getCooldowns().addCooldown(Road.BOOTS.get(),100);
            }
            data.remove("Disembark");
            return;
        }
        data.putLong("Disembark",p.level().getGameTime()+4);
        if(p.tickCount%20==0){
            var l=p.serverLevel();
            for(int x=-24;x<=24;x++)for(int z=-24;z<=24;z++)for(int y=-4;y<=6;y++){
                BlockPos q=p.blockPosition().offset(x,y,z);
                if(l.hasChunkAt(q)&&q.closerThan(p.blockPosition(),25)&&l.getBlockState(q).is(Road.DOCK.get())
                        &&l.isEmptyBlock(q.above())&&l.isEmptyBlock(q.above(2))){
                    Road.line(l,p.getEyePosition(),Vec3.atCenterOf(q.above()));return;
                }
            }
        }
    }
}
