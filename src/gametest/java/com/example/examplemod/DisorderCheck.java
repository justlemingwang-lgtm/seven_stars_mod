package com.example.examplemod;

import com.example.examplemod.disorder.*;
import com.example.examplemod.light.Radiance;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;
import static com.example.examplemod.disorder.Disorder.*;

@GameTestHolder("sevenstars")
@PrefixGameTestTemplate(false)
public class DisorderCheck {
    @GameTest(template="spellcheck",batch="domain",timeoutTicks=400)
    public static void islandBiomes(GameTestHelper t) {
        ServerLevel world=t.getLevel().getServer().getLevel(DOMAIN);
        t.assertTrue(world!=null,"missing dimension");
        var gen=(IslandGenerator)world.getChunkSource().getGenerator();
        var map=gen.map();
        var types=EnumSet.noneOf(Archipelago.Kind.class);
        String[] ids={"isle_of_life","reverse_rain","shattered_isles","witchfire_forest","inverted_canyon","desolate_isle","disorder_void","disorder_wetland"};
        for (int a=-1;a<=1;a++) for (int b=-1;b<=1;b++) {
            var region=map.region(a*832,b*832);
            if (!types.add(region.kind())) continue;
            var island=region.islands().get(0);
            Archipelago.Column c=null;
            int x=0,z=0;
            // The canyon can pass diagonally through the centre. Check the whole
            // neighbourhood sampled by vanilla biome zoom, including diagonals.
            // The foundry and the maze both grade the island centre before this terrain check.
            int start=switch(region.kind()){
                case RAIN -> 82;
                case FIRE -> 20;
                case WASTE -> 56;
                default -> 0;
            };
            for (int i=start;i<island.radius && c==null;i+=4) {
                for (Direction dir:Direction.Plane.HORIZONTAL) {
                    x=quartCenter(island.x+i*dir.getStepX());
                    z=quartCenter(island.z+i*dir.getStepZ());
                    c=island.sample(x,z);
                    for(int u=-4;u<=4 && c!=null;u+=4) for(int v=-4;v<=4;v+=4)
                        if (island.sample(x+u,z+v)==null) c=null;
                    if (c!=null) break;
                }
            }
            t.assertTrue(c!=null,"no representative rock "+region.kind());
            var p=new BlockPos(x,c.top(),z);
            t.assertTrue(world.getBiome(p).unwrapKey().orElseThrow().location().getPath().equals(ids[region.kind().ordinal()]),"wrong biome "+p);
            t.assertTrue(!world.isEmptyBlock(p) && !world.isEmptyBlock(p.atY(c.bottom())) && world.isEmptyBlock(p.atY(-60)),"island column "+p);
            var random=world.getChunkSource().randomState();
            t.assertTrue(gen.getBaseHeight(x,z,Heightmap.Types.OCEAN_FLOOR_WG,world,random)==c.top()+1,"heightmap "+p);
            t.assertTrue(gen.getBaseColumn(x,z,world,random).getBlock(c.bottom()).equals(world.getBlockState(p.atY(c.bottom()))),"bottom mismatch");
        }
        t.assertTrue(types.size()==7&&types.contains(Archipelago.Kind.WETLAND),"missing biomes "+types);
        t.succeed();
    }

    private static int quartCenter(int block) { return (block&~3)+2; }

    @GameTest(template="spellcheck",batch="domain")
    public static void legacyBiomes(GameTestHelper t) {
        var world=t.getLevel().getServer().getLevel(DOMAIN);
        var source=(IslandBiomes)world.getChunkSource().getGenerator().getBiomeSource();
        var ops=RegistryOps.create(NbtOps.INSTANCE,world.registryAccess());
        var tag=(CompoundTag)IslandBiomes.CODEC.encodeStart(ops,source).result().orElseThrow();
        t.assertTrue(tag.contains("void") && tag.contains("wetland") && tag.size()==8,"missing saved biome");
        tag.remove("wetland");
        t.assertTrue(IslandBiomes.CODEC.parse(ops,tag).result().orElseThrow().possibleBiomes()
                .equals(source.possibleBiomes()),"missing wetland fallback");
        tag.remove("void");
        var restored=IslandBiomes.CODEC.parse(ops,tag).result().orElseThrow();
        t.assertTrue(restored.possibleBiomes().equals(source.possibleBiomes()),"old world lost a biome");
        t.succeed();
    }

