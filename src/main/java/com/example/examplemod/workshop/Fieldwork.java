package com.example.examplemod.workshop;

import com.example.examplemod.entity.SkillEffectEntity;
import com.example.examplemod.disorder.Disorder;
import com.example.examplemod.disorder.Geologist;
import com.example.examplemod.ExampleMod;
import com.example.examplemod.qi.QiManager;
import com.example.examplemod.registry.ModEffects;
import com.example.examplemod.skill.*;
import net.minecraft.core.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import java.util.*;
import net.minecraft.server.level.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.phys.*;
import net.minecraftforge.common.ForgeHooks;

@Mod.EventBusSubscriber(modid = ExampleMod.MODID)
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

    private static final Map<ServerPlayer, Cut> CUTS = new WeakHashMap<>();
    private record Tile(BlockPos pos, BlockState state) {}
    private record Cut(ResourceKey<Level> level, BlockPos center, Direction face, List<Tile> tiles,
                       long start, int duration) {}

    public static boolean mining(ServerPlayer p) { return CUTS.containsKey(p); }

    private static boolean harvestable(ServerPlayer p, BlockPos at, BlockState s, ItemStack tool) {
        return !s.isAir() && !s.hasBlockEntity() && s.getDestroySpeed(p.level(), at) >= 0
                && !(s.getBlock() instanceof GameMasterBlock) && !(s.getBlock() instanceof LiquidBlock)
                && (!s.requiresCorrectToolForDrops() || tool.isCorrectToolForDrops(s));
    }

    // All blocks in one plane are worked in parallel. The hardest eligible block sets the finish time.
    public static int miningTicks(ServerPlayer p, BlockPos pos, BlockState state, ItemStack pick) {
        float hardness = state.getDestroySpeed(p.level(), pos);
        double speed = pick.getDestroySpeed(state) * 1.125;
        return Math.max(1, (int)Math.round(hardness * 30.0 / speed));
    }

    // Holding the mining key after clearing rubble must not start a second cut through the floor.
    public static Geologist rescueTarget(net.minecraft.world.entity.player.Player p) {
        var eye = p.getEyePosition();
        if (SkillEffectEntity.trace(p, eye, eye.add(p.getLookAngle().scale(6)), .23) instanceof EntityHitResult target
                && target.getEntity() instanceof Geologist survivor) return survivor;
        if (p.pick(6, 1, false) instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK
                && p.level().getBlockState(hit.getBlockPos()).is(Disorder.RUBBLE.get())) {
            var center = hit.getBlockPos();
            for (var survivor : p.level().getEntitiesOfClass(Geologist.class, new AABB(center).inflate(2), Geologist::trapped))
                if (survivor.blockPosition().distManhattan(center) <= 3) return survivor;
        }
        return null;
    }

    public static boolean mine(ServerPlayer p) {
        if (mining(p)) return false;
        var survivor = rescueTarget(p);
        if (survivor != null) return survivor.clearRubble(p);
        if (!(p.pick(6, 1, false) instanceof BlockHitResult hit)
                || hit.getType() != HitResult.Type.BLOCK) return false;
        var level = p.serverLevel();
        var center = hit.getBlockPos();
        var tool = new ItemStack(Items.NETHERITE_PICKAXE);
        if (!allowed(p,center) || !harvestable(p,center,level.getBlockState(center),tool)) return false;
        var axis = hit.getDirection().getAxis();
        List<Tile> tiles = new ArrayList<>(9);
        int duration = 1;
        for (int i = -1; i <= 1; i++) for (int k = -1; k <= 1; k++) {
            var at = switch (axis) {
                case X -> center.offset(0,i,k);
                case Y -> center.offset(i,0,k);
                case Z -> center.offset(i,k,0);
            };
            if (!allowed(p, at)) continue;
            var state = level.getBlockState(at);
            if (!harvestable(p, at, state, tool)) continue;
            tiles.add(new Tile(at,state));
            duration = Math.max(duration, miningTicks(p,at,state,tool));
        }
        if (tiles.isEmpty()) return false;
        CUTS.put(p, new Cut(level.dimension(),center,hit.getDirection(),tiles,level.getGameTime(),duration));
        return true;
    }

    @SubscribeEvent public static void progress(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer p) advance(p);
    }

    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer p) clear(p);
    }

    private static void clear(ServerPlayer p) {
        Cut cut = CUTS.remove(p);
        if (cut == null) return;
        var world = p.server.getLevel(cut.level);
        if (world != null) world.destroyBlockProgress(-p.getId(), cut.center, -1);
    }

    public static void advance(ServerPlayer p) {
        Cut cut = CUTS.get(p);
        if (cut == null) return;
        var level = p.serverLevel();
        long age = level.getGameTime() - cut.start;
        if (level.dimension() != cut.level || age < 0 || !p.isAlive() || p.isSpectator()
                || QiManager.collapsed(p) || p.hasEffect(ModEffects.TREMBLING.get()) || !allowed(p,cut.center)
                || p.isUsingItem() && p.getUseItem().canPerformAction(ToolActions.SHIELD_BLOCK)
                || !SevenStarScrollHelper.containsSkill(SkillManager.findUsableScroll(p), SkillRegistry.CHOP)
                || !(p.pick(6, 1, false) instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK
                || !hit.getBlockPos().equals(cut.center) || hit.getDirection() != cut.face) {
            clear(p);
            return;
        }
        if (age < cut.duration) {
            int stage = (int)(10 * age / cut.duration);
            if (age == 0 || stage != (10*(age-1))/cut.duration)
                level.destroyBlockProgress(-p.getId(), cut.center, stage);
            return;
        }
        clear(p);
        int cost = EarlyArt.MINE.qiCost();
        if (QiManager.getQi(p) < cost) return;
        var tool = new ItemStack(Items.NETHERITE_PICKAXE);
        boolean paid = false;
        for (var tile : cut.tiles) {
            var at = tile.pos;
            var s = tile.state;
            if (!allowed(p,at) || level.getBlockState(at) != s || !harvestable(p,at,s,tool)) continue;
            int xp = ForgeHooks.onBlockBreakEvent(level, p.gameMode.getGameModeForPlayer(), p, at);
            if (xp < 0 || level.getBlockState(at) != s || !paid && QiManager.getQi(p) < cost) continue;
            var sound = s.getSoundType(level, at, p);
            if (!s.onDestroyedByPlayer(level, at, p, !p.isCreative(), s.getFluidState())) continue;
            if (!paid) {
                QiManager.consumeQi(p, cost);
                paid = true;
                SkillEffectEntity.spawn(p, SkillEffectEntity.Art.MINE, p.position(), 6);
            }
            s.getBlock().destroy(level, at, s);
            SkillEffectEntity.at(level, SkillEffectEntity.Art.STONE_CHIPS, at.getCenter(), .7, at.hashCode() & 7);
            level.playSound(null, at, sound.getBreakSound(), net.minecraft.sounds.SoundSource.BLOCKS, .33F, .88F);
            if (!p.isCreative()) {
                s.getBlock().playerDestroy(level, p, at, s, null, tool);
                if (xp > 0) s.getBlock().popExperience(level, at, xp);
            }
        }
    }
}
