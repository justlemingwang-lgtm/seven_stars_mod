package com.example.examplemod.disorder;

import net.minecraft.core.*;
import net.minecraft.gametest.framework.*;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.item.*;
import net.minecraftforge.gametest.*;
import java.util.*;

@GameTestHolder("sevenstars")
@PrefixGameTestTemplate(false)
public class ExpeditionCheck {
    @GameTest(template="spellcheck",batch="foundry")
    public static void outdoorHandwalkers(GameTestHelper t){
        var world=t.getLevel();
        var feet=t.absolutePos(new BlockPos(2,0,2)).atY(world.getMaxBuildHeight()-18);
        var roof=feet.above(8);
        var walker=IslandLife.WALKER.get();
        var random=RandomSource.create(2026L);
        try{
            for(var floor:List.of(Blocks.GRASS_BLOCK,Blocks.MOSS_BLOCK,Blocks.DIRT,Blocks.STONE)){
                world.setBlock(feet.below(),floor.defaultBlockState(),2);
                for(var cover:List.of(Blocks.AIR,Blocks.STONE,Blocks.GLASS,Blocks.OAK_LEAVES)){
                    world.setBlock(roof,cover.defaultBlockState(),2);
                    boolean allowed=cover==Blocks.AIR&&(floor==Blocks.GRASS_BLOCK||floor==Blocks.MOSS_BLOCK);
                    t.assertTrue(IslandLife.outdoorWalkerSpot(world,feet)==allowed,"terrain check "+floor+" / "+cover);
                    for(var reason:List.of(MobSpawnType.NATURAL,MobSpawnType.CHUNK_GENERATION)){
                        boolean spawned=false;
                        for(int i=0;i<128;i++)spawned|=SpawnPlacements.checkSpawnRules(walker,world,reason,feet,random);
                        t.assertTrue(spawned==allowed,reason+" "+floor+" / "+cover);
                    }
                    t.assertTrue(SpawnPlacements.checkSpawnRules(walker,world,MobSpawnType.SPAWNER,feet,random),
                            "spawner blocked "+floor+" / "+cover);
                }
            }
        }finally{
            world.removeBlock(roof,false);world.removeBlock(feet.below(),false);
        }
        t.succeed();
    }

    private static BlockState tile(BlockPos p){
        var plan=ForgeSeal.plan();
        int x=p.getX(),y=p.getY(),z=p.getZ();
        var state=y<plan.low(x,z)||y>plan.high(x,z)?null:plan.get(x,y,z);
        return state==null?Blocks.AIR.defaultBlockState():state;
    }
    @GameTest(template="spellcheck",batch="foundry")
    public static void foundryRoutes(GameTestHelper t){
        var w=t.getLevel();
        var plan=ForgeSeal.plan();
        var seen=new HashSet<BlockPos>();
        var todo=new ArrayDeque<BlockPos>();
        var start=BlockPos.ZERO.above();seen.add(start);todo.add(start);
        while(!todo.isEmpty()){
            var p=todo.remove();
            for(var dir:Direction.Plane.HORIZONTAL)for(int step=-1;step<=1;step++){
                var q=p.relative(dir).above(step);
                if(Math.abs(q.getX())>42||Math.abs(q.getZ())>42||q.getY()<1||q.getY()>15||seen.contains(q))continue;
                var floor=tile(q.below());
                boolean stairs=floor.getBlock() instanceof StairBlock;
                if(step==1&&(!stairs||floor.getValue(StairBlock.FACING)!=dir))continue;
                if(!stairs&&!floor.isFaceSturdy(w,q.below(),Direction.UP))continue;
                if(!tile(q).getCollisionShape(w,q).isEmpty()||!tile(q.above()).getCollisionShape(w,q.above()).isEmpty())continue;
                seen.add(q);todo.add(q);
            }
        }
        for(var rotation:Rotation.values()){
            t.assertTrue(seen.contains(new BlockPos(0,1,42).rotate(rotation)),"blocked gate "+rotation);
            for(int y:new int[]{1,8,15})for(int sign:new int[]{-1,1}){
                var room=new BlockPos(sign*11,y,29).rotate(rotation);
                t.assertTrue(seen.contains(room),"sealed room "+room);
            }
            for(int run=0;run<2;run++)for(int i=0;i<7;i++){
                var step=new BlockPos(run==0?26+i:32-i,run*7+i+2,run==0?29:35).rotate(rotation);
                t.assertTrue(seen.contains(step),"unreachable stair "+step);
            }
        }
        t.assertTrue(plan.loot.size()==18&&new HashSet<>(plan.loot.values()).size()==4,"room loot");
        plan.loot.forEach((p,key)->{
            t.assertTrue(Direction.Plane.HORIZONTAL.stream().anyMatch(dir->seen.contains(p.relative(dir))),"no access to "+key+" "+p);
            t.assertTrue(tile(p.above()).isAir(),"covered loot "+p);
        });
        for(int x=-42;x<=42;x++)for(int z=-42;z<=42;z++){
            boolean roof=false;
            for(int y=21;y<=plan.high(x,z);y++)if(tile(new BlockPos(x,y,z)).isFaceSturdy(w,BlockPos.ZERO,Direction.UP)){roof=true;break;}
            t.assertTrue(roof,"roof gap "+x+","+z);
        }
        t.succeed();
    }

