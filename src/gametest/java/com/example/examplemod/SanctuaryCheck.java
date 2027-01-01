package com.example.examplemod.light;

import com.example.examplemod.skill.*;
import com.example.examplemod.registry.*;
import com.example.examplemod.qi.QiManager;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.gametest.*;
import java.util.UUID;
import static com.example.examplemod.light.Radiance.*;

@GameTestHolder("sevenstars")
@PrefixGameTestTemplate(false)
public class SanctuaryCheck {
    @GameTest(batch="sanctuary",template="spellcheck")
    public static void bossesCannotBoardBoats(GameTestHelper t){
        var level=t.getLevel();
        var sun=BOSS.get().create(level);
        var dragon=ModEntities.AZURE_DRAGON.get().create(level);
        var guard=GUARD.get().create(level);
        for(var boat:java.util.List.of(EntityType.BOAT.create(level),EntityType.CHEST_BOAT.create(level),
                HULL.get().create(level),HOLD.get().create(level))){
            for(var boss:java.util.List.of(sun,dragon)){
                t.assertTrue(!boss.startRiding(boat) && !boss.startRiding(boat,true),"boss boarded "+boat.getType());
                t.assertTrue(!boss.isPassenger() && boat.getPassengers().isEmpty(),"blocked mount took a seat");
            }
            var mob=EntityType.ZOMBIE.create(level);
            t.assertTrue(mob.startRiding(boat),"ordinary passengers blocked");
            mob.stopRiding();
            t.assertTrue(boat.getPassengers().isEmpty(),"dismount blocked");
        }
        t.assertTrue(guard.startRiding(EntityType.BOAT.create(level)),"guard mistaken for the boss");
        t.assertTrue(sun.startRiding(EntityType.MINECART.create(level),true),"unrelated vehicle blocked");
        t.succeed();
    }

