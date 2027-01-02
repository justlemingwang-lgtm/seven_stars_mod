package com.example.examplemod.disorder;

import com.example.examplemod.qi.QiManager;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;
import java.util.Objects;

import static com.example.examplemod.disorder.Warform.Move;
import static com.example.examplemod.disorder.Warform.Move.*;
import static java.lang.Math.*;

/** One encounter, one attack clock. The helm owns the save and the other three are transient hit targets. */
final class ArmorFormation {
    static final int HP=105, QI=80;
    private record Turn(int part,Move move) {}
    private static final Turn[] ORDER={
            new Turn(0,HELM),new Turn(1,CLOSE),new Turn(1,BELL),new Turn(2,SPIN),
            new Turn(3,CLOSE),new Turn(-1,RELAY),new Turn(2,CLOSE),new Turn(3,BOOT),
            new Turn(0,CLOSE),new Turn(-1,RELAY)
    };
    private final Warform[] pieces=new Warform[4];
    private final Vec3[] landing=new Vec3[4];
    private final ServerLevel world;
    private final Vec3 origin;
    private final boolean floating;
    private final float yaw;
    private int cursor,relay=4,rest=8,active=-1,fallen,settling;
    private boolean closed;
    private long bellUntil;
    private Vec3 heading=Vec3.ZERO,launch=Vec3.ZERO;

    ArmorFormation(Warform helm,CompoundTag saved){
        world=(ServerLevel)helm.level();
        origin=saved==null?helm.position():position(saved);
        floating=saved==null?helm.isNoGravity():saved.getBoolean("Floating");
        yaw=saved==null?helm.getYRot():saved.getFloat("Yaw");
        cursor=saved==null?0:Math.floorMod(saved.getInt("Turn"),ORDER.length);
        for(int i=0;i<4;i++){
            Warform piece=pieces[i]=i==0?helm:Objects.requireNonNull(DisorderCombat.FRAGMENT.get().create(world));
            piece.assign(this,i);
            if(saved==null){
                piece.moveTo(origin.x,origin.y,origin.z,yaw,0);
                if(i==0)piece.begin(UNFOLD);
                else piece.restorePose(UNFOLD,0);
            }else{
                CompoundTag tag=saved.getCompound("Piece"+i);
                Vec3 location=position(tag);
                piece.moveTo(location.x,location.y,location.z,tag.getFloat("Yaw"),0);
                piece.setHealth(max(1,tag.getFloat("HP")));
                int broken=tag.getInt("Broken");
                QiManager.getData(piece).ifPresent(q->q.setCollapseTicks(broken));
                // Ending a collapse normally fills Qi. Restore the saved value after setting that state.
                QiManager.setQi(piece,tag.getInt("Qi"));
                piece.restoreWard(tag.getInt("Ward"));
                if(tag.getBoolean("Down")){
                    landing[i]=location;
                    fallen++;
                    piece.restorePose(FALLEN,FALLEN.duration);
                }else if(broken>0)piece.restorePose(BROKEN,BROKEN.duration-broken);
                else piece.restorePose(REST,0);
            }
            piece.setYBodyRot(piece.getYRot());
            piece.setYHeadRot(piece.getYRot());
            if(i!=0&&!world.addFreshEntity(piece)){
                close();
                helm.discard();
                return;
            }
        }
        meters();
        for(ServerPlayer p:helm.bar.getPlayers())watch(p,true);
    }

