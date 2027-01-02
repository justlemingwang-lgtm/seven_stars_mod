package com.example.examplemod.disorder;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/** A single sheet is stored in block state, including when the chunk is unloaded. */
public final class ResonancePress extends Block {
    static final IntegerProperty SHEET=IntegerProperty.create("sheet",0,2);
    static RegistryObject<Block> BLOCK;
    static RegistryObject<Item> PRINT;
    static void register(DeferredRegister<Block> blocks,DeferredRegister<Item> items){
        BLOCK=blocks.register("resonance_anvil",ResonancePress::new);
        items.register("resonance_anvil",()->new BlockItem(BLOCK.get(),new Item.Properties()));
        PRINT=items.register("seismic_rubbing",()->new Item(new Item.Properties()));
    }
    private ResonancePress(){
        super(Properties.copy(Blocks.LODESTONE).strength(4,7).pushReaction(PushReaction.BLOCK)
                .lightLevel(state->state.getValue(SHEET)==2?10:0));
        registerDefaultState(defaultBlockState().setValue(SHEET,0));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){
        b.add(SHEET);
    }
    @Override public InteractionResult use(BlockState state,Level level,BlockPos pos,Player player,
                                            InteractionHand hand,BlockHitResult hit){
        if(player.isSpectator())return InteractionResult.PASS;
        int sheet=state.getValue(SHEET);
        var held=player.getItemInHand(hand);
        if(sheet==0&&!held.is(Items.PAPER))return InteractionResult.PASS;
        if(!level.isClientSide&&level.setBlockAndUpdate(pos,state.setValue(SHEET,sheet==0?1:0))){
            if(sheet==0){
                if(!player.isCreative())held.shrink(1);
            }else{
                player.getInventory().placeItemBackInInventory(new ItemStack(sheet==1?Items.PAPER:PRINT.get()));
            }
            level.playSound(null,pos,SoundEvents.BOOK_PAGE_TURN,SoundSource.BLOCKS,1,.85f);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
    @Override public void fallOn(Level level,BlockState state,BlockPos pos,Entity entity,float distance){
        // Keep vanilla damage and anvil wear. The last movement tick is absent from fallDistance.
        super.fallOn(level,state,pos,entity,distance);
        if(level.isClientSide||state.getValue(SHEET)!=1||!(entity instanceof FallingBlockEntity weight)
                ||!weight.getBlockState().is(BlockTags.ANVIL))return;
        var start=weight.getStartPos();
        if(distance<5&&(distance<4||start.getY()-pos.getY()-1<5))return;
        if(level.setBlockAndUpdate(pos,state.setValue(SHEET,2)))
            level.playSound(null,pos,SoundEvents.BELL_RESONATE,SoundSource.BLOCKS,1.4f,.62f);
    }
    @Override public boolean hasAnalogOutputSignal(BlockState state){return true;}
    @Override public int getAnalogOutputSignal(BlockState state,Level level,BlockPos pos){
        return switch(state.getValue(SHEET)){case 1->1;case 2->15;default->0;};
    }
}
