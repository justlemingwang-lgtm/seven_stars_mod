package com.example.examplemod.ember;

import com.example.examplemod.entity.SkillEffectEntity.Art;
import com.example.examplemod.entity.SkillEffectEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import static com.example.examplemod.ember.Embers.*;

public final class NestTrap extends Block {
    static final IntegerProperty STEP=BlockStateProperties.POWER;
    static final DirectionProperty FACE=BlockStateProperties.HORIZONTAL_FACING;
    public NestTrap(){
        super(Properties.copy(Blocks.POLISHED_BLACKSTONE_BRICKS).lightLevel(s->s.getValue(STEP)>0?12:3));
        registerDefaultState(defaultBlockState().setValue(STEP,0).setValue(FACE,Direction.NORTH));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(STEP,FACE);}
    @Override public BlockState getStateForPlacement(BlockPlaceContext c){return defaultBlockState().setValue(FACE,c.getHorizontalDirection().getOpposite());}
    @Override public void onPlace(BlockState s,Level l,BlockPos p,BlockState old,boolean moving){
        if(!l.isClientSide && !old.is(this) && this!=VALVE.get())l.scheduleTick(p,this,10);
    }
    private void toggle(Level l,BlockPos p,BlockState state){
        if(l.isClientSide)return;
        l.setBlockAndUpdate(p,state.setValue(STEP,state.getValue(STEP)==0?15:0));
        l.playSound(null,p,SoundEvents.IRON_TRAPDOOR_CLOSE,SoundSource.BLOCKS,.9f,.74f);
    }
    @Override public InteractionResult use(BlockState s,Level l,BlockPos pos,Player p,InteractionHand hand,BlockHitResult h){
        if(this!=VALVE.get()&&!p.getItemInHand(hand).is(Items.SHEARS))return InteractionResult.PASS;
        if(this==VALVE.get())toggle(l,pos,s);
        else if(!l.isClientSide)l.setBlockAndUpdate(pos,s.setValue(STEP,15));
        return InteractionResult.sidedSuccess(l.isClientSide);
    }
    @Override public void onProjectileHit(Level l,BlockState s,BlockHitResult hit,Projectile shot){
        if(this==VALVE.get())toggle(l,hit.getBlockPos(),s);
        else if(s.getValue(STEP)!=15 && shot instanceof com.example.examplemod.entity.IceDipperProjectileEntity && !l.isClientSide){
            l.setBlockAndUpdate(hit.getBlockPos(),s.setValue(STEP,12));
            l.scheduleTick(hit.getBlockPos(),this,30);
        }
    }
    @Override public void tick(BlockState s,ServerLevel l,BlockPos pos,RandomSource r){
        int step=s.getValue(STEP);
        if(this==VALVE.get()||step==15)return;
        boolean fire=this==MAW.get(),grate=this==GRATE.get();
        if(grate){
            var center=pos.relative(s.getValue(FACE),15);
            var valve=pos.relative(s.getValue(FACE).getOpposite(),26).above(2);
            if(!l.hasChunkAt(center)||!l.hasChunkAt(valve)||!(l.getBlockEntity(center) instanceof DragonAltar.Heart h)
                    ||h.boss==null||!(l.getEntity(h.boss) instanceof RedDragon d)||!d.ventsEnabled()
                    ||!l.getBlockState(valve).is(VALVE.get())||l.getBlockState(valve).getValue(STEP)>0){
                if(step!=0)l.setBlockAndUpdate(pos,s.setValue(STEP,0));
                l.scheduleTick(pos,this,15);return;
            }
        }
        Vec3 dir=Vec3.atLowerCornerOf(s.getValue(FACE).getNormal());
        Vec3 origin=fire?pos.getCenter().add(dir.scale(.52)):pos.above().getCenter();
        Vec3 end=fire?l.clip(new ClipContext(origin,origin.add(dir.scale(5)),ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE,null)).getLocation():origin.add(0,1.4,0);
        var zone=new AABB(origin,end).inflate(fire?.48:1.45,.78,fire?.48:1.45);
        int delay=8;
        if(step==0){
            if(l.hasNeighborSignal(pos) || !l.getEntitiesOfClass(Player.class,zone,p->p.isAlive()&&!p.isSpectator()&&!p.isCreative()).isEmpty()){
                l.playSound(null,pos,SoundEvents.CHAIN_PLACE,SoundSource.BLOCKS,1,.7f);
                SkillEffectEntity.at(l,Art.EMBER_MARK,origin.subtract(0,.4,0),1.6,0);
                step=1;delay=fire?16:grate?28:20;
            }
        }else if(step==1){
            if(fire)SkillEffectEntity.path(l,Art.MAW,origin,end);
            else SkillEffectEntity.at(l,grate?Art.CINDER:Art.RED_SLAM,origin,1.5,0);
            for(var target:l.getEntitiesOfClass(LivingEntity.class,zone)){
                if(target instanceof RedDragon)continue;
                target.hurt(fire||grate?l.damageSources().inFire():l.damageSources().generic(),fire||grate?6:10);
            }
            l.playSound(null,pos,fire||grate?SoundEvents.FIRECHARGE_USE:SoundEvents.ANVIL_LAND,SoundSource.BLOCKS,1,.84f);
            step=2;delay=60;
        }else if(step>2){step--;delay=10;}
        else step=0;
        if(step!=s.getValue(STEP))l.setBlockAndUpdate(pos,s.setValue(STEP,step));
        l.scheduleTick(pos,this,delay);
    }
}
