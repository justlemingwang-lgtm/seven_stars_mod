package com.example.examplemod.disorder;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.entity.SkillEffectEntity;
import com.example.examplemod.entity.SkillEffectEntity.Art;
import com.example.examplemod.qi.QiManager;
import com.example.examplemod.registry.ModEffects;
import com.example.examplemod.relic.TrialAttack;
import com.example.examplemod.skill.*;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundHurtAnimationPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid=ExampleMod.MODID)
public enum QuakeArt implements Skill {
    FISSURE("earthquake",SkillRank.NORMAL,16,36,8,3,6,Art.FISSURE),
    FAULT("fault_uplift",SkillRank.MEDIUM,32,110,9,16,36,Art.FAULT),
    CATACLYSM("earthshaker",SkillRank.ULTIMATE,66,440,20,28,65,Art.EARTHQUAKE);

    private final String key;
    private final SkillRank rank;
    private final int cost,cooldown,range,damage,drain;
    private final Art visual;
    QuakeArt(String key,SkillRank rank,int cost,int cooldown,int range,int damage,int drain,Art visual){
        this.key=key;this.rank=rank;this.cost=cost;this.cooldown=cooldown;
        this.range=range;this.damage=damage;this.drain=drain;this.visual=visual;
    }
    public String id(){return key;}
    public int tier(){return 6;}
    public SkillSeries series(){return SkillSeries.EARTHQUAKE;}
    public SkillRank rank(){return rank;}
    public Component displayName(){return Component.translatable("skill.sevenstars."+key);}
    public Component description(){return Component.translatable("skill.sevenstars."+key+".desc");}
    public ItemStack icon(){
        return new ItemStack((this==FISSURE?Disorder.QUAKE_SCROLL:this==FAULT?ResonancePress.PRINT:Disorder.SEISMIC_CORE).get());
    }
    public int qiCost(){return cost;}
    public int cooldownTicks(){return cooldown;}
    public List<ItemStack> unlockCost(){return List.of(new ItemStack(Disorder.QUAKE_SCROLL.get()));}

    private static final Map<ServerPlayer,Wave> ACTIVE=new WeakHashMap<>();
    private static final Map<ServerPlayer,Long> SHAKING=new WeakHashMap<>();
    public static boolean busy(ServerPlayer p){return ACTIVE.containsKey(p);}
    public boolean canCast(ServerPlayer p){return !p.isPassenger()&&!p.isSleeping()&&floor(p)!=null;}
    private static Vec3 floor(ServerPlayer p){
        var hit=SkillEffectEntity.blockHit(p,p.position().add(0,.4,0),p.position().add(0,-2,0));
        return hit.getType()==HitResult.Type.BLOCK?hit.getLocation():null;
    }
    public boolean cast(ServerPlayer player){
        Vec3 start=floor(player);
        if(start==null)return false;
        ACTIVE.put(player,new Wave(this,player,start));
        player.swing(InteractionHand.MAIN_HAND,true);
        return true;
    }

    /** A cast has a fixed heading. Four pulses share hit counts but each has its own contact set. */
    static final class Wave {
        final QuakeArt art;
        final UUID attack=TrialAttack.currentOrNew();
        final ResourceKey<Level> dimension;
        final Vec3 origin,forward,right;
        final float yaw;
        final Set<UUID> touched=new HashSet<>(),conductors=new HashSet<>();
        final Map<UUID,Integer> hits=new HashMap<>();
        int age;
        Vec3 last;
        Wave(QuakeArt art,ServerPlayer caster,Vec3 origin){
            this.art=art;
            this.origin=origin;
            dimension=caster.level().dimension();
            yaw=caster.getYRot();
            forward=Vec3.directionFromRotation(0,yaw);
            right=new Vec3(forward.z,0,-forward.x);
        }
        boolean advance(ServerPlayer player){
            int tick=age++;
            int pulse=art==FISSURE?tick/5:0;
            int step=art==FISSURE?tick%5*2:tick;
            if(step==0){
                last=origin;
                touched.clear();
                player.serverLevel().playSound(null,BlockPos.containing(origin),
                        art==CATACLYSM?SoundEvents.WARDEN_SONIC_BOOM:SoundEvents.DEEPSLATE_BREAK,
                        SoundSource.PLAYERS,art==FISSURE?.9F:1.5F,.65F+pulse*.12F);
            }
            for(int i=0;i<(art==FISSURE?2:1)&&step+i<art.range;i++){
                if(!propagate(player,step+i+1))break;
            }
            return art==FISSURE?age<19:age<art.range;
        }

