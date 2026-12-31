package com.example.examplemod.disorder;

import com.example.examplemod.light.Radiance;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import static com.example.examplemod.disorder.Disorder.*;

/** Shares the vanilla plane, orientation, ambient sound and particles, never the Nether destination. */
public final class DomainPortal extends NetherPortalBlock {
    DomainPortal() { super(Properties.copy(Blocks.NETHER_PORTAL).noLootTable()); }
    @Override public boolean isRandomlyTicking(BlockState state) { return false; }

    private static boolean brick(BlockGetter level,BlockPos pos) {
        return level.getBlockState(pos).is(Radiance.BRICKS.get());
    }
    private static boolean opening(BlockGetter level,BlockPos pos,Axis axis,boolean lit) {
        BlockState state=level.getBlockState(pos);
        return lit ? state.is(PORTAL.get()) && state.getValue(AXIS)==axis : state.isAir() || state.is(Blocks.FIRE);
    }

    public record Frame(BlockPos base, Direction along, int width, int height) {
        public static Frame find(BlockGetter level,BlockPos pos,Axis axis,boolean lit) {
            Direction dir=axis==Axis.X?Direction.EAST:Direction.SOUTH;
            if (!opening(level,pos,axis,lit)) return null;
            for (int n=0;n<21 && opening(level,pos.below(),axis,lit);n++) pos=pos.below();
            for (int n=0;n<21 && opening(level,pos.relative(dir,-1),axis,lit);n++) pos=pos.relative(dir,-1);
            int w=0;
            while (w<21 && opening(level,pos.relative(dir,w),axis,lit)) {
                if (!brick(level,pos.relative(dir,w).below())) return null;
                w++;
            }
            if (w<2) return null;
            for (int h=0;h<=21;h++) {
                BlockPos row=pos.above(h);
                if (brick(level,row)) {
                    if (h<3) return null;
                    for (int i=1;i<w;i++) if (!brick(level,row.relative(dir,i))) return null;
                    return new Frame(pos.immutable(),dir,w,h);
                }
                if (!brick(level,row.relative(dir,-1)) || !brick(level,row.relative(dir,w))) return null;
                for (int i=0;i<w;i++) if (!opening(level,row.relative(dir,i),axis,lit)) return null;
            }
            return null;
        }
        public void light(Level level) {
            BlockState plane=PORTAL.get().defaultBlockState().setValue(AXIS,along.getAxis());
            for (int i=0;i<width;i++) for (int j=0;j<height;j++)
                level.setBlock(base.relative(along,i).above(j),plane,Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
    }

    public static final class Igniter extends Item {
        Igniter() { super(new Item.Properties().durability(64).fireResistant()); }
        @Override public InteractionResult useOn(UseOnContext context) {
            Level level=context.getLevel();
            if (!brick(level,context.getClickedPos())) return InteractionResult.PASS;
            BlockPos pos=context.getClickedPos().relative(context.getClickedFace());
            for (Axis axis : new Axis[]{Axis.X,Axis.Z}) {
                Frame frame=Frame.find(level,pos,axis,false);
                if (frame==null) continue;
                Player player=context.getPlayer();
                if (player!=null) {
                    for (int i=0;i<frame.width;i++) for(int j=0;j<frame.height;j++) {
                        BlockPos target=frame.base.relative(frame.along,i).above(j);
                        if (!level.mayInteract(player,target) || !player.mayUseItemAt(target,context.getClickedFace(),context.getItemInHand()))
                            return InteractionResult.FAIL;
                    }
                }
                if (!level.isClientSide) {
                    frame.light(level);
                    level.playSound(null,pos,SoundEvents.FIRECHARGE_USE,SoundSource.BLOCKS,1,.85f);
                    if (player!=null) context.getItemInHand().hurtAndBreak(1,player,p->p.broadcastBreakEvent(context.getHand()));
                }
                return InteractionResult.sidedSuccess(level.isClientSide);
            }
            return InteractionResult.PASS;
        }
    }

    @Override public BlockState updateShape(BlockState state,Direction dir,BlockState neighbor,
                                             LevelAccessor level,BlockPos pos,BlockPos other) {
        Axis axis=state.getValue(AXIS);
        if (dir.getAxis()!=Axis.Y && dir.getAxis()!=axis) return state;
        if (neighbor.is(this) && neighbor.getValue(AXIS)==axis) return state;
        if (neighbor.is(Radiance.BRICKS.get()) && Frame.find(level,pos,axis,true)!=null) return state;
        return Blocks.AIR.defaultBlockState();
    }

    private static final class Contact { int last, duration; }
    private final Map<Entity,Contact> contacts=new WeakHashMap<>();

    @Override public void entityInside(BlockState state,Level level,BlockPos pos,Entity entity) {
        if (entity.isPassenger() || entity.isVehicle()
                || !entity.canChangeDimensions() || !entity.isAlive()
                || !entity.getBoundingBox().intersects(getShape(state,level,pos,CollisionContext.empty()).bounds().move(pos))) return;
        if (!(level instanceof ServerLevel server)) {
            // The vanilla overlay is client-only. Server travel uses our paired gates.
            if (entity instanceof Player && entity.level()==level) entity.handleInsidePortal(pos);
            return;
        }
        if (entity.isOnPortalCooldown()) {
            entity.setPortalCooldown();
            contacts.remove(entity);
            return;
        }
        Contact contact=contacts.computeIfAbsent(entity,e->new Contact());
        if (contact.last==entity.tickCount && contact.duration>0) return;
        if (contact.last+1!=entity.tickCount) contact.duration=0;
        contact.last=entity.tickCount;
        if (++contact.duration<entity.getPortalWaitTime()) return;
        contacts.remove(entity);
        Frame frame=Frame.find(level,pos,state.getValue(AXIS),true);
        if (frame!=null) GateLinks.travel(server,entity,frame);
    }
}