    @GameTest(template="spellcheck",batch="domain",timeoutTicks=400)
    public static void wetlandPools(GameTestHelper t) {
        var world=t.getLevel().getServer().getLevel(DOMAIN);
        var map=((IslandGenerator)world.getChunkSource().getGenerator()).map();
        var island=map.region(-832,-832).islands().get(0);
        t.assertTrue(island.kind==Archipelago.Kind.WETLAND,"missing wetland");
        int wet=0,dry=0,trees=0;
        for(int x=island.x-island.radius;x<=island.x+island.radius;x+=3)
            for(int z=island.z-island.radius;z<=island.z+island.radius;z+=3){
                var c=island.sample(x,z);
                if(c==null)continue;
                if(!c.wet()){dry++;continue;}
                wet++;
                for(var side:Direction.Plane.HORIZONTAL){
                    var other=island.sample(x+side.getStepX(),z+side.getStepZ());
                    t.assertTrue(other!=null&&Math.max(other.water(),other.top())>=c.water(),"leaking basin");
                }
            }
        double coverage=wet*1.0/(wet+dry);
        t.assertTrue(coverage>.70&&coverage<.99,"wetland water fraction "+coverage);
        for(int x=island.x-16;x<island.x+16;x++)for(int z=island.z-16;z<island.z+16;z++){
            var c=island.sample(x,z);
            if(!c.wet())continue;
            var water=new BlockPos(x,c.water(),z);
            t.assertTrue(world.getBlockState(water).is(Blocks.WATER),"water surface replaced");
            if(world.getBlockState(water.above()).is(IslandMaterials.DRIFT_LOG.get()))trees++;
        }
        t.assertTrue(trees>=4,"floating grove not generated");
        t.succeed();
    }

    @GameTest(template="spellcheck",batch="domain")
    public static void floatingSapling(GameTestHelper t) {
        var level=t.getLevel();
        var root=t.absolutePos(new BlockPos(6,4,6));
        var sapling=IslandMaterials.DRIFT_SAPLING.get().defaultBlockState();
        t.assertTrue(sapling.getBlock().asItem() instanceof net.minecraft.world.item.PlaceOnWaterBlockItem,"water click");
        for(var block:java.util.List.of(Blocks.GRASS_BLOCK,Blocks.DIRT,Blocks.STONE,Blocks.ICE,Blocks.AIR)){
            level.setBlock(root.below(),block.defaultBlockState(),2);
            t.assertTrue(!sapling.canSurvive(level,root),"growing on "+block);
        }
        level.setBlock(root.below(),Blocks.WATER.defaultBlockState().setValue(net.minecraft.world.level.block.LiquidBlock.LEVEL,3),2);
        t.assertTrue(!sapling.canSurvive(level,root),"flowing water");
        level.setBlock(root.below(),Blocks.WATER.defaultBlockState(),2);
        level.setBlock(root,Blocks.WATER.defaultBlockState(),2);
        t.assertTrue(!sapling.canSurvive(level,root),"submerged");
        level.setBlock(root,Blocks.AIR.defaultBlockState(),2);
        t.assertTrue(sapling.canSurvive(level,root),"source rejected");
        level.setBlock(root,sapling,3);
        level.setBlock(root.below(),Blocks.AIR.defaultBlockState(),3);
        t.assertTrue(!level.getBlockState(root).is(sapling.getBlock()),"unsupported sapling");
        level.setBlock(root.below(),Blocks.WATER.defaultBlockState(),2);
        level.setBlock(root,sapling,3);
        var grower=(net.minecraft.world.level.block.BonemealableBlock)sapling.getBlock();
        level.setBlock(root.above(2),Blocks.GLASS.defaultBlockState(),2);
        grower.performBonemeal(level,level.random,root,sapling);
        t.assertTrue(level.getBlockState(root).is(sapling.getBlock())&&level.getBlockState(root.above(2)).is(Blocks.GLASS),"growth overwrote blocks");
        level.setBlock(root.above(2),Blocks.AIR.defaultBlockState(),2);
        grower.performBonemeal(level,level.random,root,sapling);
        t.assertTrue(level.getBlockState(root).is(IslandMaterials.DRIFT_LOG.get())&&level.getBlockState(root.below()).is(Blocks.WATER),"water growth failed");
        t.succeed();
    }