        // Follow one-block changes in elevation. A wall or a missing ledge ends this pulse.
        private boolean propagate(ServerPlayer player,int distance){
            if(last==null)return false;
            var level=player.serverLevel();
            Vec3 next=last.add(forward);
            if(!level.hasChunkAt(BlockPos.containing(next))||!level.getWorldBorder().isWithinBounds(BlockPos.containing(next))){
                last=null;return false;
            }
            var hit=SkillEffectEntity.blockHit(player,next.add(0,1.1,0),next.add(0,-1.45,0));
            if(hit.getType()!=HitResult.Type.BLOCK||hit.isInside()||hit.getDirection()!=net.minecraft.core.Direction.UP
                    ||hit.getLocation().y>last.y+1.001){
                last=null;return false;
            }
            last=hit.getLocation();
            double width=switch(art){
                case FISSURE->1.45;
                case FAULT->1.35+distance*.36;
                case CATACLYSM->2.6+distance*.19;
            };
            SkillEffectEntity.groundWave(level,art.visual,last,width,yaw,distance+age);
            if(art!=FISSURE&&distance%4==0)level.playSound(null,BlockPos.containing(last),
                    SoundEvents.DEEPSLATE_BREAK,SoundSource.PLAYERS,1.4F,.57F);
            double height=art==CATACLYSM?3.5:2.3;
            var box=new AABB(last,last.add(0,height,0)).inflate(width+1,.45,width+1);
            for(var target:level.getEntitiesOfClass(LivingEntity.class,box,e->Rift.canHit(player,e)&&e.isAttackable())){
                if(touched.contains(target.getUUID()))continue;
                var offset=target.position().subtract(last);
                double radius=target.getBbWidth()*.5;
                if(Math.abs(offset.dot(forward))>.65+radius||Math.abs(offset.dot(right))>width+radius
                        ||!player.hasLineOfSight(target))continue;
                touched.add(target.getUUID());
                strike(player,target);
            }
            return true;
        }
        private void strike(ServerPlayer player,LivingEntity target){
            UUID id=target.getUUID();
            boolean followup=hits.containsKey(id);
            int old=target.invulnerableTime;
            if(followup)target.invulnerableTime=0;
            try{
                if(!SkillManager.applySkillDamage(player,target,art.damage))return;
            }finally{
                if(followup)target.invulnerableTime=Math.max(old,target.invulnerableTime);
            }
            int count=hits.merge(id,1,Integer::sum);
            if(target instanceof Warform piece&&!piece.fire()&&!piece.echo()){
                Warform helm=piece.conductor();
                if(conductors.add(helm.getUUID()))helm.sealWithQuake();
                if(piece.fallen())return;
            }
            if(!target.isAlive())return;
            SkillManager.applySkillQiDrain(player,target,art.drain);
            if(art==FAULT){
                target.push(forward.x*.24,.72,forward.z*.24);
                target.hurtMarked=true;
            }else if(art==CATACLYSM||count==4){
                int ticks=art==CATACLYSM?100:30;
                target.addEffect(new MobEffectInstance(ModEffects.TREMBLING.get(),ticks,0,false,false,true));
                if(art==CATACLYSM){
                    target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS,400,0,false,false,true));
                    if(target instanceof ServerPlayer victim)SHAKING.put(victim,victim.level().getGameTime()+ticks);
                }
            }
        }
    }

    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent event){
        if(event.phase!=TickEvent.Phase.END||!(event.player instanceof ServerPlayer player))return;
        Long until=SHAKING.get(player);
        if(until!=null){
            long left=until-player.level().getGameTime();
            // Send only the vanilla camera impulse. No repeated damage, armor wear or Qi penalties.
            if(left<=0||!player.isAlive()||!player.hasEffect(ModEffects.TREMBLING.get()))SHAKING.remove(player);
            else if(left%10==0&&left<100)
                player.connection.send(new ClientboundHurtAnimationPacket(player.getId(),left%20==0?40:-40));
        }
        Wave wave=ACTIVE.get(player);
        if(wave==null)return;
        if(!player.isAlive()||player.isSpectator()||player.level().dimension()!=wave.dimension
                ||QiManager.collapsed(player)||player.hasEffect(ModEffects.TREMBLING.get())
                ||player.isUsingItem()&&player.getUseItem().canPerformAction(ToolActions.SHIELD_BLOCK)){
            ACTIVE.remove(player);return;
        }
        try(var ignored=TrialAttack.resume(wave.attack)){
            if(!wave.advance(player))ACTIVE.remove(player);
        }
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent event){
        ACTIVE.remove(event.getEntity());
        SHAKING.remove(event.getEntity());
    }
}
