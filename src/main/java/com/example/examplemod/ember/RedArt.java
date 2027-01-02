package com.example.examplemod.ember;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.entity.SkillEffectEntity.Art;
import com.example.examplemod.entity.SkillEffectEntity;
import com.example.examplemod.registry.ModEffects;
import com.example.examplemod.relic.TrialAttack;
import com.example.examplemod.skill.*;
import com.example.examplemod.skill.SkillManager;
import java.util.*;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import static com.example.examplemod.ember.Embers.*;

@Mod.EventBusSubscriber(modid=ExampleMod.MODID)
public enum RedArt implements Skill {
    BITE("red_bite",SkillRank.NORMAL,14,28),
    RUSH("red_rush",SkillRank.MEDIUM,30,120),
    CRASH("red_crash",SkillRank.ULTIMATE,64,440);

    private final String name;
    private final SkillRank rank;
    private final int qi,cd;
    RedArt(String id,SkillRank rank,int qi,int cd){name=id;this.rank=rank;this.qi=qi;this.cd=cd;}
    public String id(){return name;}
    public int tier(){return 5;}
    public SkillSeries series(){return SkillSeries.RED_DRAGON;}
    public SkillRank rank(){return rank;}
    public Component displayName(){return Component.translatable("skill.sevenstars."+name);}
    public Component description(){return Component.translatable("skill.sevenstars."+name+".desc");}
    public ItemStack icon(){return new ItemStack((this==BITE?FANG:this==RUSH?SCALE:REVERSE).get());}
    public int qiCost(){return qi;}
    public int cooldownTicks(){return cd;}
    public List<ItemStack> unlockCost(){return List.of();}
    public static void grant(ServerPlayer p){
        grant(p,p.getInventory()::placeItemBackInInventory);
    }
    static void grant(ServerPlayer p,java.util.function.Consumer<ItemStack> give){
        CompoundTag tag=p.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if(!tag.getBoolean("sevenstars_red_victory")){
            tag.putBoolean("sevenstars_red_victory",true);
            p.getPersistentData().put(Player.PERSISTED_NBT_TAG,tag);
            give.accept(new ItemStack(REVERSE.get()));
            give.accept(new ItemStack(SCALE.get(),4));
            p.displayClientMessage(Component.translatable("message.sevenstars.red_reward"),false);
        }
        SkillManager.grantSkillDirect(p,BITE.id());
    }
    private static final Map<ServerPlayer,Cast> ACTIVE=new WeakHashMap<>();
    private record Cast(RedArt skill,long start,Vec3 point,UUID attack,Set<UUID> struck,net.minecraft.resources.ResourceKey<Level> dimension){}
    public static boolean busy(ServerPlayer p){return ACTIVE.containsKey(p);}
    private static Vec3 aim(ServerPlayer p){
        var hit=p.pick(12,1,false);
        if(!(hit instanceof BlockHitResult b)||hit.getType()!=HitResult.Type.BLOCK||b.getDirection()!=Direction.UP)return null;
        return b.getLocation().add(0,.05,0);
    }
    public boolean canCast(ServerPlayer p){
        return !p.isPassenger() && !p.isSleeping() && (this!=CRASH || aim(p)!=null
                || com.example.examplemod.disorder.CinderMaze.standing(p));
    }
    public boolean cast(ServerPlayer p){
        if(com.example.examplemod.disorder.CinderMaze.ignite(p))return true;
        if(this==BITE){
            Vec3 a=p.getEyePosition();
            var end=SkillEffectEntity.blockHit(p,a,a.add(p.getLookAngle().scale(4))).getLocation();
            SkillEffectEntity.beam(p,Art.JAWS,a,end);
            var target=SkillEffectEntity.trace(p,a,end,.64);
            if(target instanceof EntityHitResult hit && hit.getEntity() instanceof LivingEntity living && enemy(p,living))
                strike(p,living,12,Set.of());
            p.serverLevel().playSound(null,p.blockPosition(),SoundEvents.RAVAGER_ATTACK,SoundSource.PLAYERS,.8f,1.4f);
            return true;
        }
        Vec3 goal=this==RUSH?p.getLookAngle().multiply(1,0,1).normalize():aim(p);
        if(goal==null)return false;
        ACTIVE.put(p,new Cast(this,p.level().getGameTime(),goal,TrialAttack.currentOrNew(),new HashSet<>(),p.level().dimension()));
        SkillEffectEntity.spawn(p,Art.POUNCE,p.position(),2);
        return true;
    }
    private static boolean enemy(ServerPlayer p,LivingEntity e){
        return e!=p && e.isAlive() && !e.isSpectator() && !p.isAlliedTo(e) && p.hasLineOfSight(e)
                && !(e instanceof TamableAnimal a && a.isOwnedBy(p))
                && (!(e instanceof Player other) || !other.isCreative() && p.canHarmPlayer(other));
    }
    private static boolean strike(ServerPlayer p,LivingEntity e,float damage,Set<UUID> previous){
        boolean second=previous.contains(e.getUUID());
        int old=e.invulnerableTime;
        if(second)e.invulnerableTime=0;
        try {
            // A physical spell is not a vanilla left click. It must not consume a primed balance strike.
            return SkillManager.hurtWithExplicitQi(e,p.damageSources().mobAttack(p),damage);
        } finally {if(second)e.invulnerableTime=Math.max(e.invulnerableTime,old);}
    }
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent event){
        if(event.phase!=TickEvent.Phase.END||!(event.player instanceof ServerPlayer p))return;
        var cast=ACTIVE.get(p);
        if(cast==null)return;
        int t=(int)(p.level().getGameTime()-cast.start);
        if(!p.isAlive()||p.isSpectator()||p.isPassenger()||p.level().dimension()!=cast.dimension||t<0||t>65
                ||com.example.examplemod.qi.QiManager.collapsed(p) || p.hasEffect(ModEffects.TREMBLING.get())||p.isUsingItem()&&p.getUseItem().canPerformAction(net.minecraftforge.common.ToolActions.SHIELD_BLOCK)){
            ACTIVE.remove(p);return;
        }
        try(var attack=TrialAttack.resume(cast.attack)){
            if(cast.skill==RUSH){
                if(t<9)return;
                Vec3 start=p.position(),end=start;
                for(int i=1;i<=28;i++){
                    Vec3 step=cast.point.scale(i*.25);
                    var box=p.getBoundingBox().move(step);
                    if(!p.level().getWorldBorder().isWithinBounds(box)||!p.level().noCollision(p,box))break;
                    end=start.add(step);
                    for(var e:p.level().getEntitiesOfClass(LivingEntity.class,box.inflate(.56),e->enemy(p,e)))
                        if(!cast.struck.contains(e.getUUID())&&strike(p,e,9,Set.of()))cast.struck.add(e.getUUID());
                }
                p.connection.teleport(end.x,end.y,end.z,p.getYRot(),p.getXRot());
                SkillEffectEntity.path(p.level(),Art.MAW,start.add(0,1,0),end.add(0,1,0));
                for(var e:p.level().getEntitiesOfClass(LivingEntity.class,p.getBoundingBox().inflate(1.65),e->enemy(p,e)))
                    if(strike(p,e,10,cast.struck)){e.push(0,.48,0);e.hurtMarked=true;}
                ACTIVE.remove(p);
                return;
            }
            if(t<25){
                if(t%6==0)SkillEffectEntity.at(p.level(),Art.EMBER_MARK,cast.point,3,0);
                return;
            }
            if(t==25)AdvancedSkillStateManager.addFallProtection(p,48);
            Vec3 gap=cast.point.subtract(p.position());
            if(t<36&&!p.horizontalCollision&&!(t>29&&p.onGround())){
                p.setDeltaMovement(gap.x/(36-t),t<29?.61:gap.y/(36-t),gap.z/(36-t));
                p.hurtMarked=true;p.fallDistance=0;
                if(t%3==1)SkillEffectEntity.spawn(p,Art.POUNCE,p.position(),2.4);
                return;
            }
            if(!p.onGround() && t<49){p.setDeltaMovement(0,-1.25,0);p.hurtMarked=true;return;}
            ACTIVE.remove(p);
            if(!p.onGround())return;
            SkillEffectEntity.spawn(p,Art.RED_SLAM,p.position(),6);
            for(var e:p.level().getEntitiesOfClass(LivingEntity.class,p.getBoundingBox().inflate(6),e->enemy(p,e)))
                if(p.distanceToSqr(e)<=36)strike(p,e,p.distanceToSqr(e)<=9?36:18,Set.of());
            p.serverLevel().playSound(null,p.blockPosition(),SoundEvents.ANVIL_LAND,SoundSource.PLAYERS,1,.6f);
        }
    }
}
