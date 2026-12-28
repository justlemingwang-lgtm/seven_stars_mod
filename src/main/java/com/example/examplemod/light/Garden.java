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

import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.state.properties.*;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.levelgen.feature.*;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraftforge.common.ToolActions;

final class Garden extends Feature<NoneFeatureConfiguration> {
    Garden(){super(NoneFeatureConfiguration.CODEC);}
    static void autoHarvest(){
        DispenserBlock.registerBehavior(Items.SHEARS,new net.minecraft.core.dispenser.ShearsDispenseItemBehavior(){
            protected ItemStack execute(net.minecraft.core.BlockSource src,ItemStack stack){
                var target=src.getPos().relative(src.getBlockState().getValue(DispenserBlock.FACING));
                if(!Fruit.harvest(src.getLevel(),target))return super.execute(src,stack);
                setSuccess(true);
                if(stack.hurt(1,src.getLevel().random,null))stack.setCount(0);
                return stack;
            }
        });
    }
    static void woodwork(){
        block("holy_fence",()->new FenceBlock(Properties.copy(Blocks.CRIMSON_FENCE)));
        block("holy_fence_gate",()->new FenceGateBlock(Properties.copy(Blocks.CRIMSON_FENCE_GATE),WoodType.CRIMSON));
        block("holy_door",()->new DoorBlock(Properties.copy(Blocks.CRIMSON_DOOR),BlockSetType.CRIMSON){});
        block("holy_trapdoor",()->new TrapDoorBlock(Properties.copy(Blocks.CRIMSON_TRAPDOOR),BlockSetType.CRIMSON){});
        block("holy_button",()->new ButtonBlock(Properties.copy(Blocks.CRIMSON_BUTTON),BlockSetType.CRIMSON,30,true){});
        block("holy_pressure_plate",()->new PressurePlateBlock(PressurePlateBlock.Sensitivity.EVERYTHING,Properties.copy(Blocks.CRIMSON_PRESSURE_PLATE),BlockSetType.CRIMSON){});
        block("holy_wood",()->new RotatedPillarBlock(Properties.copy(Blocks.CRIMSON_HYPHAE)));
        block("stripped_holy_wood",()->new RotatedPillarBlock(Properties.copy(Blocks.STRIPPED_CRIMSON_HYPHAE)));
    }
    static final class Trunk extends RotatedPillarBlock{
        final boolean stripped;
        Trunk(boolean stripped){super(Properties.copy(Blocks.CRIMSON_STEM));this.stripped=stripped;}
        public BlockState getToolModifiedState(BlockState state,net.minecraft.world.item.context.UseOnContext c,
                net.minecraftforge.common.ToolAction action,boolean simulate){
            if(!stripped && action==ToolActions.AXE_STRIP)return STRIPPED.get().defaultBlockState().setValue(AXIS,state.getValue(AXIS));
            return super.getToolModifiedState(state,c,action,simulate);
        }
    }
    static final class Prism extends Block{
        Prism(){super(Properties.copy(Blocks.BUDDING_AMETHYST).randomTicks().lightLevel(s->7));}
        public void randomTick(BlockState s,ServerLevel l,BlockPos p,RandomSource r){
            boolean fast=false;
            for(var d:Direction.values())if(l.getBlockState(p.relative(d)).is(Blocks.GLOWSTONE))fast=true;
            if(!fast && r.nextInt(4)!=0)return;
            Direction d=Direction.getRandom(r);
            var q=p.relative(d);
            var b=l.getBlockState(q);
            if(!b.isAir() && (!b.hasProperty(AmethystClusterBlock.FACING)||b.getValue(AmethystClusterBlock.FACING)!=d))return;
            var next=b.isAir()?SMALL:b.is(SMALL.get())?MEDIUM:b.is(MEDIUM.get())?LARGE:b.is(LARGE.get())?CLUSTER:null;
            if(next!=null)l.setBlockAndUpdate(q,next.get().defaultBlockState().setValue(AmethystClusterBlock.FACING,d)
                    .setValue(AmethystClusterBlock.WATERLOGGED,!b.getFluidState().isEmpty()));
        }
    }
    static final class Window extends StainedGlassBlock{
        Window(DyeColor c){super(c,Properties.copy(Blocks.YELLOW_STAINED_GLASS));}
        static void pulse(ServerLevel level,BlockPos p){
            var block=level.getBlockState(p).getBlock();
            if(block instanceof Window){level.scheduleTick(p,block,20);level.updateNeighborsAt(p,block);}
        }
        public boolean isSignalSource(BlockState s){return true;}
        public int getSignal(BlockState s,BlockGetter l,BlockPos p,Direction d){
            return l instanceof ServerLevel level && level.getBlockTicks().hasScheduledTick(p,this)?15:0;
        }
        public void tick(BlockState s,ServerLevel l,BlockPos p,RandomSource r){l.updateNeighborsAt(p,this);}
    }
    static class Bloom extends BushBlock implements BonemealableBlock{
        Bloom(){this(Properties.copy(Blocks.DANDELION).lightLevel(s->12));}
        Bloom(Properties p){super(p);}
        protected boolean mayPlaceOn(BlockState s,BlockGetter l,BlockPos p){
            return s.is(ROCK.get())||s.is(BlockTags.NYLIUM)||super.mayPlaceOn(s,l,p);
        }
        public boolean isValidBonemealTarget(LevelReader l,BlockPos p,BlockState s,boolean c){return true;}
        public boolean isBonemealSuccess(Level l,RandomSource r,BlockPos p,BlockState s){return true;}
        public void performBonemeal(ServerLevel l,RandomSource r,BlockPos p,BlockState s){
            for(int i=0;i<12;i++){
                var q=p.offset(r.nextInt(5)-2,0,r.nextInt(5)-2);
                if(l.isEmptyBlock(q)&&s.canSurvive(l,q))l.setBlockAndUpdate(q,s);
            }
        }
    }
    static final class Seed extends Bloom{
        Seed(){super(Properties.copy(Blocks.OAK_SAPLING).randomTicks());}
        public void randomTick(BlockState s,ServerLevel l,BlockPos p,RandomSource r){
            if(r.nextInt(7)==0)performBonemeal(l,r,p,s);
        }
        public void performBonemeal(ServerLevel l,RandomSource r,BlockPos p,BlockState s){
            for(int x=-1;x<=0;x++)for(int z=-1;z<=0;z++){
                var q=p.offset(x,0,z);
                if(l.getBlockState(q).is(this)&&l.getBlockState(q.east()).is(this)&&l.getBlockState(q.south()).is(this)
                        &&l.getBlockState(q.south().east()).is(this)){tree(l,q,r,true);return;}
            }
            tree(l,p,r,false);
        }
    }
    static final class Fruit extends BushBlock{
        static final IntegerProperty AGE=BlockStateProperties.AGE_3;
        Fruit(){
            super(Properties.copy(Blocks.CAVE_VINES).randomTicks().lightLevel(s->6+s.getValue(AGE)*8/3));
            registerDefaultState(defaultBlockState().setValue(AGE,0));
        }
        protected void createBlockStateDefinition(net.minecraft.world.level.block.state.StateDefinition.Builder<Block,BlockState> b){b.add(AGE);}
        public boolean canSurvive(BlockState s,LevelReader l,BlockPos p){return l.getBlockState(p.above()).is(BlockTags.LEAVES);}
        public boolean hasAnalogOutputSignal(BlockState s){return true;}
        public int getAnalogOutputSignal(BlockState s,Level l,BlockPos p){return s.getValue(AGE)*5;}
        public void randomTick(BlockState s,ServerLevel l,BlockPos p,RandomSource r){
            if(s.getValue(AGE)<3)l.setBlockAndUpdate(p,s.cycle(AGE));
        }
        static boolean harvest(Level l,BlockPos p){
            var s=l.getBlockState(p);
            if(!s.is(FRUIT.get())||s.getValue(AGE)!=3)return false;
            if(!l.isClientSide){
                popResource(l,p,new ItemStack(FRUIT.get(),2));
                l.setBlockAndUpdate(p,s.setValue(AGE,0));
            }
            return true;
        }
        public InteractionResult use(BlockState s,Level l,BlockPos p,Player player,InteractionHand hand,BlockHitResult hit){
            return harvest(l,p)?InteractionResult.sidedSuccess(l.isClientSide):InteractionResult.PASS;
        }
    }
    static void put(WorldGenLevel l,BlockPos p,Block b){l.setBlock(p,b.defaultBlockState(),2);}
    static boolean tree(WorldGenLevel l,BlockPos p,RandomSource r,boolean giant){
        int h=giant?16+r.nextInt(9):7+r.nextInt(5),w=giant?6:3;
        if(p.getY()+h+2>=l.getMaxBuildHeight())return false;
        for(int y=0;y<=h+1;y++){
            int a=y>=h-3?w:giant?2:0;
            for(var q:BlockPos.betweenClosed(p.offset(-a,y,-a),p.offset(a,y,a))){
                var s=l.getBlockState(q);
                if(!s.isAir()&&!s.is(BlockTags.LEAVES)&&!(y==0&&s.is(SAPLING.get())))return false;
            }
        }
        for(int y=0;y<h;y++){
            if(!giant)put(l,p.above(y),LOG.get());
            else{
                for(int i=-2;i<=2;i++)for(int k=-2;k<=2;k++)
                    if(Math.max(Math.abs(i),Math.abs(k))==2&&Math.abs(i*k)!=4)put(l,p.offset(i,y,k),LOG.get());
                int[][] path={{-1,-1},{0,-1},{1,-1},{1,0},{1,1},{0,1},{-1,1},{-1,0}};
                put(l,p.offset(path[y%8][0],y,path[y%8][1]),LOG.get());
            }
        }
        if(giant)for(int i=0;i<2;i++)for(int k=0;k<2;k++)put(l,p.offset(i,0,k),Blocks.AIR);
        for(int x=-w;x<=w;x++)for(int z=-w;z<=w;z++){
            double dist=Math.sqrt(x*x+z*z);
            if(dist>w+.4)continue;
            int floor=h-2+(int)(dist/w*1.5);
            for(int y=floor;y<=h+1-(int)(dist/w*2);y++){
                var q=p.offset(x,y,z);
                if(l.isEmptyBlock(q))l.setBlock(q,LEAVES.get().defaultBlockState()
                        .setValue(LeavesBlock.DISTANCE,Math.min(6,1+Math.abs(x)+Math.abs(z))),2);
            }
            var q=p.offset(x,floor-1,z);
            if(r.nextInt(4)==0&&l.isEmptyBlock(q)&&l.getBlockState(q.above()).is(LEAVES.get()))
                l.setBlock(q,FRUIT.get().defaultBlockState().setValue(Fruit.AGE,3),2);
        }
        return true;
    }
    // A naturally open shelf may hold one small, salvageable wayside ruin.
    private static void ruin(WorldGenLevel l,BlockPos column,RandomSource r){
        for(int y=96;y>32;y--){
            var o=column.atY(y);
            if(!l.getBlockState(o.below()).is(ROCK.get())||!l.isEmptyBlock(o))continue;
            boolean open=true;
            for(var q:BlockPos.betweenClosed(o.offset(-3,0,-3),o.offset(3,4,3)))
                if(!l.isEmptyBlock(q)&&!l.getBlockState(q).is(Radiance.FLOWER.get())){open=false;break;}
            if(!open)continue;
            int style=r.nextInt(4);
            for(int x=-3;x<=3;x++)for(int z=-3;z<=3;z++){
                var q=o.offset(x,0,z);
                put(l,q.below(),Math.abs(x)==3||Math.abs(z)==3?BRICKS.get():PLANKS.get());
                if(Math.abs(x*z)==9){
                    int top=r.nextInt(3)+2;
                    for(int k=0;k<top;k++)put(l,q.above(k),PILLAR.get());
                    put(l,q.above(top),Blocks.GLOWSTONE);
                }
            }
            var chest=o.offset(-2,0,2);
            put(l,chest,Blocks.CHEST);
            net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity.setLootTable(l,r,chest,
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("sevenstars","chests/cathedral_"+(style==2?2:0)));
            put(l,o.offset(2,0,-2),Blocks.BELL);
            if(style==0){
                for(int x=-2;x<=2;x++){
                    put(l,o.offset(x,3,0),LOG.get());put(l,o.offset(x,2,0),LEAVES.get());
                    l.setBlock(o.offset(x,1,0),FRUIT.get().defaultBlockState().setValue(Fruit.AGE,r.nextInt(4)),2);
                }
                put(l,o.below(),Blocks.HOPPER);put(l,o.below(2),Blocks.BARREL);
                l.setBlock(o.offset(0,1,1),Blocks.DISPENSER.defaultBlockState().setValue(DispenserBlock.FACING,Direction.NORTH),2);
                put(l,o.south(),BRICKS.get());
                if(l.getBlockEntity(o.offset(0,1,1)) instanceof net.minecraft.world.level.block.entity.DispenserBlockEntity dispenser)
                    dispenser.setItem(0,new ItemStack(Items.SHEARS));
                put(l,o.north(),BRICKS.get());
                l.setBlock(o.offset(0,1,-1),Blocks.COMPARATOR.defaultBlockState().setValue(ComparatorBlock.FACING,Direction.SOUTH),2);
            }else if(style==1){
                for(int x=-3;x<=3;x++)l.setBlock(o.offset(x,0,0),Blocks.RAIL.defaultBlockState()
                    .setValue(RailBlock.SHAPE,RailShape.EAST_WEST),2);
                var car=new net.minecraft.world.entity.vehicle.MinecartChest(l.getLevel(),o.getX()+.5,o.getY()+.2,o.getZ()+.5);
                car.setItem(0,new ItemStack(SHARD.get(),4));car.setItem(1,new ItemStack(Items.RAIL,12));
                car.setItem(2,new ItemStack(Items.GLOWSTONE,8));l.addFreshEntity(car);
            }else if(style==2){
                for(int x=-2;x<=2;x++){
                    if(x!=-2)put(l,o.offset(x,0,2),Blocks.BOOKSHELF);
                    put(l,o.offset(x,1,2),WINDOWS.get(x%2==0?DyeColor.YELLOW:DyeColor.CYAN).get());
                }
                put(l,o.offset(0,1,3),Blocks.REDSTONE_LAMP);
            }else{
                for(int x=-2;x<=2;x++)put(l,o.offset(x,0,-1),Blocks.GILDED_BLACKSTONE);
                put(l,o,Blocks.SOUL_CAMPFIRE);put(l,o.east(),Blocks.GOLD_BLOCK);
            }
            return;
        }
    }
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> c){
        var l=c.level();var r=c.random();
        for(int x=0;x<16;x++)for(int z=0;z<16;z++){
            var col=c.origin().offset(x,0,z);
            for(int y=118;y>=30;y--){
                var p=col.atY(y);
                if(!l.getBlockState(p).is(Blocks.NETHERRACK))continue;
                boolean up=l.isEmptyBlock(p.above()),down=l.isEmptyBlock(p.below());
                if(!up&&!down&&(!l.isEmptyBlock(p.east())&&!l.isEmptyBlock(p.west())&&!l.isEmptyBlock(p.north())&&!l.isEmptyBlock(p.south())))continue;
                if(!l.getBiome(p).is(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("sevenstars","land_of_radiance")))continue;
                if(r.nextInt(5)!=0)put(l,p,ROCK.get());
                if(down&&r.nextInt(23)==0){
                    int len=1+r.nextInt(6);
                    for(int k=1;k<=len&&l.isEmptyBlock(p.below(k));k++){
                        var q=p.below(k);
                        put(l,q,Blocks.GLOWSTONE);
                        if(k<=len/2)for(Direction d:Direction.Plane.HORIZONTAL)if(l.isEmptyBlock(q.relative(d)))put(l,q.relative(d),Blocks.GLOWSTONE);
                        if(k==len&&r.nextInt(5)==0&&l.isEmptyBlock(q.below())&&l.isEmptyBlock(q.below(2))){
                            put(l,q.below(),BUDDING.get());
                            l.setBlock(q.below(2),CLUSTER.get().defaultBlockState().setValue(AmethystClusterBlock.FACING,Direction.DOWN),2);
                        }
                    }
                }else if(up&&l.getBlockState(p).is(ROCK.get())){
                    if(r.nextInt(39)==0)tree(l,p.above(),r,false);
                    else if(r.nextInt(13)==0)put(l,p.above(),Radiance.FLOWER.get());
                }
            }
        }
        if(r.nextInt(9)==0)ruin(l,c.origin().offset(8,0,8),r);
        return true;
    }
}
