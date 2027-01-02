package com.example.examplemod.disorder;

import com.example.examplemod.entity.SkillEffectEntity;
import com.example.examplemod.skill.SkillManager;
import com.example.examplemod.event.BossImpact;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;
import net.minecraftforge.network.NetworkHooks;
import java.util.HashSet;
import java.util.UUID;

/** A cast has a fixed path. The renderer and the server use the same clock and curve. */
public final class Rift extends Entity implements IEntityAdditionalSpawnData {
    public enum Kind {
        CINDER,GLASS,CURSE,HELM,BELL,SPIN,BOOT,RETURN,JET,CUT,BOLT,TRAIL_BOLT,WAKE,
        NORTH,EAST,SOUTH,WEST;
        public boolean part(){return ordinal()>=NORTH.ordinal();}
        public int index(){return ordinal()-NORTH.ordinal();}
        public boolean barrage(){return this==CINDER||this==GLASS;}
    }
    public Kind kind;
    public Vec3 from,to;
    public int life,ownerId;
    private UUID ownerUUID;
    private final HashSet<UUID> struck=new HashSet<>();
    public Rift(EntityType<? extends Rift> type,Level w){super(type,w);noPhysics=true;noCulling=true;}
    public static Rift show(LivingEntity owner,Kind kind,Vec3 a,Vec3 b,int ticks){
        return launch(owner.level(),owner,kind,a,b,ticks);
    }
    static Rift launch(Level level,LivingEntity owner,Kind kind,Vec3 a,Vec3 b,int ticks){
        Rift r=new Rift(DisorderCombat.RIFT.get(),level);
        // Stop just in front of the face. A point exactly on a wall can destroy the return flight.
        if(kind==Kind.HELM){
            var hit=SkillEffectEntity.blockHit(owner,a,b);
            if(hit.getType()==HitResult.Type.BLOCK)b=a.lerp(hit.getLocation(),.998);
        }
        r.from=a;r.to=b;r.kind=kind;r.life=ticks;
        if(owner!=null){r.ownerId=owner.getId();r.ownerUUID=owner.getUUID();}
        r.setPos(r.path(0));level.addFreshEntity(r);return r;
    }
    public Entity owner(){return ownerId==0?null:level().getEntity(ownerId);}
    private static double unit(double t){return Math.max(0,Math.min(1,t));}
    public Vec3 path(double t){
        double u=unit(t/life);
        if(kind.part()){
            int side=kind.index();
            var corner=to.add(Math.sin(side*Math.PI/2)*8,.8,Math.cos(side*Math.PI/2)*8);
            if(t<10)return from.lerp(corner,unit(t/10)).add(0,1.6*Math.sin(t*Math.PI/10),0);
            return corner.lerp(to.add(0,.8,0),unit((t-19-side*4)/9));
        }
        return switch(kind){
            case HELM -> u<.5 ? from.lerp(to,u*2):to.lerp(owner() instanceof LivingEntity m?m.getEyePosition():from,u*2-1);
            case CINDER,GLASS,CURSE -> from.lerp(to,unit((t-9)/(life-9)));
            case BELL,SPIN -> owner()!=null?owner().position():from;
            default -> from;
        };
    }
    static boolean canHit(LivingEntity owner,LivingEntity target){
        if(!target.isAlive()||target.isSpectator()||target==owner||target instanceof Player p&&p.isCreative())return false;
        if(owner==null||owner instanceof Warform)return target instanceof Player;
        if(owner.isAlliedTo(target)||target instanceof TamableAnimal pet&&pet.isOwnedBy(owner))return false;
        return !(owner instanceof Player p&&target instanceof Player other&&!p.canHarmPlayer(other));
    }
    private boolean impact(LivingEntity owner,LivingEntity t,float damage,int drain,boolean seal){
        if(!struck.add(t.getUUID()))return false;
        var src=owner==null?t.damageSources().magic():owner.damageSources().indirectMagic(owner,owner);
        // A returning helm and a converging armor piece can arrive from behind
        // even with the caster directly in front of the target.
        if(kind.barrage()||kind==Kind.CURSE||kind==Kind.HELM||kind.part()){
            src=new net.minecraft.world.damagesource.DamageSource(src.typeHolder(),owner,owner,path(tickCount-1));
        }
        int old=t.invulnerableTime;
        if(kind.part()||kind==Kind.HELM)t.invulnerableTime=0;
        boolean heavy=kind==Kind.BOOT&&owner instanceof Warform boss&&!boss.fire()&&!boss.echo();
        boolean hit=BossImpact.hurtWithExplicitQi(t,src,damage,heavy);
        if(!hit){if(kind.part()||kind==Kind.HELM)t.invulnerableTime=old;return false;}
        if(seal&&t instanceof ServerPlayer victim)DisorderCombat.seal(victim,kind!=Kind.CURSE);
        if(drain>0)SkillManager.drain(owner instanceof ServerPlayer p?p:null,t,drain,0);
        return true;
    }
    @Override public void tick(){
        super.tick();
        if(kind==null||tickCount>life){discard();return;}
        var previous=path(tickCount-1);
        var next=path(tickCount);
        setPos(next);
        if(level().isClientSide)return;
        var caster=owner() instanceof LivingEntity l?l:null;
        if(ownerId!=0&&(caster==null||!caster.isAlive()||!caster.getUUID().equals(ownerUUID))){discard();return;}
        if(caster instanceof Warform boss&&boss.sealed()&&kind!=Kind.CUT){discard();return;}
        if(caster instanceof Warform part&&part.part()>=0&&(part.fallen()||part.move()==Warform.Move.BROKEN)){discard();return;}
        if((kind==Kind.BELL||kind==Kind.SPIN)&&caster instanceof Player p
                &&!FourfoldArmor.active(p,kind==Kind.BELL?FourfoldArmor.Form.BELL:FourfoldArmor.Form.SPIN)){discard();return;}
        if(kind.part()&&caster instanceof Warform w&&w.move()!=Warform.Move.SPLIT){discard();return;}
        if(kind==Kind.BOLT||kind==Kind.TRAIL_BOLT){
            if(caster instanceof Warform boss&&boss.move()==Warform.Move.BROKEN){discard();return;}
            if(tickCount==life-7){
                if(!(caster instanceof Warform boss)||boss.thunder())
                    level().playSound(null,blockPosition(),SoundEvents.LIGHTNING_BOLT_IMPACT,SoundSource.HOSTILE,.58f,1.3f);
                double radius=2.15;
                var area=new AABB(from,to).inflate(radius,.24,radius);
                for(var entity:level().getEntitiesOfClass(LivingEntity.class,area,e->canHit(caster,e))){
                    if(entity.position().subtract(from).horizontalDistanceSqr()<=radius*radius)impact(caster,entity,13,23,false);
                }
            }
            return;
        }
        if(kind==Kind.BOOT&&tickCount==life-5){
            level().playSound(null,blockPosition(),SoundEvents.ANVIL_LAND,SoundSource.HOSTILE,1.4f,.55f);
            for(var e:level().getEntitiesOfClass(LivingEntity.class,new AABB(to,to).inflate(3,3,3),v->canHit(caster,v))){
                if(e.position().multiply(1,0,1).distanceToSqr(to.multiply(1,0,1))>8.41||e.getY()<to.y-1.6)continue;
                if(SkillEffectEntity.blockHit(this,to.add(0,1,0),e.getEyePosition()).getType()!=HitResult.Type.MISS)continue;
                if(impact(caster,e,caster instanceof Player?24:18,30,false))e.push(0,.54,0);
            }
            return;
        }
        boolean dart=kind.barrage()||kind==Kind.CURSE;
        if(!dart&&kind!=Kind.HELM&&!kind.part()||dart&&tickCount<=9||kind.part()&&tickCount<20+4*kind.index())return;
        if(kind==Kind.HELM&&tickCount==life/2+1)struck.clear();
        if(!kind.part()&&!kind.barrage()&&SkillEffectEntity.blockHit(this,previous,next).getType()!=HitResult.Type.MISS){discard();return;}
        double r=kind==Kind.HELM?.59:kind.part()?.83:kind==Kind.CURSE?.45:.28;
        for(var e:level().getEntitiesOfClass(LivingEntity.class,new AABB(previous,next).inflate(r),v->canHit(caster,v))){
            var box=e.getBoundingBox().inflate(r);
            if(!box.contains(previous)&&!box.contains(next)&&box.clip(previous,next).isEmpty())continue;
            if(kind.barrage()){
                if(impact(caster,e,5,6,false)){discard();return;}
            }else if(kind==Kind.CURSE){
                if(impact(caster,e,9,16,true)){discard();return;}
            }else if(kind==Kind.HELM)impact(caster,e,caster instanceof Player?11:9,16,false);
            else impact(caster,e,7,10,false);
        }
    }
    @Override public void writeSpawnData(FriendlyByteBuf b){
        b.writeEnum(kind).writeVarInt(life).writeVarInt(ownerId).writeVarInt(tickCount);
        for(var v:new Vec3[]{from,to})b.writeDouble(v.x).writeDouble(v.y).writeDouble(v.z);
    }
    @Override public void readSpawnData(FriendlyByteBuf b){
        kind=b.readEnum(Kind.class);life=b.readVarInt();ownerId=b.readVarInt();tickCount=b.readVarInt();
        from=new Vec3(b.readDouble(),b.readDouble(),b.readDouble());
        to=new Vec3(b.readDouble(),b.readDouble(),b.readDouble());
    }
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket(){return NetworkHooks.getEntitySpawningPacket(this);}
    @Override protected void defineSynchedData(){}
    @Override protected void readAdditionalSaveData(CompoundTag n){}
    @Override protected void addAdditionalSaveData(CompoundTag n){}
}