    @GameTest(template="spellcheck",batch="domain")
    public static void oneBiomePerIsland(GameTestHelper t) {
        var world=t.getLevel().getServer().getLevel(DOMAIN);
        var gen=(IslandGenerator)world.getChunkSource().getGenerator();
        var sampler=world.getChunkSource().randomState().sampler();
        var region=gen.map().region(0,0);
        var variants=EnumSet.noneOf(Archipelago.Kind.class);
        for (var island:region.islands()) {
            variants.add(island.kind);
            var registered=new java.util.HashSet<Object>();
            for (int x=island.x-island.radius;x<island.x+island.radius;x+=8)
                for (int z=island.z-island.radius;z<island.z+island.radius;z+=8) {
                    int wx=quartCenter(x),wz=quartCenter(z);
                    var column=island.sample(wx,wz);
                    var biome=gen.getBiomeSource().getNoiseBiome(wx>>2,0,wz>>2,sampler);
                    if (column==null) {
                        var owner=gen.map().region(wx,wz);
                        if (owner.column(wx,wz)==null)
                            t.assertTrue(biome.unwrapKey().orElseThrow().location().getPath().equals("disorder_void"),
                                    "empty space classified as land");
                        continue;
                    }
                    registered.add(biome);
                    t.assertTrue(column.biome()==island.kind && column.biome()==region.biomeAt(wx,wz),
                            "island surface and biome disagree");
                    t.assertTrue(!biome.unwrapKey().orElseThrow().location().getPath().equals("disorder_void"),
                            "land classified as void");
                }
            t.assertTrue(registered.size()==1,"split biome on "+island.kind);
        }
        t.assertTrue(variants.size()>=3,"not enough different neighbouring islands "+variants);
        t.succeed();
    }

    @GameTest(template="spellcheck",batch="domain",timeoutTicks=400)
    public static void fracturedParent(GameTestHelper t) {
        var world=t.getLevel().getServer().getLevel(DOMAIN);
        var gen=(IslandGenerator)world.getChunkSource().getGenerator();
        var region=gen.map().region(0,-832);
        var parent=region.islands().get(0);
        t.assertTrue(parent.kind==Archipelago.Kind.SHARDS && parent.radius>=220,"missing mother island");
        int solid=0,voids=0,crossings=0;
        boolean inLand=false;
        for(int x=-120;x<=120;x+=4) for(int z=-120;z<=120;z+=4) {
            int wx=quartCenter(parent.x+x),wz=quartCenter(parent.z+z);
            var c=region.column(wx,wz);
            var id=gen.getBiomeSource().getNoiseBiome(wx>>2,0,wz>>2,world.getChunkSource().randomState().sampler())
                    .unwrapKey().orElseThrow().location().getPath();
            if(c==null) {
                voids++;
                t.assertTrue(id.equals("disorder_void"),"fracture contains island weather");
            } else {
                solid++;
                t.assertTrue(c.island()==parent && id.equals("shattered_isles"),"unrelated island inside fracture");
                if (!inLand) crossings++;
            }
            inLand=c!=null;
        }
        t.assertTrue(solid>800 && voids>400 && crossings>110,"fracture density "+solid+"/"+voids+"/"+crossings);
        // Choose a wide opening, accounting for vanilla's 4-block biome jitter.
        BlockPos cut=null;
        for (int x=-72;x<=72 && cut==null;x+=4) for(int z=-72;z<=72;z+=4) {
            int wx=quartCenter(parent.x+x),wz=quartCenter(parent.z+z);
            boolean clear=true;
            for (int i=-4;i<=4;i+=4) for(int j=-4;j<=4;j+=4)
                if (region.column(wx+i,wz+j)!=null) clear=false;
            if (clear) {
                cut=new BlockPos(wx,parent.y,wz);
                break;
            }
        }
        t.assertTrue(cut!=null,"no wide rift found");
        t.assertTrue(inVoid(world,cut) && inVoid(world,cut.above(48)) && inVoid(world,cut.below(48)),
                "missing registered void biome inside an open rift");
        t.succeed();
    }

