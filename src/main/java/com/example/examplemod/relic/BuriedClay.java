package com.example.examplemod.relic;

import com.example.examplemod.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BrushableBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;

/** The kiln floor stays in place until the vanilla brush uncovers its single find. */
public final class BuriedClay extends BrushableBlock {
    public BuriedClay() {
        super(Blocks.CLAY, Properties.copy(Blocks.CLAY).strength(-1, 3600000).pushReaction(PushReaction.BLOCK),
                SoundEvents.BRUSH_GRAVEL, SoundEvents.BRUSH_GRAVEL_COMPLETED);
    }

    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new BrushSite(pos, state); }

    @Override public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof BrushSite site) site.checkReset();
    }

    public static final class BrushSite extends BrushableBlockEntity {
        public BrushSite(BlockPos pos, BlockState state) { super(pos, state); }
        @Override public BlockEntityType<?> getType() { return ModBlockEntities.SUSPICIOUS_CLAY.get(); }
    }
}
