package com.example.examplemod.event;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;

import java.util.ArrayList;
import java.util.List;

/** Physical rewards share one arena chest. Skill unlocks and first-win flags stay per player. */
public final class BossRewards {
    private static final ResourceLocation MATERIALS =
            ResourceLocation.fromNamespaceAndPath("sevenstars","chests/boss_materials");
    private static final String ORIGIN = "sevenstars:reward_origin";
    private final ServerLevel level;
    private final BlockPos center;
    private final List<ItemStack> items = new ArrayList<>();

    public BossRewards(ServerLevel level, BlockPos center) {
        this.level = level;
        this.center = center.immutable();
    }

    public void add(ItemStack stack) {
        if (!stack.isEmpty()) items.add(stack);
    }

    /** Roll once per encounter, regardless of how many people fought. */
    public void victory() {
        var params = new LootParams.Builder(level)
                .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(center))
                .create(LootContextParamSets.CHEST);
        var table = level.getServer().getLootData().getLootTable(MATERIALS);
        table.getRandomItems(params).forEach(this::add);
        deposit();
    }

    /** Also used for outstanding first-win items when a participant returns later. */
    public void deposit() {
        if (items.isEmpty()) return;
        // Keep the summoning block and its rematch beacon accessible. Some altars sit on a dais.
        List<BlockPos> sites = new ArrayList<>();
        for (int dy : new int[]{1,0,-1,2,-2,-3,3,-4}) {
            for (BlockPos pos : BlockPos.spiralAround(center.above(dy), 5, Direction.EAST, Direction.SOUTH)) {
                if (Math.max(Math.abs(pos.getX()-center.getX()),Math.abs(pos.getZ()-center.getZ())) < 2
                        || !level.hasChunkAt(pos) || !level.getWorldBorder().isWithinBounds(pos)
                        || !level.isEmptyBlock(pos.above())) continue;
                var state = level.getBlockState(pos);
                if (state.is(Blocks.CHEST) && state.getValue(ChestBlock.TYPE) == ChestType.SINGLE
                        && level.getBlockEntity(pos) instanceof ChestBlockEntity chest
                        && chest.getPersistentData().contains(ORIGIN)
                        && chest.getPersistentData().getLong(ORIGIN) == center.asLong()
                        && !ChestBlock.isChestBlockedAt(level,pos)) {
                    fill(chest);
                    if (items.isEmpty()) return;
                } else if (state.isAir() && level.getBlockState(pos.below()).isFaceSturdy(level,pos.below(),Direction.UP)) {
                    sites.add(pos.immutable());
                }
            }
        }
        for (var pos : sites) {
            if (!level.isEmptyBlock(pos) || !level.isEmptyBlock(pos.above())) continue;
            boolean adjacent = false;
            for (var dir : Direction.Plane.HORIZONTAL) {
                if (level.getBlockState(pos.relative(dir)).is(Blocks.CHEST)) adjacent = true;
            }
            if (adjacent) continue;
            var facing = Direction.getNearest(pos.getX()-center.getX(),0,pos.getZ()-center.getZ());
            var state = Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING,facing);
            if (!level.isUnobstructed(state,pos,CollisionContext.empty()) || !level.setBlockAndUpdate(pos,state)
                    || !(level.getBlockEntity(pos) instanceof ChestBlockEntity chest)) continue;
            chest.setCustomName(Component.translatable("container.sevenstars.boss_rewards"));
            chest.getPersistentData().putLong(ORIGIN,center.asLong());
            fill(chest);
            if (items.isEmpty()) return;
        }
        // Do not overwrite a build if the whole platform has been filled in.
        var player = level.getNearestPlayer(center.getX()+.5,center.getY()+.5,center.getZ()+.5,64,false);
        for (var stack : items) {
            if (player != null) player.getInventory().placeItemBackInInventory(stack);
            else level.addFreshEntity(new ItemEntity(level,center.getX()+.5,center.getY()+2,center.getZ()+.5,stack));
        }
        items.clear();
    }

    private void fill(ChestBlockEntity chest) {
        for (var stack : items) {
            for (int i=0; i<chest.getContainerSize() && !stack.isEmpty(); i++) {
                var old = chest.getItem(i);
                if (!ItemStack.isSameItemSameTags(old,stack)) continue;
                int room = Math.min(chest.getMaxStackSize(),old.getMaxStackSize()) - old.getCount();
                if (room>0) old.grow(stack.split(room).getCount());
            }
            int start = level.random.nextInt(chest.getContainerSize());
            for (int i=0; i<chest.getContainerSize() && !stack.isEmpty(); i++) {
                int slot = (i+start) % chest.getContainerSize();
                if (chest.getItem(slot).isEmpty()) {
                    chest.setItem(slot,stack.split(Math.min(stack.getMaxStackSize(),chest.getMaxStackSize())));
                }
            }
        }
        items.removeIf(ItemStack::isEmpty);
        chest.setChanged();
    }
}
