package com.example.examplemod.hunt;

import com.example.examplemod.entity.SkillEffectEntity;
import com.example.examplemod.qi.QiManager;
import com.example.examplemod.skill.SkillManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class Hunter extends Monster {
    private int recovery=24, rush;
    private Vec3 heading=Vec3.ZERO;

    public Hunter(EntityType<? extends Hunter> type,Level level) { super(type,level); }
    public static AttributeSupplier.Builder attributes(EntityType<?> type) {
        boolean dog=type==Hunt.DOG.get(), heavy=type==Hunt.CULTIST.get();
        return createMonsterAttributes().add(Attributes.MAX_HEALTH,dog?16:heavy?36:24)
                .add(Attributes.ATTACK_DAMAGE,dog?5:heavy?6:3).add(Attributes.MOVEMENT_SPEED,dog?.34:.27)
                .add(Attributes.ARMOR,heavy?5:1).add(Attributes.FOLLOW_RANGE,36);
    }
    @Override protected void registerGoals() {
        goalSelector.addGoal(0,new FloatGoal(this));
        if(getType()==Hunt.DOG.get()) goalSelector.addGoal(1,new LeapAtTargetGoal(this,.32F));
        goalSelector.addGoal(2,new MeleeAttackGoal(this,1,true));
        goalSelector.addGoal(6,new WaterAvoidingRandomStrollGoal(this,.8));
        goalSelector.addGoal(7,new LookAtPlayerGoal(this,Player.class,10));
        targetSelector.addGoal(1,new NearestAttackableTargetGoal<>(this,Player.class,true));
        targetSelector.addGoal(2,new NearestAttackableTargetGoal<>(this,IronGolem.class,true));
    }
    @Override public MobType getMobType() { return getType()==Hunt.DOG.get()?MobType.UNDEFINED:MobType.ILLAGER; }

    private void hit(LivingEntity victim,float damage,int drain) {
        if(SkillManager.hurtWithExplicitQi(victim,damageSources().indirectMagic(this,this),damage))
            SkillManager.drain(null,victim,drain,0);
    }

    @Override protected void customServerAiStep() {
        super.customServerAiStep();
        if(recovery>0) recovery--;
        var t=getTarget();
        if(t==null || !t.isAlive() || getType()==Hunt.DOG.get()){rush=0;return;}
        var l=(ServerLevel)level();
        double distance=distanceTo(t);
        if(rush>0) {
            getNavigation().stop();
            rush--;
            if (rush%2==0) SkillEffectEntity.path(l, SkillEffectEntity.Art.RUSH, position(), position().add(heading));
            if(horizontalCollision || !onGround()) {rush=0;return;}
            if(getBoundingBox().inflate(.65).intersects(t.getBoundingBox()) && hasLineOfSight(t)){
                rush=0;
                hit(t,7,14);
                t.knockback(.7,-heading.x,-heading.z);
                setDeltaMovement(Vec3.ZERO);
            } else setDeltaMovement(heading.scale(.72));
            return;
        }
        if(!hasLineOfSight(t) || distance>16) return;
        boolean melee=getType()==Hunt.CULTIST.get();
        if(!melee && distance<11 && distance>3) getNavigation().stop();
        if(recovery>0) return;
        if(melee) {
            if(distance>8 || !onGround() || !QiManager.consumeQi(this,15)) return;
            recovery=64;
            if(distance<=2.6) {
                swing(InteractionHand.MAIN_HAND);
                SkillEffectEntity.beam(this,SkillEffectEntity.Art.CLAW,getEyePosition(),t.getBoundingBox().getCenter());
                hit(t,6,12);
            } else {
                heading=t.position().subtract(position()).multiply(1,0,1).normalize();
                rush=11;
            }
            return;
        }
        boolean illusion=getType()==Hunt.MIRAGE.get(), warlock=getType()==Hunt.WARLOCK.get();
        if(!QiManager.consumeQi(this,illusion?24:warlock?16:8)) return;
        recovery=illusion?156:warlock?56:42;
        swing(InteractionHand.MAIN_HAND);
        SkillEffectEntity.beam(this,SkillEffectEntity.Art.HEX,getEyePosition(),t.getBoundingBox().getCenter());
        if(illusion) {
            t.addEffect(new MobEffectInstance(MobEffects.BLINDNESS,50,0,false,false,true));
            t.addEffect(new MobEffectInstance(MobEffects.CONFUSION,100,0,false,false,true));
            SkillEffectEntity.cue(t, SkillEffectEntity.Art.MIRAGE, t.position(), 1.35, 0);
        } else if(warlock){
            t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,35,0,false,false,true));
            hit(t,5,16);
        } else hit(t,3,6);
    }
}
