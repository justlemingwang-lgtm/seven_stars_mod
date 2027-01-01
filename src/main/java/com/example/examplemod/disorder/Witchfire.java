package com.example.examplemod.disorder;

import com.example.examplemod.entity.SkillEffectEntity;
import com.example.examplemod.registry.ModEffects;
import com.example.examplemod.skill.Skill;
import com.example.examplemod.skill.SkillManager;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;

@Mod.EventBusSubscriber(modid="sevenstars")
public enum Witchfire implements Skill {
    ART;
    private static final String LEARNED="SevenStarsWitchfire";
    private static final Map<ServerPlayer,Channel> CHANNELS=new WeakHashMap<>();
    private static final class Channel {
        int ticks,successive;
        UUID victim;
    }
    public String id(){return "witchfire";}
    public int tier(){return 6;}
    public Component displayName(){return Component.translatable("skill.sevenstars.witchfire");}
    public Component description(){return Component.translatable("skill.sevenstars.witchfire.desc");}
    public ItemStack icon(){return new ItemStack(DisorderCombat.FIRE_ICON.get());}
    public List<ItemStack> unlockCost(){return List.of();}
    public int qiCost(){return 48;}
    public int cooldownTicks(){return 260;}
    public static boolean completed(ServerPlayer p){return p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getBoolean(LEARNED);}
    static void reward(ServerPlayer p){
        var n=p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        n.putBoolean(LEARNED,true);p.getPersistentData().put(Player.PERSISTED_NBT_TAG,n);
        if(SkillManager.grantSkillDirect(p,ART.id()))p.displayClientMessage(Component.translatable("message.sevenstars.witchfire_learned"),true);
    }
    public static boolean busy(ServerPlayer p){return CHANNELS.containsKey(p);}
    public boolean cast(ServerPlayer p){
        CHANNELS.put(p,new Channel());
        p.playSound(SoundEvents.BLAZE_SHOOT,.8f,.7f);
        return true;
    }
    static void interrupt(ServerPlayer p){
        if(CHANNELS.remove(p)==null)return;
        for(var effect:List.of(MobEffects.BLINDNESS,MobEffects.CONFUSION,MobEffects.WEAKNESS,ModEffects.FRAGILE.get()))
            p.addEffect(new MobEffectInstance(effect,100,0,false,false,true));
        p.playSound(SoundEvents.FIRE_EXTINGUISH,.85f,.6f);
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent e){CHANNELS.remove(e.getEntity());}
    @SubscribeEvent public static void dimension(PlayerEvent.PlayerChangedDimensionEvent e){CHANNELS.remove(e.getEntity());}
    @SubscribeEvent public static void update(TickEvent.PlayerTickEvent e){
        if(e.phase!=TickEvent.Phase.END||!(e.player instanceof ServerPlayer p))return;
        var ch=CHANNELS.get(p);
        if(ch==null)return;
        if(!p.isAlive()||p.isSpectator()||p.isBlocking()||com.example.examplemod.qi.QiManager.collapsed(p) || p.hasEffect(ModEffects.TREMBLING.get())){
            CHANNELS.remove(p);return;
        }
        if(ch.ticks%5==0) pulse(p,ch);
        if(++ch.ticks>=40)CHANNELS.remove(p);
    }
    private static void pulse(ServerPlayer p,Channel ch){
        var from=p.getEyePosition();
        var hit=SkillEffectEntity.trace(p,from,from.add(p.getLookAngle().scale(14)),.45);
        Rift.show(p,Rift.Kind.JET,from.add(0,-.25,0),hit.getLocation(),6);
        if(!(hit instanceof EntityHitResult er)||!(er.getEntity() instanceof LivingEntity t)||!Rift.canHit(p,t)){
            ch.successive=0;return;
        }
        int iframe=t.invulnerableTime;
        t.invulnerableTime=0;
        if(!SkillManager.applySkillDamage(p,t,5)){
            t.invulnerableTime=iframe;ch.successive=0;return;
        }
        if(!busy(p))return;
        if(!t.getUUID().equals(ch.victim)){ch.victim=t.getUUID();ch.successive=0;}
        if(++ch.successive==4){
            if(t instanceof ServerPlayer player)DisorderCombat.seal(player);
            else com.example.examplemod.balance.Balance.seal(t);
        }
        SkillManager.applySkillQiDrain(p,t,8);
    }
}
