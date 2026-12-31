package com.example.examplemod.light;

import com.example.examplemod.block.AzureSoulContainerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.*;

/** A visible handle for the arena's existing saved encounter, never a standalone summoner. */
public final class RematchBeacon extends Block {
    public RematchBeacon() {
        super(Properties.copy(Blocks.BEACON).strength(-1,3600000).lightLevel(s -> 14).noLootTable()
                .noOcclusion().pushReaction(PushReaction.BLOCK));
    }
    @Override public VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return box(3,0,3,13,13,13);
    }
    public static void show(Level level, BlockPos center) {
        if (level.isEmptyBlock(center.above())) level.setBlockAndUpdate(center.above(), Radiance.REMATCH.get().defaultBlockState());
    }
    public static void clear(Level level, BlockPos center) {
        if (level.getBlockState(center.above()).is(Radiance.REMATCH.get())) level.removeBlock(center.above(), false);
    }
    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (player instanceof ServerPlayer p && !p.isSpectator()) {
            var base = level.getBlockEntity(pos.below());
            if (base instanceof com.example.examplemod.ember.DragonAltar.Heart nest) nest.challenge(p,hand);
            else if (base instanceof AzureSoulContainerBlockEntity soul) soul.challenge(p, hand);
            else if (base instanceof Lamp.Heart heart && heart.natural()) {
                if (heart.claim(p)) return InteractionResult.SUCCESS;
                if (heart.won && p.getItemInHand(hand).is(Radiance.INGOT.get())) {
                    if (heart.sealed(p)) return InteractionResult.SUCCESS;
                    heart.sponsor = p.getUUID();
                    heart.start(p.serverLevel(), p);
                }
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
