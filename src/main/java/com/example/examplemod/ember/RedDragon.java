package com.example.examplemod.ember;

import com.example.examplemod.entity.SkillEffectEntity.Art;
import com.example.examplemod.entity.SkillEffectEntity;
import com.example.examplemod.qi.QiManager;
import com.example.examplemod.skill.SkillManager;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.entity.PartEntity;
import static com.example.examplemod.ember.Embers.*;

public final class RedDragon extends Monster {
    public enum Move {
        IDLE(0), RISE(120), CLAW(31), BITE(43), BREATH(82), TAIL(51), DIVE(66),
        RIFT(57), NOVA(176), MOLT(80), LOCKED(148), STUN(80);
        public final int length;
        Move(int length){this.length=length;}
    }
    private static final EntityDataAccessor<Integer> ACTION=SynchedEntityData.defineId(RedDragon.class,EntityDataSerializers.INT),
            SINCE=SynchedEntityData.defineId(RedDragon.class,EntityDataSerializers.INT),
            STAGE=SynchedEntityData.defineId(RedDragon.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<BlockPos> HOME=SynchedEntityData.defineId(RedDragon.class,EntityDataSerializers.BLOCK_POS);
    private final ServerBossEvent bar=new ServerBossEvent(getDisplayName(),BossEvent.BossBarColor.RED,BossEvent.BossBarOverlay.NOTCHED_10);
    final Set<UUID> fighters=new HashSet<>();
    private final Map<UUID,Integer> hits=new HashMap<>();
    private boolean summoned,used,initialized;
    private int wait,ward,flightCD,novaCD,combo;
    private float bearing;
    private Vec3 launch=Vec3.ZERO,landing=Vec3.ZERO;
    private final Segment[] parts={new Segment(this,2.55f,2.25f),new Segment(this,2.25f,1.85f),new Segment(this,1.65f,1.35f)};
    public RedDragon(EntityType<? extends Monster> type,Level l){
        super(type,l);setPersistenceRequired();xpReward=110;setMaxUpStep(1.2f);noCulling=true;
        setId(ENTITY_COUNTER.getAndAdd(parts.length+1)+1);
    }
    public static AttributeSupplier stats(){
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,540).add(Attributes.ARMOR,4)
                .add(Attributes.MOVEMENT_SPEED,.31).add(Attributes.FOLLOW_RANGE,48)
                .add(Attributes.ATTACK_DAMAGE,12).add(Attributes.KNOCKBACK_RESISTANCE,1).build();
    }
    @Override public boolean isMultipartEntity(){return true;}
    @Override public PartEntity<?>[] getParts(){return parts;}
    @Override public void setId(int id){
        super.setId(id);
        if(parts!=null)for(int i=0;i<parts.length;i++)parts[i].setId(id+i+1);
    }
    public static final class Segment extends PartEntity<RedDragon>{
        private final EntityDimensions size;
        Segment(RedDragon parent,float w,float h){super(parent);size=EntityDimensions.scalable(w,h);refreshDimensions();}
        protected void defineSynchedData(){}
        protected void readAdditionalSaveData(CompoundTag n){}
        protected void addAdditionalSaveData(CompoundTag n){}
        public boolean isPickable(){return true;}
        public boolean shouldBeSaved(){return false;}
        public EntityDimensions getDimensions(Pose p){return size;}
        public boolean is(Entity e){return this==e||getParent()==e;}
        @Override public boolean hurt(DamageSource source,float amount){
            var d=getParent();
            boolean exposed=this==d.parts[0] && d.move()==Move.LOCKED && d.clock()>=24 && d.clock()<124;
            return d.hurt(source,exposed&&!magic(source)?amount*1.25f:amount);
        }
    }
    @Override protected void defineSynchedData(){
        super.defineSynchedData();
        entityData.define(ACTION,0);entityData.define(SINCE,0);entityData.define(STAGE,1);
        entityData.define(HOME,BlockPos.ZERO);
    }
    public Move move(){return Move.values()[entityData.get(ACTION)];}
    public int phase(){return entityData.get(STAGE);}
    public int clock(){return Math.max(0,(int)level().getGameTime()-entityData.get(SINCE));}
    public BlockPos home(){return entityData.get(HOME);}
    public boolean spent(){return used;}
    public boolean aimed(Vec3 from,Vec3 to){
        return getBoundingBox().contains(from)||getBoundingBox().clip(from,to).isPresent()
                ||parts[0].getBoundingBox().clip(from,to).isPresent();
    }
    public void awaken(BlockPos home,ServerPlayer p,int count){
        summoned=true;initialize(home);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(Math.min(1024,540*(1+.45*(count-1))));
        setHealth(getMaxHealth());
        face(p);change(Move.RISE);
        playSound(SoundEvents.RAVAGER_ROAR,2,.55f);
    }
    private void initialize(BlockPos pos){
        entityData.set(HOME,pos);initialized=true;QiManager.setMaxQi(this,160,true);
    }
    public boolean bind(ServerPlayer p){
        if(used || !isAlive() || p.isSpectator() || p.distanceToSqr(this)>29*29 ||
                move()==Move.RISE || move()==Move.MOLT || move()==Move.STUN || move()==Move.LOCKED)return false;
        used=true;fighters.add(p.getUUID());combo=0;
        launch=position();landing=safe(position());
        change(Move.LOCKED);
        playSound(SoundEvents.CHAIN_PLACE,2,.57f);
        return true;
    }
    public boolean collapse(){
        if(ward>0||move()==Move.STUN||move()==Move.RISE||move()==Move.MOLT||move()==Move.LOCKED)return false;
        ward=260;combo=0;change(Move.STUN);return true;
    }
    private static boolean magic(DamageSource s){return s.is(DamageTypes.MAGIC)||s.is(DamageTypes.INDIRECT_MAGIC);}
    @Override public boolean hurt(DamageSource s,float damage){
        if((move()==Move.RISE || move()==Move.MOLT) && !s.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY))return false;
        if(s.getEntity() instanceof ServerPlayer p && !p.isSpectator())fighters.add(p.getUUID());
        if(magic(s))damage*=move()==Move.STUN?.75f:.3f;
        return super.hurt(s,damage);
    }
    @Override public void die(DamageSource src){
        if(!isDeadOrDying()||dead)return;
        if(summoned && level() instanceof ServerLevel l && l.getBlockEntity(home()) instanceof DragonAltar.Heart heart)
            heart.victory(this);
        SkillEffectEntity.at(level(),Art.RED_SLAM,position(),7,0);
        super.die(src);bar.removeAllPlayers();
    }
    @Override public void startSeenByPlayer(ServerPlayer p){super.startSeenByPlayer(p);bar.addPlayer(p);}
    @Override public void stopSeenByPlayer(ServerPlayer p){super.stopSeenByPlayer(p);bar.removePlayer(p);}
    @Override public boolean canRide(Entity entity){return false;}
    @Override protected boolean isImmobile(){return super.isImmobile() || move()!=Move.IDLE;}
    private void change(Move next){
        getNavigation().stop();hits.clear();
        entityData.set(ACTION,next.ordinal());entityData.set(SINCE,(int)level().getGameTime());
        setNoGravity(next==Move.DIVE || next==Move.LOCKED);
        setDeltaMovement(Vec3.ZERO);fallDistance=0;
    }
    private void face(LivingEntity e){
        Vec3 gap=e.position().subtract(position());
        bearing=(float)Math.toDegrees(Math.atan2(-gap.x,gap.z));
        setYRot(bearing);setYHeadRot(bearing);yBodyRot=bearing;
    }
    private Vec3 forward(){return Vec3.directionFromRotation(0,getYRot());}
    private Vec3 safe(Vec3 dest){
        var p=BlockPos.containing(dest);
        for(int dy=3;dy>=-12;dy--){
            var floor=p.offset(0,dy-1,0);
            if(!level().getBlockState(floor).isFaceSturdy(level(),floor,Direction.UP))continue;
            var spot=Vec3.atBottomCenterOf(floor.above());
            if(level().noCollision(this,getBoundingBox().move(spot.subtract(position()))))return spot;
        }
        return Vec3.atBottomCenterOf(home().above());
    }
    private void segment(int i,Vec3 at){
        var part=parts[i];var was=part.position();
        part.setPos(at);part.xo=was.x;part.yo=was.y;part.zo=was.z;
    }
    public static double tailAngle(Move m,double t){
        if(m!=Move.TAIL)return .09*Math.sin(t*.13);
        if(t<27)return -1.34*t/27;
        return t<=34?-1.34+2.68*(t-27)/7:1.34*Math.max(0,(51-t)/17);
    }
    // The tail swings from the pelvis, nearly two blocks behind the torso.
    static boolean tailContact(Vec3 forward,Vec3 offset,int tick){
        if(tick<27 || tick>34 || offset.y>=.86 || offset.y< -1.8)return false;
        var fromHip=offset.multiply(1,0,1).add(forward.scale(1.94));
        var axis=forward.yRot((float)tailAngle(Move.TAIL,tick)).reverse();
        double along=fromHip.dot(axis);
        return along>=0 && along<=6.85 && Math.abs(axis.x*fromHip.z-axis.z*fromHip.x)<1.12+.09*along;
    }
    public static double breathAngle(double t){
        if(t<28)return .8*t/28;
        if(t<68)return .8-(t-28)*.04;
        return -.8*Math.max(0,(82-t)/14);
    }
    boolean ventsEnabled(){
        return switch(move()){
            case RISE,MOLT,LOCKED,STUN -> false;
            default -> isAlive();
        };
    }
    @Override public void tick(){
        super.tick();
        var f=forward();var tail=f.yRot((float)tailAngle(move(),move()==Move.IDLE?tickCount:clock()));
        var neck=move()==Move.BREATH?f.yRot((float)breathAngle(clock())):f;
        segment(0,position().add(f.scale(1.89)).add(neck.scale(2.1)).add(0,move()==Move.LOCKED||move()==Move.STUN?.12:1.98,0));
        var hip=position().subtract(f.scale(1.94));
        segment(1,hip.subtract(tail.scale(1.65)).add(0,1,0));
        segment(2,hip.subtract(tail.scale(4.2)).add(0,.63,0));
        if(!(level() instanceof ServerLevel l)||!isAlive()||isNoAi())return;
        if(!initialized)initialize(blockPosition().below());
        if(summoned && tickCount%20==0 && l.hasChunkAt(home()) &&
                (!(l.getBlockEntity(home()) instanceof DragonAltar.Heart h)||!getUUID().equals(h.boss))){discard();return;}
        bar.setProgress(Math.max(0,getHealth()/getMaxHealth()));
        if(ward>0)ward--;
        if(flightCD>0)flightCD--;
        if(novaCD>0)novaCD--;
        var center=Vec3.atBottomCenterOf(home().above());
        if(position().distanceToSqr(center)>43*43 || getY()<home().getY()-9){
            teleportTo(center.x,center.y,center.z);change(Move.IDLE);wait=30;return;
        }
        var players=l.players().stream().filter(p->DragonAltar.inside(home(),p)&&!p.isCreative()).toList();
        var victim=players.stream().min(Comparator.comparingDouble(p->p.distanceToSqr(this))).orElse(null);
        if(move()!=Move.IDLE){
            setYRot(bearing);yBodyRot=bearing;setYHeadRot(bearing);
            act(l,players,victim);
            return;
        }
        int desired=getHealth()<=getMaxHealth()*.35?3:getHealth()<=getMaxHealth()*.7?2:1;
        if(desired>phase()){
            entityData.set(STAGE,desired);change(Move.MOLT);playSound(SoundEvents.RAVAGER_ROAR,2,.63f);return;
        }
        if(victim==null){getNavigation().stop();return;}
        if(wait>0){wait--;return;}
        var diff=victim.position().subtract(position());
        double dist=diff.horizontalDistance();
        boolean behind=diff.normalize().dot(f)<-.18;
        if(behind && dist<8 && phase()>=2){change(Move.TAIL);return;}
        face(victim);
        boolean spells=QiManager.getQi(this)>=53 || random.nextInt(3)==0;
        if(phase()==3 && novaCD==0 && spells && QiManager.consumeQi(this,60)){
            novaCD=720;change(Move.NOVA);return;
        }
        if((dist>13||Math.abs(diff.y)>5||!hasLineOfSight(victim)) && flightCD==0){
            launch=position();landing=safe(victim.position());flightCD=240;change(Move.DIVE);return;
        }
        if(dist>6 || !hasLineOfSight(victim)){
            if(tickCount%10==0)getNavigation().moveTo(victim,1.15);
            if(dist<15&&hasLineOfSight(victim)&&spells&&random.nextInt(15)==0){
                if(phase()>=2 && random.nextBoolean() && QiManager.consumeQi(this,32))change(Move.RIFT);
                else if(QiManager.consumeQi(this,28))change(Move.BREATH);
            }
            return;
        }
        change(dist<5 && random.nextBoolean()?Move.CLAW:Move.BITE);
    }

    private void act(ServerLevel l,List<ServerPlayer> players,ServerPlayer target){
        int t=clock();Move m=move();
        var f=forward();
        if(m==Move.DIVE){
            if(t<16 && target!=null)landing=safe(target.position());
            if(t<30 && t%5==0)SkillEffectEntity.at(l,Art.EMBER_MARK,landing,3.5,t);
            if(t<=30){
                double q=Math.min(1,t/30.);
                var dest=launch.lerp(landing,q).add(0,10*Math.sin(q*Math.PI),0);
                move(MoverType.SELF,dest.subtract(position()));fallDistance=0;
            }
            if(t==30){setNoGravity(false);SkillEffectEntity.at(l,Art.RED_SLAM,position(),6,0);}
        }
        if(m==Move.LOCKED && t<=24){
            Vec3 dest=launch.lerp(landing,t/24.);
            move(MoverType.SELF,dest.subtract(position()));
            if(t==24){playSound(SoundEvents.ANVIL_LAND,1.6f,.65f);setNoGravity(false);}
        }
        if(m==Move.RISE || m==Move.MOLT){
            if(t%12==0)SkillEffectEntity.at(l,Art.CINDER,position(),3+t%5,0);
            if(t==m.length-12)playSound(SoundEvents.ENDER_DRAGON_GROWL,1,.63f);
        }
        if(m==Move.CLAW && t==13 || m==Move.BITE && t==17)
            SkillEffectEntity.beam(this,m==Move.BITE?Art.JAWS:Art.MAW,position().add(0,1.4,0),position().add(f.scale(6)).add(0,1.4,0));
        if(m==Move.TAIL && t<27 && t%6==0)SkillEffectEntity.at(l,Art.EMBER_MARK,position(),8,t);
        if(m==Move.BREATH && t>=28 && t<68 && t%4==0){
            var dir=f.yRot((float)breathAngle(t));
            var mouth=position().add(f.scale(1.89)).add(dir.scale(3.2)).add(0,3,0);
            SkillEffectEntity.path(l,Art.MAW,mouth,SkillEffectEntity.blockHit(this,mouth,mouth.add(dir.scale(10)).add(0,-2.45,0)).getLocation());
        }
        if(m==Move.RIFT && t<=24 && t%8==0){
            for(float angle:new float[]{-.53f,0,.53f}){
                Vec3 from=position().add(0,.19,0),to=from.add(f.yRot(angle).scale(13));
                SkillEffectEntity.path(l,Art.SCORCH,from,SkillEffectEntity.blockHit(this,from,to).getLocation());
            }
        }
        if(m==Move.NOVA){
            if(t<60&&t%8==0)SkillEffectEntity.at(l,Art.CINDER,position(),4,0);
            if(t>=60&&t<=96&&(t-60)%18==0)SkillEffectEntity.cue(this,Art.RING,position(),27,(t-60)/18);
        }
        for(var p:players){
            Vec3 v=p.position().subtract(position());
            double d=v.horizontalDistance(),dot=f.dot(v.multiply(1,0,1).normalize());
            if(Math.abs(v.y)>4.5||!hasLineOfSight(p))continue;
            if(m==Move.CLAW && t==13 && d<=5.5 && dot>0)hit(p,12);
            if(m==Move.BITE && t==17 && d<=6.8 && dot>.59)hit(p,16);
            if(m==Move.TAIL && tailContact(f,v,t) && hits.putIfAbsent(p.getUUID(),t)==null){
                if(hit(p,13))p.knockback(1.25,-v.x,-v.z);
            }
            if(m==Move.DIVE && t==30 && d<6)hit(p,d<=3.5?18:9);
            if(m==Move.BREATH && t>=28 && t<68 && (t-28)%10==0 && d<=15
                    && f.yRot((float)breathAngle(t)).dot(v.normalize())>.83 && hits.getOrDefault(p.getUUID(),0)<3){
                if(p.hurt(damageSources().inFire(),5))hits.merge(p.getUUID(),1,Integer::sum);
            }
            if(m==Move.RIFT&&t==24&&d<13){
                for(float a:new float[]{-.53f,0,.53f}){
                    var dir=f.yRot(a);
                    if(dir.dot(v)>0&&Math.abs(dir.x*v.z-dir.z*v.x)<1.3){
                        if(SkillManager.hurtWithExplicitQi(p,damageSources().indirectMagic(this,this),8))SkillManager.applyCombatQiDrain(p,12);
                        break;
                    }
                }
            }
            if(m==Move.NOVA && v.y<.98 && t>=60 && t<120){
                for(int i=0;i<3;i++){
                    int elapsed=t-60-18*i;
                    if(elapsed<0||elapsed>=24||Math.abs(d-27*(elapsed+1)/24.)>1.05)continue;
                    if(Math.abs(f.yRot(i*.76f).dot(v.normalize()))>.94||t-hits.getOrDefault(p.getUUID(),-40)<18)continue;
                    if(hit(p,12)){hits.put(p.getUUID(),t);if(i==2)p.setSecondsOnFire(2);}
                }
            }
        }
        if(t>=m.length){
            boolean follow=m==Move.CLAW&&phase()>=2&&combo==0&&random.nextBoolean();
            change(Move.IDLE);combo=follow?1:0;wait=follow?4:phase()==3?14:21;
        }
    }
    private boolean hit(ServerPlayer p,float damage){
        return p.hurt(damageSources().mobAttack(this),damage);
    }
    @Override public void addAdditionalSaveData(CompoundTag n){
        super.addAdditionalSaveData(n);n.putLong("Nest",home().asLong());n.putBoolean("Wild",!summoned);
        n.putBoolean("LockedOnce",used);n.putInt("Stage",phase());n.putInt("Ward",ward);
        n.putInt("FlightCD",flightCD);n.putInt("NovaCD",novaCD);n.putFloat("Bearing",bearing);
        n.putString("Action",move().name());n.putInt("Age",clock());
        n.putLong("Launch",BlockPos.containing(launch).asLong());n.putLong("Land",BlockPos.containing(landing).asLong());
        var list=new net.minecraft.nbt.ListTag();
        fighters.forEach(u->list.add(net.minecraft.nbt.NbtUtils.createUUID(u)));n.put("Fighters",list);
    }
    @Override public void readAdditionalSaveData(CompoundTag n){
        super.readAdditionalSaveData(n);if(!n.contains("Nest"))return;
        initialized=true;summoned=!n.getBoolean("Wild");entityData.set(HOME,BlockPos.of(n.getLong("Nest")));
        used=n.getBoolean("LockedOnce");entityData.set(STAGE,Math.max(1,n.getInt("Stage")));
        ward=n.getInt("Ward");flightCD=n.getInt("FlightCD");novaCD=n.getInt("NovaCD");
        bearing=n.getFloat("Bearing");launch=Vec3.atBottomCenterOf(BlockPos.of(n.getLong("Launch")));
        landing=Vec3.atBottomCenterOf(BlockPos.of(n.getLong("Land")));
        change(Move.valueOf(n.getString("Action")));
        entityData.set(SINCE,(int)level().getGameTime()-n.getInt("Age"));
        for(var id:n.getList("Fighters",11))fighters.add(net.minecraft.nbt.NbtUtils.loadUUID(id));
    }
}