    private static boolean inVoid(ServerLevel world,BlockPos p) {
        return world.isEmptyBlock(p) && world.getBiome(p).unwrapKey().orElseThrow()
                .location().getPath().equals("disorder_void");
    }

    @GameTest(template="spellcheck",batch="domain",timeoutTicks=400)
    public static void twoForestLayers(GameTestHelper t) {
        var world=t.getLevel().getServer().getLevel(DOMAIN);
        var map=((IslandGenerator)world.getChunkSource().getGenerator()).map();
        var island=map.region(-832,0).islands().get(0);
        var plants=new java.util.HashSet<net.minecraft.world.level.block.Block>();
        var p=new BlockPos.MutableBlockPos();
        for (int x=island.x-36;x<=island.x+36;x++) for (int z=island.z-36;z<=island.z+36;z++) {
            var c=island.sample(x,z);
            if (c==null) continue;
            for (int i=0;i<=1;i++) plants.add(world.getBlockState(p.set(x,c.top()+i,z)).getBlock());
        }
        for (var b:java.util.List.of(Blocks.CRIMSON_NYLIUM,Blocks.WARPED_NYLIUM,Blocks.CRIMSON_STEM,Blocks.WARPED_STEM,
                Blocks.CRIMSON_FUNGUS,Blocks.WARPED_FUNGUS,FLAME.get())) {
            t.assertTrue(plants.contains(b),"missing fungus or fire "+b);
        }
        island=map.region(0,832).islands().get(0);
        var crowns=new java.util.HashSet<net.minecraft.world.level.block.Block>();
        var roots=new java.util.HashSet<net.minecraft.world.level.block.Block>();
        for(int x=island.x-45;x<=island.x+45;x++) for(int z=island.z-33;z<=island.z+33;z++) {
            var c=island.sample(x,z);
            if(c==null) continue;
            var above=world.getBlockState(p.set(x,c.top()+1,z));
            var below=world.getBlockState(p.set(x,c.bottom()-1,z));
            if(above.is(net.minecraft.tags.BlockTags.LOGS)) crowns.add(above.getBlock());
            if(below.is(net.minecraft.tags.BlockTags.LOGS)) roots.add(below.getBlock());
        }
        t.assertTrue(crowns.size()>=2 && roots.size()>=2,"missing upright or hanging tree varieties "+crowns+" / "+roots);
        t.succeed();
    }

    @GameTest(template="spellcheck",batch="domain")
    public static void stableSlopes(GameTestHelper t) {
        for (int seed=0;seed<12;seed++) {
            var map=new Archipelago(seed);
            var other=new Archipelago(seed);
            for (int a=-1;a<=1;a++) for (int b=-1;b<=1;b++) {
                var r=map.region(a*832,b*832);
                if (a==0 && b==0) t.assertTrue(r.islands().get(0).radius>=192,"small life island");
                if (r.kind()==Archipelago.Kind.SHARDS) t.assertTrue(r.islands().get(0).radius>=220,"small parent");
                for (var island:r.islands()) {
                    t.assertTrue(island.angle>=15 && island.angle<=20,"tilt");
                    int step=Math.max(3,island.radius/8);
                    for (int x=island.x-island.radius;x<=island.x+island.radius;x+=step)
                        for (int z=island.z-island.radius;z<=island.z+island.radius;z+=step) {
                            var c=island.sample(x,z);
                            if (c==null) continue;
                            t.assertTrue(c.biome()==island.kind,"island changed biome");
                            t.assertTrue(c.bottom()>=-48 && c.top()<=303,"terrain outside safe height");
                            var alt=other.region((x&~15)+8,(z&~15)+8).column(x,z);
                            t.assertTrue(alt!=null && alt.biome()==c.biome() && alt.bottom()==c.bottom() && alt.top()==c.top(),"chunk seam");
                        }
                }
            }
        }
        t.succeed();
    }

