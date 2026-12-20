package com.example.examplemod.workshop;

import com.example.examplemod.ExampleMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.ForgeFlowingFluid;
import net.minecraftforge.registries.*;

import java.util.function.Consumer;

public final class LiquidQi {
    private static final DeferredRegister<FluidType> TYPES = DeferredRegister.create(ForgeRegistries.Keys.FLUID_TYPES, ExampleMod.MODID);
    private static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(ForgeRegistries.FLUIDS, ExampleMod.MODID);
    public static final RegistryObject<FluidType> TYPE = TYPES.register("liquid_qi", () ->
            new FluidType(FluidType.Properties.create().lightLevel(8).canConvertToSource(false)) {
                @Override public void initializeClient(Consumer<IClientFluidTypeExtensions> consumer) {
                    consumer.accept(new IClientFluidTypeExtensions() {
                        @Override public ResourceLocation getStillTexture() { return ResourceLocation.withDefaultNamespace("block/water_still"); }
                        @Override public ResourceLocation getFlowingTexture() { return ResourceLocation.withDefaultNamespace("block/water_flow"); }
                        @Override public int getTintColor() { return 0xff32e8ce; }
                    });
                }
            });
    public static final RegistryObject<ForgeFlowingFluid.Source> SOURCE = FLUIDS.register("liquid_qi",
            () -> new ForgeFlowingFluid.Source(properties()));
    public static final RegistryObject<ForgeFlowingFluid.Flowing> FLOW = FLUIDS.register("flowing_liquid_qi",
            () -> new ForgeFlowingFluid.Flowing(properties()));
    public static final RegistryObject<LiquidBlock> BLOCK = Workshop.BLOCKS.register("liquid_qi",
            () -> new LiquidBlock(SOURCE, BlockBehaviour.Properties.copy(Blocks.WATER).lightLevel(s -> 8)));
    public static final RegistryObject<Item> BUCKET = Workshop.ITEMS.register("liquid_qi_bucket",
            () -> new BucketItem(SOURCE, new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));

    private static ForgeFlowingFluid.Properties properties() {
        return new ForgeFlowingFluid.Properties(TYPE, SOURCE, FLOW).block(BLOCK).bucket(BUCKET)
                .slopeFindDistance(3).levelDecreasePerBlock(2).tickRate(8);
    }
    static void register(IEventBus bus) { TYPES.register(bus); FLUIDS.register(bus); }
}
