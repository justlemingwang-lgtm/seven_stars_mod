package com.example.examplemod.disorder;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.*;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraftforge.event.ForgeEventFactory;

public final class GraveRobber extends Monster {
    private final SimpleContainer bag=new SimpleContainer(12);
    public GraveRobber(EntityType<? extends GraveRobber> type,Level w){
        super(type,w);setItemSlot(EquipmentSlot.MAINHAND,new ItemStack(Items.IRON_SHOVEL));xpReward=9;
    }
    @Override protected void registerGoals(){
        targetSelector.addGoal(1,new HurtByTargetGoal(this));
        targetSelector.addGoal(2,new NearestAttackableTargetGoal<>(this,Player.class,true));
        goalSelector.addGoal(1,new MeleeAttackGoal(this,1.15,true));
        goalSelector.addGoal(3,new Dig());goalSelector.addGoal(5,new WaterAvoidingRandomStrollGoal(this,.82));
        goalSelector.addGoal(6,new RandomLookAroundGoal(this));
    }
    @Override protected void dropCustomDeathLoot(DamageSource source,int looting,boolean recently){
        super.dropCustomDeathLoot(source,looting,recently);
        for(int i=0;i<bag.getContainerSize();i++)if(!bag.getItem(i).isEmpty())spawnAtLocation(bag.removeItemNoUpdate(i));
    }
    @Override public void addAdditionalSaveData(CompoundTag tag){
        super.addAdditionalSaveData(tag);tag.put("Excavated",bag.createTag());
    }
    @Override public void readAdditionalSaveData(CompoundTag tag){
        super.readAdditionalSaveData(tag);bag.clearContent();bag.fromTag(tag.getList("Excavated",10));
    }
    boolean buried(BlockPos p){
        return level().isLoaded(p)&&level().getBlockState(p).is(Blocks.CHEST)
                &&level().getBlockState(p.above()).is(Blocks.PACKED_MUD)&&level().getBlockState(p.above(2)).is(Blocks.COARSE_DIRT)
                &&level().getBlockEntity(p) instanceof ChestBlockEntity chest&&chest.getPersistentData().getBoolean(Necropolis.SEALED);
    }
    boolean loot(BlockPos p){
        if(!buried(p)||!ForgeEventFactory.getMobGriefingEvent(level(),this))return false;
        var chest=(ChestBlockEntity)level().getBlockEntity(p);
        chest.unpackLootTable(null);
        for(int i=0;i<chest.getContainerSize();i++){
            var stack=chest.getItem(i);
            if(stack.isEmpty()||!bag.canAddItem(stack))continue;
            var left=bag.addItem(chest.removeItemNoUpdate(i));
            chest.setItem(i,left);
            chest.getPersistentData().remove(Necropolis.SEALED);chest.setChanged();
            level().destroyBlock(p.above(2),false,this);
            level().destroyBlock(p.above(),false,this);
            setPersistenceRequired();return true;
        }
        return false;
    }
    private final class Dig extends Goal {
        private BlockPos chest,stand,stair;
        private int time,dig,retry;
        Dig(){setFlags(EnumSet.of(Flag.MOVE,Flag.LOOK));}
        @Override public boolean canUse(){
            if(tickCount<retry||getTarget()!=null||!(level() instanceof net.minecraft.server.level.ServerLevel world)
                    ||!(world.getChunkSource().getGenerator() instanceof IslandGenerator gen))return false;
            retry=tickCount+80;
            var a=gen.map().region(getBlockX(),getBlockZ()).islands().get(0);
            if(a.kind!=Archipelago.Kind.WASTE)return false;
            var s=WildSite.survey(a).orElse(null);
            if(s==null||!s.origin().closerThan(blockPosition(),36))return false;
            stair=s.at(13,1,-2);
            double best=Double.MAX_VALUE;chest=null;
            for(var entry:Necropolis.GRAVES.loot.entrySet()){
                var q=entry.getKey();if(q.getY()!=-2)continue;
                var p=s.at(q.getX(),q.getY(),q.getZ());
                double d=p.distSqr(blockPosition())+random.nextInt(30);
                if(d<best&&buried(p)){best=d;chest=p;stand=s.at(q.getX(),1,q.getZ()+1);}
            }
            return chest!=null;
        }
        @Override public boolean canContinueToUse(){return getTarget()==null&&time<440&&dig<58&&buried(chest);}
        @Override public boolean requiresUpdateEveryTick(){return true;}
        @Override public void start(){time=dig=0;}
        @Override public void stop(){getNavigation().stop();retry=tickCount+90;}
        @Override public void tick(){
            time++;
            // The nearest grave may be directly above the crypt ceiling. First aim up the
            // den's stairs, so a partial path to the nearest sarcophagus doesn't win.
            if(stair!=null&&getY()<stair.getY()-.6){
                if(time%18==1)getNavigation().moveTo(stair.getX()+.5,stair.getY(),stair.getZ()+.5,1);
                return;
            }
            stair=null;
            if(!stand.closerToCenterThan(position(),1.95)||Math.abs(getY()-stand.getY())>1.1){
                if(time%20==1)getNavigation().moveTo(stand.getX()+.5,stand.getY(),stand.getZ()+.5,1);
                return;
            }
            getNavigation().stop();getLookControl().setLookAt(chest.getX()+.5,chest.getY()+2.6,chest.getZ()+.5);
            if(++dig%12==1){swing(InteractionHand.MAIN_HAND);playSound(SoundEvents.GRAVEL_BREAK,.8f,.85f);}
            if(dig==58)loot(chest);
        }
    }
}
