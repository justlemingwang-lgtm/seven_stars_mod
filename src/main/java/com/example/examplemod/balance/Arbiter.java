package com.example.examplemod.balance;

import com.example.examplemod.qi.QiManager;
import com.example.examplemod.skill.SkillManager;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public class Arbiter extends Monster {
    private static final EntityDataAccessor<Integer> STANCE=SynchedEntityData.defineId(Arbiter.class,EntityDataSerializers.INT);
    private int wind,rest,guardDelay;

    public Arbiter(EntityType<? extends Arbiter> type,Level level) {
        super(type,level);
        xpReward=36;
        setPersistenceRequired();
    }
    public static AttributeSupplier.Builder attributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,116).add(Attributes.MOVEMENT_SPEED,.29)
                .add(Attributes.ARMOR,13).add(Attributes.KNOCKBACK_RESISTANCE,.45)
                .add(Attributes.ATTACK_DAMAGE,8).add(Attributes.FOLLOW_RANGE,26);
    }
    @Override protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(STANCE,0);
    }
    public int stance(){return entityData.get(STANCE);}
    @Override protected void registerGoals() {
        goalSelector.addGoal(0,new FloatGoal(this));
        goalSelector.addGoal(4,new WaterAvoidingRandomStrollGoal(this,.7));
        goalSelector.addGoal(5,new LookAtPlayerGoal(this,Player.class,12));
        targetSelector.addGoal(1,new HurtByTargetGoal(this));
        targetSelector.addGoal(2,new NearestAttackableTargetGoal<>(this,Player.class,true));
    }
    @Override protected void customServerAiStep() {
        super.customServerAiStep();
        if(rest>0)rest--;
        if(guardDelay>0)guardDelay--;
        var t=getTarget();
        if(t==null || !t.isAlive()) {wind=0; entityData.set(STANCE,0);return;}
        var s=Balance.state(this);
        long now=level().getGameTime();
        double d=distanceTo(t);
        getLookControl().setLookAt(t,45,45);
        if(wind>0){
            getNavigation().stop();
            int art=stance();
            if(art==3 && s.getLong("sealed")>now){wind=0;rest=35;entityData.set(STANCE,0);return;}
            if(wind>9) lookAt(t,45,45);
            ((ServerLevel)level()).sendParticles(art==3?ParticleTypes.GLOW:ParticleTypes.WAX_ON,getX(),getY()+1.45,getZ(),4,.4,.25,.4,.01);
            if(--wind==0) {
                entityData.set(STANCE,0);
                rest=art==3?66:34;
                if(art==3 && QiManager.consumeQi(this,BalanceArt.FIST.qiCost())) {
                    Balance.fist(this);
                    s.putInt("shield",0);
                } else if(d<3.55 && hasLineOfSight(t)) {
                    swing(InteractionHand.MAIN_HAND);
                    var hit=Balance.strike(QiManager.getQi(this),QiManager.getQi(t));
                    if(art==2 && QiManager.consumeQi(this,hit.cost())) {
                        if(SkillManager.hurtWithExplicitQi(t,damageSources().mobAttack(this),7*hit.multiplier())){
                            Balance.seal(t);
                            SkillManager.applyCombatQiDrain(t,hit.drain());
                        }
                    } else doHurtTarget(t);
                }
            }
            return;
        }
        if(s.getLong("guard")>now){getNavigation().stop();lookAt(t,45,45);return;}
        entityData.set(STANCE,0);
        if(d>2.4 || !hasLineOfSight(t))getNavigation().moveTo(t,1.05);
        if(rest>0 || !hasLineOfSight(t))return;
        boolean magic=QiManager.getQi(this)>=BalanceArt.SCALE.qiCost() && (QiManager.getQi(this)*3>=QiManager.getMaxQi(this) || random.nextInt(4)==0);
        if(s.getInt("shield")>0 && d<=5.5 && magic && QiManager.getQi(this)>=BalanceArt.FIST.qiCost()){
            wind=26;entityData.set(STANCE,3);
            playSound(SoundEvents.BEACON_ACTIVATE,1,1.6f);
        } else if(guardDelay==0 && d<=5 && s.getLong("sealed")<=now) {
            boolean strong=s.getInt("charges")>=2;
            Balance.guard(this,strong);
            entityData.set(STANCE,1);
            rest=strong?22:17;guardDelay=75;
        } else if(d<=3.1) {
            boolean scale=magic && random.nextBoolean();
            wind=scale?17:9;entityData.set(STANCE,scale?2:4);
            playSound(SoundEvents.CHAIN_HIT,1,scale?.6f:1.5f);
        }
    }
}
