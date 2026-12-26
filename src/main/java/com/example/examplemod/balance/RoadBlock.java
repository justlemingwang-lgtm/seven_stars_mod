package com.example.examplemod.balance;

import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.*;
import net.minecraftforge.registries.*;
import java.util.*;

import com.example.examplemod.skill.SkillManager;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.items.ItemHandlerHelper;
import static net.minecraft.world.level.block.state.properties.BlockStateProperties.POWERED;

final class RoadBlock extends HorizontalDirectionalBlock {
    private static final Map<ServerLevel,Map<BlockPos,Vec3>> AIM=new WeakHashMap<>();
    final String id;
    RoadBlock(String id){
        super(Properties.of().mapColor(net.minecraft.world.level.material.MapColor.COLOR_ORANGE).sound(SoundType.COPPER).strength(id.equals("woven_cloud")?.3f:2)
            .randomTicks().lightLevel(s->switch(id){case "stranded_buoy","inlaid_weight"->13;case "woven_cloud","mooring"->7;default->0;}));
        this.id=id;
        registerDefaultState(defaultBlockState().setValue(FACING,Direction.NORTH).setValue(POWERED,false));
    }
    protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(FACING,POWERED);}
    public BlockState getStateForPlacement(BlockPlaceContext c){return defaultBlockState().setValue(FACING,c.getHorizontalDirection().getOpposite());}
    public void onRemove(BlockState state,Level l,BlockPos pos,BlockState next,boolean moving){
        if(!next.is(this)&&id.equals("woven_cloud")&&l instanceof ServerLevel level){
            var store=Cargo.get(level);
            store.data.remove(Shuttle.key(l,pos));store.setDirty();
        }
        if(!next.is(this)&&l instanceof ServerLevel sl&&AIM.containsKey(sl))AIM.get(sl).remove(pos);
        if(!next.is(this)&&state.getValue(POWERED)&&l instanceof ServerLevel server&&(id.equals("stranded_buoy")||id.equals("inlaid_weight")))
            RoadMap.taken(server,pos,id.equals("stranded_buoy"));
        super.onRemove(state,l,pos,next,moving);
    }
    public boolean isSignalSource(BlockState state){return id.equals("copper_winch");}
    public int getSignal(BlockState s,BlockGetter l,BlockPos pos,Direction dir){return isSignalSource(s)&&s.getValue(POWERED)?15:0;}
    public boolean isRandomlyTicking(BlockState s){return "balance_sentry".equals(id)||"diverter".equals(id);}
    public void onPlace(BlockState s,Level l,BlockPos pos,BlockState old,boolean moving){
        if(!old.is(this)&&isRandomlyTicking(s)) l.scheduleTick(pos,this,10);
    }
    public void randomTick(BlockState s,ServerLevel l,BlockPos pos,RandomSource r){
        if(!l.getBlockTicks().hasScheduledTick(pos,this))l.scheduleTick(pos,this,10);
    }
    private static void fire(ServerLevel l,Vec3 start,Vec3 end){
        Vec3 from=start.add(end.subtract(start).normalize().scale(.9));
        var stop=l.clip(new ClipContext(from,end,ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,null)).getLocation();
        Entity first=null;
        double closest=Double.MAX_VALUE;
        for(var entity:l.getEntities((Entity)null,new AABB(from,stop).inflate(.6),e->e.isPickable()&&!e.isSpectator())){
            var hit=entity.getBoundingBox().inflate(.1).clip(from,stop);
            if(hit.isPresent()&&hit.get().distanceToSqr(from)<closest){
                closest=hit.get().distanceToSqr(from);first=entity;
            }
        }
        Road.line(l,from,stop);
        if(first instanceof LivingEntity victim){
            var source=new net.minecraft.world.damagesource.DamageSource(l.registryAccess().registryOrThrow(
                net.minecraft.core.registries.Registries.DAMAGE_TYPE).getHolderOrThrow(net.minecraft.world.damagesource.DamageTypes.ARROW),start);
            if(SkillManager.hurtWithExplicitQi(victim,source,5))SkillManager.drain(null,victim,16,100);
        }
    }
    public void tick(BlockState s,ServerLevel l,BlockPos pos,RandomSource r){
        if(id.equals("diverter")){
            Direction out=s.getValue(FACING);
            if(l.hasNeighborSignal(pos))out=out.getOpposite();
            if(l.hasChunkAt(pos.relative(out))){
                var from=FluidUtil.getFluidHandler(l,pos.above(),Direction.DOWN).resolve();
                var to=FluidUtil.getFluidHandler(l,pos.relative(out),out.getOpposite()).resolve();
                if(from.isPresent() && to.isPresent())FluidUtil.tryFluidTransfer(to.get(),from.get(),250,true);
            }
            l.scheduleTick(pos,this,10);
        }else if(id.equals("balance_sentry")){
            var targets=AIM.computeIfAbsent(l,k->new HashMap<>());
            Vec3 previous=targets.remove(pos);
            boolean armed=s.getValue(POWERED)&&previous!=null;
            boolean live=l.getBlockState(pos.below()).is(Blocks.REDSTONE_BLOCK);
            Vec3 start=Vec3.atCenterOf(pos);
            Player p=l.getNearestPlayer(start.x,start.y,start.z,12,true);
            boolean aim=live&&!armed&&p!=null && l.clip(new ClipContext(start.add(p.getEyePosition().subtract(start).normalize().scale(.9)),
                    p.getEyePosition(),ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,p)).getType()==HitResult.Type.MISS;
            if(armed&&live)fire(l,start,previous);
            if(aim){
                targets.put(pos.immutable(),start.add(p.getEyePosition().subtract(start).normalize().scale(13)));
                Road.line(l,start,p.getEyePosition());
                l.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,start.x,start.y+.65,start.z,16,.25,.3,.25,.02);

            }
            l.setBlock(pos,s.setValue(POWERED,aim&&!armed),2);
            l.scheduleTick(pos,this,armed?60:aim?24:10);
        }
    }
    static void unpack(Player p){
        ItemHandlerHelper.giveItemToPlayer(p,new ItemStack(Road.CORE.get()));
        ItemHandlerHelper.giveItemToPlayer(p,new ItemStack(Road.COPPER.get(),2));
    }
    public InteractionResult use(BlockState s,Level l,BlockPos pos,Player p,InteractionHand hand,BlockHitResult hit){
        if(!id.equals("stranded_buoy")&&!id.equals("copper_winch"))return InteractionResult.PASS;
        if(p instanceof ServerPlayer sp && Road.allowed(sp,sp.serverLevel(),pos)){
            if(id.equals("stranded_buoy")){
                if(l.setBlockAndUpdate(pos,Blocks.CUT_COPPER.defaultBlockState()))unpack(p);
            } else l.setBlockAndUpdate(pos,s.cycle(POWERED));
        }
        return InteractionResult.sidedSuccess(l.isClientSide);
    }
}
