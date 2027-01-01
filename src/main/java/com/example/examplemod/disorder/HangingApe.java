package com.example.examplemod.disorder;

import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class HangingApe extends PathfinderMob {
    private BlockPos grip,next;
    private int wait,fruit;
    private boolean tame;
    public HangingApe(EntityType<? extends HangingApe> type,Level level){super(type,level);setNoGravity(true);}
    private Vec3 below(BlockPos p){
        return new Vec3(p.getX()+.5,p.getY()-getBbHeight()-.015,p.getZ()+.5);
    }
    void hang(BlockPos p){
        grip=p.immutable();next=null;
        var at=below(p);
        moveTo(at.x,at.y,at.z,random.nextInt(360),0);
        setNoGravity(true);setDeltaMovement(Vec3.ZERO);
    }
    @Override public boolean removeWhenFarAway(double d){return false;}
    @Override public boolean causeFallDamage(float d,float k,net.minecraft.world.damagesource.DamageSource source){return false;}
    @Override public void travel(Vec3 input){if(!isNoGravity())super.travel(input);}
    @Override protected InteractionResult mobInteract(Player p,InteractionHand hand){
        var stack=p.getItemInHand(hand);
        if(!stack.is(Items.APPLE)||fruit>0)return super.mobInteract(p,hand);
        if(!level().isClientSide){
            if(!p.isCreative())stack.shrink(1);
            var gift=switch(random.nextInt(4)){
                case 0 -> Items.CHERRY_SAPLING;case 1 -> Items.FLOWERING_AZALEA;case 2 -> Items.SWEET_BERRIES;default -> Items.GLOW_BERRIES;
            };
            p.getInventory().placeItemBackInInventory(new ItemStack(gift));
            tame=true;fruit=300;playSound(SoundEvents.FOX_EAT,.8f,1.5f);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }
    private boolean hold(BlockPos p){
        if(!level().isLoaded(p))return false;
        var s=level().getBlockState(p);
        return s.is(BlockTags.LEAVES)||s.is(BlockTags.LOGS)||s.is(BlockTags.PLANKS)||s.is(Blocks.CHAIN)||s.isFaceSturdy(level(),p,Direction.DOWN);
    }
    private boolean clear(AABB box){
        return !level().getBlockCollisions(this,box).iterator().hasNext()&&!level().containsAnyLiquid(box);
    }
    private AABB bodyAt(Vec3 point){
        return getBoundingBox().move(point.subtract(position()));
    }
    // Stay below the lower ceiling while crossing a step. A diagonal shortcut
    // puts the eyes inside the lower support for about eleven consecutive ticks.
    private Vec3 turn(Vec3 end){
        var start=position();
        return start.y>end.y?new Vec3(start.x,end.y,start.z):new Vec3(end.x,start.y,end.z);
    }
    private boolean reachable(BlockPos dest){
        if(!hold(dest))return false;
        var end=below(dest);
        var bend=bodyAt(turn(end));
        return clear(getBoundingBox().minmax(bend))&&clear(bend.minmax(bodyAt(end)));
    }
    private void release(){
        grip=next=null;wait=0;setNoGravity(false);
    }
    @Override public void tick(){
        // Older saves may contain a position partway through the old diagonal step.
        // Recover at the last grip before LivingEntity checks for suffocation.
        if(!level().isClientSide&&grip!=null&&isInWall()){
            if(hold(grip)&&below(grip).distanceToSqr(position())<5&&clear(bodyAt(below(grip))))hang(grip);
            else release();
        }
        super.tick();
    }
    private void harvest(){
        BlockPos berries=null,bin=null;
        for(var p:BlockPos.betweenClosed(grip.offset(-4,-5,-4),grip.offset(4,0,4))){
            if(!level().isLoaded(p))continue;
            var b=level().getBlockState(p);
            if(CaveVines.hasGlowBerries(b))berries=p.immutable();
            if(b.is(Blocks.BARREL)&&level().isEmptyBlock(p.above()))bin=p.immutable();
            if(bin!=null&&berries!=null){
                if(!net.minecraftforge.event.ForgeEventFactory.getMobGriefingEvent(level(),this))return;
                level().setBlockAndUpdate(berries,level().getBlockState(berries).setValue(CaveVines.BERRIES,false));
                var item=new net.minecraft.world.entity.item.ItemEntity(level(),bin.getX()+.5,bin.getY()+1.2,bin.getZ()+.5,new ItemStack(Items.GLOW_BERRIES));
                item.setDeltaMovement(Vec3.ZERO);level().addFreshEntity(item);
                playSound(SoundEvents.CAVE_VINES_PICK_BERRIES,.7f,1);return;
            }
        }
    }
    @Override public void aiStep(){
        super.aiStep();
        if(level().isClientSide||isNoAi())return;
        if(fruit>0)fruit--;
        if(grip==null||!hold(grip)){
            release();
            for(int up=2;up<=7;up++){
                var anchor=blockPosition().above(up);
                if(reachable(anchor)){hang(anchor);break;}
                if(!level().isEmptyBlock(anchor))break;
            }
            return;
        }
        setNoGravity(true);setDeltaMovement(Vec3.ZERO);
        if(tame&&tickCount%120==0)harvest();
        if(wait>0){wait--;return;}
        if(next==null){
            int first=random.nextInt(4);
            for(int i=0;i<4&&next==null;i++){
                var p=grip.relative(Direction.from2DDataValue((first+i)%4));
                for(int dy:new int[]{0,1,-1}){
                    var dest=p.above(dy);
                    if(reachable(dest)){next=dest;break;}
                }
            }
            if(next==null){wait=20;return;}
        }
        // A branch may be removed or a block placed during the swing.
        if(!reachable(next)){
            if(reachable(grip))next=grip;
            else {release();return;}
        }
        var end=below(next);
        var delta=turn(end).subtract(position());
        if(delta.lengthSqr()<1e-10)delta=end.subtract(position());
        if(delta.horizontalDistanceSqr()>1e-10){
            setYRot((float)Math.toDegrees(Math.atan2(-delta.x,delta.z)));yBodyRot=getYRot();setYHeadRot(getYRot());
        }
        move(MoverType.SELF,delta.lengthSqr()<=.073*.073?delta:delta.normalize().scale(.073));
        if(position().distanceToSqr(end)<1e-8){grip=next;next=null;wait=random.nextInt(16);}
    }
    @Override public void addAdditionalSaveData(CompoundTag tag){
        super.addAdditionalSaveData(tag);if(grip!=null)tag.putLong("Grip",grip.asLong());tag.putBoolean("Fed",tame);tag.putInt("Fruit",fruit);
    }
    @Override public void readAdditionalSaveData(CompoundTag tag){
        super.readAdditionalSaveData(tag);if(tag.contains("Grip"))grip=BlockPos.of(tag.getLong("Grip"));tame=tag.getBoolean("Fed");fruit=tag.getInt("Fruit");
    }
}
