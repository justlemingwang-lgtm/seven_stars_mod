package com.example.examplemod.ember;

import com.example.examplemod.entity.SkillEffectEntity.Art;
import com.example.examplemod.entity.SkillEffectEntity;
import com.example.examplemod.qi.QiManager;
import com.example.examplemod.skill.SkillManager;
import com.example.examplemod.event.BossImpact;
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
        IDLE(0), RISE(120), CLAW(24), BITE(30), BREATH(78), TAIL(47), DIVE(52),
        RIFT(43), NOVA(154), MOLT(80), LOCKED(148), STUN(com.example.examplemod.qi.QiCollapse.TICKS),
        RETREAT(14), AIR_BREATH(56), QUILL(35), STOMP(37);
        public final int length;
        Move(int length){this.length=length;}
    }
    private static final EntityDataAccessor<Integer> ACTION=SynchedEntityData.defineId(RedDragon.class,EntityDataSerializers.INT),
            SINCE=SynchedEntityData.defineId(RedDragon.class,EntityDataSerializers.INT),
            STAGE=SynchedEntityData.defineId(RedDragon.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<BlockPos> HOME=SynchedEntityData.defineId(RedDragon.class,EntityDataSerializers.BLOCK_POS);
    private final ServerBossEvent bar=new com.example.examplemod.qi.QiBossEvent(this,getDisplayName(),BossEvent.BossBarColor.YELLOW,BossEvent.BossBarOverlay.NOTCHED_10);
    final Set<UUID> fighters=new HashSet<>();
    private final Map<UUID,Integer> hits=new HashMap<>();
    private boolean summoned,used,initialized;
    private final NestMovement movement = new NestMovement(this);
    public static final int STOMP_IMPACT=17;
    private static final double STOMP_RADIUS=4.75;
    private int wait,ward,flightCD,novaCD,spellCD,stompCD,combo,meleeCount;
    private double lunge, lift;
    private UUID focus;
    private boolean quillSpent;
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
        movement.stop();hits.clear();
        entityData.set(ACTION,next.ordinal());entityData.set(SINCE,(int)level().getGameTime());
        if(next!=Move.RETREAT && next!=Move.BREATH && next!=Move.AIR_BREATH && next!=Move.QUILL)focus=null;
        setNoGravity(next==Move.DIVE || next==Move.LOCKED || next==Move.RETREAT || next==Move.AIR_BREATH);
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
    // Shared by the animated shoulders and the multipart head hit box.
    public static double stompRise(double t){
        return Math.max(0,Math.min(1,Math.min(t/11,(STOMP_IMPACT-t)/4)));
    }
    public static double stompImpact(double t){
        return Math.max(0,Math.min((t-STOMP_IMPACT+2)/2,1-(t-STOMP_IMPACT)/10));
    }
    public static double tailAngle(Move m,double t){
        if(m!=Move.TAIL)return .09*Math.sin(t*.13);
        if(t<27)return -1.34*t/27;
        return t<=34?-1.34+2.68*(t-27)/7:1.34*Math.max(0,(Move.TAIL.length-t)/(Move.TAIL.length-34));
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
        return -.8*Math.max(0,(Move.BREATH.length-t)/(Move.BREATH.length-68));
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
        double head=move()==Move.LOCKED||move()==Move.STUN?.12:1.98;
        if(move()==Move.AIR_BREATH)head-=1.65*airLift(clock());
        if(move()==Move.RETREAT)head+=.72*retreatLift(clock());
        if(move()==Move.STOMP)head+=1.88*stompRise(clock())-.8*stompImpact(clock());
        segment(0,position().add(f.scale(1.89)).add(neck.scale(2.1)).add(0,head,0));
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
        if(spellCD>0)spellCD--;
        if(stompCD>0)stompCD--;
        if(wait>0)wait--;
        var center=Vec3.atBottomCenterOf(home().above());
        if(position().distanceToSqr(center)>43*43 || getY()<home().getY()-9){
            teleportTo(center.x,center.y,center.z);change(Move.IDLE);wait=30;return;
        }
        var players=l.players().stream().filter(p->DragonAltar.inside(home(),p)&&!p.isCreative()).toList();
        var victim=players.stream().filter(this::canAttack)
                .min(Comparator.comparingDouble(p->p.getUUID().equals(focus)?-1:p.distanceToSqr(this)*(p==getTarget()?.7:1))).orElse(null);
        movement.target(victim);
        if(move()!=Move.IDLE){
            setYRot(bearing);yBodyRot=bearing;setYHeadRot(bearing);
            act(l,players,victim);
            return;
        }
        int desired=getHealth()<=getMaxHealth()*.35?3:getHealth()<=getMaxHealth()*.7?2:1;
        if(desired>phase()){
            entityData.set(STAGE,desired);change(Move.MOLT);playSound(SoundEvents.RAVAGER_ROAR,2,.63f);return;
        }
        if(victim==null){
            combo=0;
            movement.patrol(home().above(),10);
            return;
        }
        engage(victim);
    }

    private void engage(ServerPlayer victim){
        var diff=victim.position().subtract(position());
        double dist=diff.horizontalDistance();
        boolean visible=hasLineOfSight(victim);
        boolean levelStrike=visible && Math.abs(diff.y)<4;
        getLookControl().setLookAt(victim,45,45);
        if(wait>0){
            if(dist>4 || !levelStrike)movement.approach(victim.position(),1.26);
            return;
        }
        // The tells remain fixed. Only decide on a new action after recovery.
        if(phase()==3 && novaCD==0 && levelStrike && dist<23 && QiManager.consumeQi(this,60)){
            face(victim);
            novaCD=720;combo=0;change(Move.NOVA);return;
        }
        if(stompCD==0 && combo==0 && visible && Math.abs(diff.y)<1.25
                && dist<=(meleeCount==0?3.5:STOMP_RADIUS)){
            face(victim);
            stompCD=120;
            meleeCount++;
            lunge=0;
            change(Move.STOMP);
            playSound(SoundEvents.RAVAGER_AMBIENT,1.2f,.65f);
            return;
        }
        if(phase()>=2 && levelStrike && diff.y<.86 && dist<8 && diff.normalize().dot(forward())<-.35){
            bearing=getYRot();
            combo=0;
            change(Move.TAIL);return;
        }
        if((dist>13||!levelStrike) && flightCD==0){
            face(victim);
            launch=position();landing=safe(victim.position());flightCD=130;
            combo=0;
            change(Move.DIVE);return;
        }
        if(levelStrike && dist<=9.5){
            face(victim);
            // A claw can chain into one bite, never a continuous string.
            boolean claw=combo==0 && dist<=5.1 && (meleeCount%2==0 || phase()>=2);
            meleeCount++;
            lunge=Math.max(0,Math.min(claw?1.35:4.4,dist-3.4));
            change(claw?Move.CLAW:Move.BITE);
            return;
        }
        combo=0;
        if(levelStrike && dist<=15 && spellCD==0 && QiManager.getQi(this)>=28){
            boolean rift=phase()>=2 && dist<=13 && QiManager.getQi(this)>=32 && random.nextBoolean();
            if((QiManager.getQi(this)>=53 || random.nextInt(3)==0) && QiManager.consumeQi(this,rift?32:28)){
                face(victim);
                spellCD=160;
                focus=victim.getUUID();
                change(rift?Move.RIFT:Move.BREATH);
                return;
            }
            spellCD=24;
        }
        movement.approach(victim.position(),1.32);
    }

    // Follow the initial attack line. A sidestep during the tell still dodges the attack.
    private void advance(Vec3 forward,double distance){
        Vec3 step=forward.scale(distance);
        var feet=blockPosition();
        var next=BlockPos.containing(position().add(step));
        if(!next.equals(feet) && !level().getBlockState(next.below()).isFaceSturdy(level(),next.below(),Direction.UP))return;
        move(MoverType.SELF,step);
    }

    public static double retreatLift(double t){
        return Math.sin(Math.PI*Math.min(1,t/Move.RETREAT.length));
    }
    public static double airLift(double t){
        if(t<14)return Math.sin(Math.PI*.5*t/14);
        if(t<=40)return 1;
        return Math.cos(Math.PI*.5*Math.min(1,(t-40)/16));
    }

    private void retreat(ServerPlayer struck){
        face(struck);
        focus=struck.getUUID();
        combo=0;
        launch=position();
        landing=launch;
        lift=0;
        Vec3 back=forward().reverse();
        Vec3 homeCenter=Vec3.atBottomCenterOf(home().above());
        // Prefer a straight backstep. Try diagonals and shorter steps before giving up at a wall.
        double best=0;
        for(float turn:new float[]{0,.72f,-.72f,1.35f,-1.35f}){
            Vec3 direction=back.yRot(turn);
            for(int i=1;i<=9;i++){
                Vec3 step=direction.scale(i),to=launch.add(step);
                var box=getBoundingBox().move(step);
                if(to.distanceToSqr(homeCenter)>40*40 || !level().getWorldBorder().isWithinBounds(box)
                        || !level().noCollision(this,getBoundingBox().expandTowards(step)))break;
                var floor=BlockPos.containing(to.add(0,-.15,0));
                if(!level().getBlockState(floor).isFaceSturdy(level(),floor,Direction.UP))continue;
                double distance=to.subtract(struck.position()).horizontalDistance();
                double score=12-Math.abs(11.5-distance)-Math.abs(turn)*1.4;
                if(score>best && distance>launch.subtract(struck.position()).horizontalDistance()+.5){
                    landing=to;
                    best=score;
                }
            }
        }
        if(!landing.equals(launch) && level().noCollision(this,getBoundingBox()
                .expandTowards(landing.subtract(launch)).expandTowards(0,1.4,0)))lift=1.4;
        change(Move.RETREAT);
        playSound(SoundEvents.ENDER_DRAGON_FLAP,1.3f,.78f);
    }

    private void retreatTick(ServerPlayer target,int t){
        double q=Math.min(1,t/(double)Move.RETREAT.length);
        Vec3 dest=launch.lerp(landing,1-(1-q)*(1-q)).add(0,lift*retreatLift(t),0);
        move(MoverType.SELF,dest.subtract(position()));
        fallDistance=0;
        if(target!=null)face(target);
        if(t<Move.RETREAT.length)return;
        if(target==null || !hasLineOfSight(target)){
            change(Move.IDLE);wait=8;return;
        }
        double distance=target.position().subtract(position()).horizontalDistance();
        if(spellCD==0 && distance<=15 && Math.abs(target.getY()-getY())<4){
            boolean rift=phase()>=2 && distance<13 && meleeCount%2==0 && QiManager.getQi(this)>=32;
            if(QiManager.consumeQi(this,rift?32:28)){
                spellCD=160;
                change(rift?Move.RIFT:Move.BREATH);
                return;
            }
        }
        // A thrown scale keeps low-Qi combat physical and respects the spell cooldown.
        quillSpent=false;
        landing=target.getEyePosition();
        change(Move.QUILL);
    }

    private void quill(ServerLevel level,List<ServerPlayer> players,ServerPlayer target,int t){
        if(t<=8 && target!=null){
            face(target);
            landing=target.position().add(0,.95,0);
        }
        if(t<=14 && t%4==0)SkillEffectEntity.at(level,Art.EMBER_MARK,landing.add(0,-.85,0),1.1,0);
        if(t<15 || t>26 || quillSpent)return;
        if(t==15){
            launch=position().add(0,2.6,0);
            playSound(SoundEvents.TRIDENT_THROW,1,.65f);
        }
        Vec3 step=landing.subtract(launch).normalize().scale(1.85);
        Vec3 from=launch.add(step.scale(t-15)),end=from.add(step);
        var block=SkillEffectEntity.blockHit(this,from,end);
        Vec3 tip=block.getLocation();
        ServerPlayer struck=null;
        for(var player:players){
            var box=player.getBoundingBox().inflate(.38);
            var contact=box.contains(from)?from:box.clip(from,tip).orElse(null);
            if(contact!=null){tip=contact;struck=player;}
        }
        SkillEffectEntity.path(level,Art.EMBER_QUILL,from,tip);
        if(struck!=null)hit(struck,9);
        quillSpent=struck!=null || block.getType()==net.minecraft.world.phys.HitResult.Type.BLOCK;
    }

    private boolean beginAirBreath(ServerPlayer target){
        // Both sweeps are part of the same cast. No second charge or extra spell roll.
        if(!hasLineOfSight(target) || distanceToSqr(target)>22*22)return false;
        lift=6.5;
        while(lift>=2 && !level().noCollision(this,getBoundingBox().expandTowards(0,lift,0)))lift-=.5;
        if(lift<2)return false;
        face(target);
        launch=position();
        landing=target.position();
        change(Move.AIR_BREATH);
        playSound(SoundEvents.ENDER_DRAGON_FLAP,1.5f,.68f);
        return true;
    }

    private void airBreath(ServerLevel level,List<ServerPlayer> players,ServerPlayer target,int t){
        var dest=launch.add(0,lift*airLift(t),0);
        move(MoverType.SELF,dest.subtract(position()));
        fallDistance=0;
        if(t<=8 && target!=null && hasLineOfSight(target) && launch.distanceToSqr(target.position())<=22*22){
            face(target);
            landing=target.position();
        }
        if(t<=18 && t%4==0)SkillEffectEntity.at(level,Art.EMBER_MARK,landing,2.65,0);
        if(t<18 || t>38 || (t-18)%2!=0)return;
        var throat=position().add(0,2.6,0);
        var mouth=SkillEffectEntity.blockHit(this,throat,throat.add(forward().scale(4.45)).add(0,-1.45,0)).getLocation();
        var impact=SkillEffectEntity.blockHit(this,mouth,landing.add(0,-.1,0)).getLocation();
        SkillEffectEntity.path(level,Art.MAW,mouth,impact);
        if((t-18)%10!=0)return;
        SkillEffectEntity.at(level,Art.CINDER,impact,2.65,0);
        for(var p:players){
            var delta=p.position().subtract(impact);
            if(Math.abs(delta.y)>2 || delta.horizontalDistance()>2.65 || hits.getOrDefault(p.getUUID(),0)>=2)continue;
            if(SkillEffectEntity.blockHit(this,throat,p.getEyePosition()).getType()!=net.minecraft.world.phys.HitResult.Type.MISS)continue;
            if(p.hurt(damageSources().inFire(),4))hits.merge(p.getUUID(),1,Integer::sum);
        }
    }

    private void act(ServerLevel l,List<ServerPlayer> players,ServerPlayer target){
        int t=clock();Move m=move();
        var f=forward();
        if(lunge>0){
            if(m==Move.CLAW && t>=8 && t<=12)advance(f,lunge/5);
            if(m==Move.BITE && t>=8 && t<=15)advance(f,lunge/8);
        }
        if(m==Move.RETREAT){
            retreatTick(target,t);
            return;
        }
        if(m==Move.AIR_BREATH)airBreath(l,players,target,t);
        if(m==Move.QUILL)quill(l,players,target,t);
        if(m==Move.DIVE){
            if(t<16 && target!=null)landing=safe(target.position());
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
        if(m==Move.STOMP){
            if(t<STOMP_IMPACT && t%5==1)SkillEffectEntity.at(l,Art.EMBER_MARK,position(),STOMP_RADIUS,0);
            if(t==STOMP_IMPACT){
                SkillEffectEntity.at(l,Art.RED_SLAM,position(),STOMP_RADIUS,0);
                playSound(SoundEvents.ANVIL_LAND,1.6f,.54f);
            }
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
        ServerPlayer contact=null;
        for(var p:players){
            Vec3 v=p.position().subtract(position());
            double d=v.horizontalDistance(),dot=f.dot(v.multiply(1,0,1).normalize());
            if(Math.abs(v.y)>4.5||!hasLineOfSight(p))continue;
            // No lunge, forced knockback or ranged follow-up. Jumping clears the shock.
            if(m==Move.STOMP){
                if(t==STOMP_IMPACT && d<=STOMP_RADIUS && v.y>=-1.25 && v.y<.86)
                    BossImpact.hurt(p,damageSources().mobAttack(this),14,true);
                continue;
            }
            boolean connected=switch(m){
                case CLAW -> t==13 && d<=5.5 && dot>0 && hit(p,12);
                case BITE -> t==17 && d<=6.8 && dot>.59 && hit(p,16);
                case DIVE -> t==30 && d<6 && (d<=3.5
                        ? BossImpact.hurt(p,damageSources().mobAttack(this),18,true) : hit(p,9));
                case TAIL -> tailContact(f,v,t) && hits.putIfAbsent(p.getUUID(),t)==null && hit(p,13);
                default -> false;
            };
            if(connected){
                if(m==Move.TAIL)p.knockback(1.25,-v.x,-v.z);
                if(p.isAlive() && (contact==null || p==target))contact=p;
            }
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
        // Resolve the whole impact frame before changing action, including multiplayer hits.
        if(move()!=m || !isAlive())return;
        if(contact!=null){
            retreat(contact);
            return;
        }
        if(t>=m.length){
            if(m==Move.BREATH && target!=null && beginAirBreath(target))return;
            boolean follow=m==Move.CLAW && phase()>=2 && combo==0 && meleeCount%3!=0;
            change(Move.IDLE);
            combo=follow?1:0;
            wait=follow?2:phase()==3?5:8;
        }
    }
    private boolean hit(ServerPlayer p,float damage){
        return p.hurt(damageSources().mobAttack(this),damage);
    }
    private static void savePoint(CompoundTag n,String name,Vec3 v){
        n.putDouble(name+"X",v.x);n.putDouble(name+"Y",v.y);n.putDouble(name+"Z",v.z);
    }
    private static Vec3 loadPoint(CompoundTag n,String name){
        if(n.contains(name+"X"))return new Vec3(n.getDouble(name+"X"),n.getDouble(name+"Y"),n.getDouble(name+"Z"));
        return Vec3.atBottomCenterOf(BlockPos.of(n.getLong(name)));
    }
    @Override public void addAdditionalSaveData(CompoundTag n){
        super.addAdditionalSaveData(n);n.putLong("Nest",home().asLong());n.putBoolean("Wild",!summoned);
        n.putBoolean("LockedOnce",used);n.putInt("Stage",phase());n.putInt("Ward",ward);
        n.putInt("FlightCD",flightCD);n.putInt("NovaCD",novaCD);n.putFloat("Bearing",bearing);
        n.putInt("StompCD",stompCD);n.putInt("MeleeCount",meleeCount);
        n.putInt("SpellCD",spellCD);n.putDouble("Lunge",lunge);
        if(focus!=null)n.putUUID("Focus",focus);
        n.putDouble("Lift",lift);n.putBoolean("QuillSpent",quillSpent);
        n.putString("Action",move().name());n.putInt("Age",clock());
        savePoint(n,"Launch",launch);savePoint(n,"Land",landing);
        var list=new net.minecraft.nbt.ListTag();
        fighters.forEach(u->list.add(net.minecraft.nbt.NbtUtils.createUUID(u)));n.put("Fighters",list);
    }
    @Override public void readAdditionalSaveData(CompoundTag n){
        super.readAdditionalSaveData(n);if(!n.contains("Nest"))return;
        initialized=true;summoned=!n.getBoolean("Wild");entityData.set(HOME,BlockPos.of(n.getLong("Nest")));
        used=n.getBoolean("LockedOnce");entityData.set(STAGE,Math.max(1,n.getInt("Stage")));
        ward=n.getInt("Ward");flightCD=n.getInt("FlightCD");novaCD=n.getInt("NovaCD");
        stompCD=n.getInt("StompCD");meleeCount=n.getInt("MeleeCount");
        spellCD=n.getInt("SpellCD");lunge=n.getDouble("Lunge");
        bearing=n.getFloat("Bearing");launch=loadPoint(n,"Launch");landing=loadPoint(n,"Land");
        lift=n.getDouble("Lift");quillSpent=n.getBoolean("QuillSpent");
        focus=n.hasUUID("Focus")?n.getUUID("Focus"):null;
        change(Move.valueOf(n.getString("Action")));
        entityData.set(SINCE,(int)level().getGameTime()-n.getInt("Age"));
        if(move()==Move.DIVE && clock()>=30 || move()==Move.LOCKED && clock()>=24)setNoGravity(false);
        for(var id:n.getList("Fighters",11))fighters.add(net.minecraft.nbt.NbtUtils.loadUUID(id));
    }
}
