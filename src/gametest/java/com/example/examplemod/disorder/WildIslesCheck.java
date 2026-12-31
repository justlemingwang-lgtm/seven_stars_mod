package com.example.examplemod.disorder;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import static com.example.examplemod.disorder.FireGrid.*;

@GameTestHolder("sevenstars")
@PrefixGameTestTemplate(false)
public final class WildIslesCheck {
    @GameTest(template="spellcheck",batch="wildIsles")
    public static void mazeConnectivity(GameTestHelper t){
        for(int n=0;n<64;n++){
            var map=new Archipelago(n*5237L);
            var waste=map.region(832,832).islands().get(0);
            var tomb=WildSite.survey(waste).orElseThrow();
            t.assertTrue(!new WildSite.Piece(tomb,false).getBoundingBox()
                    .intersects(IslandSite.survey(waste).orElseThrow().bounds()),"overlap");
            t.assertTrue(waste.sample(tomb.origin().getX(),tomb.origin().getZ())!=null,"missing surface");
            for(int k=0;k<LAYERS;k++)for(int phase:new int[]{0,1}){
                FireGrid grid=new FireGrid(n,k,phase);
                boolean[][] visited=new boolean[N][N];
                Queue<Integer> queue=new ArrayDeque<>();
                queue.add(0);visited[0][0]=true;
                int count=0,ends=0,starts=0;
                while(!queue.isEmpty()){
                    int i=queue.remove(),x=i%N,z=i/N;
                    int X=x*4+2,Z=z*4+2;
                    if(exit(k,X,Z))ends++;
                    if(entry(k,X,Z))starts++;
                    count++;
                    for(var dir:Direction.Plane.HORIZONTAL){
                        int a=x+dir.getStepX(),b=z+dir.getStepZ();
                        if(grid.wall(2*(x+a)+2,2*(z+b)+2))continue;
                        t.assertTrue(a>=0&&b>=0&&a<N&&b<N,"opening to void");
                        if(!visited[a][b]){visited[a][b]=true;queue.add(b*N+a);}
                    }
                }
                t.assertTrue(count==N*N&&ends==1&&starts==1,"disconnected or duplicate ascent");
            }
        }
        t.succeed();
    }

    static IslandSite.Site build(ServerLevel w,boolean maze){
        var gen=(IslandGenerator)w.getChunkSource().getGenerator();
        var a=gen.map().region(maze?-832:832,maze?0:832).islands().get(0);
        var s=WildSite.survey(a).orElseThrow();
        var ctx=StructurePieceSerializationContext.fromLevel(w);
        var piece=new WildSite.Piece(new WildSite.Piece(s,maze).createTag(ctx));
        int size=maze?9:18;
        var low=new ChunkPos(s.origin().offset(-size,0,-size));
        var high=new ChunkPos(s.origin().offset(size,0,size));
        for(int x=low.x;x<=high.x;x++)for(int z=low.z;z<=high.z;z++){
            var cp=new ChunkPos(x,z);
            piece.postProcess(w,w.structureManager(),gen,w.random,new BoundingBox(cp.getMinBlockX(),-64,cp.getMinBlockZ(),
                    cp.getMaxBlockX(),319,cp.getMaxBlockZ()),cp,s.origin());
        }
        return s;
    }

