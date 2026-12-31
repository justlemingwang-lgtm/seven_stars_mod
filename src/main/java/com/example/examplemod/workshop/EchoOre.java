package com.example.examplemod.workshop;

import com.example.examplemod.entity.SkillEffectEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import static net.minecraft.world.level.block.state.properties.BlockStateProperties.LIT;

/** The countdown travels with each block, so unloading a chunk cannot orphan a server task. */
public final class EchoOre extends Block {
    public EchoOre() {
        super(Properties.copy(Blocks.DEEPSLATE_IRON_ORE).lightLevel(s -> s.getValue(LIT) ? 13 : 0));
        registerDefaultState(defaultBlockState().setValue(LIT, false).setValue(BlockStateProperties.POWER, 0));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {
        b.add(LIT, BlockStateProperties.POWER);
    }
    public static void strike(ServerLevel level, BlockPos pos) { light(level, pos, 15); }

    private static void light(ServerLevel level, BlockPos pos, int strength) {
        if (!level.hasChunkAt(pos)) return;
        var state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof EchoOre ore) || state.getValue(LIT)) return;
        level.setBlock(pos, state.setValue(LIT, true).setValue(BlockStateProperties.POWER, strength), UPDATE_CLIENTS);
        level.scheduleTick(pos, ore, 3);
        SkillEffectEntity.at(level, SkillEffectEntity.Art.ECHO, pos.getCenter(), 1, strength);
        level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS,
                strength == 15 ? .9F : .27F, .68F + (15-strength)*.067F);
    }
    @Override public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource rng) {
        int power = state.getValue(BlockStateProperties.POWER);
        if (power == 0) {
            level.setBlock(pos, defaultBlockState(), UPDATE_CLIENTS);
            return;
        }
        // Diagonal connections count as part of the same ore vein.
        level.setBlock(pos, state.setValue(BlockStateProperties.POWER, 0), UPDATE_CLIENTS);
        level.scheduleTick(pos, this, 120);
        if (power > 1) {
            for (BlockPos neighbor : BlockPos.betweenClosed(pos.offset(-1,-1,-1),pos.offset(1,1,1)))
                light(level, neighbor.immutable(), power - 1);
        }
    }
}
