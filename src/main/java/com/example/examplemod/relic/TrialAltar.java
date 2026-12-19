package com.example.examplemod.relic;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** The original ship seal remains the single owner of the trial and its saved roster. */
public final class TrialAltar extends SealedBlock {
    static final int DISTANCE = 13;

    public TrialAltar() { super(15); }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player user, InteractionHand hand, BlockHitResult hit) {
        if (user instanceof ServerPlayer player) {
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                BlockPos seal = pos.relative(dir, DISTANCE);
                if (level.hasChunkAt(seal) && level.getBlockEntity(seal) instanceof ShipTrial trial && trial.center().equals(pos)) {
                    trial.activate(player);
                    break;
                }
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
