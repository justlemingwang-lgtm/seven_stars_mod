package com.example.examplemod.workshop;

import com.example.examplemod.entity.SkillEffectEntity;
import com.example.examplemod.hunt.Hunt;
import net.minecraft.core.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.shapes.*;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.items.ItemHandlerHelper;
import java.util.*;

import static net.minecraft.world.level.block.state.properties.DoubleBlockHalf.*;

/** A two-block field worker. Only the lower half ticks and drops an item. */
public final class Scarecrow extends DoublePlantBlock {
    private static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public Scarecrow() {
        super(Properties.copy(Blocks.HAY_BLOCK).noOcclusion().strength(1.2F).pushReaction(PushReaction.DESTROY));
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
    }
    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b) {
        super.createBlockStateDefinition(b);
        b.add(FACING);
    }
    @Override public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        BlockState s = super.getStateForPlacement(ctx);
        return s == null ? null : s.setValue(FACING,ctx.getHorizontalDirection().getOpposite());
    }
    @Override public boolean canSurvive(BlockState s, LevelReader l, BlockPos p) {
        return s.getValue(HALF)==LOWER ? !l.getBlockState(p.below()).getCollisionShape(l,p.below()).isEmpty()
                : super.canSurvive(s,l,p);
    }
    @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(HALF)==LOWER ? box(3,0,3,13,16,13) : box(1,0,1,15,16,15);
    }
    @Override public void setPlacedBy(Level l, BlockPos pos, BlockState s, LivingEntity owner, ItemStack stack) {
        l.setBlockAndUpdate(pos.above(),s.setValue(HALF,UPPER));
    }

    // Vertical stack, from bottom to top: magic steel, hay, spell pumpkin.
    public static boolean assemble(ServerLevel level, BlockPos head, LivingEntity owner) {
        BlockPos base=head.below(2);
        if (!level.getBlockState(head).is(Hunt.HEAD.get()) || !level.getBlockState(head.below()).is(Blocks.HAY_BLOCK)
                || !level.getBlockState(base).is(Hunt.STEEL.get())) return false;
        BlockState state=Cultivation.SCARECROW.get().defaultBlockState()
                .setValue(FACING,owner == null ? Direction.NORTH : owner.getDirection().getOpposite());
        if (!state.canSurvive(level,base)) return false;
        if (owner instanceof Player p && (!level.mayInteract(p,base) || !level.mayInteract(p,base.above()))) return false;
        level.removeBlock(head,false);
        placeAt(level,state,base,UPDATE_ALL);
        SkillEffectEntity.at(level,SkillEffectEntity.Art.REAP,base.above().getCenter(),1.5,0);
        return true;
    }

    @Override public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        if (!level.isClientSide && state.getValue(HALF)==LOWER && !old.is(this)) level.scheduleTick(pos,this,20);
    }
    @Override public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(HALF)!=LOWER || !level.getBlockState(pos.above()).is(this)) return;
        level.scheduleTick(pos,this,20);
        if (level.hasNeighborSignal(pos) || level.hasNeighborSignal(pos.above())) return;
        int budget=8;
        for (var cursor:BlockPos.betweenClosed(pos.offset(-4,-1,-4),pos.offset(4,1,4))) {
            if (!level.hasChunkAt(cursor)) continue;
            BlockState field=level.getBlockState(cursor);
            if (field.hasBlockEntity() || !(field.getBlock() instanceof CropBlock
                    || field.getBlock() instanceof SweetBerryBushBlock || field.is(Blocks.NETHER_WART))) continue;
            if (reap(level,pos,cursor.immutable(),field) && --budget==0) break;
        }
    }

    private static boolean reap(ServerLevel level, BlockPos home, BlockPos at, BlockState state) {
        BlockState next;
        if (state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state) && !state.hasProperty(HALF)) {
            next=crop.getStateForAge(0);
        } else if (state.is(Blocks.NETHER_WART) && state.getValue(NetherWartBlock.AGE)==3) {
            next=state.setValue(NetherWartBlock.AGE,0);
        } else if (state.getBlock() instanceof SweetBerryBushBlock && state.getValue(SweetBerryBushBlock.AGE)==3) {
            next=state.setValue(SweetBerryBushBlock.AGE,1);
        } else return false;
        var farmer=FakePlayerFactory.getMinecraft(level);
        if (!level.mayInteract(farmer,at) || MinecraftForge.EVENT_BUS.post(new BlockEvent.BreakEvent(level,at,state,farmer))) return false;

        List<ItemStack> drops;
        if (state.is(Hunt.BUSH.get())) {
            drops=List.of(new ItemStack(Hunt.FRUIT.get(),2+level.random.nextInt(2)));
        } else {
            drops=Block.getDrops(state,level,at,null,farmer,ItemStack.EMPTY);
            if (!(state.getBlock() instanceof SweetBerryBushBlock)) {
                var seed=state.getBlock().getCloneItemStack(level,at,state);
                var plant=drops.stream().filter(s -> s.is(seed.getItem()) && !s.isEmpty()).findFirst();
                if (plant.isEmpty()) return false;
                plant.get().shrink(1);
            }
        }
        if (level.getBlockState(at)!=state || !level.setBlockAndUpdate(at,next)) return false;
        for (var stack:drops) deliver(level,home,stack);
        SkillEffectEntity.at(level,SkillEffectEntity.Art.REAP,at.getCenter(),.6,0);
        return true;
    }

    private static void deliver(ServerLevel level, BlockPos pos, ItemStack stack) {
        for (Direction d : Direction.values()) {
            if (stack.isEmpty()) return;
            if (!level.hasChunkAt(pos.relative(d))) continue;
            var target=level.getBlockEntity(pos.relative(d));
            if (target==null) continue;
            var inventory=target.getCapability(ForgeCapabilities.ITEM_HANDLER,d.getOpposite()).resolve();
            if (inventory.isPresent()) stack=ItemHandlerHelper.insertItemStacked(inventory.get(),stack,false);
        }
        if (!stack.isEmpty()) popResource(level,pos,stack);
    }
}
