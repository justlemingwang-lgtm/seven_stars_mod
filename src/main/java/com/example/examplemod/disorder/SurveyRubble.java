package com.example.examplemod.disorder;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.*;

final class SurveyRubble extends Block {
    static final BooleanProperty LOW=BooleanProperty.create("low");
    private static final VoxelShape HEAP=box(0,0,0,16,14,16);
    private static final VoxelShape SCREE=box(0,0,0,16,6,16);
    SurveyRubble(){
        super(Properties.copy(Blocks.TUFF).strength(1.4f,6).noOcclusion().noLootTable().pushReaction(PushReaction.BLOCK));
        registerDefaultState(defaultBlockState().setValue(LOW,false));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> builder){builder.add(LOW);}
    @Override public VoxelShape getShape(BlockState state,BlockGetter level,BlockPos pos,CollisionContext context){
        return state.getValue(LOW)?SCREE:HEAP;
    }
}
