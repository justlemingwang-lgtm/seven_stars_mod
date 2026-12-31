package com.example.examplemod.workshop;

import com.example.examplemod.entity.SkillEffectEntity;
import net.minecraft.core.*;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;
import net.minecraftforge.common.ForgeHooks;

public final class Fieldwork {
    private static boolean allowed(ServerPlayer p, BlockPos at) {
        var level = p.serverLevel();
        return p.mayBuild() && !p.isSpectator() && level.hasChunkAt(at)
                && level.getWorldBorder().isWithinBounds(at) && level.mayInteract(p, at);
    }

    public static void harvest(ServerPlayer p) {
        var level = p.serverLevel();
        var center = p.blockPosition();
        int flashes = 0;
        for (var cursor : BlockPos.betweenClosed(center.offset(-4,-1,-4), center.offset(4,2,4))) {
            BlockPos at = cursor.immutable();
            if (!allowed(p, at)) continue;
            var state = level.getBlockState(at);
            var block = state.getBlock();
            if (block instanceof SweetBerryBushBlock && state.getValue(SweetBerryBushBlock.AGE) == 3) {
                if (ForgeHooks.onBlockBreakEvent(level, p.gameMode.getGameModeForPlayer(), p, at) < 0) continue;
                state.use(level, p, InteractionHand.MAIN_HAND,
                        new BlockHitResult(at.getCenter(), Direction.UP, at, false));
                if (level.getBlockState(at) == state) continue;
            } else if (block instanceof CropBlock crop && crop.isMaxAge(state)
                    || block instanceof NetherWartBlock && state.getValue(NetherWartBlock.AGE) == 3
                    || block instanceof CocoaBlock && state.getValue(CocoaBlock.AGE) == 2
                    || block instanceof SugarCaneBlock && level.getBlockState(at.below()).is(block)
                    || (block == Blocks.PUMPKIN || block == Blocks.MELON) && hasStem(level, at)) {
                if (!p.gameMode.destroyBlock(at)) continue;
            } else continue;
            if (flashes++ < 6) SkillEffectEntity.at(level, SkillEffectEntity.Art.REAP, at.getCenter(), .72, flashes);
        }
    }

    private static boolean hasStem(ServerLevel level, BlockPos at) {
        for (Direction d : Direction.Plane.HORIZONTAL) {
            var stem = level.getBlockState(at.relative(d));
            if (stem.getBlock() instanceof AttachedStemBlock && stem.getValue(AttachedStemBlock.FACING) == d.getOpposite()) return true;
        }
        return false;
    }

    // One layer perpendicular to the face hit. Run the protection hook for every block,
    // but pass a virtual pick to the loot table without swapping or damaging the held scroll.
    public static void mine(ServerPlayer p) {
        if (!(p.pick(6, 1, false) instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;
        var level = p.serverLevel();
        var axis = hit.getDirection().getAxis();
        var tool = new ItemStack(Items.NETHERITE_PICKAXE);
        for (int i = -1; i <= 1; i++) for (int k = -1; k <= 1; k++) {
            var at = hit.getBlockPos().offset(axis == Direction.Axis.X ? 0 : i,
                    axis == Direction.Axis.Y ? 0 : k, axis == Direction.Axis.Z ? 0 : axis == Direction.Axis.X ? i : k);
            if (!allowed(p, at)) continue;
            var s = level.getBlockState(at);
            if (s.isAir() || s.hasBlockEntity() || s.getDestroySpeed(level, at) < 0
                    || s.getBlock() instanceof GameMasterBlock || !s.getFluidState().isEmpty() && s.getBlock() instanceof LiquidBlock
                    || s.requiresCorrectToolForDrops() && !tool.isCorrectToolForDrops(s)) continue;
            int xp = ForgeHooks.onBlockBreakEvent(level, p.gameMode.getGameModeForPlayer(), p, at);
            if (xp < 0 || level.getBlockState(at) != s) continue;
            if (s.onDestroyedByPlayer(level, at, p, !p.isCreative(), s.getFluidState())) {
                s.getBlock().destroy(level, at, s);
                SkillEffectEntity.at(level, SkillEffectEntity.Art.STONE_CHIPS, at.getCenter(), .7, i+3*k+4);
                var sound = s.getSoundType(level, at, p);
                level.playSound(null, at, sound.getBreakSound(), net.minecraft.sounds.SoundSource.BLOCKS, .33F, .88F);
                if (!p.isCreative()) {
                    s.getBlock().playerDestroy(level, p, at, s, null, tool);
                    if (xp > 0) s.getBlock().popExperience(level, at, xp);
                }
            }
        }
    }
}
