package com.example.examplemod.relic;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public final class ShipHatch extends SealedBlock {
    public ShipHatch() { super(12); }
    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player p, InteractionHand hand, BlockHitResult hit) {
        if (p instanceof ServerPlayer player) {
            BlockPos target = level.getBlockState(pos.below(7)).is(this) ? pos.below(7) : pos.above(7);
            if (level.getBlockState(target).is(this) && level.getBlockState(target.above()).getCollisionShape(level, target.above()).isEmpty()
                    && level.getBlockState(target.above(2)).getCollisionShape(level, target.above(2)).isEmpty()) {
                player.teleportTo(target.getX() + .5, target.getY() + 1, target.getZ() + .5);
                player.setAirSupply(player.getMaxAirSupply());
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
