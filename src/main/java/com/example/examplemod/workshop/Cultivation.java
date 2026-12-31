package com.example.examplemod.workshop;

import com.example.examplemod.ExampleMod;
import net.minecraft.core.*;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.*;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.common.*;
import net.minecraftforge.common.util.BlockSnapshot;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.registries.*;

import java.util.function.Supplier;

public final class Cultivation {
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ExampleMod.MODID);
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, ExampleMod.MODID);
    public static final RegistryObject<Item> NUGGET = ITEMS.register("solar_nugget", () -> new Item(new Item.Properties().fireResistant()));
    public static final RegistryObject<Block> SOLAR = block("solar_block", () -> new Block(BlockBehaviour.Properties.copy(Blocks.GOLD_BLOCK).lightLevel(s -> 9)));
    public static final RegistryObject<Block> SCARECROW = block("magic_scarecrow", Scarecrow::new);
    public static final RegistryObject<Block> ECHO_ORE = block("echo_ore", EchoOre::new);
    public static final RegistryObject<Block> SOIL = block("magic_soil", Soil::new);
    public static final RegistryObject<Block> FIELD = BLOCKS.register("magic_farmland", Field::new);
    public static final RegistryObject<Block> ENGINE = block("growth_engine", () -> new Engine(false));
    public static final RegistryObject<Block> RAPID = block("rapid_growth_engine", () -> new Engine(true));
    public static final RegistryObject<Block> PLATFORM = BLOCKS.register("emergency_support", Platform::new);
    public static final RegistryObject<Item> SUPPORT = ITEMS.register("triangle_support", Support::new);
    public static final RegistryObject<Item> VISOR = ITEMS.register("solar_visor", () ->
            new ArmorItem(ArmorMaterials.GOLD, ArmorItem.Type.HELMET, new Item.Properties().fireResistant()) {
                @Override public String getArmorTexture(ItemStack stack, net.minecraft.world.entity.Entity entity,
                        net.minecraft.world.entity.EquipmentSlot slot, String type) {
                    return "sevenstars:textures/models/armor/solar_visor.png";
                }
            });

    private static RegistryObject<Block> block(String id, Supplier<Block> factory) {
        var ref = BLOCKS.register(id, factory);
        ITEMS.register(id, () -> new BlockItem(ref.get(), new Item.Properties().fireResistant()));
        return ref;
    }
    public static void register(IEventBus bus) { BLOCKS.register(bus); ITEMS.register(bus); }

    private static final class Soil extends Block {
        Soil() { super(Properties.copy(Blocks.DIRT).randomTicks()); }
        @Override public BlockState getToolModifiedState(BlockState state, UseOnContext ctx, ToolAction action, boolean simulate) {
            if (action == ToolActions.HOE_TILL && ctx.getClickedFace() != Direction.DOWN
                    && ctx.getLevel().isEmptyBlock(ctx.getClickedPos().above())) return FIELD.get().defaultBlockState();
            return super.getToolModifiedState(state, ctx, action, simulate);
        }
        @Override public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource rng) {
            grow(level, pos.above(), 2);
        }
    }

    private static final class Field extends FarmBlock {
        Field() { super(Properties.copy(Blocks.FARMLAND).randomTicks()); }
        @Override public boolean canSustainPlant(BlockState state, BlockGetter level, BlockPos pos, Direction face, IPlantable plant) {
            return Blocks.FARMLAND.defaultBlockState().canSustainPlant(level, pos, face, plant);
        }
        @Override public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource rng) {
            if (!state.canSurvive(level, pos)) level.setBlockAndUpdate(pos, SOIL.get().defaultBlockState());
        }
        @Override public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource rng) {
            super.randomTick(state, level, pos, rng);
            if (level.getBlockState(pos).is(Blocks.DIRT)) level.setBlockAndUpdate(pos, SOIL.get().defaultBlockState());
            else if (level.getBlockState(pos).is(this)) grow(level, pos.above(), 2);
        }
        @Override public void fallOn(Level level, BlockState state, BlockPos pos, net.minecraft.world.entity.Entity entity, float distance) {
            super.fallOn(level, state, pos, entity, distance);
            if (!level.isClientSide && level.getBlockState(pos).is(Blocks.DIRT))
                level.setBlockAndUpdate(pos, SOIL.get().defaultBlockState());
        }
    }

    public static boolean crop(BlockState state) {
        Block b = state.getBlock();
        return state.is(BlockTags.CROPS) || b instanceof CropBlock || b instanceof SweetBerryBushBlock
                || b instanceof StemBlock || b instanceof NetherWartBlock || b instanceof CocoaBlock
                || b instanceof SugarCaneBlock || b instanceof CactusBlock || b instanceof BambooStalkBlock
                || b instanceof CaveVines || b instanceof KelpBlock || b instanceof TorchflowerCropBlock
                || b instanceof IPlantable && state.hasProperty(BlockStateProperties.AGE_7);
    }

    // Respect each plant's own light, age, space, hydration and Forge growth hooks.
    private static boolean grow(ServerLevel level, BlockPos pos, int attempts) {
        boolean used = false;
        for (int i = 0; i < attempts; i++) {
            var state = level.getBlockState(pos);
            if (!state.isRandomlyTicking() || !crop(state)
                    || state.getBlock() instanceof CropBlock c && c.isMaxAge(state)) break;
            state.randomTick(level, pos, level.random);
            used = true;
        }
        return used;
    }

    private static final class Engine extends Block {
        final boolean rapid;
        Engine(boolean rapid) {
            super(Properties.copy(Blocks.IRON_BLOCK).lightLevel(s -> s.getValue(BlockStateProperties.LIT) ? 10 : 0));
            this.rapid = rapid;
            registerDefaultState(defaultBlockState().setValue(BlockStateProperties.LIT, false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {
            b.add(BlockStateProperties.LIT);
        }
        @Override public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
            if (!level.isClientSide && !old.is(this)) level.scheduleTick(pos, this, 20);
        }
        @Override public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource rng) {
            level.scheduleTick(pos, this, 20);
            boolean active = !level.hasNeighborSignal(pos) && pulse(level, pos);
            if (active != state.getValue(BlockStateProperties.LIT))
                level.setBlock(pos, state.setValue(BlockStateProperties.LIT, active), UPDATE_CLIENTS);
            if (active) level.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX()+.5, pos.getY()+1, pos.getZ()+.5, 6, 2,.4,2,.02);
        }
        private boolean pulse(ServerLevel level, BlockPos center) {
            int cost = rapid ? 1 : 2;
            if (!(level.getBlockEntity(center.above()) instanceof Reservoir r)
                    || !r.getBlockState().is(Workshop.CONDENSER.get()) || r.tank.getFluidAmount() < cost
                    || r.tank.getFluid().getFluid() != LiquidQi.SOURCE.get()) return false;
            boolean active = false;
            for (BlockPos p : BlockPos.betweenClosed(center.offset(-4,-2,-4), center.offset(4,2,4))) {
                if (!level.hasChunkAt(p) || !level.getBlockState(p).isRandomlyTicking()) continue;
                active |= grow(level, p.immutable(), rapid ? 6 : 2);
            }
            if (active) r.tank.drain(cost, IFluidHandler.FluidAction.EXECUTE);
            return active;
        }
    }

    private static final class Platform extends Block {
        Platform() { super(Properties.copy(Blocks.GLOWSTONE).noLootTable().pushReaction(PushReaction.BLOCK)); }
        @Override public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
            if (!level.isClientSide) level.scheduleTick(pos, this, 300);
        }
        @Override public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource rng) {
            level.removeBlock(pos, false);
        }
    }

    private static final class Support extends Item {
        Support() { super(new Properties().durability(96)); }
        @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            var stack = player.getItemInHand(hand);
            if (player instanceof ServerPlayer p) {
                BlockPos at = p.blockPosition().below();
                if (level.isOutsideBuildHeight(at) || !level.getWorldBorder().isWithinBounds(at)
                        || !p.mayBuild() || !level.mayInteract(p, at) || !level.isEmptyBlock(at)
                        || !level.isUnobstructed(PLATFORM.get().defaultBlockState(), at, net.minecraft.world.phys.shapes.CollisionContext.empty()))
                    return InteractionResultHolder.fail(stack);
                var snapshot = BlockSnapshot.create(level.dimension(), level, at);
                if (!level.setBlockAndUpdate(at, PLATFORM.get().defaultBlockState())) return InteractionResultHolder.fail(stack);
                if (ForgeEventFactory.onBlockPlace(p, snapshot, Direction.UP)) {
                    snapshot.restore(true, false);
                    return InteractionResultHolder.fail(stack);
                }
                p.teleportTo(p.getX(), p.getY(), p.getZ());
                p.setDeltaMovement(0,0,0);
                p.hurtMarked = true;
                p.fallDistance = 0;
                p.getCooldowns().addCooldown(this, 40);
                stack.hurtAndBreak(1, p, q -> q.broadcastBreakEvent(hand));
            }
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
    }
}
