package com.example.examplemod.light;

import com.example.examplemod.qi.QiManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import static com.example.examplemod.light.Radiance.*;

import com.example.examplemod.entity.*;
import com.example.examplemod.registry.ModEffects;
import com.example.examplemod.skill.*;
import com.example.examplemod.stage2.*;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import com.example.examplemod.entity.SkillEffectEntity;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;

@Mod.EventBusSubscriber(modid="sevenstars")
public enum SunArt implements Skill {
    RAY("radiant_wave",20,12,SkillRank.NORMAL),
    SUN("holy_sun",0,440,SkillRank.MEDIUM),
    STAR("star_beam",72,240,SkillRank.ULTIMATE);
    private final String key;
    private final int cost,cd;
    private final SkillRank rank;
    SunArt(String key,int cost,int cd,SkillRank rank){this.key=key;this.cost=cost;this.cd=cd;this.rank=rank;}
    public static SunArt at(SkillRank rank){return rank==SkillRank.MEDIUM?SUN:rank==SkillRank.ULTIMATE?STAR:RAY;}
    public String id(){return key;}
    public SkillRank rank(){return rank;}
    public SkillSeries series(){return SkillSeries.RADIANCE;}
    public boolean unlocksSeries(){return false;}
    public int tier(){return 5;}
    public int qiCost(){return cost;}
    public int cooldownTicks(){return cd;}
    public Component displayName(){return Component.translatable("skill.sevenstars."+key);}
    public Component description(){return Component.translatable("skill.sevenstars."+key+".desc");}
    public ItemStack icon(){return new ItemStack((this==SUN?CORE:this==STAR?LENS:SHARD).get());}
    public List<ItemStack> unlockCost(){return List.of();}
    public boolean cast(ServerPlayer p){
        if(this==SUN)sun(p,12,120);
        else if(this==RAY)LightWaveProjectileEntity.castBeam(p,8,9,16,SkillEffectEntity.Art.RAY);
        return true;
    }
    public static boolean reward(ServerPlayer p){
        return reward(p,p.getInventory()::placeItemBackInInventory);
    }
    static boolean reward(ServerPlayer p,java.util.function.Consumer<ItemStack> give){
        var data=SkillManager.getData(p).orElseThrow();
        if(data.isUnlocked(RAY.id()))return false;
        for(var art:values())data.unlock(art.id());
        SkillManager.sync(p);
        give.accept(new ItemStack(CORE.get()));
        give.accept(new ItemStack(INGOT.get(),4));
        p.displayClientMessage(Component.translatable("message.sevenstars.sun_reward"),false);
        return true;
    }
    static void sun(LivingEntity owner,int radius,int ticks){
        var l=(ServerLevel)owner.level();
        boolean mobCast=owner instanceof LightMob;
        owner.addEffect(new MobEffectInstance(ModEffects.QI_SURGE.get(),ticks,3,false,false,true));
        if (owner instanceof Player)
            owner.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE,200,2,false,false,true));
        else owner.getPersistentData().putLong("SevenStarsSun",l.getGameTime()+ticks);
        for(var e:l.getEntitiesOfClass(LivingEntity.class,owner.getBoundingBox().inflate(radius))){
            if(e==owner||!e.isAlive()||e.isSpectator()||e.distanceToSqr(owner)>radius*radius)continue;
            if(e.getPersistentData().getLong("SevenStarsSunPulse")<=l.getGameTime()){
                QiManager.addQi(e,12);
                e.getPersistentData().putLong("SevenStarsSunPulse",l.getGameTime()+80);
            }
            e.addEffect(new MobEffectInstance(ModEffects.QI_SURGE.get(),ticks,1,false,false,true));
            if(e instanceof LightMob m&&m.boss()&&owner instanceof ServerPlayer p)m.support(p);

        }
        if(mobCast)return;
        SkillEffectEntity.spawn(owner, SkillEffectEntity.Art.SUN, owner.position(), radius);
        l.playSound(null,owner.blockPosition(),net.minecraft.sounds.SoundEvents.BEACON_ACTIVATE,net.minecraft.sounds.SoundSource.PLAYERS,1,1.4f);
    }
    @SubscribeEvent public static void protection(LivingHurtEvent event){
        var e=event.getEntity();
        if(!(e instanceof Player)&&e.getPersistentData().getLong("SevenStarsSun")>e.level().getGameTime()
                &&!event.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_EFFECTS))
            event.setAmount(event.getAmount()*.8f);
    }
    static void ring(ServerLevel l, Vec3 center, double radius) {
        SkillEffectEntity.at(l, SkillEffectEntity.Art.SUN_WIND, center, radius, 0);
    }
    static Vec3 clip(LivingEntity e,Vec3 start,Vec3 end){
        return e.level().clip(new ClipContext(start,end,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,e)).getLocation();
    }
    static void line(ServerLevel l, Vec3 start, Vec3 end, boolean bright) {
        SkillEffectEntity.path(l, bright ? SkillEffectEntity.Art.RAY : SkillEffectEntity.Art.AIM, start, end);
    }
    static List<LivingEntity> along(LivingEntity owner,Vec3 start,Vec3 end,double width){
        var hits=owner.level().getEntitiesOfClass(LivingEntity.class,new AABB(start,end).inflate(width),
                e->e!=owner&&e.isAlive()&&!e.isSpectator()&&!e.isAlliedTo(owner)
                &&(e.getBoundingBox().inflate(width).contains(start)||e.getBoundingBox().inflate(width).clip(start,end).isPresent())
                &&owner.hasLineOfSight(e));
        hits.sort(Comparator.comparingDouble(e->e.distanceToSqr(start)));
        return hits;
    }
    record Charge(long end,ServerLevel level,Vec3 aim){}
    private static final Map<ServerPlayer,Charge> WIND=new WeakHashMap<>();
    public static boolean busy(ServerPlayer p){return WIND.containsKey(p);}
    public static void begin(ServerPlayer p){WIND.put(p,new Charge(p.level().getGameTime()+18,p.serverLevel(),p.getLookAngle()));}
    @SubscribeEvent public static void windup(TickEvent.PlayerTickEvent event){
        if(event.phase!=TickEvent.Phase.END||!(event.player instanceof ServerPlayer p))return;
        var charge=WIND.get(p);
        if(charge==null)return;
        var l=p.serverLevel();
        long left=charge.end-l.getGameTime();
        boolean stop=QiManager.collapsed(p) || p.hasEffect(ModEffects.TREMBLING.get())||!p.isAlive()||p.isShiftKeyDown()||charge.level!=l;
        if(!stop&&left>0){
            if(left>=5)WIND.put(p,new Charge(charge.end,l,p.getLookAngle()));
            else if (left==4) line(l,p.getEyePosition(),clip(p,p.getEyePosition(),p.getEyePosition().add(charge.aim.scale(18))),false);
            if(left%3==0)ring(l,p.position().add(0,1,0),left/12.);
            return;
        }
        WIND.remove(p);
        boolean fire=!stop&&QiManager.consumeQi(p,STAR.qiCost());
        if(!SkillManager.hasCooldownOverride(p)){
            int ticks=fire?240:40;
            SkillManager.getData(p).ifPresent(d->d.setCooldown(STAR.id(),l.getGameTime()+ticks));
            SkillDisableManager.setCooldown(p,STAR.id(),ticks);
        }
        if(!fire)return;
        Vec3 start=p.getEyePosition(),end=clip(p,start,start.add(charge.aim.scale(18)));
        SkillEffectEntity.beam(p, SkillEffectEntity.Art.SUNBURST,start,end);
        int count=0;
        try(var attack=com.example.examplemod.relic.TrialAttack.begin()){
            for(var t:along(p,start,end,.75)){
                float dmg=count==0?22:14;
                if(t instanceof TormentedWraithEntity w&&w.isManifested())dmg*=1.5f;
                if(!SkillManager.applySkillDamage(p,t,dmg))continue;
                SkillManager.applySkillQiDrain(p,t,count==0?48:24);
                if(t instanceof Player player)SkillDisableManager.disableSkill(player,SkillIds.TRIANGLE,160);
                if(++count==5)break;
            }
        }
    }
}
