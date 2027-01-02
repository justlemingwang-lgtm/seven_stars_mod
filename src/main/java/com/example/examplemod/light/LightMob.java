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

import com.example.examplemod.skill.SkillManager;
import com.example.examplemod.event.BossImpact;
import com.example.examplemod.registry.ModEffects;
import com.example.examplemod.stage2.*;
import com.example.examplemod.balance.Balance;
import net.minecraft.network.syncher.*;
import net.minecraft.nbt.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.sounds.*;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import java.util.*;
import org.joml.Vector3f;

public final class LightMob extends Monster {
    enum Action{
        IDLE(0,0),STAFF(9,0),BURST(7,14),WEIGH(13,com.example.examplemod.balance.BalanceArt.SCALE.qiCost()),CHOP(9,12),CHAIN(11,18),
        SWEEP(13,0),RAY(14,20),BLESS(24,0),THRUST(17,0),SLAM(24,0),BEAM(20,32),
        WHEEL(48,84),RETURN(22,26),RAIN(30,58),SUN(40,0),WALL(40,72),PHASE(80,0),
        RUSH(12,0),PLUNGE(12,44),VERDICT(48,72);
        final int wind,cost;
        Action(int wind,int cost){this.wind=wind;this.cost=cost;}
    }
    private static final EntityDataAccessor<Integer> STUN=SynchedEntityData.defineId(LightMob.class,EntityDataSerializers.INT),
        MOVE=SynchedEntityData.defineId(LightMob.class,EntityDataSerializers.INT),
        START=SynchedEntityData.defineId(LightMob.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<BlockPos> HUB=SynchedEntityData.defineId(LightMob.class,EntityDataSerializers.BLOCK_POS);
    // MOVE drives combat, MOTION also covers the existing recovery delay.
    private static final EntityDataAccessor<Integer> MOTION=SynchedEntityData.defineId(LightMob.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> FIRED=SynchedEntityData.defineId(LightMob.class,EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> ECLIPSE=SynchedEntityData.defineId(LightMob.class,EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Vector3f> DIRECTION=SynchedEntityData.defineId(LightMob.class,EntityDataSerializers.VECTOR3),
        RELEASE=SynchedEntityData.defineId(LightMob.class,EntityDataSerializers.VECTOR3),
        IMPACT=SynchedEntityData.defineId(LightMob.class,EntityDataSerializers.VECTOR3),
        MARK=SynchedEntityData.defineId(LightMob.class,EntityDataSerializers.VECTOR3);
    final SunHunt hunt=new SunHunt(this);
    public static final int PENETRATION=50;
    final Set<UUID> fighters=new HashSet<>();
    final Map<UUID,Integer> lastHit=new HashMap<>(),hits=new HashMap<>();
    BlockPos origin,post;
    int away;
    private boolean phase,ready;
    private int wait,elapsed,burst,ward,solar,large,pattern;
    private Vec3 aim=Vec3.ZERO,point=Vec3.ZERO;
    private final ServerBossEvent bar=new com.example.examplemod.qi.QiBossEvent(this,getDisplayName(),BossEvent.BossBarColor.YELLOW,BossEvent.BossBarOverlay.NOTCHED_10);
    public LightMob(EntityType<? extends Monster> type,Level l){super(type,l);xpReward=boss()?180:12;}
    public boolean boss(){return getType()==BOSS.get();}
    boolean mage(){return getType()==MAGE.get();}
    static void stats(EntityAttributeCreationEvent event,EntityType<LightMob> t,int hp,int armor,double speed,int range,double resistance){
        event.put(t,Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,hp).add(Attributes.ARMOR,armor)
            .add(Attributes.ARMOR_TOUGHNESS,hp==480?8:0).add(Attributes.MOVEMENT_SPEED,speed)
            .add(Attributes.FOLLOW_RANGE,range).add(Attributes.KNOCKBACK_RESISTANCE,resistance).build());
    }
    public static void attributes(EntityAttributeCreationEvent e){
        stats(e,MAGE.get(),44,4,.26,22,.1);stats(e,GUARD.get(),84,13,.24,26,.45);stats(e,BOSS.get(),480,16,.28,48,.75);
    }
    protected void registerGoals(){
        targetSelector.addGoal(1,new HurtByTargetGoal(this,LightMob.class));
        targetSelector.addGoal(2,new NearestAttackableTargetGoal<>(this,Player.class,true));
    }
    public boolean checkSpawnRules(LevelAccessor l,MobSpawnType reason){
        if(reason!=MobSpawnType.SPAWNER)return super.checkSpawnRules(l,reason);
        if(post==null)return true;
        if(l.getNearestPlayer(getX(),getY(),getZ(),4,false)!=null)return false;
        return l.getEntitiesOfClass(LightMob.class,new AABB(origin).inflate(55,65,40),m->post.equals(m.post)&&m.isAlive()).size()<2;
    }
    protected void defineSynchedData(){
        super.defineSynchedData();
        entityData.define(STUN,0);entityData.define(MOVE,0);entityData.define(START,0);entityData.define(HUB,BlockPos.ZERO);
        entityData.define(MOTION,0);entityData.define(ECLIPSE,false);entityData.define(FIRED,false);
        entityData.define(DIRECTION,new Vector3f(0,0,1));entityData.define(RELEASE,new Vector3f());entityData.define(IMPACT,new Vector3f());
        entityData.define(MARK,new Vector3f());
    }
    int stun(){return entityData.get(STUN);}
    Action move(){return Action.values()[entityData.get(MOVE)];}
    int clock(){return (int)level().getGameTime()-entityData.get(START);}
    Vec3 center(){return Vec3.atBottomCenterOf(entityData.get(HUB));}
    Action motion(){return Action.values()[entityData.get(MOTION)];}
    boolean released(){return entityData.get(FIRED);}
    boolean eclipse(){return entityData.get(ECLIPSE);}
    Vec3 direction(){return new Vec3(entityData.get(DIRECTION));}
    Vec3 release(){return center().add(new Vec3(entityData.get(RELEASE)));}
    Vec3 impact(){return center().add(new Vec3(entityData.get(IMPACT)));}
    Vec3 mark(){return center().add(new Vec3(entityData.get(MARK)));}
    void mark(Vec3 p){entityData.set(MARK,p.subtract(center()).toVector3f());}
    @Override public boolean isNoGravity(){
        return super.isNoGravity()||elapsed>=Action.PLUNGE.wind&&entityData.get(MOVE)==Action.PLUNGE.ordinal();
    }
    private void lockStrike(Vec3 start,Vec3 end){
        // Relative offsets stay precise near the world border and do not follow the caster.
        entityData.set(FIRED,true);
        entityData.set(RELEASE,start.subtract(center()).toVector3f());
        entityData.set(IMPACT,end.subtract(center()).toVector3f());
    }
    void cancelMotion(){entityData.set(MOTION,0);}
    void support(ServerPlayer p){
        if(level().players().stream().anyMatch(other->fighters.contains(other.getUUID())&&other.distanceTo(p)<12&&other.getHealth()<other.getMaxHealth()))
            fighters.add(p.getUUID());
    }
    public void startSeenByPlayer(ServerPlayer p){super.startSeenByPlayer(p);if(boss())bar.addPlayer(p);}
    public void stopSeenByPlayer(ServerPlayer p){super.stopSeenByPlayer(p);bar.removePlayer(p);}
    public boolean hurt(DamageSource s,float amount){
        if(move()==Action.PHASE&&!s.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY))return false;
        if(boss()&&s.getEntity() instanceof ServerPlayer p)fighters.add(p.getUUID());
        boolean hit=super.hurt(s,amount);
        if(hit&&boss()&&s.getEntity() instanceof ServerPlayer p)hunt.remember(p);
        return hit;
    }
    public void die(DamageSource s){
        super.die(s);
        if(isAlive()||level().isClientSide)return;
        if(!boss()){cancelMotion();return;}
        if(origin!=null&&level().getBlockEntity(origin) instanceof Lamp.Heart h)h.victory(this);
        bar.removeAllPlayers();
    }
    void finish(int delay){entityData.set(MOVE,0);wait=delay;elapsed=0;}
    public boolean collapse(){
        if(boss()&&(ward>0||move()==Action.PHASE))return false;
        if(stun()==0){
            cancelMotion();
            if(boss())playSound(SoundEvents.GLASS_BREAK,1.5f,.54f);
            finish(6);getNavigation().stop();setTarget(null);
            entityData.set(STUN,com.example.examplemod.qi.QiCollapse.TICKS);
            if(boss())ward=300;
        }
        return true;
    }
    void begin(Action a,LivingEntity target){
        getNavigation().stop();elapsed=0;
        if(a==Action.WHEEL||a==Action.WALL)large=340;
        if(a==Action.WALL)lastHit.clear();
        if(a==Action.WHEEL){hits.clear();lastHit.clear();}
        if(a==Action.BURST)burst=2+random.nextInt(3);
        entityData.set(MOVE,a.ordinal());entityData.set(START,(int)level().getGameTime());
        face(target);
        entityData.set(FIRED,false);
        entityData.set(MOTION,a.ordinal());
        if(target==null)entityData.set(DIRECTION,getLookAngle().toVector3f());
        if(boss()){
            if(origin!=null)entityData.set(HUB,origin);
            hunt.begin(a,target);
            playSound(switch(a){
                case RUSH->SoundEvents.TRIDENT_RIPTIDE_2;
                case PLUNGE->SoundEvents.IRON_GOLEM_ATTACK;
                case VERDICT->SoundEvents.BELL_BLOCK;
                case THRUST->SoundEvents.SHIELD_BLOCK;
                case SLAM->SoundEvents.IRON_GOLEM_ATTACK;
                case SUN->SoundEvents.ENCHANTMENT_TABLE_USE;
                case RAIN->SoundEvents.AMETHYST_BLOCK_RESONATE;
                case RETURN->SoundEvents.TRIDENT_RIPTIDE_1;
                case WHEEL->SoundEvents.RESPAWN_ANCHOR_CHARGE;
                case WALL->SoundEvents.ILLUSIONER_MIRROR_MOVE;
                case PHASE->SoundEvents.BEACON_DEACTIVATE;
                default->SoundEvents.WARDEN_SONIC_CHARGE;
            },.95f,.78f);
        }else playSound(switch(a){
            case CHAIN->SoundEvents.CHAIN_PLACE;
            case BLESS->SoundEvents.BELL_BLOCK;
            case SWEEP,STAFF->SoundEvents.ARMOR_EQUIP_IRON;
            default->SoundEvents.AMETHYST_BLOCK_CHIME;
        },.7f,mage()?1.38f:.76f);
    }
    void face(LivingEntity t){
        if(t==null)return;
        lookAt(t,360,90);setYBodyRot(getYRot());setYHeadRot(getYRot());
        aim=t.getBoundingBox().getCenter().subtract(getEyePosition()).normalize();
        entityData.set(DIRECTION,aim.toVector3f());
    }
    Action choose(LivingEntity t){
        double d=distanceTo(t);
        int q=QiManager.getQi(this);
        boolean magic=q*3>=QiManager.getMaxQi(this)||random.nextInt(4)==0;
        if(mage()){
            if(d>5)return null;
            if(magic){
                if(d<3.2&&q>=Action.WEIGH.cost&&random.nextInt(3)==0)return Action.WEIGH;
                if(d<3&&q>=Action.CHOP.cost&&random.nextBoolean())return Action.CHOP;
                if(q>=Action.CHAIN.cost&&random.nextInt(3)==0)return Action.CHAIN;
                if(q>=Action.BURST.cost)return Action.BURST;
            }
            return d<2.8?Action.STAFF:null;
        }
        if(solar<=0&&level().getEntitiesOfClass(LightMob.class,getBoundingBox().inflate(10)).stream().anyMatch(
                m->QiManager.getQi(m)<QiManager.getMaxQi(m)*.45))return boss()?Action.SUN:Action.BLESS;
        if(!boss())return d<=3.5&&random.nextBoolean()?Action.SWEEP:
                d<=9&&magic&&q>=Action.RAY.cost?Action.RAY:d<=3.5?Action.SWEEP:null;
        // Do not spend several seconds attacking an empty crossing while fighting in an aisle.
        Vec3 field=t.position().subtract(center());
        if(magic&&large<=0&&field.horizontalDistance()<=22&&Math.abs(field.y)<4){
            Action fieldArt=phase&&(pattern%2==0||q<Action.WHEEL.cost)?Action.WALL:Action.WHEEL;
            if(q>=fieldArt.cost){if(phase)pattern++;return fieldArt;}
        }
        if(magic&&q>=Action.RAIN.cost&&field.lengthSqr()<=16.5*16.5&&random.nextInt(4)==0)return Action.RAIN;
        if(d<6&&random.nextBoolean())return Action.THRUST;
        if(d<9&&random.nextBoolean())return Action.SLAM;
        if(d<=24&&magic&&q>=Action.RETURN.cost)return q>=Action.BEAM.cost&&random.nextBoolean()?Action.BEAM:Action.RETURN;
        return d<=9?Action.SLAM:null;
    }
    public void tick(){
        super.tick();
        if(!(level() instanceof ServerLevel l)||!isAlive()||isNoAi())return;
        if(!ready){
            QiManager.setMaxQi(this,boss()?180:mage()?100:120,false);
            QiManager.setQi(this,boss()?150:mage()?80:100);
            setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(mage()?Items.BLAZE_ROD:boss()?SPEAR.get():GUARD_SPEAR.get()));
            setDropChance(EquipmentSlot.MAINHAND,0);ready=true;
        }
        if(origin==null)origin=blockPosition();
        entityData.set(HUB,origin);
        if(post!=null){
            if(!new AABB(origin).inflate(51,12,35).expandTowards(0,50,0).contains(position()))away++;
            else away=0;
            if(away>300||isInWall()){
                for(var p:BlockPos.withinManhattan(post,4,1,4)){
                    var v=Vec3.atBottomCenterOf(p);
                    if(l.getBlockState(p.below()).isFaceSturdy(l,p.below(),Direction.UP)&&l.noCollision(this,getDimensions(getPose()).makeBoundingBox(v))){
                        teleportTo(v.x,v.y,v.z);getNavigation().stop();away=0;break;
                    }
                }
            }
        }
        if(move()==Action.IDLE&&wait<=0)cancelMotion();
        if(boss()){
            entityData.set(ECLIPSE,phase);
            bar.setProgress(getHealth()/getMaxHealth());
            if(tickCount%40==0&&l.getBlockEntity(origin) instanceof Lamp.Heart h&&!getUUID().equals(h.boss)){discard();return;}
            hunt.tick(l);
        }
        solar--;large--;ward--;
        if(stun()>0){
            entityData.set(STUN,stun()-1);getNavigation().stop();setTarget(null);setDeltaMovement(0,getDeltaMovement().y,0);
            return;
        }
        if(boss()&&!phase&&move()==Action.IDLE&&getHealth()<=getMaxHealth()*.55){phase=true;entityData.set(ECLIPSE,true);begin(Action.PHASE,null);}
        if(hasEffect(ModEffects.TREMBLING.get())&&move()!=Action.PHASE){cancelMotion();finish(5);getNavigation().stop();return;}
        var t=boss()?hunt.target(l,getTarget()):getTarget();
        if(move()!=Action.IDLE){attack(l,t,move());return;}
        if(wait-->0||t==null||!t.isAlive())return;
        boolean visible=boss()?hunt.clear(t):hasLineOfSight(t);
        Action action=boss()?hunt.choose(t,visible,phase):null;
        if(action==null&&visible&&(!boss()||distanceTo(t)<=24))action=choose(t);
        if(action!=null)begin(action,t);
        else if(tickCount%8==0)getNavigation().moveTo(t,1.08);
    }

    boolean strike(LivingEntity t,int dmg,int drain,boolean magic){
        if(t instanceof LightMob||!hasLineOfSight(t))return false;
        return hit(t,dmg,drain,magic);
    }
    boolean hit(LivingEntity t,int dmg,int drain,boolean magic){
        var source=magic?damageSources().indirectMagic(this,this):damageSources().mobAttack(this);
        if(boss()&&t instanceof ServerPlayer p&&p.isBlocking())fighters.add(p.getUUID());
        // The beam during PLUNGE is still safe to block. Only the landing breaks shields.
        boolean heavy=boss()&&!magic&&(move()==Action.SLAM||move()==Action.PLUNGE);
        if(drain==0)return BossImpact.hurt(t,source,dmg,heavy);
        if(!BossImpact.hurtWithExplicitQi(t,source,dmg,heavy))return false;
        SkillManager.drain(null,t,drain,boss()?PENETRATION:0);return true;
    }
    Vec3 flat(){return new Vec3(aim.x,0,aim.z).normalize();}
    void sweep(ServerLevel l,double reach,int damage){
        for(var p:l.players())if(p.distanceTo(this)<reach&&flat().dot(p.position().subtract(position()).normalize())>.17
            &&strike(p,damage,0,false))p.knockback(.65,-flat().x,-flat().z);
    }
    void trace(ServerLevel l,Action a,double length,double width,int damage,int drain){
        Vec3 start=getEyePosition(),end=SunArt.clip(this,start,start.add(aim.scale(length)));
        if(a!=Action.RETURN||elapsed==a.wind)lockStrike(start,end);
        for(var e:SunArt.along(this,start,end,width)){
            if(e instanceof LightMob)continue;
            if(a==Action.WEIGH){
                int q=QiManager.getQi(this),other=QiManager.getQi(e);
                var hit=Balance.strike(q,other);
                if(!QiManager.consumeQi(this,hit.cost()))break;
                drain=hit.drain();damage=Math.round(6f*hit.cost()/a.cost);
            }
            if(strike(e,damage,drain,a!=Action.RETURN&&a!=Action.CHOP&&a!=Action.THRUST&&a!=Action.SLAM&&a!=Action.RUSH)){
                if(a==Action.WEIGH)Balance.seal(e);
                if(a==Action.CHAIN){com.example.examplemod.relic.ChainLinks.seal(e);e.push(-aim.x*.5,.1,-aim.z*.5);e.hurtMarked=true;}
                if(e instanceof Player p){
                    if(a==Action.CHOP)SkillDisableManager.disableSkill(p,SkillIds.GOAT_HORN,200);
                    if((a==Action.BURST||a==Action.RAY||a==Action.BEAM)&&SkillDisableManager.getDisabledTicks(p,SkillIds.TRIANGLE)<160)
                        SkillDisableManager.disableSkill(p,SkillIds.TRIANGLE,160);
                }
            }
            if(!boss()){
                var box=e.getBoundingBox();
                double fraction=box.getCenter().subtract(start).dot(aim)/Math.max(.001,start.distanceTo(end));
                lockStrike(start,box.clip(start,end).orElseGet(()->start.lerp(end,
                    Math.max(0,Math.min(1,fraction)))));
                break;
            }
        }
    }
    void attack(ServerLevel l,LivingEntity t,Action a){
        int tick=++elapsed,after=tick-a.wind;
        if(boss()&&hunt.attack(l,t,a,tick))return;
        if(a==Action.PHASE){
            if(tick==5||tick==35||tick==70)playSound(SoundEvents.BELL_BLOCK,3,.65f+tick*.01f);
            if(tick==58)playSound(SoundEvents.GLASS_BREAK,2,.58f);
            if(after==0){large=0;finish(12);}
            return;
        }
        // Leave the previous bolt visible through the two-tick pause in a volley.
        if(a==Action.BURST&&tick==1&&released()){
            entityData.set(START,(int)l.getGameTime()-1);
            entityData.set(FIRED,false);
        }
        if(tick<a.wind-5&&a!=Action.RETURN)face(t);
        if(after<0){
            if(a==Action.WHEEL||a==Action.WALL||a==Action.RAIN)field(l,a,after);
            return;
        }
        if(after==0){
            if(a!=Action.WEIGH&&!QiManager.consumeQi(this,a.cost)){cancelMotion();finish(16);return;}
            if(boss())playSound(switch(a){
                case THRUST,RETURN->SoundEvents.TRIDENT_THROW;
                case SLAM->SoundEvents.ANVIL_LAND;
                case WHEEL->SoundEvents.TRIDENT_RIPTIDE_3;
                case BEAM->SoundEvents.WARDEN_SONIC_BOOM;
                case RAIN->SoundEvents.TRIDENT_HIT_GROUND;
                case WALL->SoundEvents.RESPAWN_ANCHOR_CHARGE;
                default->SoundEvents.BEACON_ACTIVATE;
            },1.1f,a==Action.SLAM?.68f:1.1f);
            else playSound(switch(a){
                case SWEEP,STAFF,CHOP->SoundEvents.PLAYER_ATTACK_SWEEP;
                case CHAIN->SoundEvents.CHAIN_BREAK;
                case WEIGH->SoundEvents.ANVIL_LAND;
                case BLESS->SoundEvents.BEACON_ACTIVATE;
                case RAY->SoundEvents.TRIDENT_THROW;
                default->SoundEvents.AMETHYST_BLOCK_HIT;
            },.78f,a==Action.BURST?1.65f:1.02f);
            swing(InteractionHand.MAIN_HAND);
        }
        switch(a){
            case STAFF,SWEEP->{sweep(l,mage()?2.8:3.5,mage()?4:8);finish(mage()?12:35);}
            case BURST->{trace(l,a,5,.18,4,12);if(--burst>0){elapsed=-2;face(t);}else finish(7);}
            case WEIGH,CHOP,CHAIN->{trace(l,a,a==Action.CHAIN?5:3.2,.45,a==Action.CHOP?7:5,a==Action.CHOP?10:12);finish(9);}
            case RAY,BEAM->{trace(l,a,boss()?24:9,boss()?.75:.35,boss()?12:8,boss()?28:16);finish(boss()?26:30);}
            case SUN,BLESS->{
                SunArt.sun(this,boss()?16:10,boss()?100:80);
                for(var m:l.getEntitiesOfClass(LightMob.class,getBoundingBox().inflate(12)))m.solar=Math.max(m.solar,120);
                solar=boss()?400:320;finish(30);
            }
            case THRUST->{
                if(after==0){trace(l,a,6,.55,12,0);setDeltaMovement(flat().scale(.55));}
                if(after==15){playSound(SoundEvents.PLAYER_ATTACK_SWEEP,1.5f,.68f);sweep(l,3.7,9);finish(20);}
            }
            case SLAM->{trace(l,a,9,1,16,0);finish(32);}
            case RETURN->{
                if(after==0){point=SunArt.clip(this,getEyePosition(),getEyePosition().add(aim.scale(24)));trace(l,a,24,.5,13,12);}
                else if(after==30)playSound(SoundEvents.TRIDENT_RETURN,1.4f,.85f);
                if(after==36){aim=point.subtract(getEyePosition()).normalize();trace(l,a,point.distanceTo(getEyePosition()),.55,8,8);finish(22);}
            }
            case WHEEL,RAIN,WALL->field(l,a,after);
            default->finish(12);
        }
    }

    static Vec3 radial(double angle,double r){return new Vec3(Math.cos(angle)*r,0,Math.sin(angle)*r);}
    static int gap(int i){return i==0?-4:i==2?4:0;}
    static double wallX(double dt){return -21+dt*1.65;}
    // Clear the solid 1x1 lamp, including diagonals, without bypassing any adjacent cover.
    static Vec3 wheelSource(Vec3 center,Vec3 unit){
        return center.add(unit.scale(.501/Math.max(Math.abs(unit.x),Math.abs(unit.z))));
    }
    static double wheelAngle(double t){return Math.toRadians(t*1.5);}
    static Vec3 rainOffset(boolean inner,int i){
        return radial(Math.PI*2*i/(inner?3:6)+(inner?.5:0),inner?6:14);
    }
    void field(ServerLevel l,Action a,int t){
        var c=center();
        if(a==Action.WHEEL){
            if(t==-32)playSound(SoundEvents.BELL_BLOCK,3,.8f);
            if(t>=0&&t<80){
                for(var p:l.players()){
                    var v=p.position().subtract(c);
                    double r=v.horizontalDistance();
                    if(r<3||r>22||v.y>(r>12?3:.65)||v.y< -1.8||hits.getOrDefault(p.getUUID(),0)>=2
                            ||t-lastHit.getOrDefault(p.getUUID(),-24)<24)continue;
                    double delta=Math.IEEEremainder(Math.atan2(v.z,v.x)-wheelAngle(t-.5),Math.PI/4);
                    if(Math.abs(delta)>Math.toRadians(.75)+.54/r)continue;
                    Vec3 src=c.add(0,.65,0),to=src.add(v.x,0,v.z);
                    if(SunArt.clip(this,wheelSource(src,new Vec3(v.x/r,0,v.z/r)),to).distanceTo(to)>.2)continue;
                    if(strike(p,9,14,true)){hits.merge(p.getUUID(),1,Integer::sum);lastHit.put(p.getUUID(),t);}
                }
            }else if(t>=80&&t<=100){
                if(t==100)l.playSound(null,origin,SoundEvents.ANVIL_LAND,SoundSource.HOSTILE,1.5f,.64f);
                if(t==100)for(var p:l.players())if(p.distanceToSqr(c)<=9)strike(p,15,18,true);
            }
            if(t>=148)finish(0);
        }else if(a==Action.RAIN){
            boolean inner=t>0;
            int n=inner?3:6;
            if(t==0||t==24){
                Set<UUID> hit=new HashSet<>();
                for(int i=0;i<n;i++){
                    var spot=c.add(rainOffset(inner,i));
                    l.playSound(null,BlockPos.containing(spot),SoundEvents.AMETHYST_BLOCK_BREAK,SoundSource.HOSTILE,.8f,inner?.7f:1.35f);
                    for(var p:l.players())if(p.distanceToSqr(spot)<=6.25&&hit.add(p.getUUID()))strike(p,11,15,true);
                }
            }
            if(t>=24)finish(28);
        }else{
            for(int i=0;i<4;i++){
                int dt=t-i*27;
                if(dt<0||dt>=27)continue;
                if(dt==0)playSound(SoundEvents.BLAZE_SHOOT,1,.58f+.18f*i);
                double x=wallX(dt);
                for(var p:l.players()){
                    var v=p.position().subtract(c);
                    if(Math.abs(v.z-gap(i))>2.5&&Math.abs(v.z)<=21&&Math.abs(v.y)<4&&Math.abs(x-v.x)<1.25
                            &&lastHit.getOrDefault(p.getUUID(),-100)!=1000+i&&strike(p,12,16,true))
                        lastHit.put(p.getUUID(),1000+i);
                }
            }
            if(t>=108)finish(40);
        }
    }
    public void addAdditionalSaveData(CompoundTag tag){
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Ready",ready);tag.putBoolean("Phase",phase);tag.putInt("Stun",stun());tag.putInt("Ward",ward);
        tag.putInt("Large",large);tag.putInt("Solar",solar);
        if(boss())hunt.save(tag);
        if(post!=null)tag.putLong("Post",post.asLong());
        if(origin!=null)tag.putLong("Hub",origin.asLong());
        ListTag players=new ListTag();
        for(var id:fighters)players.add(NbtUtils.createUUID(id));
        tag.put("Fighters",players);
    }
    public void readAdditionalSaveData(CompoundTag tag){
        super.readAdditionalSaveData(tag);
        ready=tag.getBoolean("Ready");phase=tag.getBoolean("Phase");entityData.set(STUN,tag.getInt("Stun"));ward=tag.getInt("Ward");
        large=tag.getInt("Large");solar=tag.getInt("Solar");
        if(boss())hunt.load(tag);
        if(tag.contains("Post"))post=BlockPos.of(tag.getLong("Post"));
        if(tag.contains("Hub"))origin=BlockPos.of(tag.getLong("Hub"));
        for(var id:tag.getList("Fighters",11))fighters.add(NbtUtils.loadUUID(id));
    }
}