    @GameTest(batch="sanctuary",template="spellcheck",timeoutTicks=500)
    public static void cathedralGeneration(GameTestHelper t){
        var l=t.getLevel().getServer().getLevel(Level.NETHER);
        var registry=l.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
        var key=net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("sevenstars","holy_cathedral");
        var target=registry.getHolderOrThrow(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.STRUCTURE,key));
        var pair=l.getChunkSource().getGenerator().findNearestMapStructure(l,net.minecraft.core.HolderSet.direct(target),BlockPos.ZERO,40,false);
        t.assertTrue(pair!=null,"no cathedral in Nether");
        var pos=new net.minecraft.world.level.ChunkPos(pair.getFirst()).getMiddleBlockPosition(43);
        l.getChunkAt(pos);
        var manager = l.structureManager();
        var start = manager.getStructureAt(pos, target.value());
        t.assertTrue(start.isValid(), "Invalid cathedral start");
        var bounds = start.getBoundingBox();
        var seen = new java.util.HashSet<net.minecraft.world.level.levelgen.structure.StructureStart>();
        for (int x = bounds.minX() >> 4; x <= bounds.maxX() >> 4; x++) {
            for (int z = bounds.minZ() >> 4; z <= bounds.maxZ() >> 4; z++) {
                var chunk = new net.minecraft.world.level.ChunkPos(x,z);
                for (var other : manager.startsForStructure(chunk, s -> s != target.value())) {
                    if (!seen.add(other)) continue;
                    for (var piece : other.getPieces()) {
                        t.assertTrue(!piece.getBoundingBox().intersects(bounds),
                                "Cathedral overlaps " + registry.getKey(other.getStructure()) + " at " + pos);
                    }
                }
            }
        }
        t.assertTrue(l.getBlockEntity(pos) instanceof Lamp.Heart,"lamp missing at "+pos);
        for(var a:Cathedral.CAGES){
            var p=pos.offset(a[0],a[1],a[2]);
            t.assertTrue(l.getBlockEntity(p) instanceof net.minecraft.world.level.block.entity.SpawnerBlockEntity,"cage missing at "+p);
            t.assertTrue(l.getBlockState(p.below()).isSolid(),"cage floor at "+p);
        }
        for(var a:Cathedral.CHESTS){
            var p=pos.offset(a[0],a[1],a[2]);
            t.assertTrue(l.getBlockEntity(p) instanceof net.minecraft.world.level.block.entity.ChestBlockEntity,"missing chest "+p);
            t.assertTrue(l.isEmptyBlock(p.above()),"chest obstructed "+p);
        }
        var h=(Lamp.Heart)l.getBlockEntity(pos);
        var player=FakePlayerFactory.get(l,new GameProfile(UUID.randomUUID(),"CathedralTest"));
        player.moveTo(pos.south(3),180,0);
        Lamp.hit(player,pos);
        t.assertTrue(h.countdown==0,"cage gate");
        for(var a:Cathedral.CAGES)l.removeBlock(pos.offset(a[0],a[1],a[2]),false);
        Lamp.hit(player,pos);
        t.assertTrue(h.countdown==0 && h.boss==null,"unearned Azure clear opened altar");
        var proof=player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        proof.putBoolean("sevenstars_azure_dragon_reward",true);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG,proof);
        Lamp.hit(player,pos);Lamp.hit(player,pos);
        t.assertTrue(h.countdown==100,"missing intro");
        for(int i=0;i<100;i++)Lamp.Heart.tick(l,pos,h.getBlockState(),h);
        t.assertTrue(h.boss!=null&&l.getEntity(h.boss) instanceof LightMob,"no boss");
        var boss=(LightMob)l.getEntity(h.boss);
        t.assertTrue(l.noCollision(boss),"boss spawn obstructed");
        boss.fighters.add(player.getUUID());
        h.victory(boss);
        t.assertTrue(l.getBlockState(pos.above()).is(REMATCH.get()),"missing rematch beacon");
        t.assertTrue(h.won&&h.claim(player)&&!h.claim(player),"duplicate or missing claim");
        boss.discard();
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(INGOT.get(),2));
        l.getBlockState(pos.above()).use(l, player, InteractionHand.MAIN_HAND,
                new net.minecraft.world.phys.BlockHitResult(pos.above().getCenter(),net.minecraft.core.Direction.UP,pos.above(),false));
        t.assertTrue(h.countdown==100 && h.rematch && !h.won && l.isEmptyBlock(pos.above())
                && player.getMainHandItem().getCount()==1,"solar rematch cost or state");
        h.countdown=0;
        // Restore the arena even when the test server reuses a saved Nether.
        for(int i=0;i<4;i++){
            var a=Cathedral.CAGES[i];var p=pos.offset(a[0],a[1],a[2]);
            l.setBlockAndUpdate(p,net.minecraft.world.level.block.Blocks.SPAWNER.defaultBlockState());
            Cathedral.configure((net.minecraft.world.level.block.entity.SpawnerBlockEntity)l.getBlockEntity(p),p,pos,i);
        }
        h.won=false;h.setChanged();t.succeed();
    }
    @GameTest(batch="sanctuary",template="spellcheck")
    public static void radiantNether(GameTestHelper t){
        var nether=t.getLevel().getServer().getLevel(Level.NETHER);
        var biomes=nether.getChunkSource().getGenerator().getBiomeSource().possibleBiomes();
        t.assertTrue(biomes.stream().anyMatch(b->b.is(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("sevenstars","land_of_radiance"))),"Missing radiant Nether biome");
        t.assertTrue(biomes.size()>=6,"Lost base Nether biomes");
        var boat=HULL.get().create(nether);
        var cargo=HOLD.get().create(nether);
        t.assertTrue(boat.canBoatInFluid(Fluids.LAVA.defaultFluidState())&&cargo.canBoatInFluid(Fluids.WATER.defaultFluidState()),"fluid support");
        t.assertTrue(boat.fireImmune()&&boat.getDropItem()==BOAT.get()&&cargo.getDropItem()==CARGO.get(),"hull drops");
        t.succeed();
    }
    @GameTest(batch="sanctuary",template="spellcheck")
    public static void zeroCostSun(GameTestHelper t){
        var l=t.getLevel();
        var p=FakePlayerFactory.get(l,new GameProfile(UUID.randomUUID(),"SunTest"));
        p.moveTo(t.absolutePos(new BlockPos(2,1,2)),0,0);
        var scroll=new ItemStack(ModItems.SEVEN_STAR_SCROLL.get());
        SevenStarScrollHelper.setSkill(scroll,0,"light_wave");
        p.setItemInHand(InteractionHand.MAIN_HAND,scroll);
        SkillManager.grantSkillDirect(p,"light_wave");
        SkillManager.unlock(p,"holy_sun");
        t.assertTrue(!SkillManager.getData(p).orElseThrow().isUnlocked("holy_sun"),"bypassed clear");
        t.assertTrue(SunArt.reward(p)&&!SunArt.reward(p),"first reward");
        QiManager.setQi(p,0);
        var enemy=t.spawn(MAGE.get(),3,1,2);
        QiManager.setQi(enemy,5);
        p.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(SHIELD.get()));
        p.startUsingItem(InteractionHand.OFF_HAND);
        SkillManager.castSlot(p,0,SkillRank.MEDIUM);
        t.assertTrue(!p.hasEffect(ModEffects.QI_SURGE.get())&&QiManager.getQi(enemy)==5,"Vesper allowed free cast");
        p.stopUsingItem();
        SkillManager.castSlot(p,0,SkillRank.MEDIUM);
        var resistance=p.getEffect(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE);
        t.assertTrue(resistance!=null&&resistance.getAmplifier()==2&&resistance.getDuration()==200,"resistance III");
        t.assertTrue(QiManager.getQi(p)==0&&p.getEffect(ModEffects.QI_SURGE.get()).getAmplifier()==3,"free surge IV");
        t.assertTrue(QiManager.getQi(enemy)==17&&enemy.getEffect(ModEffects.QI_SURGE.get()).getAmplifier()==1,"hostile benefit");
        SkillManager.castSlot(p,0,SkillRank.MEDIUM);
        t.assertTrue(QiManager.getQi(enemy)==17,"sun cooldown");
        enemy.discard();t.succeed();
    }
    @GameTest(batch="sanctuary",template="spellcheck")
    public static void lampPulse(GameTestHelper t){
        var level=t.getLevel();
        var o=new BlockPos(2,1,2);
        t.setBlock(o,LAMP.get());t.setBlock(o.east(),LAMP.get());
        var cow=t.spawn(net.minecraft.world.entity.EntityType.COW,2,1,4);
        cow.setNoAi(true);
        int regen=Math.max(1,(int)Math.floor(QiManager.getMaxQi(cow)*com.example.examplemod.Config.qiRegenBasePercentPerSecond));
        QiManager.setQi(cow,20);
        t.runAfterDelay(20,()->{
            t.assertTrue(QiManager.getQi(cow)==32+regen,"overlap or natural regen "+QiManager.getQi(cow));
            t.setBlock(o.above(),net.minecraft.world.level.block.Blocks.REDSTONE_BLOCK);
            t.setBlock(o.east().above(),net.minecraft.world.level.block.Blocks.REDSTONE_BLOCK);
            t.runAfterDelay(20,()->{
                t.assertTrue(QiManager.getQi(cow)==32+regen*2,"redstone stop");
                var state=level.getBlockState(t.absolutePos(o));
                t.assertTrue(!state.getValue(Lamp.LIT)&&state.getAnalogOutputSignal(level,t.absolutePos(o))>0,"light & comparator");
                t.setBlock(o,net.minecraft.world.level.block.Blocks.AIR);t.setBlock(o.east(),net.minecraft.world.level.block.Blocks.AIR);
                cow.discard();t.succeed();
            });
        });
    }
    @GameTest(batch="sanctuary",template="spellcheck")
    public static void sanctuaryMotion(GameTestHelper t){
        var mage=t.spawn(MAGE.get(),2,1,2);
        var guard=t.spawn(GUARD.get(),2,1,4);
        var l=t.getLevel();
        t.runAfterDelay(3,()->{
            var volley=LightMob.Action.BURST;
            mage.begin(volley,guard);
            for(int i=0;i<volley.wind;i++)mage.attack(l,guard,volley);
            t.assertTrue(mage.released()&&mage.motion()==volley,"no first bolt");
            var at=mage.impact();
            mage.attack(l,guard,volley);mage.attack(l,guard,volley);
            t.assertTrue(mage.released()&&at.equals(mage.impact()),"bolt lost in pause");
            mage.attack(l,guard,volley);
            t.assertTrue(!mage.released()&&mage.clock()==1,"second windup did not restart");
            mage.collapse();
            t.assertTrue(mage.motion()==LightMob.Action.IDLE&&mage.stun()==120,"stun retained cast");
            var ray=LightMob.Action.RAY;
            guard.begin(ray,mage);
            for(int i=0;i<ray.wind;i++)guard.attack(l,mage,ray);
            t.assertTrue(guard.motion()==ray&&guard.move()==LightMob.Action.IDLE&&guard.released(),"lost guard recovery");
            var tip=guard.impact();
            guard.setPos(guard.position().add(.5,0,0));
            t.assertTrue(tip.equals(guard.impact()),"ray moved after release");
            guard.begin(LightMob.Action.BLESS,mage);
            t.assertTrue(!guard.released(),"stale beam");
            mage.discard();guard.discard();t.succeed();
        });
    }
    @GameTest(batch="sanctuary",template="spellcheck")
    public static void brokenCaster(GameTestHelper t){
        var e=t.spawn(MAGE.get(),3,1,2);
        t.runAfterDelay(3,()->{
            QiManager.setQi(e,8);QiManager.consumeQi(e,8);
            t.assertTrue(e.stun()==0,"self spending");
            SkillManager.drain(null,e,8,0);
            t.assertTrue(e.stun()==120,"6 second stun");
            QiManager.addQi(e,100);
            var copy=MAGE.get().create(t.getLevel());
            copy.load(e.saveWithoutId(new net.minecraft.nbt.CompoundTag()));
            t.assertTrue(copy.stun()==120,"reload stun");
            e.discard();t.succeed();
        });
    }
}
