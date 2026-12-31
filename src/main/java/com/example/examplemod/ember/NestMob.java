package com.example.examplemod.ember;

import com.example.examplemod.entity.SkillEffectEntity.Art;
import com.example.examplemod.entity.SkillEffectEntity;
import com.example.examplemod.qi.QiManager;
import com.example.examplemod.skill.SkillManager;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import static com.example.examplemod.ember.Embers.*;

public final class NestMob extends Monster {
    private static final EntityDataAccessor<Integer> WIND=SynchedEntityData.defineId(NestMob.class,EntityDataSerializers.INT);
    private int rest;
    private BlockPos post;
    private Vec3 mark;
    public NestMob(EntityType<? extends Monster> t,Level l){super(t,l);xpReward=6;}
    public static AttributeSupplier stats(int hp,int armor,int damage,double speed){
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,hp).add(Attributes.ARMOR,armor)
                .add(Attributes.ATTACK_DAMAGE,damage).add(Attributes.MOVEMENT_SPEED,speed).add(Attributes.FOLLOW_RANGE,24).build();
    }
    @Override protected void defineSynchedData(){super.defineSynchedData();entityData.define(WIND,0);}
    public int wind(){return entityData.get(WIND);}
    public boolean plate(){return getType()==PLATE.get();}
    public boolean whelp(){return getType()==WHELP.get();}
    public boolean mage(){return getType()==MAGUS.get()||getType()==NOVICE.get();}
    @Override public boolean hurt(DamageSource source,float amount){
        if(plate()&&rest<=0&&wind()==0 && source.getEntity() instanceof LivingEntity a
                && a.position().subtract(position()).normalize().dot(getLookAngle())>.45){
            if(a.getMainHandItem().getItem() instanceof AxeItem){rest=45;playSound(SoundEvents.SHIELD_BREAK,1,.8f);}
            else if(!source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_ARMOR)){
                playSound(SoundEvents.SHIELD_BLOCK,1,1);return false;
            }
        }
        if(mage() && wind()>0){rest=28;entityData.set(WIND,0);}
        return super.hurt(source,amount);
    }
    public void stagger(){rest=60;entityData.set(WIND,0);getNavigation().stop();}
    @Override public void tick(){
        super.tick();
        if(!(level() instanceof ServerLevel l)||!isAlive()||isNoAi())return;
        if(post==null){
            post=blockPosition();
            if(mage())QiManager.setMaxQi(this,getType()==MAGUS.get()?90:50,true);
            if(!whelp()){
                setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(mage()?Items.BLAZE_ROD:plate()?Items.IRON_AXE:Items.TRIDENT));
                setDropChance(EquipmentSlot.MAINHAND,0);
                if(plate()){setItemSlot(EquipmentSlot.OFFHAND,new ItemStack(Items.SHIELD));setDropChance(EquipmentSlot.OFFHAND,0);}
            }
        }
        if(rest>0)rest--;
        if(post.distToCenterSqr(position())>15*15){
            if(tickCount%20==0)getNavigation().moveTo(post.getX()+.5,post.getY(),post.getZ()+.5,1);
            entityData.set(WIND,0);return;
        }
        var p=l.getNearestPlayer(this,whelp()?8:20);
        if(p==null||p.isCreative()||p.isSpectator()||p.isShiftKeyDown()&&whelp()&&distanceTo(p)>2){
            getNavigation().stop();entityData.set(WIND,0);return;
        }
        double d=distanceTo(p);
        if(wind()>0){
            int t=wind()-1;entityData.set(WIND,t);
            if(mage()&&t%6==0)SkillEffectEntity.at(l,Art.EMBER_MARK,mark,2,0);
            if(t!=0)return;
            rest=plate()?32:whelp()?30:mage()?56:20;
            if(mage()){
                boolean master=getType()==MAGUS.get();
                Vec3 dir=mark.subtract(position()).multiply(1,0,1).normalize();
                if(master){
                    for(int k=-1;k<=1;k++){
                        var center=mark.add(dir.scale(k*2.8));
                        SkillEffectEntity.at(l,Art.CINDER,center,2,0);
                        for(var a:l.getEntitiesOfClass(Player.class,new AABB(center,center).inflate(1.6,2,1.6)))
                            if(hasLineOfSight(a)&&SkillManager.hurtWithExplicitQi(a,damageSources().indirectMagic(this,this),6))
                                SkillManager.applyCombatQiDrain(a,8);
                    }
                }else{
                    var end=mark.add(0,.94,0);
                    SkillEffectEntity.path(l,Art.MAW,getEyePosition(),end);
                    if(SkillEffectEntity.trace(this,getEyePosition(),end,.4) instanceof EntityHitResult hit
                            && hit.getEntity() instanceof Player victim && victim.hurt(damageSources().indirectMagic(this,this),4))victim.setSecondsOnFire(2);
                }
            }else{
                swing(InteractionHand.MAIN_HAND);
                if(plate())SkillEffectEntity.at(l,Art.RED_SLAM,position(),2.5,0);
                else SkillEffectEntity.beam(this,Art.JAWS,getEyePosition(),mark.add(0,1,0));
                if(d<=(plate()?2.8:whelp()?2.25:4.3)&&hasLineOfSight(p)
                        &&(plate()||p.position().distanceToSqr(mark)<3))doHurtTarget(p);
            }
            return;
        }
        getLookControl().setLookAt(p,45,45);lookAt(p,45,45);
        boolean spell=mage() && (QiManager.getQi(this)*3>QiManager.getMaxQi(this)||random.nextInt(3)==0);
        if(!hasLineOfSight(p)||d>(spell?14:whelp()?4.2:plate()?2.5:mage()?2:3.8)){
            if(tickCount%8==0)getNavigation().moveTo(p,1.1);return;
        }
        getNavigation().stop();
        if(rest>0)return;
        if(mage()&&(!spell||!QiManager.consumeQi(this,getType()==MAGUS.get()?24:10))){
            if(d<=2){p.hurt(damageSources().mobAttack(this),3);rest=24;}
            return;
        }
        if(whelp())setDeltaMovement(p.position().subtract(position()).normalize().scale(.49).add(0,.33,0));
        mark=p.position();
        entityData.set(WIND,mage()?19:plate()?24:whelp()?8:13);
    }
    @Override public void addAdditionalSaveData(CompoundTag tag){super.addAdditionalSaveData(tag);if(post!=null)tag.putLong("Roost",post.asLong());}
    @Override public void readAdditionalSaveData(CompoundTag tag){super.readAdditionalSaveData(tag);if(tag.contains("Roost"))post=BlockPos.of(tag.getLong("Roost"));}
}
