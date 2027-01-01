package com.example.examplemod.disorder;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.*;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BeehiveBlockEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.sounds.SoundEvents;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.event.entity.*;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.*;
import static com.example.examplemod.disorder.Archipelago.*;

public final class IslandLife {
    private static final DeferredRegister<EntityType<?>> TYPES=DeferredRegister.create(ForgeRegistries.ENTITY_TYPES,"sevenstars");
    public static final RegistryObject<EntityType<SkyWhale>> WHALE=create("sky_whale",SkyWhale::new,MobCategory.CREATURE,5.4f,2.8f);
    public static final RegistryObject<EntityType<ReverseFish>> FISH=create("reverse_rain_fish",ReverseFish::new,MobCategory.WATER_AMBIENT,.54f,.36f);
    public static final RegistryObject<EntityType<LanternKillifish>> LANTERN=create("lantern_killifish",LanternKillifish::new,MobCategory.WATER_AMBIENT,.46f,.3f);
    public static final RegistryObject<EntityType<HangingApe>> APE=create("hanging_ape",HangingApe::new,MobCategory.CREATURE,.62f,1.14f);
    public static final RegistryObject<EntityType<GraveRobber>> ROBBER=create("grave_robber",GraveRobber::new,MobCategory.MONSTER,.62f,1.92f);
    public static final RegistryObject<EntityType<LostSoul>> GHOST=spirit("ghost",.68f,1.7f);
    public static final RegistryObject<EntityType<LostSoul>> ANCIENT=spirit("ancient_ghost",.9f,2.32f);
    public static final RegistryObject<EntityType<LostSoul>> BURNING=spirit("burning_ghost",.69f,1.75f);
    public static final RegistryObject<EntityType<LostSoul>> WALKER=spirit("handwalker",.86f,2.1f);
    public static final RegistryObject<EntityType<LostSoul>> MAGE=spirit("hanging_mage",.7f,1.94f);
    public static RegistryObject<Item> BUCKET,LANTERN_BUCKET;
    private static RegistryObject<EntityType<LostSoul>> spirit(String name,float x,float y){
        return create(name,LostSoul::new,MobCategory.MONSTER,x,y);
    }
    private static <T extends Mob> RegistryObject<EntityType<T>> create(String name,EntityType.EntityFactory<T> f,MobCategory cat,float x,float y){
        return TYPES.register(name,()->{
            var b=EntityType.Builder.of(f,cat).sized(x,y).clientTrackingRange(x>3?14:9);
            if(name.equals("burning_ghost"))b.fireImmune();
            return b.build("sevenstars:"+name);
        });
    }
    static void register(IEventBus bus,DeferredRegister<Item> items){
        TYPES.register(bus);bus.addListener(IslandLife::attributes);bus.addListener(IslandLife::placements);
        egg(items,WHALE,0x445877,0xb6e6df);egg(items,FISH,0x5385a4,0xe7ce97);egg(items,APE,0x966446,0xfed9ac);
        egg(items,LANTERN,0x326766,0xffcd63);
        egg(items,GHOST,0x93bcb9,0x487477);egg(items,ANCIENT,0x564e72,0xf1cb82);
        egg(items,BURNING,0x7a4034,0xffba6e);egg(items,ROBBER,0x514239,0xc6ab72);
        egg(items,WALKER,0xacbca9,0x655669);egg(items,MAGE,0x655c89,0xb8dbce);
        BUCKET=items.register("reverse_rain_fish_bucket",()->new MobBucketItem(FISH,()->Fluids.WATER,()->SoundEvents.BUCKET_EMPTY_FISH,new Item.Properties().stacksTo(1)));
        LANTERN_BUCKET=items.register("lantern_killifish_bucket",()->new MobBucketItem(LANTERN,()->Fluids.WATER,()->SoundEvents.BUCKET_EMPTY_FISH,new Item.Properties().stacksTo(1)));
    }
    private static <T extends Mob> void egg(DeferredRegister<Item> items,RegistryObject<EntityType<T>> type,int a,int b){
        items.register(type.getId().getPath()+"_spawn_egg",()->new ForgeSpawnEggItem(type,a,b,new Item.Properties()));
    }
    private static void attributes(EntityAttributeCreationEvent e){
        e.put(WHALE.get(),Mob.createMobAttributes().add(Attributes.MAX_HEALTH,96).add(Attributes.KNOCKBACK_RESISTANCE,1).build());
        e.put(FISH.get(),AbstractFish.createAttributes().build());
        e.put(LANTERN.get(),AbstractFish.createAttributes().build());
        e.put(APE.get(),Mob.createMobAttributes().add(Attributes.MAX_HEALTH,14).add(Attributes.MOVEMENT_SPEED,.24).build());
        e.put(ROBBER.get(),Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,42).add(Attributes.ATTACK_DAMAGE,7).add(Attributes.MOVEMENT_SPEED,.28).build());
        for(var id:List.of(GHOST,ANCIENT,BURNING,WALKER,MAGE)){
            e.put(id.get(),Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH,id==ANCIENT?56:id==GHOST?18:30)
                    .add(Attributes.MOVEMENT_SPEED,id==WALKER?.34:.26).add(Attributes.FOLLOW_RANGE,25)
                    .add(Attributes.ATTACK_DAMAGE,id==ANCIENT?9:id==WALKER?8:5).build());
        }
    }
    private static void placements(SpawnPlacementRegisterEvent e){
        e.register(LANTERN.get(),SpawnPlacements.Type.IN_WATER,Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (type,w,reason,p,r)->w.getFluidState(p).isSourceOfType(Fluids.WATER)&&w.getFluidState(p.below()).isSourceOfType(Fluids.WATER),
                SpawnPlacementRegisterEvent.Operation.REPLACE);
        e.register(FISH.get(),SpawnPlacements.Type.IN_WATER,Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (type,w,reason,p,r)->w.getFluidState(p).isSourceOfType(Fluids.WATER)&&w.getFluidState(p.below()).isSourceOfType(Fluids.WATER),SpawnPlacementRegisterEvent.Operation.REPLACE);
        e.register(WALKER.get(),SpawnPlacements.Type.ON_GROUND,Heightmap.Types.MOTION_BLOCKING,
                (type,w,reason,p,r)->Monster.checkAnyLightMonsterSpawnRules(type,w,reason,p,r)
                        &&(reason==MobSpawnType.SPAWNER||r.nextInt(7)==0&&outdoorWalkerSpot(w,p)),
                SpawnPlacementRegisterEvent.Operation.REPLACE);
        e.register(MAGE.get(),SpawnPlacements.Type.ON_GROUND,Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (type,w,reason,p,r)->Monster.checkAnyLightMonsterSpawnRules(type,w,reason,p,r)&&r.nextInt(7)==0,
                SpawnPlacementRegisterEvent.Operation.REPLACE);
    }
    // Check the actual surface after decoration. A glass roof still lets skylight through.
    static boolean outdoorWalkerSpot(LevelReader world,BlockPos feet){
        var floor=world.getBlockState(feet.below());
        return (floor.is(Blocks.GRASS_BLOCK)||floor.is(Blocks.MOSS_BLOCK))
                &&world.getHeight(Heightmap.Types.MOTION_BLOCKING,feet.getX(),feet.getZ())==feet.getY();
    }
    // The vanilla surface-water predicate uses sea level. These streams span Y 40 to 260.
    static void populate(WorldGenRegion w,Archipelago map){
        var chunk=w.getCenter();
        var region=map.region(chunk.getMiddleBlockX(),chunk.getMiddleBlockZ());
        var r=RandomSource.create(hash(w.getSeed()^0x711778L,chunk.x,chunk.z));
        var middle=chunk.getMiddleBlockPosition(0);
        var biome=w.getBiome(middle);
        if(biome.is(Disorder.VOID_BIOME))return;
        net.minecraft.world.level.NaturalSpawner.spawnMobsForChunkGeneration(w,biome,chunk,r);
        boolean fish=false,ape=false,enemy=false,frog=false;
        // These groups persist. Leave half the wetland chunks for natural spawns and wandering schools.
        int wetlandRoll=Math.floorMod(hash(w.getSeed()^0x6c756d65L,chunk.x,chunk.z),200);
        boolean hostile=w.getLevel().getDifficulty()!=Difficulty.PEACEFUL;
        var forge=region.kind()==Kind.RAIN&&w.getLevel().structureManager().shouldGenerateStructures()
                ? WildSite.survey(region.islands().get(0)).orElse(null):null;
        for(int n=0;n<14;n++){
            int x=chunk.getBlockX(2+r.nextInt(12)),z=chunk.getBlockZ(2+r.nextInt(12));
            var c=region.column(x,z);
            if(c==null)continue;
            if(forge!=null&&Math.max(Math.abs(x-forge.origin().getX()),Math.abs(z-forge.origin().getZ()))<=FoundryPlan.RADIUS)continue;
            if((c.biome()==Kind.RAIN||c.biome()==Kind.WETLAND)&&!c.wet()&&!frog&&r.nextInt(5)==0){
                // Frogs favour the bank, even when the bank is moss instead of grass.
                var p=new BlockPos(x,c.top()+1,z);
                if(w.isEmptyBlock(p))for(var dir:net.minecraft.core.Direction.Plane.HORIZONTAL){
                    var pool=region.column(x+dir.getStepX()*2,z+dir.getStepZ()*2);
                    if(pool!=null&&pool.wet()&&Math.abs(pool.water()-p.getY())<=3){
                        spawn(w,EntityType.FROG,p,r);frog=true;break;
                    }
                }
            }
            if(c.biome()==Kind.WETLAND&&c.wet()&&!fish){
                if(wetlandRoll<100)fish=wetlandGroup(w,c,x,z,wetlandRoll,r);
            }else if(c.wet()&&!fish&&c.water()-c.top()>=2&&r.nextInt(4)==0){
                var type=c.biome()==Kind.RAIN&&r.nextBoolean()?FISH.get():r.nextBoolean()?EntityType.SALMON:EntityType.COD;
                for(int dx=-1;dx<=1;dx++){
                    var p=new BlockPos(x+dx,c.water()-1,z);
                    if(w.getBlockState(p).is(Blocks.WATER)&&w.getBlockState(p.above()).is(Blocks.WATER))
                        spawn(w,type,p,r);
                }
                fish=true;
            }
            if(c.biome()==Kind.CANYON&&!ape&&r.nextInt(200)==0){
                for(int dx=-1;dx<=1;dx++){
                    var col=region.column(x+dx,z);
                    if(col==null)continue;
                    var p=new BlockPos(x+dx,col.bottom()-2,z);
                    if(w.isEmptyBlock(p)&&w.isEmptyBlock(p.above())&&w.getBlockState(p.above(2)).isSolid()){
                        var a=APE.get().create(w.getLevel());
                        if(a!=null){a.hang(p.above(2));w.addFreshEntity(a);}
                    }
                }
                ape=true;
            }
            if(hostile&&!enemy&&(c.biome()==Kind.CANYON||c.biome()==Kind.RAIN)&&!c.wet()&&r.nextInt(c.biome()==Kind.CANYON?320:210)==0){
                var p=new BlockPos(x,c.top()+1,z);
                if((c.biome()==Kind.RAIN?outdoorWalkerSpot(w,p):w.getBlockState(p.below()).isFaceSturdy(w,p.below(),net.minecraft.core.Direction.UP))
                        &&w.isEmptyBlock(p)&&w.isEmptyBlock(p.above())&&w.isEmptyBlock(p.above(2))){
                    spawn(w,c.biome()==Kind.RAIN?WALKER.get():MAGE.get(),p,r);enemy=true;
                }
            }
        }
    }
    // Choose one habitat per chunk, then try different pools for it. A failed clay or
    // deep-water check must not silently turn every wetland into another cod pond.
    static boolean wetlandGroup(WorldGenRegion w,Column c,int x,int z,int roll,RandomSource r){
        int depth=c.water()-c.top();
        var floor=new BlockPos(x,c.top(),z);
        var surface=floor.atY(c.water());
        EntityType<? extends Mob> type;
        int count;
        BlockPos at;
        if(roll<13){
            if(depth<2||!w.getBlockState(floor).is(Blocks.CLAY))return false;
            type=EntityType.AXOLOTL;count=1;at=floor.above();
        }else if(roll<23){
            if(depth<1||depth>2||!w.isEmptyBlock(surface.above())&&!w.getBlockState(surface.above()).is(Blocks.LILY_PAD))return false;
            type=EntityType.TADPOLE;count=2;at=surface;
        }else if(roll<32){
            if(depth<4)return false;
            type=EntityType.GLOW_SQUID;count=1;at=floor.above(2);
        }else{
            if(depth<2)return false;
            type=roll<65?LANTERN.get():roll<81?EntityType.TROPICAL_FISH:roll<91?EntityType.SALMON:EntityType.COD;
            count=type==LANTERN.get()?4:3;at=surface.below();
        }
        SpawnGroupData school=null;
        int added=0;
        for(var p:List.of(at,at.east(),at.west(),at.north(),at.south())){
            if(added>=count)break;
            if(!w.getBlockState(p).is(Blocks.WATER))continue;
            if(type==EntityType.TADPOLE){
                if(!w.isEmptyBlock(p.above())&&!w.getBlockState(p.above()).is(Blocks.LILY_PAD))continue;
            }else if(!w.getBlockState(p.above()).is(Blocks.WATER))continue;
            var mob=type.create(w.getLevel());
            if(mob==null)break;
            mob.moveTo(p,r.nextInt(360),0);
            var group=net.minecraftforge.event.ForgeEventFactory.onFinalizeSpawn(mob,w,w.getCurrentDifficultyAt(p),
                    MobSpawnType.CHUNK_GENERATION,school,null);
            if(mob.isSpawnCancelled())continue;
            mob.setPersistenceRequired();
            if(w.addFreshEntity(mob)){school=group;added++;}
        }
        return added>0;
    }
    private static void spawn(WorldGenRegion w,EntityType<? extends Mob> type,BlockPos p,RandomSource r){
        var mob=type.create(w.getLevel());
        if(mob==null)return;
        mob.moveTo(p,r.nextInt(360),0);
        if(mob instanceof AbstractFish)mob.setPersistenceRequired();
        w.addFreshEntity(mob);
    }
    static void nest(WorldGenLevel w,Archipelago map,ChunkPos chunk){
        var r=RandomSource.create(hash(w.getSeed()^0xb33,chunk.x,chunk.z));
        if(r.nextInt(5)!=0)return;
        var region=map.region(chunk.getMiddleBlockX(),chunk.getMiddleBlockZ());
        for(int x=1;x<15;x++)for(int z=1;z<14;z++){
            int wx=chunk.getBlockX(x),wz=chunk.getBlockZ(z);
            var c=region.column(wx,wz);
            if(c==null||c.wet()||c.biome()!=Kind.LIFE&&c.biome()!=Kind.CANYON)continue;
            var p=new BlockPos(wx,c.top()+2,wz);
            if(!w.getBlockState(p).is(net.minecraft.tags.BlockTags.LOGS)||!w.isEmptyBlock(p.south())||!w.isEmptyBlock(p.south(2)))continue;
            var nest=p.south();
            w.setBlock(nest,Blocks.BEE_NEST.defaultBlockState().setValue(BeehiveBlock.FACING,net.minecraft.core.Direction.SOUTH),2);
            if(w.getBlockEntity(nest) instanceof BeehiveBlockEntity hive){
                for(int i=0;i<3;i++){
                    var bee=new net.minecraft.nbt.CompoundTag();
                    bee.putString("id","minecraft:bee");
                    hive.storeBee(bee,r.nextInt(500),false);
                }
            }
            return;
        }
    }
}
