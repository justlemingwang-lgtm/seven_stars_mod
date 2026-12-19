package com.example.examplemod.relic;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

public class SealedBlock extends Block {
    public SealedBlock(int light) {
        super(Properties.of().mapColor(MapColor.DEEPSLATE).strength(-1, 3600000).sound(SoundType.DEEPSLATE)
                .lightLevel(s -> light).pushReaction(PushReaction.BLOCK));
    }
    @Override public boolean canEntityDestroy(BlockState state, BlockGetter level, BlockPos pos, Entity entity) { return false; }
    @Override public void attack(BlockState state, Level level, BlockPos pos, Player p) {
        if (!level.isClientSide) p.displayClientMessage(Component.translatable("message.sevenstars.sealed_ship"), true);
    }
}
