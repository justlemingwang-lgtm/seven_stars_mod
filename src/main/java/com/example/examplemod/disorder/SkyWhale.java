package com.example.examplemod.disorder;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="sevenstars")
public final class SkyWhale extends PathfinderMob {
    private BlockPos target,last;
    private int rest,clipped;
    private long sheared=-24000;
    public SkyWhale(EntityType<? extends SkyWhale> t,Level w){super(t,w);setNoGravity(true);}
    @Override public boolean removeWhenFarAway(double d){return !isVehicle()&&d>192*192;}
    @Override public double getPassengersRidingOffset(){return getBbHeight()*.91;}
    @Override public boolean causeFallDamage(float d,float m,net.minecraft.world.damagesource.DamageSource s){return false;}
    @Override public boolean isPushable(){return false;}
    @Override public boolean canBeLeashed(Player p){return false;}
    @Override protected InteractionResult mobInteract(Player p,InteractionHand hand){
        var stack=p.getItemInHand(hand);
        if(stack.is(Items.SHEARS)){
            if(!level().isClientSide&&level().getGameTime()-sheared>=24000){
                sheared=level().getGameTime();
                spawnAtLocation(new ItemStack(random.nextBoolean()?Items.SPORE_BLOSSOM:Items.GLOW_BERRIES,2),2.8f);
                stack.hurtAndBreak(1,p,u->u.broadcastBreakEvent(hand));
                playSound(SoundEvents.SHEEP_SHEAR,1,.7f);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if(!p.isSecondaryUseActive()&&stack.isEmpty()&&!isVehicle()){
            if(!level().isClientSide){p.startRiding(this);rest=Math.min(20,rest);}
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        return super.mobInteract(p,hand);
    }
    @Override public void travel(Vec3 input){
        if(!level().isClientSide)move(MoverType.SELF,getDeltaMovement());
    }
    @Override public void aiStep(){
        super.aiStep();
        if(level().isClientSide||isNoAi())return;
        setNoGravity(true);
        if(rest>0){rest--;setDeltaMovement(Vec3.ZERO);return;}
        if(target==null||++clipped>960||horizontalCollision||verticalCollision){
            clipped=0;target=null;
            if(level() instanceof ServerLevel world&&world.getChunkSource().getGenerator() instanceof IslandGenerator gen)
                target=dock(gen.map(),blockPosition(),last,random.nextFloat()*Math.PI*2);
            if(target==null)target=blockPosition().offset(random.nextInt(81)-40,horizontalCollision?8:random.nextInt(11)-5,random.nextInt(81)-40);
        }
        Vec3 d=Vec3.atCenterOf(target).subtract(position());
        if(d.length()<2){
            rest=160;last=target;target=null;setDeltaMovement(Vec3.ZERO);
            playSound(SoundEvents.AMBIENT_UNDERWATER_LOOP_ADDITIONS_RARE,1,.78f);return;
        }
        setDeltaMovement(getDeltaMovement().scale(.89).add(d.normalize().scale(isVehicle()?.033:.024)));
        setYRot((float)Math.toDegrees(Math.atan2(-d.x,d.z)));yBodyRot=getYRot();setYHeadRot(getYRot());
    }
    // Cast across the actual gap. The first shore on each ray is a candidate landing.
    static BlockPos dock(Archipelago map,BlockPos from,BlockPos previous,double angle){
        BlockPos best=null;double score=Double.MAX_VALUE;
        for(int i=0;i<28;i++){
            double a=angle+i*Math.PI/14;
            for(int d=4;d<190;d+=3){
                int x=from.getX()+(int)Math.round(d*Math.cos(a)),z=from.getZ()+(int)Math.round(d*Math.sin(a));
                var col=map.region(x,z).column(x,z);
                if(col==null)continue;
                if(d>=21){
                    var bay=new BlockPos(x-(int)Math.round(4*Math.cos(a)),col.top()+1,z-(int)Math.round(4*Math.sin(a)));
                    double value=Math.abs(76-d)+Math.abs(bay.getY()-from.getY())*.6;
                    if(previous!=null&&previous.closerThan(bay,32))value+=200;
                    if(value<score){score=value;best=bay;}
                }
                break;
            }
        }
        return best;
    }
    @SubscribeEvent public static void passing(TickEvent.LevelTickEvent e){
        if(e.phase!=TickEvent.Phase.END||!(e.level instanceof ServerLevel w)||w.dimension()!=Disorder.DOMAIN
                ||w.getGameTime()%160!=57||!w.getGameRules().getBoolean(net.minecraft.world.level.GameRules.RULE_DOMOBSPAWNING)
                ||!(w.getChunkSource().getGenerator() instanceof IslandGenerator g))return;
        for(var player:w.players()){
            if(player.isSpectator()||w.random.nextInt(3)!=0||!w.getEntitiesOfClass(SkyWhale.class,player.getBoundingBox().inflate(192)).isEmpty())continue;
            for(int i=0;i<18;i++){
                double angle=w.random.nextDouble()*2*Math.PI;
                var p=player.blockPosition().offset((int)(55*Math.cos(angle)),7,(int)(55*Math.sin(angle)));
                if(p.getY()<5||p.getY()>290||!w.isLoaded(p)||g.map().region(p.getX(),p.getZ()).column(p.getX(),p.getZ())!=null)continue;
                BlockPos end=dock(g.map(),p,null,angle);
                if(end==null||Math.abs(end.getY()-p.getY())>68)continue;
                var whale=IslandLife.WHALE.get().create(w);
                if(whale==null)break;
                whale.moveTo(p,0,0);whale.target=end;
                if(!w.noCollision(whale))continue;
                w.addFreshEntity(whale);break;
            }
        }
    }
    @Override public void addAdditionalSaveData(CompoundTag t){
        super.addAdditionalSaveData(t);
        if(target!=null)t.putLong("Bay",target.asLong());
        if(last!=null)t.putLong("From",last.asLong());
        t.putInt("DockTime",rest);t.putLong("Sheared",sheared);
    }
    @Override public void readAdditionalSaveData(CompoundTag t){
        super.readAdditionalSaveData(t);
        if(t.contains("Bay"))target=BlockPos.of(t.getLong("Bay"));
        if(t.contains("From"))last=BlockPos.of(t.getLong("From"));
        rest=t.getInt("DockTime");sheared=t.getLong("Sheared");
    }
}
