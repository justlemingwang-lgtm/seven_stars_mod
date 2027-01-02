package com.example.examplemod.disorder;

import com.example.examplemod.event.BossRewards;
import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.BossEvent;
import net.minecraft.world.phys.*;
import static com.example.examplemod.disorder.FireGrid.*;
import static com.example.examplemod.disorder.CinderMaze.RISE;

/** The trial belongs to the sigil, not to whoever happened to reach the roof first. */
final class FlameTrial {
    static final int FIRST=400, SECOND=440;
    private final CinderMaze.Heart heart;
    private int round,time,empty,missing;
    private UUID elite;
    private ServerBossEvent bar;
    FlameTrial(CinderMaze.Heart heart){this.heart=heart;}
    private BlockPos origin(){return heart.getBlockPos();}
    private ServerLevel level(){return (ServerLevel)heart.getLevel();}
    private Vec3 center(){return origin().above(RISE+HEIGHT).getCenter().add(0,1.42,0);}
    static AABB arena(BlockPos a){
        return new AABB(a.above(RISE+HEIGHT)).inflate(HALF+.5,0,HALF+.5).expandTowards(0,18,0);
    }
    private List<ServerPlayer> present(){
        var bounds=arena(origin());
        return level().players().stream().filter(p->!p.isSpectator()&&p.isAlive()&&bounds.contains(p.position())).toList();
    }
    boolean owns(Warform m){return round==3&&m.getUUID().equals(elite);}
    // Only the eight real four-block pillars on this roof can break a charge.
    static BlockPos breakPillar(ServerLevel level, BlockPos origin, AABB contact){
        int floor=origin.getY()+RISE+HEIGHT;
        if(contact.minY>=floor+5||contact.maxY<=floor+1)return null;
        var area=contact.inflate(.002,0,.002);
        for(var pos:BlockPos.betweenClosed(BlockPos.containing(area.minX,floor,area.minZ),
                BlockPos.containing(area.maxX,floor,area.maxZ))){
            if(!pillar(pos.getX()-origin.getX(),pos.getZ()-origin.getZ()))continue;
            boolean intact=true;
            for(int y=1;y<=4;y++)
                if(!level.getBlockState(new BlockPos(pos.getX(),floor+y,pos.getZ())).is(CinderMaze.WALL.get())){
                    intact=false;break;
                }
            if(intact){
                var foot=pos.above();
                for(int i=0;i<4;i++)level.removeBlock(foot.above(i),false);
                return foot;
            }
        }
        return null;
    }
    // One ring per shattered pillar. Four gaps rotate between impacts. Stop at the roof's edge.
    static void scatter(Warform boss,BlockPos origin,BlockPos foot){
        var source=foot.getCenter().add(0,.42,0);
        int dx=foot.getX()-origin.getX(),dz=foot.getZ()-origin.getZ();
        for(int i=0;i<28;i++){
            if(i%7==0)continue;
            double angle=(i+boss.trialCrashes()*.75)*Math.PI/14;
            double x=Math.cos(angle),z=Math.sin(angle);
            double length=Math.min((Math.copySign(HALF,x)-dx)/x,(Math.copySign(HALF,z)-dz)/z);
            var dir=new Vec3(x,0,z);
            Rift.launch(boss.level(),boss,i%7==1||i%7==6?Rift.Kind.GLASS:Rift.Kind.CINDER,
                    source.add(dir.scale(.8)),source.add(dir.scale(length)),9+(int)Math.ceil(length/.85));
        }
    }
    boolean running(){return round>0;}
    void start(ServerPlayer p){
        if(round!=0||p.isSpectator()||!p.isAlive()||level().getDifficulty()==net.minecraft.world.Difficulty.PEACEFUL)return;
        heart.restorePillars();
        phase(1);
    }
    private void phase(int step){
        closeBar();
        round=step;time=empty=missing=0;heart.setChanged();
        sound(SoundEvents.BEACON_ACTIVATE);
        if(step==3){
            var mob=DisorderCombat.FLAME.get().create(level());
            if(mob==null){reset();return;}
            var at=center().add(0,-.92,5);
            mob.moveTo(at.x,at.y,at.z,180,0);
            mob.setYBodyRot(180);mob.setYHeadRot(180);
            mob.bind(origin());elite=mob.getUUID();
            if(!level().addFreshEntity(mob))reset();
        }
    }
    private void sound(SoundEvent sound){
        level().playSound(null,origin().above(RISE+HEIGHT),sound,SoundSource.HOSTILE,1.8f,round==1?.9f:1.2f);
    }
    void tick(){
        if(!running())return;
        var players=present();
        if(level().getDifficulty()==net.minecraft.world.Difficulty.PEACEFUL||players.isEmpty()&&++empty>=120){
            reset();return;
        }
        if(!players.isEmpty())empty=0;
        if(round==3){
            if(elite==null||level().getEntity(elite)==null){if(++missing>100)reset();}else missing=0;
            return;
        }
        if(bar==null)bar=new ServerBossEvent(Component.empty(),
                round==1?BossEvent.BossBarColor.YELLOW:BossEvent.BossBarColor.PURPLE,BossEvent.BossBarOverlay.PROGRESS);
        if(time%5==0){
            for(var p:List.copyOf(bar.getPlayers()))if(!players.contains(p))bar.removePlayer(p);
            for(var p:players)if(!bar.getPlayers().contains(p))bar.addPlayer(p);
        }
        if(players.isEmpty())return;
        time++;
        int length=round==1?FIRST:SECOND;
        bar.setProgress(1-(float)time/length);
        if(time%20==0)heart.setChanged();
        if(round==1){
            // A four-block safe lane traverses the deck. The two sides take turns.
            if(time>=34&&time<=315&&(time-34)%34==0){
                int wave=(time-34)/34;
                double sign=wave%2==0?1:-1;
                int gap=(int)Math.round(7*Math.sin(wave*.95));
                for(int i=-20;i<=20;i++){
                    if(Math.abs(i-gap)<=2)continue;
                    double side=1.08*i;
                    var a=center().add(side,0,-22*sign);
                    var b=center().add(side,0,22*sign);
                    Rift.launch(level(),null,Rift.Kind.CINDER,a,b,78);
                }
                sound(SoundEvents.AMETHYST_BLOCK_CHIME);
            }
        }else{
            // Counter-rotating spokes, then a pair of sweeping flank volleys.
            if(time>=26&&time<366&&time%8==2){
                for(int i=0;i<6;i++){
                    double angle=i*Math.PI/3+(i%2==0?1:-1)*time*.022;
                    Vec3 dir=new Vec3(Math.cos(angle),0,Math.sin(angle));
                    Rift.launch(level(),null,Rift.Kind.GLASS,center().add(dir.scale(.75)),center().add(dir.scale(22)),57);
                }
            }
            if(time==120||time==260){
                double sign=time==120?1:-1;
                for(int i=-10;i<=10;i++)if(Math.abs(i)>1)Rift.launch(level(),null,Rift.Kind.CINDER,
                        center().add(-21*sign,0,i*2),center().add(21*sign,0,i*2),89);
                sound(SoundEvents.BEACON_POWER_SELECT);
            }
            // Angled shots reach the corners. Lock in the direction before the nine-tick tell.
            if(time>=60&&time<=340&&time%40==20){
                for(var player:players){
                    var target=player.getBoundingBox().getCenter();
                    var v=target.subtract(center()).normalize();
                    if(v.lengthSqr()<.1)continue;
                    Rift.launch(level(),null,Rift.Kind.GLASS,center().add(v),target.add(v.scale(2)),56);
                }
            }
        }
        if(time>=length)phase(round+1);
    }
    void closeBar(){if(bar!=null){bar.removeAllPlayers();bar=null;}}
    void reset(){
        closeBar();
        if(elite!=null&&level().getEntity(elite) instanceof Warform w&&w.isAlive()&&w.bound(origin()))w.discard();
        for(var r:level().getEntitiesOfClass(Rift.class,arena(origin()).inflate(3),r->
                r.kind.barrage()||r.owner() instanceof Warform w&&w.bound(origin())))r.discard();
        elite=null;round=time=empty=missing=0;heart.setChanged();
    }
    void victory(Warform m){
        if(!owns(m)||!heart.active())return;
        if(m.trialCrashes()!=Warform.CRASHES_TO_WIN){reset();return;}
        for(var p:present())Witchfire.reward(p);
        // Also evacuate people still climbing or standing above the roof before removing the floor.
        var whole=arena(origin()).expandTowards(0,-HEIGHT-2,0).inflate(1,3,1);
        for(var p:List.copyOf(level().players()))if(whole.contains(p.position()))heart.leave(p);
        sound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE);
        heart.hide();
        new BossRewards(level(),origin()).victory();
    }
    void save(CompoundTag n){
        n.putInt("Round",round);n.putInt("RoundTime",time);
        if(elite!=null)n.putUUID("TrialElite",elite);
    }
    void load(CompoundTag n){
        closeBar();round=n.getInt("Round");time=n.getInt("RoundTime");
        elite=n.hasUUID("TrialElite")?n.getUUID("TrialElite"):null;
    }
}
