package com.example.examplemod.workshop;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.common.capabilities.*;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.fluids.*;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidTank;

public final class Reservoir extends BlockEntity {
    public static final int RATE = 5;
    private LazyOptional<IFluidHandler> access;
    public final FluidTank tank;

    public Reservoir(BlockPos pos, BlockState state) {
        super(Workshop.STORAGE.get(), pos, state);
        boolean condenser = state.is(Workshop.CONDENSER.get());
        tank = new FluidTank(condenser ? 2000 : 10000, fluid -> !condenser || fluid.getFluid() == LiquidQi.SOURCE.get()) {
            @Override protected void onContentsChanged() { setChanged(); }
        };
        access = LazyOptional.of(() -> tank);
    }

    @Override public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
        if (!isRemoved() && cap == ForgeCapabilities.FLUID_HANDLER) return access.cast();
        return super.getCapability(cap, side);
    }
    @Override public void invalidateCaps() { super.invalidateCaps(); access.invalidate(); }
    @Override public void reviveCaps() { super.reviveCaps(); access = LazyOptional.of(() -> tank); }
    @Override protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.put("Contents", tank.writeToNBT(new CompoundTag()));
    }
    @Override public void load(CompoundTag tag) {
        super.load(tag);
        FluidStack fluid = FluidStack.loadFluidStackFromNBT(tag.getCompound("Contents"));
        if (!fluid.isEmpty()) fluid.setAmount(Math.min(fluid.getAmount(), tank.getCapacity()));
        tank.setFluid(fluid.isEmpty() || !tank.isFluidValid(fluid) ? FluidStack.EMPTY : fluid);
    }

    public static Reservoir aimed(ServerPlayer player) {
        if (player.pick(6, 1, false) instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK
                && player.level().mayInteract(player, hit.getBlockPos())
                && player.level().getBlockEntity(hit.getBlockPos()) instanceof Reservoir vessel
                && vessel.getBlockState().is(Workshop.CONDENSER.get())) return vessel;
        return null;
    }
    public boolean canConvert(int qi) {
        return qi > 0 && qi <= tank.getSpace() / RATE && tank.fill(new FluidStack(LiquidQi.SOURCE.get(), qi * RATE),
                IFluidHandler.FluidAction.SIMULATE) == qi * RATE;
    }
    public void convert(ServerPlayer player, int qi) {
        if (!canConvert(qi)) return;
        tank.fill(new FluidStack(LiquidQi.SOURCE.get(), qi * RATE), IFluidHandler.FluidAction.EXECUTE);
        player.level().playSound(null, worldPosition, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, .6F, 1.35F);
        status(player);
    }
    private void status(Player p) {
        Component label = tank.isEmpty() ? getBlockState().getBlock().getName() : tank.getFluid().getDisplayName();
        p.displayClientMessage(Component.translatable("message.sevenstars.reservoir", label, tank.getFluidAmount(), tank.getCapacity()), true);
    }
    private static void pump(Level level, BlockPos pos, BlockState state, Reservoir source) {
        if (level.getGameTime() % 10 != 0 || source.tank.isEmpty()) return;
        BlockEntity below = level.getBlockEntity(pos.below());
        if (below != null && !below.getBlockState().is(Workshop.CONDENSER.get())) {
            below.getCapability(ForgeCapabilities.FLUID_HANDLER, Direction.UP)
                    .ifPresent(dest -> FluidUtil.tryFluidTransfer(dest, source.tank, 250, true));
        }
    }

    public static final class Machine extends BaseEntityBlock {
        private final boolean condenser;
        Machine(boolean condenser) {
            super(Properties.copy(Blocks.IRON_BLOCK).strength(3.5F));
            this.condenser = condenser;
        }
        @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
        @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new Reservoir(pos, state); }
        @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
            return !level.isClientSide && condenser ? createTickerHelper(type, Workshop.STORAGE.get(), Reservoir::pump) : null;
        }
        @Override public boolean hasAnalogOutputSignal(BlockState state) { return true; }
        @Override public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
            if (!(level.getBlockEntity(pos) instanceof Reservoir r) || r.tank.isEmpty()) return 0;
            return 1 + r.tank.getFluidAmount() * 14 / r.tank.getCapacity();
        }
        @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player p, InteractionHand hand, BlockHitResult hit) {
            if (level.isClientSide) return InteractionResult.SUCCESS;
            if (!(level.getBlockEntity(pos) instanceof Reservoir r)) return InteractionResult.FAIL;
            ItemStack held = p.getItemInHand(hand);
            ItemStack pack = held.isEmpty() ? Jetpack.worn(p) : held;
            if (pack.getItem() instanceof QiContainerItem) {
                pack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM)
                        .ifPresent(dest -> FluidUtil.tryFluidTransfer(dest, r.tank, 1000, true));
                QiContainerItem.status(p, pack);
            } else {
                if (!held.isEmpty()) FluidUtil.interactWithFluidHandler(p, hand, r.tank);
                r.status(p);
            }
            return InteractionResult.CONSUME;
        }
    }
}
