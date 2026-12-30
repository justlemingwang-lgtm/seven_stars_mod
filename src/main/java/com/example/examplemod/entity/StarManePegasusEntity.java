package com.example.examplemod.entity;

import com.example.examplemod.qi.QiManager;
import com.example.examplemod.skill.SkillManager;
import com.example.examplemod.skill.PegasusDash;
import com.example.examplemod.registry.ModItems;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.PlayerRideableJumping;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class StarManePegasusEntity extends PathfinderMob implements PlayerRideableJumping {
    private long nextStepTime;
    private long pacifiedUntil;

    public StarManePegasusEntity(EntityType<? extends StarManePegasusEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 28.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.34D)
                .add(Attributes.FOLLOW_RANGE, 18.0D)
                .add(Attributes.ATTACK_DAMAGE, 3.0D);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.35D));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 1.0D));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (isVehicle()) return;
        LivingEntity target = getLastHurtByMob();
        if (target != null && target.isAlive() && tickCount >= nextStepTime && level().getGameTime() > pacifiedUntil) {
            if (QiManager.consumeQi(this, 20)) {
                nextStepTime = tickCount + 120;
                Vec3 away = position().subtract(target.position()).normalize();
                if (away.lengthSqr() < 0.001D) {
                    away = getLookAngle();
                }
                PegasusDash.move(this, away, 4.0D + random.nextDouble() * 2.0D, false);
                if (distanceTo(target) < 2.4F && hasLineOfSight(target)) {
                    if (!SkillManager.hurtWithExplicitQi(target, damageSources().mobAttack(this), 4.0F)) return;
                    SkillManager.applyCombatQiDrain(target, 8);
                    target.knockback(0.35D, getX() - target.getX(), getZ() - target.getZ());
                }
            }
        }
    }

    public void pacify(int ticks) {
        pacifiedUntil = level().getGameTime() + ticks;
        nextStepTime = Math.max(nextStepTime, tickCount + ticks);
    }

    private static final EntityDataAccessor<Optional<UUID>> OWNER =
            SynchedEntityData.defineId(StarManePegasusEntity.class, EntityDataSerializers.OPTIONAL_UUID);
    private int flight;
    private int launch;

    @Override protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(OWNER,Optional.empty());
    }

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        entityData.get(OWNER).ifPresent(id->tag.putUUID("Owner",id));
    }

    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if(tag.hasUUID("Owner")) entityData.set(OWNER,Optional.of(tag.getUUID("Owner")));
    }

    @Override public InteractionResult mobInteract(Player player, InteractionHand hand) {
        var item=player.getItemInHand(hand);
        var owner=entityData.get(OWNER);
        if(item.is(ModItems.STAR_MANE_APPLE.get()) && (owner.isEmpty() || owner.get().equals(player.getUUID()))) {
            if(!level().isClientSide()) {
                if(!player.isCreative()) item.shrink(1);
                entityData.set(OWNER,Optional.of(player.getUUID()));
                setPersistenceRequired();
                pacify(160);
                heal(10);
                level().broadcastEntityEvent(this,(byte)7);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        if(item.isEmpty() && !player.isShiftKeyDown() && owner.filter(player.getUUID()::equals).isPresent() && !isVehicle()) {
            if(!level().isClientSide()) {
                getNavigation().stop();
                player.startRiding(this);
            }
            return InteractionResult.sidedSuccess(level().isClientSide());
        }
        return super.mobInteract(player, hand);
    }

    @Override public void handleEntityEvent(byte id) {
        if(id!=7) {super.handleEntityEvent(id);return;}
        for(int i=0;i<8;i++) level().addParticle(net.minecraft.core.particles.ParticleTypes.HEART,
                getRandomX(1),getY()+1.6,getRandomZ(1),0,.04,0);
    }
    @Override public LivingEntity getControllingPassenger() {
        return getFirstPassenger() instanceof Player p && entityData.get(OWNER).filter(p.getUUID()::equals).isPresent()?p:null;
    }
    @Override public boolean causeFallDamage(float height,float amount,DamageSource source){return false;}
    @Override public boolean canJump(){ return isVehicle() && onGround() && flight==0; }
    @Override public void onPlayerJump(int power){if(canJump() && power>=0) launch=Math.min(60,24+power*36/100);}
    @Override public void handleStartJump(int power){onPlayerJump(power);}
    @Override public void handleStopJump(){}
    @Override protected Vec3 getRiddenInput(Player p,Vec3 input) {
        return new Vec3(p.xxa*.55,0,p.zza<0?p.zza*.4:p.zza);
    }
    @Override protected float getRiddenSpeed(Player p){return (float)getAttributeValue(Attributes.MOVEMENT_SPEED);}
    @Override protected void tickRidden(Player p,Vec3 input) {
        setRot(p.getYRot(),p.getXRot()*.4F);
        yRotO=yHeadRot=yBodyRot=getYRot();
        fallDistance=0;
        p.fallDistance=0;
        if(launch>0 && onGround()){
            flight=launch;
            launch=0;
            setDeltaMovement(getDeltaMovement().x,.58,getDeltaMovement().z);
        } else if(onGround()) flight=0;
        else if(flight>0) {
            double lift=-Math.sin(Math.toRadians(p.getXRot()))*.42;
            Vec3 forward=Vec3.directionFromRotation(0,p.getYRot()).scale(input.z*.5);
            setDeltaMovement(forward.x,lift,forward.z);
            flight--;
        } else if(getDeltaMovement().y<-.4) setDeltaMovement(getDeltaMovement().multiply(1,0,1).add(0,-.4,0));
    }

    @Override protected void removePassenger(net.minecraft.world.entity.Entity passenger) {
        super.removePassenger(passenger);
        flight=launch=0;
    }
}
