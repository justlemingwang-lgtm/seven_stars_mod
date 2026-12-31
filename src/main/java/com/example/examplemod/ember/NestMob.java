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
    private final NestMovement movement = new NestMovement(this);
    private int rest, stunned;
    private BlockPos post;
    private boolean spawnChecked;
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
    public void stagger(){
        stunned=60;
        entityData.set(WIND,0);
        movement.stop();
    }
    private boolean eligible(Player p){
        if(!p.isAlive() || p.isCreative() || p.isSpectator() || !canAttack(p)
                || post.distToCenterSqr(p.position()) > 19*19)return false;
        if(whelp() && p.isShiftKeyDown() && distanceToSqr(p)>4 && p!=getLastHurtByMob())return false;
        return distanceToSqr(p)<=(whelp()?12*12:24*24);
    }
    private Player selectEnemy(ServerLevel level){
        // An attack belongs to its original target, even if a different player walks closer.
        if(getTarget() instanceof Player p && eligible(p))return p;
        return level.getNearestPlayer(getX(),getY(),getZ(),whelp()?9:22,
                e->e instanceof Player p && eligible(p) && hasLineOfSight(p));
    }
    @Override public void tick(){
        super.tick();
        if(!(level() instanceof ServerLevel l)||!isAlive()||isNoAi())return;
        if(!spawnChecked){
            spawnChecked=true;
            if(movement.freeBuriedGuard(l) && post!=null)post=blockPosition();
        }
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
        if(stunned>0){stunned--;return;}
        if(movement.returnToPost(post,18)){
            entityData.set(WIND,0);
            return;
        }
        var p=selectEnemy(l);
        if(getTarget()!=p)entityData.set(WIND,0);
        if(p==null){
            movement.patrol(post,whelp()?5:7);
            return;
        }
        movement.target(p);
        getLookControl().setLookAt(p,45,45);
        double d=distanceTo(p);
        if(wind()>0){
            int t=wind()-1;entityData.set(WIND,t);
            if(mage()&&t%6==0)SkillEffectEntity.at(l,Art.EMBER_MARK,mark,2,0);
            if(t!=0)return;
            rest=plate()?25:whelp()?22:mage()?38:16;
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
        int price=getType()==MAGUS.get()?24:10;
        boolean spell=mage() && QiManager.getQi(this)>=price;
        double reach=spell?14:whelp()?4.2:plate()?2.5:mage()?2:3.8;
        if(!hasLineOfSight(p)||d>reach){
            movement.approach(p.position(),whelp()?1.28:1.15);
            return;
        }
        if(rest>0){
            if(spell || d<2.5)movement.flank(p,post,spell);
            else movement.approach(p.position(),1.04);
            return;
        }
        // Low Qi changes the choice once per decision, not once per tick.
        if(spell && QiManager.getQi(this)*3< QiManager.getMaxQi(this) && random.nextInt(3)!=0){
            rest=12;
            movement.flank(p,post,true);
            return;
        }
        movement.stop();
        lookAt(p,180,90);
        if(mage()&&(!spell||!QiManager.consumeQi(this,price))){
            if(d<=2){p.hurt(damageSources().mobAttack(this),3);rest=18;}
            return;
        }
        if(whelp())setDeltaMovement(p.position().subtract(position()).normalize().scale(.49).add(0,.33,0));
        mark=p.position();
        entityData.set(WIND,mage()?19:plate()?24:whelp()?8:13);
    }
    @Override public void addAdditionalSaveData(CompoundTag tag){
        super.addAdditionalSaveData(tag);
        if(post!=null)tag.putLong("Roost",post.asLong());
        tag.putBoolean("RoostChecked",spawnChecked);
    }
    @Override public void readAdditionalSaveData(CompoundTag tag){
        super.readAdditionalSaveData(tag);
        if(tag.contains("Roost"))post=BlockPos.of(tag.getLong("Roost"));
        spawnChecked=tag.getBoolean("RoostChecked");
    }
}
