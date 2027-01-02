package com.example.examplemod.disorder;

import com.example.examplemod.qi.QiManager;
import com.example.examplemod.skill.SkillManager;
import com.example.examplemod.event.BossImpact;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.*;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import java.util.*;
import static com.example.examplemod.disorder.DisorderCombat.*;

/** The helm conducts the first phase and becomes the storm suit after assembly. */
public final class Warform extends Monster {
    public enum Move {
        REST(0),ASSEMBLE(44),HELM(36),BELL(64),SPIN(58),BOOT(42),SPLIT(52),OVERLOAD(40),
        SLASH(24),DASH(29),BRAND(38),BURST(45),BROKEN(com.example.examplemod.qi.QiCollapse.TICKS),TEMPEST(54),BOLTS(60),CROSS(64),
        RAM(51),CRASH(60),UNFOLD(42),FALLEN(18),FUSE(56),CLOSE(33),RELAY(25);
        public final int duration;
        Move(int t){duration=t;}
    }
    private static final EntityDataAccessor<Integer> MOVE=SynchedEntityData.defineId(Warform.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> START=SynchedEntityData.defineId(Warform.class,EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Boolean> STORM=SynchedEntityData.defineId(Warform.class,EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> PART=SynchedEntityData.defineId(Warform.class,EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> AEGIS=SynchedEntityData.defineId(Warform.class,EntityDataSerializers.INT);
    final ServerBossEvent bar;
    ArmorFormation formation;
    private CompoundTag savedFormation;
    private BlockPos anchor;
    private UUID parent;
    private int next,idle,ward,cycle,age;
    // The helm survives assembly. It owns both charges even while lying on the floor.
    private int quakeSeals;
    private long sealedUntil;
    Warform conductor(){return formation==null?this:formation.conductor();}
    boolean sealed(){return level().getGameTime()<conductor().sealedUntil;}
    boolean sealWithQuake(){
        if(getType()!=SENTINEL.get()||!isAlive()||sealed()||quakeSeals>=2)return false;
        quakeSeals++;
        sealedUntil=level().getGameTime()+100;
        if(formation!=null)formation.cancelSpecials();
        else if(move()!=Move.BROKEN&&move()!=Move.SLASH&&move()!=Move.REST){
            setDeltaMovement(0,getDeltaMovement().y,0);
            begin(Move.REST);
            next=10;
        }
        clearEchoes();
        playSound(SoundEvents.SHIELD_BREAK,1.3f,.7f);
        return true;
    }
    private long lastThunder=Long.MIN_VALUE;
    boolean thunder(){
        long now=level().getGameTime();
        if(lastThunder==now)return false;
        lastThunder=now;
        return true;
    }
    private Vec3 aim=Vec3.ZERO;
    private boolean won;
    private final Set<UUID> dashed=new HashSet<>();
    public static final int CRASHES_TO_WIN=8, RAM_LOCK=12, RAM_START=26, RAM_END=43;
    private static final Move[] TRIAL_PATTERN={Move.RAM,Move.BRAND,Move.RAM,Move.SLASH,Move.RAM,Move.BURST};
    private int crashes;
    private Vec3 ramDirection=Vec3.ZERO, ramStart=Vec3.ZERO;
    private static final Move[] FIRE_PATTERN={Move.BRAND,Move.DASH,Move.SLASH,Move.BURST,Move.SLASH};
    private static final Move[] STORM_PATTERN={Move.BOLTS,Move.DASH,Move.SLASH,Move.CROSS,Move.SPIN,
            Move.HELM,Move.OVERLOAD,Move.BOLTS,Move.SPLIT,Move.BELL,Move.BOOT,Move.DASH,Move.CROSS};
    private static final double[] SPEED={.60,1.18,1.68,1.82,1.78,1.52,1.10,.82,.45};
    public Warform(EntityType<? extends Warform> t,Level w){
        super(t,w);xpReward=echo()?0:fire()?30:65;
        bar=fire()?new ServerBossEvent(getDisplayName(),BossEvent.BossBarColor.YELLOW,BossEvent.BossBarOverlay.PROGRESS)
                :new com.example.examplemod.qi.QiBossEvent(this,getDisplayName(),BossEvent.BossBarColor.WHITE,BossEvent.BossBarOverlay.NOTCHED_10);
    }
    static AttributeSupplier stats(int hp,int attack){
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,hp).add(Attributes.ATTACK_DAMAGE,attack)
                .add(Attributes.MOVEMENT_SPEED,.34).add(Attributes.FOLLOW_RANGE,48).add(Attributes.KNOCKBACK_RESISTANCE,.93).build();
    }
    @Override protected void defineSynchedData(){
        super.defineSynchedData();entityData.define(MOVE,0);entityData.define(START,0L);
        entityData.define(STORM,false);entityData.define(PART,-1);entityData.define(AEGIS,0);
    }
    @Override protected void registerGoals(){
        goalSelector.addGoal(0,new FloatGoal(this));
        goalSelector.addGoal(6,new WaterAvoidingRandomStrollGoal(this,.8,54){
            @Override public boolean canUse(){return part()<0&&anchor==null&&move()==Move.REST&&getTarget()==null&&super.canUse();}
        });
        targetSelector.addGoal(1,new NearestAttackableTargetGoal<>(this,Player.class,true));
    }
    public boolean fire(){return getType()==FLAME.get();}
    public int trialCrashes(){return fire()&&anchor!=null?crashes:-1;}
    public boolean echo(){return getType()==ECHO.get();}
    public boolean storm(){return entityData.get(STORM);}
    public int part(){return entityData.get(PART);}
    public boolean fallen(){return move()==Move.FALLEN||move()==Move.FUSE;}
    public boolean guarded(){return (entityData.get(AEGIS)&1)!=0;}
    void protection(int mask){entityData.set(AEGIS,mask);}
    int wardTicks(){return ward;}
    void restoreWard(int remaining){ward=Math.max(0,remaining);}
    void clearHits(){dashed.clear();}
    @Override public EntityDimensions getDimensions(Pose pose){
        return part()>=0?EntityDimensions.fixed(part()==1?1.82f:1.46f,1.9f):super.getDimensions(pose);
    }
    @Override public void onSyncedDataUpdated(EntityDataAccessor<?> key){
        super.onSyncedDataUpdated(key);
        if(PART.equals(key))refreshDimensions();
    }
    @Override public boolean isPickable(){return !fallen()&&super.isPickable();}
    @Override public boolean isAttackable(){return !fallen()&&super.isAttackable();}
    @Override public boolean isPushable(){return part()<0&&super.isPushable();}
    @Override public void travel(Vec3 input){
        if(part()<0)super.travel(input);
        else setDeltaMovement(Vec3.ZERO);
    }
    void assign(ArmorFormation group,int index){
        formation=group;
        entityData.set(PART,index);
        setNoGravity(true);
        setDeltaMovement(Vec3.ZERO);
        getNavigation().stop();
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(ArmorFormation.HP);
        setHealth(getMaxHealth());
        QiManager.setMaxQi(this,ArmorFormation.QI,true);
        bar.setName(Component.translatable("boss.sevenstars.fourfold."+index));
        bar.setColor(BossEvent.BossBarColor.WHITE);
        if(index>0){setNoAi(true);setPersistenceRequired();xpReward=0;}
    }
    void assemble(boolean floating){
        formation=null;
        entityData.set(PART,-1);
        entityData.set(STORM,true);
        protection(0);
        setNoGravity(floating);setDeltaMovement(Vec3.ZERO);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(420);
        setHealth(getMaxHealth());
        removeAllEffects();
        QiManager.getData(this).ifPresent(data->data.setCollapseTicks(0));
        QiManager.setMaxQi(this,140,true);
        cycle=ward=next=idle=0;invulnerableTime=hurtTime=0;
        bar.setName(getDisplayName());bar.setColor(BossEvent.BossBarColor.YELLOW);bar.setProgress(1);
        begin(sealed()?Move.REST:Move.TEMPEST);
    }
    public Move move(){return Move.values()[entityData.get(MOVE)];}
    public int frame(){return Math.max(0,(int)(level().getGameTime()-entityData.get(START)));}
    boolean bound(BlockPos p){return anchor!=null&&anchor.equals(p);}
    void bind(BlockPos pos){
        anchor=pos.immutable();setPersistenceRequired();
        if(!fire()&&!echo())QiManager.setMaxQi(this,140,true);
        begin(Move.ASSEMBLE);
    }
    void begin(Move action){
        getNavigation().stop();
        if(action==Move.RAM){
            setDeltaMovement(0,getDeltaMovement().y,0);
            ramDirection=Vec3.ZERO;
        }
        entityData.set(MOVE,action.ordinal());entityData.set(START,level().getGameTime());
        dashed.clear();
        if(getTarget()!=null)aim=getTarget().position();
        if(action!=Move.REST)playSound(switch(action){
            case UNFOLD,FUSE->SoundEvents.BEACON_ACTIVATE;
            case FALLEN->SoundEvents.ANVIL_LAND;
            case RELAY->SoundEvents.TRIDENT_RIPTIDE_1;
            case CLOSE->SoundEvents.IRON_GOLEM_ATTACK;
            case ASSEMBLE,BELL->SoundEvents.BELL_RESONATE;
            case RAM->SoundEvents.RAVAGER_ROAR;
            case CRASH->SoundEvents.ANVIL_LAND;
            case BROKEN->SoundEvents.SHIELD_BREAK;
            case OVERLOAD,SPLIT->SoundEvents.AMETHYST_BLOCK_CHIME;
            case TEMPEST->SoundEvents.LIGHTNING_BOLT_THUNDER;
            case CROSS,BOLTS->SoundEvents.TRIDENT_THUNDER;
            case BRAND,BURST->SoundEvents.BLAZE_SHOOT;
            default->fire()?SoundEvents.FIRECHARGE_USE:SoundEvents.ARMOR_EQUIP_NETHERITE;
        },1.7f,action==Move.SPLIT?.55f:1.05f);
    }
    public boolean reflecting(){return part()>=0?(entityData.get(AEGIS)&2)!=0:move()==Move.SPIN&&frame()>=11&&frame()<50;}
    public boolean impactWard(){return fire()&&move()==Move.CRASH&&frame()<Move.CRASH.duration;}
    @Override public boolean isInvulnerableTo(DamageSource source){
        return ((impactWard()||fallen()||move()==Move.UNFOLD)&&!source.is(DamageTypes.GENERIC_KILL))||super.isInvulnerableTo(source);
    }
    public boolean collapse(){
        if(ward>0||impactWard()||fallen()||move()==Move.UNFOLD)return false;
        ward=180;
        begin(Move.BROKEN);
        if(formation!=null)formation.interrupt(this);
        else if(!echo())clearEchoes();
        return true;
    }
    @Override public void heal(float amount){
        // During the trial the health bar is the remaining pillar count.
        if(!fallen()&&trialCrashes()<0)super.heal(amount);
    }
    @Override public boolean hurt(DamageSource source,float amount){
        if(amount<=0||!isAlive()||isInvulnerableTo(source))return false;
        if(move()==Move.UNFOLD||fallen())return false;
        if(!storm()&&formation==null&&getType()==SENTINEL.get()&&(anchor!=null||savedFormation!=null))return false;
        if(trialCrashes()>=0&&!source.is(DamageTypes.GENERIC_KILL))return false;
        if(!fire()&&!echo()&&!unblockable(source)){
            // A successful contact is needed by the spell code to apply its independent Qi drain.
            if(guarded()||part()<0&&move()==Move.BELL&&frame()>=9&&frame()<53)return true;
            if(!source.is(DamageTypes.MAGIC)&&!source.is(DamageTypes.INDIRECT_MAGIC)
                    &&!source.is(DamageTypes.SONIC_BOOM)&&!source.is(DamageTypeTags.IS_FIRE)
                    &&!source.is(DamageTypes.WITHER)&&!source.is(DamageTypes.DRAGON_BREATH))amount*=.05f;
        }
        return super.hurt(source,amount);
    }
    @Override public boolean removeWhenFarAway(double d){return anchor==null&&part()<0;}
    @Override protected boolean shouldDropLoot(){return !echo()&&part()<0;}
    @Override public void startSeenByPlayer(ServerPlayer p){
        super.startSeenByPlayer(p);
        if(echo()||getType()==FRAGMENT.get())return;
        bar.addPlayer(p);
        if(formation!=null)formation.watch(p,true);
    }
    @Override public void stopSeenByPlayer(ServerPlayer p){
        super.stopSeenByPlayer(p);
        if(getType()==FRAGMENT.get())return;
        bar.removePlayer(p);
        if(formation!=null)formation.watch(p,false);
    }
    @Override public void remove(RemovalReason r){
        if(formation!=null&&part()==0)formation.close();
        bar.removeAllPlayers();super.remove(r);
    }
    @Override public void die(DamageSource src){
        if(formation!=null&&level() instanceof ServerLevel){
            // Keep the fallen mesh in the arena, with no death drops or kill credit.
            setHealth(1);
            if(!fallen())formation.fall(this);
            return;
        }
        super.die(src);bar.removeAllPlayers();
        if(won||!isDeadOrDying()||echo()||!(level() instanceof ServerLevel l))return;
        won=true;clearEchoes();
        if(anchor==null)return;
        if(fire()){
            if(l.getBlockEntity(anchor) instanceof CinderMaze.Heart h)h.trial.victory(this);
        }else if(l.getBlockState(anchor).is(ANVIL.get()))ForgeSeal.victory(l,anchor);
    }
    private void clearEchoes(){
        for(var m:level().getEntitiesOfClass(Warform.class,getBoundingBox().inflate(64),m->getUUID().equals(m.parent)))m.discard();
    }
    boolean inArena(Player p){
        return !p.isCreative()&&!p.isSpectator()&&p.isAlive()&&(anchor==null||
                (fire()?FlameTrial.arena(anchor).contains(p.position()):ForgeSeal.bounds(anchor).contains(p.position())));
    }
    @Override public void aiStep(){
        super.aiStep();
        if(!(level() instanceof ServerLevel l)||!isAlive())return;
        if(ward>0)ward--;
        if(getType()==FRAGMENT.get()){
            if(formation==null||!formation.present())discard();
            return;
        }
        if(isNoAi())return;
        if(getType()==SENTINEL.get()&&!storm()&&formation==null&&(savedFormation!=null||move()==Move.REST||move()==Move.ASSEMBLE)){
            formation=new ArmorFormation(this,savedFormation);
            savedFormation=null;
        }
        age++;
        if(echo()&&(age>=200||parent==null||!(l.getEntity(parent) instanceof Warform leader)||!leader.isAlive()||leader.sealed())){
            discard();return;
        }
        if(!echo()&&formation==null)bar.setProgress(getHealth()/getMaxHealth());
        if(anchor!=null){
            if(fire()&&(!(l.getBlockEntity(anchor) instanceof CinderMaze.Heart h)||!h.trial.owns(this))){discard();return;}
            if(!fire()&&!l.getBlockState(anchor).is(ANVIL.get())){discard();return;}
            var center=anchor.above(fire()?CinderMaze.RISE+FireGrid.HEIGHT:0).getCenter();
            if(formation==null&&(Math.abs(getY()-center.y)>10||position().distanceToSqr(center)>(fire()?31*31:23*23)))
                teleportTo(center.x,center.y+.55,center.z);
        }
        if(!(getTarget() instanceof Player player)||!inArena(player)||tickCount%30==0){
            setTarget(l.players().stream().filter(this::inArena).filter(p->distanceToSqr(p)<55*55)
                    .min(Comparator.comparingDouble(p->distanceToSqr(p))).orElse(null));
        }
        var enemy=getTarget();
        if(formation!=null){
            if(enemy==null&&anchor!=null&&++idle>=300){discard();return;}
            if(enemy!=null)idle=0;
            formation.tick(enemy);
            return;
        }
        if(enemy==null){
            if(anchor!=null&&++idle>=300){clearEchoes();discard();}
            // Never resume a half-wound charge when the last player re-enters the arena.
            if(move()==Move.RAM||move()!=Move.REST&&frame()>=move().duration)begin(Move.REST);
            return;
        }
        idle=0;
        if(move()==Move.REST||move()!=Move.CRASH&&frame()<6){
            lookAt(enemy,48,34);getLookControl().setLookAt(enemy,48,34);yBodyRot=getYRot();
        }
        if(move()==Move.REST){
            if(distanceToSqr(enemy)>8&&(getNavigation().isDone()||tickCount%8==0))getNavigation().moveTo(enemy,1.05);
            if(--next>0)return;
            if(sealed()&&distanceToSqr(enemy)>20)return;
            var pattern=trialCrashes()>=0?TRIAL_PATTERN:fire()?FIRE_PATTERN:STORM_PATTERN;
            Move action=sealed()?Move.SLASH:echo()?(distanceToSqr(enemy)>16?Move.DASH:Move.SLASH):pattern[cycle++%pattern.length];
            if(action==Move.SLASH&&distanceToSqr(enemy)>25)action=trialCrashes()>=0?Move.RAM:Move.DASH;
            if(action==Move.OVERLOAD&&!QiManager.consumeQi(this,24))action=Move.SPLIT;
            begin(action);
        }
        // Keep the windup's heading while the victim strafes. Vanilla body control
        // otherwise rotates back to the head's idle angle in the middle of a swing.
        if(move()==Move.DASH||move()==Move.SLASH){
            if(frame()<=(move()==Move.DASH?1:5))aim=enemy.position();
            if(move()!=Move.DASH||frame()<=9){
                double dx=aim.x-getX(),dz=aim.z-getZ();
                if(dx*dx+dz*dz>.01){
                    setYRot((float)Math.toDegrees(Math.atan2(-dx,dz)));yBodyRot=getYRot();setYHeadRot(yBodyRot);
                }
            }
        }
        act(enemy,frame());
        if(frame()>=move().duration){
            next=echo()?14:9+random.nextInt(8);
            begin(Move.REST);
        }
    }
    private void bolt(Vec3 spot,int warning){
        if(anchor!=null&&!ForgeSeal.bounds(anchor).contains(spot))return;
        // Strike the fixed target mark, drawing from the roof instead of spawning a fire-setting weather entity.
        // A jump must not leave a target ring suspended above the floor after the player lands.
        var below=com.example.examplemod.entity.SkillEffectEntity.blockHit(this,spot.add(0,.6,0),spot.add(0,-7,0));
        Vec3 base=(below.getType()==net.minecraft.world.phys.HitResult.Type.BLOCK?below.getLocation():spot).add(0,.06,0);
        var ceiling=com.example.examplemod.entity.SkillEffectEntity.blockHit(this,base.add(0,1,0),base.add(0,24,0));
        var type=move()==Move.DASH?Rift.Kind.TRAIL_BOLT:Rift.Kind.BOLT;
        Rift.show(this,type,base,ceiling.getLocation(),warning+7);
    }
    private void act(LivingEntity t,int f){
        Vec3 dir=aim.subtract(position()).multiply(1,0,1).normalize();
        switch(move()){
            case RAM -> ram(t,f);
            case TEMPEST -> {
                if(f==5||f==21){
                    for(int k=0;k<4;k++){
                        var d=new Vec3(0,0,1).yRot((float)(k*Math.PI/2+(f==5?0:Math.PI/4)));
                        bolt(position().add(d.scale(f==5?3.4:7.1)),21);
                    }
                }
            }
            case BOLTS -> {
                if(f==5||f==18||f==31)bolt(t.position(),18);
            }
            case CROSS -> {
                if(f==4){
                    aim=t.position();
                    bolt(aim,22);
                }
                if(f==4||f==12||f==20){
                    for(int k=0;k<4;k++){
                        double a=k*Math.PI/2+(cycle%2==0?0:Math.PI/4);
                        bolt(aim.add(sinOffset(a,f),0,sinOffset(a+Math.PI/2,f)),22);
                    }
                }
            }
            case HELM -> {
                if(f==8)Rift.show(this,Rift.Kind.HELM,getEyePosition(),t.getBoundingBox().getCenter()
                        .add(t.getDeltaMovement().scale(4)),22);
            }
            case BOOT -> {
                if(f==7)Rift.show(this,Rift.Kind.BOOT,t.position(),t.position(),29);
            }
            case SPLIT -> {
                if(f==5){
                    aim=t.position();
                    for(int i=0;i<4;i++)Rift.show(this,Rift.Kind.values()[Rift.Kind.NORTH.ordinal()+i],
                            position().add(0,1.55,0),aim,42);
                }
                if(f==46&&level().noCollision(this,getBoundingBox().move(aim.subtract(position()))))
                    teleportTo(aim.x,aim.y,aim.z);
            }
            case SPIN -> {
                if(f>=11&&f<=48&&f%4==0)getNavigation().moveTo(t,1.07);
                if(f==17||f==32||f==47)melee(4.2,7,10,false);
            }
            case SLASH -> {
                if(f==9||f==18&&!echo()){
                    Rift.show(this,Rift.Kind.CUT,position().add(0,1.2,0),aim.add(0,1,0),7);
                    melee(4.55,(float)getAttributeValue(Attributes.ATTACK_DAMAGE),9,true);
                }
            }
            case DASH -> {
                if(f==9)aim=position().add(dir.scale(19));
                if(f>=10&&f<=18){
                    double speed=SPEED[f-10];
                    setDeltaMovement(dir.x*speed,getDeltaMovement().y,dir.z*speed);
                    if(f==10)playSound(SoundEvents.TRIDENT_RIPTIDE_1,1,.83f);
                    if(!fire()&&(f&1)==0)Rift.show(this,Rift.Kind.WAKE,position(),position().add(dir),7);
                    if(storm()&&(f==11||f==14||f==17))bolt(position(),20);
                    melee(2.8,echo()?7:13,14,false);
                }
                if(f==19)setDeltaMovement(0,getDeltaMovement().y,0);
            }
            case OVERLOAD -> {
                if(f==19)splitEchoes(t);
            }
            case BRAND -> {
                if(f==9||f==15||f==21){
                    Vec3 a=getEyePosition(),b=t.getBoundingBox().getCenter().subtract(a).normalize().yRot((f-15)*.025f);
                    Rift.show(this,Rift.Kind.CURSE,a,a.add(b.scale(32)),41);
                }
            }
            case BURST -> {
                if(f==14||f==29){
                    var p=position().add(0,1.1,0);
                    for(int k=0;k<12;k++){
                        Vec3 v=new Vec3(0,0,1).yRot((float)(k*Math.PI/6+(f==29?.26:0)));
                        Rift.show(this,Rift.Kind.CURSE,p,p.add(v.scale(25)),45);
                    }
                }
            }
            default -> {}
        }
    }
    /** Track during the crouch, then commit to the direction indicated by the shoulders. */
    private void ram(LivingEntity target,int f){
        // If the chunk was not ticking during the windup, give players a fresh tell.
        if(f>RAM_LOCK&&ramDirection.lengthSqr()==0){begin(Move.RAM);return;}
        if(f<=RAM_LOCK){
            Vec3 heading=target.position().subtract(position()).multiply(1,0,1);
            if(heading.lengthSqr()>.001)ramDirection=heading.normalize();
            else if(ramDirection.lengthSqr()==0)ramDirection=Vec3.directionFromRotation(0,getYRot());
        }
        float yaw=(float)Math.toDegrees(Math.atan2(-ramDirection.x,ramDirection.z));
        setYRot(yaw);yBodyRot=yaw;setYHeadRot(yaw);
        setDeltaMovement(0,getDeltaMovement().y,0);
        if(f==RAM_LOCK)playSound(SoundEvents.BLAZE_SHOOT,1.5f,.62f);
        if(f<RAM_START||f>=RAM_END)return;
        if(f==RAM_START){
            ramStart=position();
            playSound(SoundEvents.TRIDENT_RIPTIDE_1,1.6f,.8f);
        }
        // Substeps use normal block collisions even when crossing a whole block per tick.
        double speed=f==RAM_START?.85:f==RAM_END-1?1.05:1.55;
        Vec3 step=ramDirection.scale(speed/4);
        for(int i=0;i<4;i++){
            move(MoverType.SELF,step);
            if(horizontalCollision){
                var impact=position().subtract(ramStart).horizontalDistanceSqr()>=1
                        ?FlameTrial.breakPillar((ServerLevel)level(),anchor,getBoundingBox()):null;
                setDeltaMovement(ramDirection.scale(-.58).add(0,.14,0));
                if(impact!=null)crash(impact);
                else {next=16;begin(Move.REST);}
                return;
            }
            melee(1.8,11,14,false);
        }
    }

    private void crash(BlockPos pillar){
        // End this dash before awarding a hit. Remaining in contact cannot score again.
        begin(Move.CRASH);
        crashes++;
        setHealth(getMaxHealth()*(CRASHES_TO_WIN-crashes)/CRASHES_TO_WIN);
        bar.setProgress(getHealth()/getMaxHealth());
        playSound(SoundEvents.AMETHYST_BLOCK_BREAK,2,.75f+crashes*.08f);
        if(crashes==CRASHES_TO_WIN)die(damageSources().flyIntoWall());
        else FlameTrial.scatter(this,anchor,pillar);
    }

    private static double sinOffset(double angle,int f){return Math.sin(angle)*(3.5+(f-4)*.4375);}
    void partStrike(Vec3 heading,double reach,float damage,int drain,boolean arc){
        aim=position().add(heading);
        melee(reach,damage,drain,arc);
    }
    private void melee(double reach,float damage,int drain,boolean arc){
        var dir=aim.subtract(position()).multiply(1,0,1).normalize();
        for(var p:level().getEntitiesOfClass(Player.class,getBoundingBox().inflate(reach),this::inArena)){
            if(distanceToSqr(p)>reach*reach||!hasLineOfSight(p))continue;
            if(arc&&p.position().subtract(position()).normalize().dot(dir)<-.08)continue;
            if((move()==Move.DASH||move()==Move.RAM||move()==Move.RELAY||move()==Move.HELM)&&!dashed.add(p.getUUID()))continue;
            var src=fire()||move()==Move.HELM?damageSources().indirectMagic(this,this):damageSources().mobAttack(this);
            if(BossImpact.hurtWithExplicitQi(p,src,damage,fire()&&move()==Move.RAM)){
                if(fire()&&p instanceof ServerPlayer sp&&move()==Move.SLASH)DisorderCombat.seal(sp,false);
                SkillManager.applyCombatQiDrain(p,drain);
                p.knockback(.32,getX()-p.getX(),getZ()-p.getZ());
            }
        }
    }
    void restorePose(Move action,int elapsed){
        entityData.set(MOVE,action.ordinal());
        entityData.set(START,level().getGameTime()-elapsed);
    }
    void splitEchoes(LivingEntity t){
        clearEchoes();
        for(int i:new int[]{-1,1}){
            var m=ECHO.get().create(level());
            if(m==null)continue;
            m.parent=getUUID();m.anchor=anchor;
            for(int k=0;k<8;k++){
                var offset=new Vec3(i*3,0,0).yRot(k*.7854f);
                m.moveTo(getX()+offset.x,getY(),getZ()+offset.z,getYRot(),0);
                if(level().noCollision(m))break;
            }
            m.setTarget(t);level().addFreshEntity(m);
        }
    }
    @Override public void addAdditionalSaveData(CompoundTag n){
        super.addAdditionalSaveData(n);
        if(anchor!=null)n.putLong("Anchor",anchor.asLong());
        if(trialCrashes()>=0)n.putInt("PillarCrashes",crashes);
        if(impactWard())n.putInt("CrashRemaining",Move.CRASH.duration-frame());
        if(parent!=null)n.putUUID("Summoner",parent);
        n.putInt("Lifetime",age);n.putInt("Cycle",cycle);n.putInt("Ward",ward);
        n.putBoolean("Storm",storm());
        n.putInt("QuakeSeals",quakeSeals);
        n.putLong("SealedUntil",sealedUntil);
        if(formation!=null&&part()==0)n.put("Assembly",formation.save());
        else if(savedFormation!=null)n.put("Assembly",savedFormation.copy());
    }
    @Override public void readAdditionalSaveData(CompoundTag n){
        super.readAdditionalSaveData(n);
        if(n.contains("Anchor"))anchor=BlockPos.of(n.getLong("Anchor"));
        if(n.contains("Assembly"))savedFormation=n.getCompound("Assembly").copy();
        if(trialCrashes()>=0){
            crashes=Math.min(CRASHES_TO_WIN-1,Math.max(0,n.getInt("PillarCrashes")));
            setHealth(getMaxHealth()*(CRASHES_TO_WIN-crashes)/CRASHES_TO_WIN);
            int remaining=Math.min(Move.CRASH.duration,n.getInt("CrashRemaining"));
            if(remaining>0){
                entityData.set(MOVE,Move.CRASH.ordinal());
                entityData.set(START,level().getGameTime()-Move.CRASH.duration+remaining);
            }
        }
        if(n.hasUUID("Summoner"))parent=n.getUUID("Summoner");
        age=n.getInt("Lifetime");cycle=n.getInt("Cycle");ward=n.getInt("Ward");next=16;
        quakeSeals=n.getInt("QuakeSeals");
        sealedUntil=n.getLong("SealedUntil");
        if (QiManager.collapsed(this)) {
            entityData.set(MOVE,Move.BROKEN.ordinal());
            entityData.set(START,level().getGameTime() - Move.BROKEN.duration + QiManager.collapseTicks(this));
        }
        if(!fire()&&!echo()&&n.getBoolean("Storm")){
            entityData.set(STORM,true);bar.setColor(BossEvent.BossBarColor.YELLOW);
        }
    }
}
