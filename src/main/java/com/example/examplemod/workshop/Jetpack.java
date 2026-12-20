package com.example.examplemod.workshop;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.entity.AzureEchoEntity;
import com.example.examplemod.qi.QiManager;
import com.example.examplemod.stage3.ArmorDisableManager;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.*;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.templates.FluidHandlerItemStack;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkEvent;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotResult;
import top.theillusivec4.curios.api.type.capability.ICurioItem;
import java.util.*;
import java.util.function.Supplier;

@Mod.EventBusSubscriber(modid = ExampleMod.MODID)
public final class Jetpack extends Item implements ICurioItem {
    public static final int CAPACITY = 1000, FUEL = 5;
    private static final Map<ServerPlayer, Flight> FLIGHTS = new WeakHashMap<>();
    private static final class Flight { int keepAlive, burn, rest; }

    public Jetpack() { super(new Properties().stacksTo(1).fireResistant()); }

    @Override public ICapabilityProvider initCapabilities(ItemStack stack, CompoundTag tag) {
        return new FluidHandlerItemStack(stack, CAPACITY) {
            @Override public boolean canFillFluidType(FluidStack fluid) { return fluid.getFluid() == LiquidQi.SOURCE.get(); }
        };
    }
    public static ItemStack worn(Player p) {
        return CuriosApi.getCuriosInventory(p).resolve().flatMap(inv -> inv.findCurio("back", 0))
                .map(SlotResult::stack).filter(s -> s.is(Workshop.PACK.get())).orElse(ItemStack.EMPTY);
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
        lines.add(Component.translatable("tooltip.sevenstars.jetpack"));
    }

    // Only input crosses the network. Inventory, fuel and movement are authoritative on the server.
    public record Input(boolean thrust) {
        public static void handle(Input packet, Supplier<NetworkEvent.Context> supplier) {
            var ctx = supplier.get();
            ServerPlayer p = ctx.getSender();
            if (p != null) FLIGHTS.computeIfAbsent(p, ignored -> new Flight()).keepAlive = packet.thrust ? 6 : 0;
            ctx.setPacketHandled(true);
        }
    }

    public static boolean thrust(ServerPlayer p) {
        if (!p.isAlive() || p.isSpectator() || p.isPassenger() || p.isFallFlying() || p.getAbilities().flying
                || ArmorDisableManager.isArmorDisabled(p) || AzureEchoEntity.locked(p)) return false;
        var pack = worn(p);
        var tank = pack.getCapability(ForgeCapabilities.FLUID_HANDLER_ITEM).resolve().orElse(null);
        if (tank == null || tank.drain(FUEL, IFluidHandler.FluidAction.SIMULATE).getAmount() != FUEL
                || !QiManager.consumeQi(p, 1)) return false;
        tank.drain(FUEL, IFluidHandler.FluidAction.EXECUTE);
        Vec3 motion = p.getDeltaMovement();
        Vec3 forward = p.getLookAngle().multiply(1, 0, 1);
        p.setDeltaMovement(motion.x * .7 + forward.x * .105, Math.min(.45, Math.max(0, motion.y) + .18),
                motion.z * .7 + forward.z * .105);
        p.resetFallDistance();
        p.hurtMarked = true;
        if (p.tickCount % 2 == 0) p.serverLevel().sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                p.getX() - forward.x * .35, p.getY() + .6, p.getZ() - forward.z * .35, 3, .16, .1, .16, .03);
        return true;
    }
    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p)) return;
        Flight f = FLIGHTS.get(p);
        if (f == null) return;
        if (f.keepAlive > 0) f.keepAlive--;
        if (f.rest > 0) { f.rest--; return; }
        if (f.keepAlive <= 0) { f.burn = Math.max(0, f.burn - 1); return; }
        if (!thrust(p)) { f.keepAlive = 0; return; }
        if (++f.burn >= 40) {
            f.burn = 0;
            f.rest = 30;
            p.displayClientMessage(Component.translatable("message.sevenstars.cool_pack"), true);
        }
    }
    @SubscribeEvent public static void logout(PlayerEvent.PlayerLoggedOutEvent event) { FLIGHTS.remove(event.getEntity()); }
}