    @GameTest(template="spellcheck",batch="wildIsles",timeoutTicks=400)
    public static void stolenGoods(GameTestHelper t){
        var w=t.getLevel().getServer().getLevel(Disorder.DOMAIN);
        var s=build(w,false);var p=s.at(-9,-2,4);
        t.assertTrue(w.getBlockState(s.at(-9,1,3)).is(CinderMaze.HEADSTONE.get()),"lost grave marker");
        var chest=(ChestBlockEntity)w.getBlockEntity(p);
        var robber=IslandLife.ROBBER.get().create(w);robber.moveTo(s.at(-9,1,5),0,0);
        t.assertTrue(!chest.isEmpty()&&robber.buried(p),"missing grave goods");
        chest.clearContent();chest.setItem(0,new ItemStack(Items.EMERALD,7));
        t.assertTrue(robber.loot(p)&&!robber.loot(p)&&chest.isEmpty(),"duplication");
        var data=robber.saveWithoutId(new CompoundTag());
        var after=IslandLife.ROBBER.get().create(w);after.load(data);
        var back=after.saveWithoutId(new CompoundTag()).getList("Excavated",10);
        t.assertTrue(back.size()==1&&ItemStack.of(back.getCompound(0)).getCount()==7,"lost stolen items");
        w.addFreshEntity(after);
        after.hurt(w.damageSources().genericKill(),1000f);
        t.assertTrue(w.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,after.getBoundingBox().inflate(2))
                .stream().anyMatch(item->item.getItem().is(Items.EMERALD)&&item.getItem().getCount()==7),"stolen stack did not drop");
        var floor=s.at(13,-8,-14);
        t.assertTrue(w.isEmptyBlock(floor)&&w.isEmptyBlock(floor.above()),"robber buried");
        for(int i=0;i<=8;i++){
            var p2=s.at(13,-i,-3-i);
            t.assertTrue(w.getBlockState(p2).is(Blocks.COBBLESTONE_STAIRS)&&w.isEmptyBlock(p2.above())&&w.isEmptyBlock(p2.above(2)),"cut blocked "+p2);
        }
        var digger=IslandLife.ROBBER.get().create(w);digger.moveTo(floor,0,0);digger.setPersistenceRequired();
        for(int i=0;i<720;i++){
            digger.tick();
            if(i%20==0&&!digger.saveWithoutId(new CompoundTag()).getList("Excavated",10).isEmpty())break;
        }
        t.assertTrue(!digger.saveWithoutId(new CompoundTag()).getList("Excavated",10).isEmpty(),"robber could not reach grave from den "+digger.position());
        t.succeed();
    }
    @GameTest(template="spellcheck",batch="wildIsles",timeoutTicks=500)
    public static void phantomFloors(GameTestHelper t){
        var w=t.getLevel().getServer().getLevel(Disorder.DOMAIN);
        var s=build(w,true);var a=s.origin().above(CinderMaze.RISE);
        var tile=(CinderMaze.Heart)w.getBlockEntity(s.origin());
        if(tile.active())tile.hide();
        t.assertTrue(w.isEmptyBlock(a),"visible dormant labyrinth");
        w.setBlockAndUpdate(a,Blocks.DIAMOND_BLOCK.defaultBlockState());
        t.assertTrue(!tile.open()&&w.getBlockState(a).is(Blocks.DIAMOND_BLOCK),"overwrote terrain");
        w.removeBlock(a,false);
        t.assertTrue(tile.open(),"ignition");
        var base=a.offset(-HALF,0,-HALF);
        for(int k=0;k<3;k++){
            var pos=base.above(k*STEP);
            int lifts=0;
            for(int x=0;x<=WIDTH;x++)for(int z=0;z<=WIDTH;z++){
                var p=pos.offset(x,0,z);
                if(w.getBlockState(p).is(CinderMaze.ASCENT.get())){
                    lifts++;t.assertTrue(w.getBlockState(p.above(STEP)).is(CinderMaze.RETURN.get()),"unsafe lift");
                }
            }
            t.assertTrue(lifts==1,"multiple exits");
            tile.swap(k,pos.offset(10,0,10));
            var expected=new FireGrid(w.getSeed()^s.origin().asLong(),k,1);
            for(int x=0;x<=WIDTH;x++)for(int z=0;z<=WIDTH;z++)
                t.assertTrue(expected.wall(x,z)==w.getBlockState(pos.offset(x,1,z)).is(CinderMaze.WALL.get()),"wrong phase");
        }
        t.assertTrue(w.getBlockState(a.above(HEIGHT)).is(CinderMaze.TRIAL.get()),"no summit");
        var tag=tile.saveWithoutMetadata();tile.load(tag);
        t.assertTrue(tile.active(),"lost maze on reload");
        tile.hide();t.assertTrue(w.isEmptyBlock(a)&&w.isEmptyBlock(a.above(HEIGHT)),"not hidden");
        t.succeed();
    }
    @GameTest(template="spellcheck",batch="wildIsles")
    public static void airAndWater(GameTestHelper t){
        var w=t.getLevel();
        var whale=IslandLife.WHALE.get().create(w);
        whale.moveTo(t.absolutePos(new BlockPos(4,20,4)),0,0);
        var p=net.minecraftforge.common.util.FakePlayerFactory.getMinecraft(w);
        t.assertTrue(p.startRiding(whale)&&whale.isVehicle(),"cannot board");
        p.stopRiding();
        var fish=IslandLife.FISH.get().create(w);
        t.assertTrue(fish.getBucketItemStack().is(IslandLife.BUCKET.get()),"wrong fish bucket");
        var mage=IslandLife.MAGE.get().create(w);
        t.assertTrue(!mage.isNoGravity()&&mage.getEyeHeight()>1.45f&&!IslandLife.WALKER.get().create(w).isNoGravity(),"grounded caster");
        t.succeed();
    }

    @GameTest(template="spellcheck",batch="wildIsles")
    public static void uprightCaster(GameTestHelper t){
        var world=t.getLevel();
        var base=t.absolutePos(new BlockPos(4,1,4)).atY(86);
        for(var p:BlockPos.betweenClosed(base.offset(-2,-1,-2),base.offset(2,-1,8)))
            world.setBlock(p,Blocks.STONE.defaultBlockState(),2);
        for(var p:BlockPos.betweenClosed(base.offset(-2,0,-2),base.offset(2,3,8)))
            if(!world.isEmptyBlock(p))world.setBlock(p,Blocks.AIR.defaultBlockState(),2);
        var caster=IslandLife.MAGE.get().create(world);
        caster.moveTo(base,0,0);
        var victim=new net.minecraftforge.common.util.FakePlayer(world,new com.mojang.authlib.GameProfile(UUID.randomUUID(),"SkyTest")){
            int hits;
            @Override public boolean hurt(net.minecraft.world.damagesource.DamageSource source,float amount){
                if(source.getEntity()==caster&&amount>0)hits++;
                return amount>0;
            }
        };
        victim.moveTo(base.south(6),180,0);
        world.addNewPlayer(victim);
        world.addFreshEntity(caster);
        caster.setTarget(victim);
        var inverted=com.example.examplemod.registry.ModEffects.INVERTED.get();
        t.runAfterDelay(22,()->{
            try{
                t.assertTrue(caster.onGround()&&!caster.isNoGravity()&&!caster.hasEffect(inverted),"floating or inverted mage");
                t.assertTrue(victim.hits==1&&victim.hasEffect(inverted)&&victim.getEffect(inverted).getDuration()==70,
                        "missing sight inversion, hits="+victim.hits+" target="+(caster.getTarget()==victim)
                        +" los="+caster.hasLineOfSight(victim)+" ticks="+caster.tickCount+" effects="+victim.getActiveEffects());
            }finally{
                caster.discard();
                world.removePlayerImmediately(victim,Entity.RemovalReason.DISCARDED);
            }
            t.succeed();
        });
    }
}
