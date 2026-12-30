package com.example.examplemod.hunt;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;

public final class MagicRail extends PoweredRailBlock {
    public MagicRail() {
        super(BlockBehaviour.Properties.copy(Blocks.POWERED_RAIL),true);
    }

    @Override public float getRailMaxSpeed(BlockState state, Level level, BlockPos pos, AbstractMinecart cart) {
        return state.getValue(POWERED) && !state.getValue(SHAPE).isAscending() ? 0.9F : 0.4F;
    }
}
