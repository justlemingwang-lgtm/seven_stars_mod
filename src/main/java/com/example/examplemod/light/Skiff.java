package com.example.examplemod.light;

import com.example.examplemod.qi.QiManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import static com.example.examplemod.light.Radiance.*;

import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.entity.vehicle.ChestBoat;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.tags.FluidTags;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid="sevenstars")
public class Skiff extends Item {
    final boolean cargo;
    Skiff(boolean cargo){super(new Properties().stacksTo(1).fireResistant());this.cargo=cargo;}
    public InteractionResultHolder<ItemStack> use(Level level,Player p,InteractionHand hand){
        var stack=p.getItemInHand(hand);
        var hit=getPlayerPOVHitResult(level,p,ClipContext.Fluid.ANY);
        if(hit.getType()!=HitResult.Type.BLOCK)return InteractionResultHolder.pass(stack);
        Boat boat=cargo?HOLD.get().create(level):HULL.get().create(level);
        if(boat==null)return InteractionResultHolder.fail(stack);
        boat.setPos(hit.getLocation());
        boat.setYRot(p.getYRot());
        if(!level.noCollision(boat,boat.getBoundingBox().deflate(.05)))return InteractionResultHolder.fail(stack);
        if(!level.isClientSide && level.addFreshEntity(boat) && !p.getAbilities().instabuild)stack.shrink(1);
        return InteractionResultHolder.sidedSuccess(stack,level.isClientSide);
    }
    static Vec3 shore(Boat boat,LivingEntity rider,Vec3 fallback){
        for(BlockPos pos:BlockPos.withinManhattan(boat.blockPosition(),2,1,2)){
            var l=boat.level();
            if(!l.getBlockState(pos.below()).isFaceSturdy(l,pos.below(),Direction.UP)||!l.getFluidState(pos).isEmpty())continue;
            var v=Vec3.atBottomCenterOf(pos);
            if(l.noCollision(rider,rider.getDimensions(Pose.STANDING).makeBoundingBox(v)))return v;
        }
        return fallback;
    }
    @SubscribeEvent public static void ride(LivingAttackEvent e){
        var vehicle=e.getEntity().getVehicle();
        if((vehicle instanceof Hull||vehicle instanceof Cargo) && e.getSource().is(net.minecraft.world.damagesource.DamageTypes.LAVA))
            e.setCanceled(true);
    }
    public static final class Hull extends Boat {
        public Hull(EntityType<? extends Boat> type, Level level){super(type,level);setVariant(Type.BIRCH);}
        public boolean canBoatInFluid(FluidState f){return f.is(FluidTags.LAVA)||super.canBoatInFluid(f);}
        public boolean canBoatInFluid(FluidType f){return f==ForgeMod.LAVA_TYPE.get()||super.canBoatInFluid(f);}
        public boolean shouldUpdateFluidWhileRiding(FluidState f,Entity e){return !f.is(FluidTags.LAVA)&&super.shouldUpdateFluidWhileRiding(f,e);}
        public Item getDropItem(){return BOAT.get();}
        public Vec3 getDismountLocationForPassenger(LivingEntity e){return shore(this,e,super.getDismountLocationForPassenger(e));}
    }
    public static final class Cargo extends ChestBoat {
        public Cargo(EntityType<? extends Boat> type, Level level){super(type,level);setVariant(Type.BIRCH);}
        public boolean canBoatInFluid(FluidState f){return f.is(FluidTags.LAVA)||super.canBoatInFluid(f);}
        public boolean canBoatInFluid(FluidType f){return f==ForgeMod.LAVA_TYPE.get()||super.canBoatInFluid(f);}
        public boolean shouldUpdateFluidWhileRiding(FluidState f,Entity e){return !f.is(FluidTags.LAVA)&&super.shouldUpdateFluidWhileRiding(f,e);}
        public Item getDropItem(){return CARGO.get();}
        public Vec3 getDismountLocationForPassenger(LivingEntity e){return shore(this,e,super.getDismountLocationForPassenger(e));}
    }
}
