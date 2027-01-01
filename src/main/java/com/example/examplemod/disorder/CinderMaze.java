package com.example.examplemod.disorder;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.*;
import net.minecraft.sounds.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.*;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.*;
import net.minecraft.world.phys.shapes.*;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.*;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.*;
import static com.example.examplemod.disorder.FireGrid.*;

@Mod.EventBusSubscriber(modid="sevenstars")
public final class CinderMaze {
    private static final DeferredRegister<BlockEntityType<?>> TILES=DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES,"sevenstars");
    public static RegistryObject<Block> HEADSTONE,SIGIL,WALL,FLOOR,SHIFT,ASCENT,RETURN,TRIAL,TRIM;
    private static RegistryObject<BlockEntityType<Heart>> heart;
    static final int RISE=36;
    static final int SLEEP=1200;
    private static final String ANCHOR="SevenStarsMazeAnchor";
    static void register(IEventBus bus,DeferredRegister<Block> blocks,DeferredRegister<Item> items){
        HEADSTONE=blocks.register("old_headstone",Stone::new);
        items.register("old_headstone",()->new BlockItem(HEADSTONE.get(),new Item.Properties()));
        SIGIL=blocks.register("witchfire_sigil",Altar::new);
        WALL=blocks.register("mirage_wall",Curtain::new);
        FLOOR=blocks.register("mirage_floor",Flame::new);
        SHIFT=blocks.register("mirage_shift",Flame::new);
        ASCENT=blocks.register("mirage_ascent",Flame::new);
        RETURN=blocks.register("mirage_return",Flame::new);
        TRIAL=blocks.register("phantom_trial",Flame::new);
        TRIM=blocks.register("mirage_trim",Flame::new);
        heart=TILES.register("witchfire_heart",()->BlockEntityType.Builder.of(Heart::new,SIGIL.get()).build(null));
        TILES.register(bus);
    }
    private static class Stone extends HorizontalDirectionalBlock {
        Stone(){super(Properties.copy(Blocks.STONE_BRICKS).noOcclusion());registerDefaultState(defaultBlockState().setValue(FACING,Direction.SOUTH));}
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(FACING);}
        @Override public BlockState getStateForPlacement(BlockPlaceContext c){return defaultBlockState().setValue(FACING,c.getHorizontalDirection().getOpposite());}
        @Override public VoxelShape getShape(BlockState s,BlockGetter w,BlockPos p,CollisionContext c){
            return Shapes.or(box(1,0,2,15,3,14),s.getValue(FACING).getAxis()==Direction.Axis.Z?box(3,3,5,13,16,11):box(5,3,3,11,16,13));
        }
    }
    private static class Altar extends BaseEntityBlock {
        Altar(){super(Properties.copy(Blocks.BEDROCK).lightLevel(s->12).noLootTable());}
        @Override public RenderShape getRenderShape(BlockState s){return RenderShape.MODEL;}
        @Override public BlockEntity newBlockEntity(BlockPos p,BlockState s){return new Heart(p,s);}
        @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level w,BlockState state,BlockEntityType<T> type){
            return w.isClientSide?null:createTickerHelper(type,heart.get(),Heart::tick);
        }
        @Override public InteractionResult use(BlockState state,Level w,BlockPos p,Player user,InteractionHand hand,BlockHitResult hit){
            if(w.getBlockEntity(p) instanceof Heart h && h.active && user instanceof ServerPlayer sp)h.enter(sp);
            return InteractionResult.SUCCESS;
        }
    }
    private static class Flame extends Block {
        Flame(){super(Properties.of().strength(-1,3600000).noLootTable().noOcclusion().lightLevel(s->13)
                .pushReaction(PushReaction.BLOCK).isValidSpawn((s,w,p,t)->false).isSuffocating((s,w,p)->false));}
        @Override public boolean skipRendering(BlockState a,BlockState b,Direction dir){return b.is(this);}
        @Override public void stepOn(Level w,BlockPos p,BlockState state,Entity entity){
            if(entity instanceof ServerPlayer player&&(this==SHIFT.get()||this==ASCENT.get()||this==TRIAL.get())){
                var h=at(player);
                if(h!=null)h.step(player,p,this);
            }
        }
        @Override public InteractionResult use(BlockState s,Level w,BlockPos p,Player player,InteractionHand hand,BlockHitResult hit){
            if(this!=RETURN.get()&&this!=TRIAL.get())return InteractionResult.PASS;
            if(player instanceof ServerPlayer sp){
                var h=at(sp);
                if(h!=null){
                    if(this==TRIAL.get())h.trial.start(sp);
                    else h.leave(sp);
                }
            }
            return InteractionResult.SUCCESS;
        }
    }
    private static final class Curtain extends Flame {
        static final net.minecraft.world.level.block.state.properties.IntegerProperty BAND=
                net.minecraft.world.level.block.state.properties.IntegerProperty.create("band",0,11);
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block,BlockState> b){b.add(BAND);}
    }
    public static boolean standing(ServerPlayer p){
        return p.level().dimension()==Disorder.DOMAIN&&p.onGround()&&p.level().getBlockState(p.getOnPos()).is(SIGIL.get());
    }
    public static boolean ignite(ServerPlayer p){
        if(!standing(p))return false;
        var base=p.getOnPos();
        if(!(p.level().getBlockEntity(base) instanceof Heart h))return false;
        if(!h.active&&!h.open()){
            p.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.sevenstars.maze_obstructed"),true);
        }else h.enter(p);
        return true;
    }
    private static Heart at(ServerPlayer sp){
        if(sp.level().dimension()!=Disorder.DOMAIN||!(sp.serverLevel().getChunkSource().getGenerator() instanceof IslandGenerator gen))return null;
        var island=gen.map().region(sp.getBlockX(),sp.getBlockZ()).islands().get(0);
        var site=WildSite.survey(island);
        if(site.isEmpty()||!site.get().origin().closerThan(sp.blockPosition(),70))return null;
        return sp.level().getBlockEntity(site.get().origin()) instanceof Heart h&&h.active?h:null;
    }
    @SubscribeEvent public static void login(PlayerEvent.PlayerLoggedInEvent event){
        if(event.getEntity() instanceof ServerPlayer p&&p.getPersistentData().contains(ANCHOR)){
            var b=BlockPos.of(p.getPersistentData().getLong(ANCHOR));
            if(p.level().dimension()==Disorder.DOMAIN&&p.blockPosition().closerThan(b.above(RISE+8),36)
                    &&p.level().getBlockEntity(b) instanceof Heart h&&!h.active)h.leave(p);
        }
    }
    static final class Heart extends BlockEntity {
        final FlameTrial trial=new FlameTrial(this);
        private static final TicketType<BlockPos> ACTIVE=TicketType.create("sevenstars:mirage",Vec3i::compareTo,140);
        // The 45-wide roof can extend two chunks either side of the sigil. Entity ticking
        // needs a level-31 ticket even at the outer pillars.
        private static final int TICKET_RADIUS=2+(HALF+15)/16;
        private boolean active;
        private long lastSeen,lastChange;
        private int phases;
        Heart(BlockPos p,BlockState s){super(heart.get(),p,s);}
        @Override protected void saveAdditional(CompoundTag t){
            super.saveAdditional(t);t.putBoolean("On",active);t.putLong("Seen",lastSeen);t.putInt("Phase",phases);
            trial.save(t);
        }
        @Override public void load(CompoundTag t){
            super.load(t);active=t.getBoolean("On");lastSeen=t.getLong("Seen");phases=t.getInt("Phase");
            trial.load(t);
        }
        @Override public void setRemoved(){trial.closeBar();super.setRemoved();}
        @Override public void onChunkUnloaded(){trial.closeBar();super.onChunkUnloaded();}
        boolean active(){return active;}
        private BlockPos base(){return worldPosition.offset(-HALF,RISE,-HALF);}
        private long salt(){return ((ServerLevel)level).getSeed()^worldPosition.asLong();}
        private AABB bounds(){return new AABB(base(),base().offset(WIDTH+1,HEIGHT+19,WIDTH+1)).inflate(1,2,1);}
        private void sound(BlockPos at,SoundEvent sound){
            level.playSound(null,at,sound,SoundSource.BLOCKS,1.8f,.85f);
        }
        private void teleport(ServerPlayer p,BlockPos floor){
            p.stopRiding();p.setDeltaMovement(Vec3.ZERO);p.fallDistance=0;
            p.teleportTo(floor.getX()+.5,floor.getY()+1.02,floor.getZ()+.5);
            sound(floor,SoundEvents.CHORUS_FRUIT_TELEPORT);
        }
        void enter(ServerPlayer p){
            lastSeen=level.getGameTime();setChanged();
            p.getPersistentData().putLong(ANCHOR,worldPosition.asLong());
            teleport(p,worldPosition.above(RISE));
        }
        void leave(ServerPlayer p){
            p.getPersistentData().remove(ANCHOR);
            teleport(p,worldPosition);
        }
        private void place(BlockPos pos,Block block){
            level.setBlock(pos,block.defaultBlockState(),SitePlan.BUILD_FLAGS|Block.UPDATE_SUPPRESS_DROPS);
        }
        private void panel(BlockPos foot,boolean closed){
            int row=(foot.getY()-base().getY())/STEP;
            for(int i=1;i<STEP;i++){
                if(closed)level.setBlock(foot.above(i),WALL.get().defaultBlockState()
                        .setValue(Curtain.BAND,4*row+i-1),SitePlan.BUILD_FLAGS);
                else if(level.getBlockState(foot.above(i)).is(WALL.get()))place(foot.above(i),Blocks.AIR);
            }
        }
        private void keepLoaded(){
            ((ServerLevel)level).getChunkSource().addRegionTicket(ACTIVE,new ChunkPos(worldPosition),TICKET_RADIUS,worldPosition);
        }
        boolean open(){
            if(active)return true;
            if(base().getY()+HEIGHT+6>=level.getMaxBuildHeight())return false;
            if(!level.getEntitiesOfClass(LivingEntity.class,bounds(),e->!e.isSpectator()).isEmpty())return false;
            // Preflight every position before making any changes. Do not replace player builds.
            for(var p:BlockPos.betweenClosed(base(),base().offset(WIDTH,HEIGHT+5,WIDTH)))
                if(!level.isEmptyBlock(p)&&!(level.getBlockState(p).getBlock() instanceof Flame))return false;
            phases=0;
            for(int k=0;k<LAYERS;k++){
                var grid=new FireGrid(salt(),k,0);
                for(int x=0;x<=WIDTH;x++)for(int z=0;z<=WIDTH;z++){
                    var pos=base().offset(x,STEP*k,z);
                    place(pos,exit(k,x,z)?ASCENT.get():entry(k,x,z)?RETURN.get():shift(x,z)?SHIFT.get():FLOOR.get());
                    if(grid.wall(x,z))panel(pos,true);
                }
            }
            for(int x=0;x<=WIDTH;x++)for(int z=0;z<=WIDTH;z++){
                var p=base().offset(x,HEIGHT,z);
                int r=Math.max(Math.abs(x-HALF),Math.abs(z-HALF));
                int dx=Math.abs(x-HALF),dz=Math.abs(z-HALF);
                boolean ring=Math.round(Math.hypot(dx,dz))==9||dx+dz==14||dx==dz&&r>9&&r<18;
                place(p,r<=1?TRIAL.get():exit(2,x,z)?RETURN.get():ring?TRIM.get():FLOOR.get());
                if(r==HALF)place(p.above(),WALL.get());
            }
            restorePillars();
            active=true;lastSeen=level.getGameTime();keepLoaded();setChanged();sound(worldPosition,SoundEvents.END_PORTAL_SPAWN);
            return true;
        }
        // Rebuild only the missing trial columns on a retry, never the rest of the roof.
        void restorePillars(){
            var roof=worldPosition.above(RISE+HEIGHT);
            for(int r:new int[]{5,13})for(int x:new int[]{-r,r})for(int z:new int[]{-r,r}){
                for(int i=0;i<4;i++){
                    var p=roof.offset(x,i+1,z);
                    if(level.isEmptyBlock(p))level.setBlock(p,WALL.get().defaultBlockState()
                            .setValue(Curtain.BAND,(r==5?8:4)+i),SitePlan.BUILD_FLAGS);
                }
            }
        }
        void step(ServerPlayer p,BlockPos pos,Block tile){
            var q=pos.subtract(base());
            int k=q.getY()/STEP;
            if(!active||k<0||k>LAYERS||q.getY()!=k*STEP||!bounds().contains(p.position()))return;
            if(tile==TRIAL.get()){
                trial.start(p);
                return;
            }
            if(k==LAYERS)return;
            if(tile==ASCENT.get()){teleport(p,pos.above(STEP));return;}
            if(tile==SHIFT.get()&&level.getGameTime()-lastChange>=40)swap(k,pos);
        }
        void swap(int k,BlockPos pos){
            int phase=(phases>>k)&1;
            var before=new FireGrid(salt(),k,phase);var after=new FireGrid(salt(),k,phase^1);
            var people=level.getEntitiesOfClass(LivingEntity.class,bounds(),e->!e.isSpectator());
            var diff=new ArrayList<BlockPos>();
            for(int x=1;x<WIDTH;x++)for(int z=1;z<WIDTH;z++){
                if(before.wall(x,z)==after.wall(x,z))continue;
                var p=base().offset(x,k*STEP,z);
                if(after.wall(x,z)){
                    var panel=new AABB(p.above(),p.offset(1,STEP,1));
                    for(var e:people)if(e.getBoundingBox().intersects(panel))return;
                    for(int y=1;y<STEP;y++)if(!level.isEmptyBlock(p.above(y)))return;
                }
                diff.add(p);
            }
            for(var p:diff)panel(p,level.isEmptyBlock(p.above()));
            phases^=1<<k;lastChange=level.getGameTime();setChanged();
            sound(pos,SoundEvents.RESPAWN_ANCHOR_CHARGE);
        }
        void hide(){
            trial.reset();
            for(var p:BlockPos.betweenClosed(base(),base().offset(WIDTH,HEIGHT+5,WIDTH)))
                if(level.getBlockState(p).getBlock() instanceof Flame)place(p.immutable(),Blocks.AIR);
            ((ServerLevel)level).getChunkSource().removeRegionTicket(ACTIVE,new ChunkPos(worldPosition),TICKET_RADIUS,worldPosition);
            active=false;setChanged();
        }
        static void tick(Level w,BlockPos pos,BlockState s,Heart h){
            if(!h.active)return;
            if(h.trial.running())h.trial.tick();
            if(w.getGameTime()%20!=0)return;
            if(w.getGameTime()%100==0)h.keepLoaded();
            if(!w.getEntitiesOfClass(Player.class,h.bounds(),Player::isAlive).isEmpty()){
                h.lastSeen=w.getGameTime();h.setChanged();
            }else if(w.getGameTime()-h.lastSeen>=SLEEP)h.hide();
        }
    }
}