    @GameTest(template="spellcheck",batch="domain",timeoutTicks=400)
    public static void gateRoundTrip(GameTestHelper t) {
        checkAxis(t,Direction.SOUTH);
    }

    private static void checkAxis(GameTestHelper t,Direction dir) {
        var level=t.getLevel();
        var world=level.getServer().getLevel(DOMAIN);
        var pos=t.absolutePos(new BlockPos(4,2,4)).atY(184);
        var player=FakePlayerFactory.getMinecraft(level);
        var stack=new ItemStack(STONE.get());
        player.setItemInHand(InteractionHand.MAIN_HAND,stack);
        for(int i=-1;i<=2;i++) for(int j=-1;j<=3;j++)
            level.setBlockAndUpdate(pos.relative(dir,i).above(j),
                    (i<0||i==2||j<0||j==3?Radiance.BRICKS.get():Blocks.AIR).defaultBlockState());
        level.removeBlock(pos.above(3),false);
        var ctx=new UseOnContext(player,InteractionHand.MAIN_HAND,new BlockHitResult(Vec3.atBottomCenterOf(pos),Direction.UP,pos.below(),false));
        STONE.get().useOn(ctx);
        t.assertTrue(level.isEmptyBlock(pos) && stack.getDamageValue()==0,"lit a broken frame");
        level.setBlockAndUpdate(pos.above(3),Radiance.BRICKS.get().defaultBlockState());
        STONE.get().useOn(ctx);
        var entry=DomainPortal.Frame.find(level,pos.above(),dir.getAxis(),true);
        t.assertTrue(entry!=null && entry.width()==2 && entry.height()==3,"ignition "+dir);
        var links=GateLinks.get(level);
        var target=links.destination(level,entry);
        t.assertTrue(target!=null && target.dimension()==DOMAIN,"target dimension");
        var exit=DomainPortal.Frame.find(world,target.pos(),dir.getAxis(),true);
        t.assertTrue(exit!=null && world.getBlockState(exit.base().below()).is(Radiance.BRICKS.get()),"unsafe return portal");
        var restored=GateLinks.load(links.save(new CompoundTag()));
        t.assertTrue(GlobalPos.of(level.dimension(),pos).equals(restored.destination(world,exit)),"return address");
        var item=new ItemEntity(level,pos.getX()+.5,pos.getY(),pos.getZ()+.5,new ItemStack(Items.FLINT));
        level.addFreshEntity(item);
        PORTAL.get().entityInside(level.getBlockState(pos),level,pos,item);
        t.assertTrue(item.isRemoved(),"did not leave entry level "+dir);
        player.setItemInHand(InteractionHand.MAIN_HAND,ItemStack.EMPTY);
        // An initially unloaded destination becomes visible to UUID lookups on the next server ticks.
        t.runAfterDelay(8,()->{
            var moved=world.getEntity(item.getUUID());
            t.assertTrue(moved!=null && moved.isOnPortalCooldown(),"gate arrival "+dir+" "+target);
            moved.setPortalCooldown(0);
            PORTAL.get().entityInside(world.getBlockState(exit.base()),world,exit.base(),moved);
            t.assertTrue(moved.isRemoved(),"did not leave return gate "+dir);
            t.runAfterDelay(3,()->{
                var back=level.getEntity(item.getUUID());
                t.assertTrue(back!=null && back.blockPosition().closerThan(pos,2),"actual return to original gate");
                back.discard();
                world.removeBlock(exit.base().below(),false);
                level.removeBlock(pos.below(),false);
                t.assertTrue(level.isEmptyBlock(pos.above(2)) && world.isEmptyBlock(exit.base()),"orphan plane");
                if (dir==Direction.SOUTH) checkAxis(t,Direction.EAST);
                else t.succeed();
            });
        });
    }
}
