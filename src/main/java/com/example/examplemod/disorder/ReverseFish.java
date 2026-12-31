package com.example.examplemod.disorder;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.animal.AbstractSchoolingFish;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

public final class ReverseFish extends AbstractSchoolingFish {
    private Vec3 start,end;
    private int frames;
    public ReverseFish(EntityType<? extends ReverseFish> type,Level level){super(type,level);}
    @Override protected SoundEvent getFlopSound(){return SoundEvents.SALMON_FLOP;}
    @Override public ItemStack getBucketItemStack(){return new ItemStack(IslandLife.BUCKET.get());}
    @Override public boolean causeFallDamage(float d,float k,net.minecraft.world.damagesource.DamageSource source){return false;}
    @Override public void aiStep(){
        super.aiStep();
        if(level().isClientSide||isNoAi())return;
        if(frames>0){
            double t=(25-frames)/24.;
            var next=start.lerp(end,t).add(0,Math.sin(t*Math.PI)*2.25,0);
            setDeltaMovement(next.subtract(position()));
            if(--frames==0||horizontalCollision||verticalCollision){frames=0;setNoGravity(false);}
        }else if(isInWater()&&level().getBiome(blockPosition()).is(Disorder.RAIN)&&random.nextInt(135)==0){
            var surface=blockPosition();
            for(int k=0;k<4&&water(surface.above());k++)surface=surface.above();
            if(!level().isEmptyBlock(surface.above()))return;
            BlockPos dest=null;
            for(int i=0;i<32;i++){
                var p=surface.offset(random.nextInt(15)-7,random.nextInt(4),random.nextInt(15)-7);
                if(p.distSqr(surface)<4||!water(p)||!level().isEmptyBlock(p.above()))continue;
                if(dest==null||p.getY()>dest.getY())dest=p;
            }
            if(dest!=null){
                start=position();end=Vec3.atCenterOf(dest);frames=24;
                getNavigation().stop();setNoGravity(true);playSound(SoundEvents.FISH_SWIM,.55f,1.3f);
            }
        }else if(isNoGravity())setNoGravity(false);
    }
    private boolean water(BlockPos p){return level().isLoaded(p)&&level().getBlockState(p).is(Blocks.WATER);}
}
