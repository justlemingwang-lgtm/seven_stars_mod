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

/** Flush with the bulkhead, so old holds can gain a bell and posts without losing floor space. */
public final class DuelFixture extends SealedBlock {
    private final boolean bell;

    public DuelFixture(boolean bell) {
        super(bell ? 10 : 6);
        this.bell = bell;
    }

    private ShipTrial owner(Level level, BlockPos pos) {
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            for (int side : bell ? new int[]{0} : new int[]{-8, 8}) {
                BlockPos seal = pos.relative(dir, bell ? -22 : -13).relative(dir.getClockWise(), -side)
                        .below(bell ? 2 : 1);
                if (level.hasChunkAt(seal) && level.getBlockEntity(seal) instanceof ShipTrial trial
                        && trial.local(side, bell ? 22 : 13, bell ? 2 : 1).equals(pos)) return trial;
            }
        }
        return null;
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player user,
                                            InteractionHand hand, BlockHitResult hit) {
        if (user instanceof ServerPlayer player) {
            ShipTrial trial = owner(level, pos);
            if (trial != null) {
                if (bell) trial.challenge(player);
                else trial.releasePost(player, pos);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override public void attack(BlockState state, Level level, BlockPos pos, Player player) {
        if (!bell && player instanceof ServerPlayer serverPlayer) {
            ShipTrial trial = owner(level, pos);
            if (trial != null) trial.releasePost(serverPlayer, pos);
        }
    }
}