    @GameTest(template="spellcheck",batch="foundry")
    public static void foundryApproaches(GameTestHelper t){
        var world=t.getLevel().getServer().getLevel(Disorder.DOMAIN);
        var gen=(IslandGenerator)world.getChunkSource().getGenerator();
        var land=gen.map().region(832,0).islands().get(0);
        var center=WildSite.survey(land).orElseThrow().origin();
        for(var dir:Direction.Plane.HORIZONTAL){
            int previous=center.getY();
            for(int distance=FoundryPlan.RADIUS;distance<=FoundryPlan.ROAD;distance++){
                int dx=dir.getStepX()*distance,dz=dir.getStepZ()*distance;
                int y=FoundryPlan.roadGrade(land,center,dx,dz);
                var pos=center.offset(dx,0,dz).atY(y);
                t.assertTrue(Math.abs(y-previous)<=1,"gradient "+pos);
                previous=y;
                t.assertTrue(world.getBlockState(pos).isFaceSturdy(world,pos,Direction.UP)
                        &&world.isEmptyBlock(pos.above())&&world.isEmptyBlock(pos.above(2)),"blocked gate approach "+pos);
            }
        }
        t.succeed();
    }

    @GameTest(template="spellcheck",batch="foundry")
    public static void orePockets(GameTestHelper t){
        var land=new Archipelago(2026).region(832,0).islands().get(0);
        int rare=0,common=0;
        for(int x=land.x-48;x<land.x+48;x++)for(int z=land.z-48;z<land.z+48;z++){
            var c=land.sample(x,z);if(c==null)continue;
            for(int y=c.bottom();y<=c.top();y++){
                var b=IslandMaterials.deposit(c,x,y,z,Blocks.STONE);
                if(b==Blocks.STONE)continue;
                if(b==IslandMaterials.DEBRIS.get()){
                    t.assertTrue(c.top()-y>=9&&y-c.bottom()>=7,"exposed relic");rare++;
                }else{
                    t.assertTrue(c.top()-y>=5&&y-c.bottom()>=5&&b==IslandMaterials.ORE.get()
                            &&IslandMaterials.deposit(c,x,y,z,Blocks.DEEPSLATE)==IslandMaterials.DEEP.get(),"bad vein");common++;
                }
            }
        }
        t.assertTrue(rare>0&&common>rare*3,"deposit counts "+common+"/"+rare);
        t.succeed();
    }

    @GameTest(template="spellcheck",batch="foundry")
    public static void resources(GameTestHelper t){
        var w=t.getLevel();var pos=t.absolutePos(new BlockPos(3,2,3));
        var pick=new ItemStack(Items.IRON_PICKAXE);
        var ore=IslandMaterials.ORE.get().defaultBlockState();
        var debris=IslandMaterials.DEBRIS.get().defaultBlockState();
        var tool=FoundryCheck.item("mithril_pickaxe");
        t.assertTrue(pick.isCorrectToolForDrops(ore)&&!new ItemStack(Items.STONE_PICKAXE).isCorrectToolForDrops(ore)
                &&!pick.isCorrectToolForDrops(debris)&&new ItemStack(Items.DIAMOND_PICKAXE).isCorrectToolForDrops(debris),"mining tags");
        t.assertTrue(tool.getMaxDamage()==1152&&tool.isCorrectToolForDrops(ore)&&!tool.isCorrectToolForDrops(debris),"mithril tier");
        var raw=Block.getDrops(ore,w,pos,null,null,pick);
        t.assertTrue(raw.size()==1&&raw.get(0).is(FoundryCheck.item("raw_mithril").getItem()),"ore loot");
        pick.enchant(net.minecraft.world.item.enchantment.Enchantments.SILK_TOUCH,1);
        t.assertTrue(Block.getDrops(ore,w,pos,null,null,pick).get(0).is(ore.getBlock().asItem()),"silk touch");
        var leaves=IslandMaterials.LEAVES.get();
        var sheared=Block.getDrops(leaves.defaultBlockState(),w,pos,null,null,new ItemStack(Items.SHEARS));
        t.assertTrue(sheared.size()==1&&sheared.get(0).is(leaves.asItem()),"shears or leaf table");
        t.assertTrue(!w.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.PLACED_FEATURE)
                .containsKey(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("sevenstars","ore_mithril")),"overworld vein registered");
        t.succeed();
    }
    @GameTest(template="spellcheck",batch="grove")
    public static void growSapling(GameTestHelper t){
        var w=t.getLevel();var p=t.absolutePos(new BlockPos(3,0,3)).atY(w.getMaxBuildHeight()-20);
        var sprout=IslandMaterials.SAPLING.get();
        w.setBlockAndUpdate(p.below(),Blocks.DIRT.defaultBlockState());w.setBlockAndUpdate(p,sprout.defaultBlockState());
        w.setBlockAndUpdate(p.above(3),Blocks.CHEST.defaultBlockState());
        ((BonemealableBlock)sprout).performBonemeal(w,w.random,p,w.getBlockState(p));
        t.assertTrue(w.getBlockState(p).is(sprout)&&w.getBlockState(p.above(3)).is(Blocks.CHEST),"overwrote obstruction");
        w.removeBlock(p.above(3),false);
        ((BonemealableBlock)sprout).performBonemeal(w,w.random,p,w.getBlockState(p));
        t.assertTrue(w.getBlockState(p).is(IslandMaterials.LOG.get())&&w.getBlockState(p).is(net.minecraft.tags.BlockTags.LOGS),"no tagged log");
        int leaves=0;
        for(var pos:BlockPos.betweenClosed(p.offset(-4,-1,-4),p.offset(4,11,4))){
            if(w.getBlockState(pos).is(IslandMaterials.LEAVES.get()))leaves++;
            if(!w.isEmptyBlock(pos))w.setBlock(pos,Blocks.AIR.defaultBlockState(),2);
        }
        t.assertTrue(leaves>36,"missing canopy");t.succeed();
    }
}