    private static Vec3 position(CompoundTag n){
        return new Vec3(n.getDouble("X"),n.getDouble("Y"),n.getDouble("Z"));
    }
    private static CompoundTag at(Vec3 v,float yaw){
        var n=new CompoundTag();
        n.putDouble("X",v.x);n.putDouble("Y",v.y);n.putDouble("Z",v.z);n.putFloat("Yaw",yaw);
        return n;
    }
    CompoundTag save(){
        CompoundTag n=at(origin,yaw);
        n.putBoolean("Floating",floating);
        n.putInt("Turn",cursor);
        for(var piece:pieces){
            int i=piece.part();
            // Save the grounded pose during fusion. Reloading must never revive a part or create another loot source.
            var tag=at(landing[i]!=null?landing[i]:piece.position(),piece.getYRot());
            tag.putBoolean("Down",piece.fallen());
            tag.putFloat("HP",piece.getHealth());
            tag.putInt("Qi",QiManager.getQi(piece));
            tag.putInt("Broken",QiManager.collapseTicks(piece));
            tag.putInt("Ward",piece.wardTicks());
            n.put("Piece"+i,tag);
        }
        return n;
    }
    boolean present(){return !closed&&!pieces[0].isRemoved();}
    Warform conductor(){return pieces[0];}
    void cancelSpecials(){
        bellUntil=0;
        relay=4;
        if(active>=0&&pieces[active].move()!=CLOSE){
            pieces[active].begin(REST);
            active=-1;
            rest=10;
        }
        protect();
    }
    void watch(ServerPlayer p,boolean watching){
        for(int i=1;i<4;i++){
            if(pieces[i]==null)continue;
            if(watching)pieces[i].bar.addPlayer(p);
            else pieces[i].bar.removePlayer(p);
        }
    }
    void close(){
        if(closed)return;
        closed=true;
        for(int i=1;i<4;i++)if(pieces[i]!=null){
            pieces[i].bar.removeAllPlayers();
            pieces[i].discard();
        }
    }
    private void meters(){
        for(var p:pieces){
            p.bar.setColor(p.fallen()?BossBarColor.PURPLE:p.part()==active?BossBarColor.YELLOW:BossBarColor.WHITE);
            p.bar.setProgress(p.fallen()?0:p.getHealth()/p.getMaxHealth());
        }
    }

    void interrupt(Warform piece){
        if(piece.part()==1)bellUntil=0;
        if(active==piece.part()){
            active=-1;
            rest=10;
        }
        protect();
    }
    void fall(Warform piece){
        landing[piece.part()]=piece.position();
        fallen++;
        piece.setDeltaMovement(Vec3.ZERO);
        piece.begin(FALLEN);
        interrupt(piece);
        meters();
    }
    private void protect(){
        var legs=pieces[2];
        int mask=world.getGameTime()<bellUntil?1:0;
        if(legs.move()==SPIN&&legs.frame()>=11&&legs.frame()<50)mask|=2;
        for(var p:pieces)p.protection(p.fallen()?0:mask);
    }

    void tick(LivingEntity target){
        if(!present())return;
        var helm=pieces[0];
        for(var p:pieces)if(p.isRemoved()){
            // A command or chunk removal must not leave an unwinnable encounter.
            helm.discard();
            return;
        }
        if(helm.move()==UNFOLD){
            int f=helm.frame();
            for(var p:pieces){
                double s=ease((f-5)/34.);
                Vec3 v=origin.lerp(home(p.part(),0),s).add(0,sin(PI*s)*1.45,0);
                p.setPos(v);
                if(f>=UNFOLD.duration)p.begin(REST);
            }
            return;
        }
        if(fallen==4){
            fuse();
            return;
        }
        for(var p:pieces){
            if(p.fallen()){
                p.setPos(landing[p.part()]);
                continue;
            }
            if(p.move()==BROKEN&&p.frame()>=BROKEN.duration)p.begin(REST);
            if(p.move()==REST&&target!=null){
                Vec3 to=home(p.part(),max(0,helm.tickCount-UNFOLD.duration)*.005).subtract(p.position());
                for(var other:pieces)if(other!=p&&!other.fallen()){
                    var away=p.position().subtract(other.position());
                    if(away.lengthSqr()<4.84)to=to.normalize().add(away.normalize().scale(2.2));
                }
                glide(p,to,.15);
                face(p,target.position().subtract(p.position()));
            }
        }
        if(active>=0){
            Warform actor=pieces[active];
            // The ringing bell lingers after its caster releases the turn. It can overlap the
            // next actor's thorns without creating a second attack clock.
            int duration=actor.move()==BELL?19:actor.move().duration;
            if(target==null||actor.frame()>=duration){
                actor.begin(REST);
                active=-1;
                rest=relay<4?1:10;
            }else perform(actor,target);
        }else if(target!=null&&rest--<=0)choose(target);
        protect();
        meters();
    }

    private void choose(LivingEntity target){
        if(conductor().sealed()){
            for(int i=0;i<4;i++){
                int index=(cursor+i)%4;
                if(pieces[index].move()!=REST)continue;
                cursor=(cursor+i+1)%ORDER.length;
                start(index,CLOSE,target);
                return;
            }
            return;
        }
        for(int count=0;count<=ORDER.length;count++){
            while(relay<4){
                int i=relay++;
                if(pieces[i].move()==REST){start(i,RELAY,target);return;}
            }
            Turn turn=ORDER[cursor];
            cursor=(cursor+1)%ORDER.length;
            if(turn.move==RELAY)relay=0;
            else if(pieces[turn.part].move()==REST){start(turn.part,turn.move,target);return;}
        }
        rest=4;
    }

