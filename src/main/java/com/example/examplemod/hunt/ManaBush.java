package com.example.examplemod.hunt;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.phys.BlockHitResult;

public final class ManaBush extends SweetBerryBushBlock {
    public ManaBush(){super(BlockBehaviour.Properties.copy(Blocks.SWEET_BERRY_BUSH).lightLevel(s->s.getValue(AGE)==3?6:0));}
    @Override public ItemStack getCloneItemStack(BlockGetter level,BlockPos pos,BlockState state){
        return new ItemStack(Hunt.FRUIT.get());
    }
    @Override public InteractionResult use(BlockState state,Level level,BlockPos pos,Player p,InteractionHand hand,BlockHitResult hit){
        int age=state.getValue(AGE);
        if(age<2 || age<3 && p.getItemInHand(hand).is(Items.BONE_MEAL))return InteractionResult.PASS;
        if(!level.isClientSide()) {
            popResource(level,pos,new ItemStack(Hunt.FRUIT.get(),age-1+level.random.nextInt(2)));
            level.setBlockAndUpdate(pos,state.setValue(AGE,1));
            level.playSound(null,pos,SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES,SoundSource.BLOCKS,1,1.25F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }
}
