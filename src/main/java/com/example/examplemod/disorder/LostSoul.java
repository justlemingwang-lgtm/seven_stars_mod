package com.example.examplemod.disorder;

import com.example.examplemod.entity.SkillEffectEntity;
import com.example.examplemod.entity.SkillEffectEntity.Art;
import com.example.examplemod.registry.ModEffects;
import net.minecraft.sounds.*;
import net.minecraft.world.effect.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import static com.example.examplemod.disorder.IslandLife.*;

/** Only the tomb spirits hover. The sorcerer inverts the player's view. */
public final class LostSoul extends Monster {
    private int attack,hover,chant,curse;
    private Vec3 wander,aim;
    public LostSoul(EntityType<? extends LostSoul> type,Level w){
        super(type,w);setNoGravity(type!=WALKER.get()&&type!=MAGE.get());xpReward=type==ANCIENT.get()?13:6;
    }
    @Override public MobType getMobType(){return getType()==WALKER.get()||getType()==MAGE.get()?MobType.UNDEFINED:MobType.UNDEAD;}
    @Override protected float getStandingEyeHeight(Pose pose,EntityDimensions size){
        if(getType()==WALKER.get())return .46f;
        return size.height*.82f;
    }
    @Override protected void registerGoals(){
        targetSelector.addGoal(1,new HurtByTargetGoal(this));
        targetSelector.addGoal(2,new NearestAttackableTargetGoal<>(this,Player.class,true));
        goalSelector.addGoal(6,new LookAtPlayerGoal(this,Player.class,12));
        goalSelector.addGoal(7,new RandomLookAroundGoal(this));
        if(getType()==WALKER.get()||getType()==MAGE.get()){
            goalSelector.addGoal(0,new FloatGoal(this));
            if(getType()==WALKER.get())goalSelector.addGoal(1,new MeleeAttackGoal(this,1.08,false));
            else goalSelector.addGoal(1,new SpellPosition());
            goalSelector.addGoal(4,new WaterAvoidingRandomStrollGoal(this,.91,42));
        }
    }
    private final class SpellPosition extends Goal {
        SpellPosition(){setFlags(java.util.EnumSet.of(Flag.MOVE,Flag.LOOK));}
        @Override public boolean canUse(){return getTarget()!=null&&getTarget().isAlive();}
        @Override public void stop(){getNavigation().stop();chant=0;setAggressive(false);}
        @Override public boolean requiresUpdateEveryTick(){return true;}
        @Override public void tick(){
            var enemy=getTarget();
            if(enemy==null)return;
            getLookControl().setLookAt(enemy,40,35);
            lookAt(enemy,32,35);
            if(chant>0){getNavigation().stop();return;}
            if(!hasLineOfSight(enemy)||distanceToSqr(enemy)>14*14){
                if(getNavigation().isDone()||tickCount%12==0)getNavigation().moveTo(enemy,1.06);
            }else if(distanceToSqr(enemy)<25&&attack>8){
                if(tickCount%10==0){
                    var away=net.minecraft.world.entity.ai.util.DefaultRandomPos.getPosAway(LostSoul.this,7,3,enemy.position());
                    if(away!=null)getNavigation().moveTo(away.x,away.y,away.z,1.1);
                }
            }else getNavigation().stop();
        }
    }
    @Override public boolean causeFallDamage(float d,float m,net.minecraft.world.damagesource.DamageSource s){
        return (getType()==WALKER.get()||getType()==MAGE.get())&&super.causeFallDamage(d,m,s);
    }
    @Override public boolean doHurtTarget(Entity e){
        if(!hasLineOfSight(e))return false;
        boolean hit=super.doHurtTarget(e);
        if(hit&&getType()==BURNING.get())e.setSecondsOnFire(4);
        if(hit&&e instanceof LivingEntity victim&&getType()==ANCIENT.get()){
            victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,50,1));
            SkillEffectEntity.spawn(this,Art.WISP,e.position(),1);
        }
        return hit;
    }
    @Override public void aiStep(){
        super.aiStep();
        if(level().isClientSide||isNoAi()||getType()==WALKER.get())return;
        if(getType()==MAGE.get()&&isNoGravity())setNoGravity(false);
        if(attack>0)attack--;
        if(curse>0)curse--;
        var target=getTarget();
        boolean mage=getType()==MAGE.get();
        if(target==null||!target.isAlive()){
            chant=0;setAggressive(false);
            if(mage)return;
            if(--hover<=0||horizontalCollision||wander==null){
                hover=50+random.nextInt(70);
                double y=0;
                for(int h=1;h<=7;h++){
                    if(!level().isEmptyBlock(blockPosition().below(h))){y=1.5-h;break;}
                }
                wander=position().add(random.nextInt(9)-4,y,random.nextInt(9)-4);
            }
            fly(wander.subtract(position()),.058);
            return;
        }
        getLookControl().setLookAt(target,45,45);
        var d=target.position().subtract(position());
        if(mage){
            if(attack==0&&d.length()<20&&hasLineOfSight(target)){
                if(chant++==0){
                    aim=target.getBoundingBox().getCenter();setAggressive(true);
                    SkillEffectEntity.spawn(this,Art.FOCUS,getEyePosition(),1.1);
                    playSound(SoundEvents.EVOKER_PREPARE_ATTACK,.8f,1.38f);
                }
                if(chant==16){
                    setAggressive(false);attack=45;chant=0;swing(net.minecraft.world.InteractionHand.MAIN_HAND);
                    var end=SkillEffectEntity.blockHit(this,getEyePosition(),aim).getLocation();
                    SkillEffectEntity.beam(this,Art.RAY,getEyePosition(),end);
                    if(target.getBoundingBox().inflate(.42).contains(end)&&target.hurt(damageSources().indirectMagic(this,this),6)
                            &&target instanceof Player&&curse<=0
                            &&!target.hasEffect(ModEffects.INVERTED.get())){
                        target.addEffect(new MobEffectInstance(ModEffects.INVERTED.get(),70,0,false,false,true));curse=200;
                    }
                }
            }else{chant=0;setAggressive(false);}
            return;
        }
        fly(d.add(0,.25+.22*Math.sin(.11*tickCount),0),getType()==ANCIENT.get()?.14:.19);
        if(attack==0&&d.length()<2.12&&hasLineOfSight(target)){
            swing(net.minecraft.world.InteractionHand.MAIN_HAND);doHurtTarget(target);attack=32;
        }
    }
    private void fly(Vec3 delta,double speed){
        setDeltaMovement(getDeltaMovement().scale(.54).add(delta.normalize().scale(.62*speed)));
        if(delta.horizontalDistance()>.1&&getTarget()==null){
            setYRot((float)Math.toDegrees(Math.atan2(-delta.x,delta.z)));yBodyRot=getYRot();
        }
    }
}
