package com.example.examplemod.light;

import com.example.examplemod.balance.Balance;
import com.example.examplemod.balance.BalanceArt;
import com.example.examplemod.qi.QiManager;
import com.example.examplemod.relic.ChainLinks;
import com.example.examplemod.stage2.SkillDisableManager;
import com.example.examplemod.stage2.SkillIds;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import java.util.UUID;
import static com.example.examplemod.light.LightMob.Action;
import static com.example.examplemod.light.SunMotion.ease;
import static java.lang.Math.*;

/** Server-side pursuit. A planted seal has its own line of sight, ordinary beams never do. */
final class SunHunt {
    private final LightMob boss;
    private int chase,judgment,hidden,memory;
    private boolean leapNext;
    private UUID attacker,locked;
    private Vec3 launch=Vec3.ZERO;
    SunHunt(LightMob boss){this.boss=boss;}

    private boolean inHall(Vec3 p){
        Vec3 d=p.subtract(boss.center());
        return abs(d.x)<=51&&abs(d.z)<=35&&d.y>=-12&&d.y<=48;
    }
    private boolean valid(LivingEntity e){
        return e!=null&&e.isAlive()&&e.level()==boss.level()&&inHall(e.position())
            &&!e.isSpectator()&&!(e instanceof Player p&&p.isCreative())&&boss.canAttack(e);
    }
    void remember(ServerPlayer p){
        if(!valid(p))return;
        if(!p.getUUID().equals(attacker))hidden=0;
        attacker=p.getUUID();memory=240;
    }
    void tick(ServerLevel level){
        if(chase>0)chase--;
        if(judgment>0)judgment--;
        if(memory>0&&--memory==0){attacker=null;hidden=0;}
        if(inHall(boss.position()))return;
        // Arena bounds follow the nave and transept, not the lamp's regeneration sphere.
        boss.getNavigation().stop();
        boss.cancelMotion();boss.finish(10);
        boss.setDeltaMovement(Vec3.ZERO);
        boss.fallDistance=0;
        for(BlockPos p:BlockPos.withinManhattan(boss.origin.south(3),5,1,5)){
            Vec3 foot=Vec3.atBottomCenterOf(p);
            if(level.noCollision(boss,boss.getBoundingBox().move(foot.subtract(boss.position())))
                    &&!level.getBlockState(p.below()).getCollisionShape(level,p.below()).isEmpty()){
                boss.teleportTo(foot.x,foot.y,foot.z);return;
            }
        }
    }
    LivingEntity target(ServerLevel level,LivingEntity normal){
        if(locked!=null&&boss.move()!=Action.IDLE)
            return level.getEntity(locked) instanceof LivingEntity e&&valid(e)?e:null;
        if(attacker!=null){
            LivingEntity p=normal!=null&&attacker.equals(normal.getUUID())?normal:level.getPlayerByUUID(attacker);
            if(!valid(p))return valid(normal)?normal:null;
            boolean blocked=!clear(p);
            hidden=blocked?hidden+1:0;
            if(blocked||!valid(normal)||boss.distanceTo(p)>=8)return p;
        }
        return valid(normal)?normal:null;
    }
    boolean clear(LivingEntity t){
        Vec3 to=t.getBoundingBox().getCenter();
        return boss.hasLineOfSight(t)&&SunArt.clip(boss,boss.getEyePosition(),to).distanceToSqr(to)<.001;
    }
    Action choose(LivingEntity t,boolean visible,boolean phase){
        double distance=boss.distanceTo(t);
        int qi=QiManager.getQi(boss);
        boolean cover=hidden>=20&&t.getUUID().equals(attacker);
        if(judgment==0&&qi>=Action.VERDICT.cost&&(cover||phase&&visible))return Action.VERDICT;
        if(chase>0||distance<8&&!cover)return null;
        boolean jump=cover||abs(t.getY()-boss.getY())>2||distance>20||leapNext;
        if(jump&&qi>=Action.PLUNGE.cost&&(visible||cover))return Action.PLUNGE;
        return visible?Action.RUSH:null;
    }
    void begin(Action action,LivingEntity t){
        locked=null;
        if(action!=Action.RUSH&&action!=Action.PLUNGE&&action!=Action.VERDICT)return;
        if(t==null)return;
        locked=t.getUUID();
        if(action==Action.VERDICT)judgment=640;
        else {chase=116;leapNext=action==Action.RUSH;}
        boss.mark(t.position());
    }
    private Vec3 floor(LivingEntity target){
        Vec3 p=target.position();
        Vec3 hit=SunArt.clip(boss,p.add(0,.1,0),p.add(0,-12,0));
        return hit.y<=p.y-11.99?p:hit;
    }
    private void travel(Vec3 to,double speed){
        Vec3 delta=to.subtract(boss.position());
        if(delta.length()>speed)delta=delta.normalize().scale(speed);
        if(inHall(boss.position().add(delta)))boss.move(MoverType.SELF,delta);
    }
    boolean attack(ServerLevel l,LivingEntity t,Action a,int tick){
        if(a!=Action.RUSH&&a!=Action.PLUNGE&&a!=Action.VERDICT)return false;
        int lock=a==Action.VERDICT?16:a==Action.PLUNGE?23:8;
        if(tick<=lock){
            if(t==null){abort(a);return true;}
            boss.face(t);
            if(tick==lock)boss.mark(floor(t));
            if(a==Action.VERDICT&&tick==lock)
                l.playSound(null,BlockPos.containing(boss.mark()),SoundEvents.BELL_BLOCK,
                    net.minecraft.sounds.SoundSource.HOSTILE,1.5f,.7f);
        }
        if(tick==a.wind){
            if(!QiManager.consumeQi(boss,a.cost)){abort(a);return true;}
            launch=boss.position();
            boss.playSound(a==Action.VERDICT?SoundEvents.GLASS_BREAK:SoundEvents.TRIDENT_RIPTIDE_3,1.3f,.86f);
        }
        switch(a){
            case RUSH->rush(l,t,tick);
            case PLUNGE->plunge(l,t,tick);
            case VERDICT->verdict(l,tick);
            default->{}
        }
        return true;
    }
    private void abort(Action a){
        if(a==Action.VERDICT)judgment=100;
        boss.cancelMotion();boss.finish(15);
    }
    private void rush(ServerLevel l,LivingEntity t,int tick){
        if(tick>=12&&tick<=26){
            Vec3 delta=boss.mark().subtract(boss.position()).multiply(1,0,1);
            if(delta.length()>2.1)travel(boss.position().add(delta.scale(1-2.1/delta.length())),1.32);
        }
        if(tick==29){
            boss.playSound(SoundEvents.PLAYER_ATTACK_SWEEP,1.6f,.73f);
            boss.sweep(l,4,10);
        }
        if(tick>=30&&tick<=34&&t!=null)boss.face(t);
        if(tick==34)boss.playSound(SoundEvents.TRIDENT_HIT,1.1f,.85f);
        if(tick==45){
            boss.playSound(SoundEvents.TRIDENT_THROW,1.3f,.64f);
            boss.trace(l,Action.RUSH,7,.6,13,14);
            boss.finish(21);
        }
    }
    private void plunge(ServerLevel l,LivingEntity t,int tick){
        if(tick<12)return;
        boss.setDeltaMovement(Vec3.ZERO);
        boss.fallDistance=0;
        if(tick<=22){
            double height=7*(1-pow((22-tick)/11.,2));
            travel(launch.add(0,height,0),1.4);
        }
        if(tick==23)boss.playSound(SoundEvents.WARDEN_SONIC_CHARGE,.82f,1.45f);
        if(tick==32){
            if(t!=null)boss.mark(floor(t));
            // Do not mark an unreachable target as the landing site.
            Vec3 d=boss.mark().subtract(boss.position());
            if(d.horizontalDistance()>32){
                Vec3 p=boss.position().add(d.x*32/d.horizontalDistance(),0,d.z*32/d.horizontalDistance());
                boss.mark(SunArt.clip(boss,p,p.add(0,-16,0)));
            }
            launch=boss.position();
        }
        if(tick==34){
            boss.playSound(SoundEvents.WARDEN_SONIC_BOOM,1,1.32f);
            boss.trace(l,Action.PLUNGE,36,.52,8,14);
        }
        if(tick>=42&&tick<=56){
            Vec3 d=boss.mark().subtract(launch);
            double k=ease(41,55,tick),drop=pow(ease(46,56,tick),2);
            travel(launch.add(d.x*k,d.y*drop,d.z*k),3.8);
        }
        if(tick==56){
            boss.playSound(SoundEvents.ANVIL_LAND,1.7f,.69f);
            // A new wall can stop the actual body. Never strike a remote marked point.
            if(boss.position().distanceToSqr(boss.mark())<=2.25&&
                    !l.noCollision(boss,boss.getBoundingBox().move(0,-.15,0))){
                for(var p:l.players())if(p.distanceToSqr(boss.mark())<=3.5*3.5&&boss.strike(p,14,18,false))
                    p.knockback(.62,boss.getX()-p.getX(),boss.getZ()-p.getZ());
            }
            boss.finish(28);
        }
    }
    private void verdict(ServerLevel l,int tick){
        if(tick==32||tick==42)l.playSound(null,BlockPos.containing(boss.mark()),SoundEvents.BELL_BLOCK,
            net.minecraft.sounds.SoundSource.HOSTILE,1.5f,.65f+tick*.015f);
        if(tick!=Action.VERDICT.wind)return;
        var mark=boss.mark();
        l.playSound(null,BlockPos.containing(mark),SoundEvents.BEACON_DEACTIVATE,
            net.minecraft.sounds.SoundSource.HOSTILE,2,.75f);
        for(var p:l.players())if(insideSeal(p)&&boss.hit(p,11,26,true)&&p.isAlive())seal(p);
        boss.finish(32);
    }
    boolean insideSeal(LivingEntity p){
        Vec3 d=p.position().subtract(boss.mark());
        if(!valid(p)||d.horizontalDistanceSqr()>3.5*3.5||abs(d.y)>2.5)return false;
        Vec3 from=boss.mark().add(0,.25,0),to=p.getBoundingBox().getCenter();
        return SunArt.clip(boss,from,to).distanceToSqr(to)<.001;
    }
    static void seal(ServerPlayer p){
        // Seal the four Curios skills, even across swaps. Reserve mode rejects level_guard.
        for(String id:new String[]{SkillIds.GOAT_HORN,SkillIds.TRIANGLE,BalanceArt.GUARD.id()})
            if(SkillDisableManager.getDisabledTicks(p,id)<300)SkillDisableManager.disableSkill(p,id,300,false);
        ChainLinks.seal(p);
        p.displayClientMessage(net.minecraft.network.chat.Component.translatable(
            Balance.reserveMode(p)?"message.sevenstars.sun_reserve":"message.sevenstars.sun_seal"),true);
    }
    void save(CompoundTag tag){
        tag.putInt("Pursuit",chase);tag.putInt("Verdict",judgment);tag.putBoolean("LeapNext",leapNext);
    }
    void load(CompoundTag tag){
        chase=tag.getInt("Pursuit");judgment=tag.getInt("Verdict");leapNext=tag.getBoolean("LeapNext");
    }
}
