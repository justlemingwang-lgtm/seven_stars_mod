package com.example.examplemod.workshop;

import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.capabilities.*;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.templates.FluidHandlerItemStack;

/** A refillable, single-bucket liquid Qi reservoir shared by portable tools. */
public abstract class QiContainerItem extends Item {
    public static final int CAPACITY = 1000;

    protected QiContainerItem(Properties properties) { super(properties); }

    @Override public ICapabilityProvider initCapabilities(ItemStack stack, CompoundTag tag) {
        return new FluidHandlerItemStack(stack, CAPACITY) {
            @Override public boolean canFillFluidType(FluidStack fluid) { return fluid.getFluid() == LiquidQi.SOURCE.get(); }
        };
    }
    public static int fuel(ItemStack stack) {
        return stack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).map(h -> h.getFluidInTank(0).getAmount()).orElse(0);
    }
    static void status(Player p, ItemStack stack) {
        p.displayClientMessage(Component.translatable("message.sevenstars.pack_fuel", fuel(stack)), true);
    }
    @Override public boolean isBarVisible(ItemStack stack) { return true; }
    @Override public int getBarWidth(ItemStack stack) { return 13 * fuel(stack) / CAPACITY; }
    @Override public int getBarColor(ItemStack stack) { return 0x41f3cf; }
    @Override public void appendHoverText(ItemStack stack, Level level, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("message.sevenstars.pack_fuel", fuel(stack)));
    }
}