    private void start(int index,Move move,LivingEntity victim){
        active=index;
        var actor=pieces[index];
        heading=victim.position().subtract(actor.position()).multiply(1,0,1).normalize();
        launch=actor.position();
        actor.begin(move);
        face(actor,heading);
    }
    private void perform(Warform p,LivingEntity victim){
        int f=p.frame();
        Vec3 to=victim.position().subtract(p.position()).multiply(1,0,1);
        if(f<=(p.move()==HELM?6:10)&&to.lengthSqr()>.01)heading=to.normalize();
        face(p,heading);
        switch(p.move()){
            case HELM -> {
                // The helmet itself flies out and back, keeping its actual hitbox throughout.
                if(f>=8&&f<=18){
                    glide(p,heading.scale(1.52),1.52);
                    p.partStrike(heading,1.9,10,16,false);
                }else if(f>18&&f<=32){
                    if(f==19)p.clearHits();
                    glide(p,launch.subtract(p.position()),1.36);
                    p.partStrike(heading,1.9,9,12,false);
                }
            }
            case BELL -> {
                if(f==9)bellUntil=world.getGameTime()+44;
            }
            case BOOT -> {
                if(f==7)Rift.show(p,Rift.Kind.BOOT,victim.position(),victim.position(),29);
            }
            case SPIN -> {
                if(f>=11&&f<=45)glide(p,to,.28);
                if(f==17||f==32||f==47)p.partStrike(heading,3.75,7,10,false);
            }
            case CLOSE -> {
                if(f<=12&&to.length()>2.25){
                    double speed=min(1.34,max(.74,(to.length()-2)/(13-f)));
                    glide(p,heading.scale(speed),speed);
                }
                switch(p.part()){
                    case 0 -> {
                        if(f>=12&&f<16)glide(p,heading,.74);
                        if(f==15)p.partStrike(heading,3.25,10,12,false);
                    }
                    case 1 -> {
                        if(f==14){
                            Rift.show(p,Rift.Kind.CUT,p.position().add(0,1,0),p.position().add(heading.scale(4)).add(0,1,0),7);
                            p.partStrike(heading,4.6,12,12,true);
                        }
                    }
                    case 2 -> {
                        if(f==13||f==24)p.partStrike(heading,3.65,7,8,false);
                    }
                    case 3 -> {
                        if(f==16)p.partStrike(heading,3.5,13,15,true);
                    }
                }
            }
            case RELAY -> {
                if(f>=11&&f<=21){
                    glide(p,heading.scale(1.65),1.65);
                    if(f%2==1)Rift.show(p,Rift.Kind.WAKE,p.position(),p.position().add(heading),7);
                    p.partStrike(heading,2.35,11,12,false);
                }
            }
            default -> {}
        }
    }
    private static void face(Warform p,Vec3 dir){
        float angle=(float)toDegrees(atan2(-dir.x,dir.z));
        p.setYRot(angle);p.setYBodyRot(angle);p.setYHeadRot(angle);
    }
    private void glide(Warform p,Vec3 delta,double speed){
        Vec3 step=delta.normalize().scale(min(speed,delta.length()));
        Vec3 offset=p.position().add(step).subtract(origin);
        if(offset.horizontalDistance()>17.5)step=step.subtract(offset.multiply(1,0,1).normalize().scale(offset.horizontalDistance()-17.5));
        p.move(MoverType.SELF,step);
    }
    private Vec3 home(int i,double turn){
        double a=toRadians(yaw)+PI*(.25+i*.5)+turn;
        return origin.add(-sin(a)*7,0,cos(a)*7);
    }
    private static double ease(double s){
        s=max(0,min(1,s));
        return s*s*(3-2*s);
    }
    private void fuse(){
        if(++settling<23)return;
        var helm=pieces[0];
        if(settling==23){
            helm.begin(FUSE);
            for(int i=1;i<4;i++)pieces[i].restorePose(FUSE,0);
        }
        int f=helm.frame();
        for(var p:pieces){
            int i=p.part();
            double s=ease((f-7-(3-i)*2)/34.);
            Vec3 from=landing[i];
            Vec3 arc=origin.subtract(from).multiply(1,0,1).normalize().yRot((float)(PI/2));
            p.setPos(from.lerp(origin,s).add(arc.scale(2.2*sin(PI*s))).add(0,2.6*sin(PI*s),0));
            p.setYRot(yaw);p.setYBodyRot(yaw);p.setYHeadRot(yaw);
        }
        if(f>=FUSE.duration){
            close();
            helm.setPos(origin);
            helm.assemble(floating);
        }
    }
}
