package com.example.examplemod.relic;

import com.example.examplemod.registry.ModBlockEntities;
import com.example.examplemod.registry.ModBlocks;
import com.example.examplemod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import com.example.examplemod.workshop.Workshop;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;

public final class MagicKiln extends BaseEntityBlock {
    public MagicKiln() {
        super(Properties.copy(Blocks.BRICKS).lightLevel(s -> s.getValue(BlockStateProperties.LIT) ? 14 : 0));
        registerDefaultState(defaultBlockState().setValue(BlockStateProperties.LIT, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(BlockStateProperties.LIT);
    }
    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new Furnace(pos, state); }
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlockEntities.MAGIC_KILN.get(), Furnace::cook);
    }

    // The controller is the middle of the front wall, with a solid foundation and open flue.
    public static boolean formed(Level level, BlockPos mouth) {
        for (Direction back : Direction.Plane.HORIZONTAL) {
            BlockPos center = mouth.relative(back);
            if (level.getBlockState(center).isAir() && level.getBlockState(center.above()).isAir()
                    && frame(level, mouth, center, back)) return true;
        }
        return false;
    }

    private static boolean frame(Level level, BlockPos mouth, BlockPos center, Direction back) {
        for (int a = -1; a <= 1; a++) for (int b = -1; b <= 1; b++) {
            BlockPos p = center.relative(back, a).relative(back.getClockWise(), b);
            if (!level.getBlockState(p.below()).is(Blocks.BRICKS)) return false;
            if (a == 0 && b == 0) continue;
            if (!level.getBlockState(p.above()).is(Blocks.BRICKS)) return false;
            if (!p.equals(mouth) && !level.getBlockState(p).is(a == 0
                    ? ModBlocks.QI_CRYSTAL_BRICKS.get() : Blocks.BRICKS)) return false;
        }
        return true;
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player user,
                                           InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof Furnace kiln)) return InteractionResult.FAIL;
        ItemStack held = user.getItemInHand(hand);
        if (held.isEmpty()) {
            int slot = !kiln.getItem(2).isEmpty() ? 2 : !kiln.getItem(0).isEmpty() ? 0 : 1;
            if (!kiln.isEmpty()) user.getInventory().placeItemBackInInventory(kiln.removeItem(slot, 64));
        } else {
            int slot = held.is(ModItems.AZURE_FLAME.get()) ? 1 : 0;
            if (kiln.canPlaceItem(slot, held) && kiln.getItem(slot).getCount() < 64) {
                if (kiln.getItem(slot).isEmpty()) kiln.setItem(slot, held.copyWithCount(1));
                else kiln.getItem(slot).grow(1);
                if (!user.isCreative()) held.shrink(1);
                kiln.setChanged();
            } else {
                user.displayClientMessage(Component.translatable("message.sevenstars.kiln_fuel"), true);
                return InteractionResult.CONSUME;
            }
        }
        user.displayClientMessage(formed(level, pos) ? Component.translatable("message.sevenstars.kiln_stock",
                kiln.getItem(0).getCount(), kiln.getItem(1).getCount() * 16 + kiln.heat, kiln.getItem(2).getCount())
                : Component.translatable("message.sevenstars.kiln_frame"), true);
        return InteractionResult.CONSUME;
    }

    @Override public void onRemove(BlockState state, Level level, BlockPos pos, BlockState to, boolean moved) {
        if (!state.is(to.getBlock()) && level.getBlockEntity(pos) instanceof Furnace kiln) Containers.dropContents(level, pos, kiln);
        super.onRemove(state, level, pos, to, moved);
    }

    public static final class Furnace extends BlockEntity implements WorldlyContainer {
        private final NonNullList<ItemStack> slots = NonNullList.withSize(3, ItemStack.EMPTY);
        private int heat, progress;
        public Furnace(BlockPos pos, BlockState state) { super(ModBlockEntities.MAGIC_KILN.get(), pos, state); }
        private static void cook(Level level, BlockPos pos, BlockState state, Furnace k) {
            if (level.getGameTime() % 5 != 0) return;
            boolean solar = k.getItem(0).is(com.example.examplemod.light.Radiance.BLANK.get());
            boolean steel = k.getItem(0).is(Items.IRON_INGOT);
            var product = solar ? com.example.examplemod.light.Radiance.INGOT.get() : steel ? Workshop.STEEL.get() : ModItems.MAGIC_POTTERY_SHERD.get();
            int cost = solar ? 4 : steel ? 1 : 8;
            boolean working = (solar || steel || k.getItem(0).is(ModItems.MAGIC_CLAY.get()))
                    && (k.getItem(2).isEmpty() || k.getItem(2).is(product) && k.getItem(2).getCount() < 64)
                    && (k.heat >= cost || k.getItem(1).is(ModItems.AZURE_FLAME.get())) && formed(level, pos);
            if (working != state.getValue(BlockStateProperties.LIT))
                level.setBlock(pos, state.setValue(BlockStateProperties.LIT, working), Block.UPDATE_CLIENTS);
            if (!working) return;
            if (k.heat < cost) {
                k.removeItem(1, 1);
                k.heat += 16;
                level.playSound(null, pos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.7F, 1.1F);
            }
            k.progress += 5;
            if (k.progress >= (solar ? 160 : 100)) {
                k.progress = 0;
                k.heat -= cost;
                k.removeItem(0, 1);
                if (k.getItem(2).isEmpty()) k.setItem(2, new ItemStack(product));
                else k.getItem(2).grow(1);
                level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1, 1);
            }
            k.setChanged();
        }

        @Override public int[] getSlotsForFace(Direction face) {
            return new int[]{face == Direction.UP ? 0 : face == Direction.DOWN ? 2 : 1};
        }
        @Override public boolean canPlaceItem(int slot, ItemStack stack) {
            return (slot == 0 && (stack.is(ModItems.MAGIC_CLAY.get()) || stack.is(Items.IRON_INGOT) || stack.is(com.example.examplemod.light.Radiance.BLANK.get()))
                    || slot == 1 && stack.is(ModItems.AZURE_FLAME.get()))
                    && (getItem(slot).isEmpty() || ItemStack.isSameItemSameTags(getItem(slot), stack));
        }
        @Override public boolean canPlaceItemThroughFace(int i, ItemStack stack, Direction face) { return canPlaceItem(i, stack); }
        @Override public boolean canTakeItemThroughFace(int i, ItemStack stack, Direction face) { return i == 2; }
        @Override public int getContainerSize() { return 3; }
        @Override public boolean isEmpty() { return slots.stream().allMatch(ItemStack::isEmpty); }
        @Override public ItemStack getItem(int i) { return slots.get(i); }
        @Override public ItemStack removeItem(int i, int count) {
            ItemStack stack = ContainerHelper.removeItem(slots, i, count);
            if (i == 0 && slots.get(i).isEmpty()) progress = 0;
            setChanged();
            return stack;
        }
        @Override public ItemStack removeItemNoUpdate(int i) { return ContainerHelper.takeItem(slots, i); }
        @Override public void setItem(int i, ItemStack stack) { slots.set(i, stack); setChanged(); }
        @Override public boolean stillValid(Player player) { return player.distanceToSqr(worldPosition.getCenter()) <= 64; }
        @Override public void clearContent() { slots.clear(); setChanged(); }
        @Override public void load(CompoundTag tag) {
            super.load(tag);
            ContainerHelper.loadAllItems(tag, slots);
            progress = tag.getInt("Progress");
            heat = tag.contains("FuelUnits") ? tag.getInt("FuelUnits") : 8 * tag.getInt("Heat");
        }
        @Override protected void saveAdditional(CompoundTag tag) {
            super.saveAdditional(tag);
            ContainerHelper.saveAllItems(tag, slots);
            tag.putInt("Progress", progress);
            tag.putInt("FuelUnits", heat);
        }
    }
}
