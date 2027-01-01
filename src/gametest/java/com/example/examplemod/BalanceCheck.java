package com.example.examplemod;

import com.example.examplemod.ExampleMod;
import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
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
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.*;
import java.util.*;

import com.example.examplemod.balance.*;
import com.example.examplemod.registry.*;
import com.example.examplemod.skill.*;
import com.example.examplemod.qi.QiManager;
import com.example.examplemod.stage2.*;
import com.mojang.authlib.GameProfile;
import net.minecraft.gametest.framework.*;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.fluids.*;
import net.minecraftforge.fluids.capability.templates.FluidTank;
import net.minecraftforge.gametest.*;
import top.theillusivec4.curios.api.CuriosApi;

@GameTestHolder("sevenstars")
@PrefixGameTestTemplate(false)
public class BalanceCheck {
    static ServerPlayer player(GameTestHelper t){
        var p=FakePlayerFactory.get(t.getLevel(),new GameProfile(UUID.randomUUID(),"BalanceTest"));
        p.moveTo(t.absolutePos(new BlockPos(3,1,2)),0,0);
        QiManager.setMaxQi(p,100,true);
        return p;
    }
    @GameTest(batch="shield",template="spellcheck")
    public static void shieldCasting(GameTestHelper t){
        var p=player(t);
        var book=new ItemStack(ModItems.SEVEN_STAR_SCROLL.get());
        SevenStarScrollHelper.setSkill(book,0,SkillRegistry.LIGHT_WAVE);
        p.setItemInHand(InteractionHand.OFF_HAND,book);
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.SHIELD));
        SkillManager.grantSkillDirect(p,SkillRegistry.LIGHT_WAVE);
        SkillManager.grantSkillDirect(p,"chain_whip");
        CuriosApi.getCuriosInventory(p).resolve().orElseThrow()
                .setEquippedCurio("sevenstars_defense",0,new ItemStack(Road.LEVEL.get()));
        Balance.learn(p);
        p.startUsingItem(InteractionHand.MAIN_HAND);
        t.assertTrue(p.isUsingItem()&&!p.isBlocking(),"expected shield startup");
        SkillManager.castSlot(p,0);
        SkillManager.castDefense(p);
        t.assertTrue(QiManager.getQi(p)==100&&!Balance.state(p).contains("guard"),"cast during shield startup");
        t.assertTrue(!SkillManager.getData(p).orElseThrow().isOnCooldown(SkillRegistry.LIGHT_WAVE,p.level().getGameTime()),
                "shield started spell cooldown");
        p.stopUsingItem();
        SkillManager.castSlot(p,0);
        SkillManager.castDefense(p);
        t.assertTrue(QiManager.getQi(p)==100-Config.lightWaveQiCost&&Balance.state(p).contains("guard"),
                "holding a lowered shield prevented casting");
        t.succeed();
    }
    @GameTest(template="spellcheck")
    public static void combo(GameTestHelper t){
        t.runAfterDelay(2,()->{
            var p=player(t);
            var data=SkillManager.getData(p).orElseThrow();
            var scroll=new ItemStack(Road.SCROLL.get());
            SkillManager.unlockWithScroll(p,"balance",scroll);
            t.assertTrue(!data.isSeriesUnlocked(SkillSeries.BALANCE)&&!scroll.isEmpty(),"iron chain gate");
            SkillManager.grantSkillDirect(p,"chain_whip");
            SkillManager.unlockWithScroll(p,"balance",scroll);
            t.assertTrue(data.isSeriesUnlocked(SkillSeries.BALANCE),"learn");
            var inv=CuriosApi.getCuriosInventory(p).resolve().orElseThrow();
            inv.setEquippedCurio("sevenstars_defense",0,new ItemStack(Road.LEVEL.get()));
            Balance.learn(p);
            t.assertTrue(Balance.active(p),"defense");
            Balance.guard(p,true);
            SkillManager.drain(null,p,40,50);
            t.assertTrue(Balance.state(p).getInt("shield")==40&&QiManager.getQi(p)==100,"shield absorbs bypass");
            var book=new ItemStack(ModItems.SEVEN_STAR_SCROLL.get());
            SevenStarScrollHelper.setSkill(book,0,"series:balance");
            p.setItemInHand(InteractionHand.MAIN_HAND,book);
            SkillManager.castSlot(p,0,SkillRank.NORMAL);
            t.assertTrue(Balance.state(p).getBoolean("combo"),"ready at acquisition");
            p.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(Items.SHIELD));
            p.startUsingItem(InteractionHand.OFF_HAND);
            Balance.toggleLevel(p,0);
            t.assertTrue(QiManager.getQi(p)==100&&Balance.state(p).getBoolean("combo"),"shield spent combo");
            p.stopUsingItem();
            SkillManager.castSlot(p,0,SkillRank.ULTIMATE);
            t.assertTrue(QiManager.getQi(p)==50&&!Balance.state(p).contains("ready"),"one payment");
            Balance.seal(p);
            t.assertTrue(SkillDisableManager.getDisabledTicks(p,"level_guard")==300&&Balance.state(p).getInt("shield")==0,"seal");
            SkillManager.drain(null,p,40,50);
            t.assertTrue(QiManager.getQi(p)==10,"disabled defense");
            t.succeed();
        });
    }
    @GameTest(template="spellcheck")
    public static void levelModes(GameTestHelper t){
        t.runAfterDelay(2,()->{
            var p=player(t);
            var inv=CuriosApi.getCuriosInventory(p).resolve().orElseThrow();
            inv.setEquippedCurio("sevenstars_defense",0,new ItemStack(Road.LEVEL.get()));
            SkillManager.grantSkillDirect(p,"chain_whip");
            Balance.learn(p);
            var s=Balance.state(p);
            s.putInt("charges",2);
            SkillManager.castDefense(p);
            t.assertTrue(s.getInt("shield")==60 && s.contains("guard"),"strong block grants 60");
            t.assertTrue(!SkillManager.drain(null,p,9,0) && s.getInt("shield")==60,"guard mode immunizes normal drain");
            Balance.toggleLevel(p,-1);
            t.assertTrue(Balance.reserveMode(p) && Balance.active(p) && !QiDamageRules.blocksRegularQiDrain(p)
                    && !s.contains("guard") && s.getInt("shield")==60,"switch ends block and keeps reserve");
            Balance.seal(p);
            SkillDisableManager.disableSkill(p,"level_guard",300);
            com.example.examplemod.stage3.ArmorDisableManager.disableArmor(p,300);
            t.assertTrue(Balance.active(p) && !SkillDisableManager.isSkillDisabled(p,"level_guard")
                    && s.getInt("shield")==60,"reserve survives all seals");
            var result=SkillManager.resolveDrain(null,p,40,50);
            t.assertTrue(result.applied() && result.reserve()==40 && result.qi()==0,"fully shielded hit spends drain budget");
            t.assertTrue(s.getInt("shield")==20 && QiManager.getQi(p)==100,"take full drain with shield first");
            t.assertTrue(QiManager.drainQi(p,25)==5 && QiManager.getQi(p)==95 && s.getInt("shield")==0,"direct overflow");
            com.example.examplemod.stage3.ArmorDisableManager.clear(p);
            Balance.toggleLevel(p,-1);
            t.assertTrue(Balance.canGuard(p) && s.getInt("shield")==0,"switch never refills");
            Balance.seal(p);
            Balance.toggleLevel(p,-1);
            t.assertTrue(!Balance.reserveMode(p) && !Balance.active(p),"no bypassing existing seal");
            t.succeed();
        });
    }

    @GameTest(template="spellcheck")
    public static void reserveDrain(GameTestHelper t){
        t.runAfterDelay(2,()->{
            var p=player(t);
            var inv=CuriosApi.getCuriosInventory(p).resolve().orElseThrow();
            inv.setEquippedCurio("sevenstars_defense",0,new ItemStack(Road.LEVEL.get()));
            SkillManager.grantSkillDirect(p,"chain_whip");
            Balance.toggleLevel(p,-1);
            var s=Balance.state(p);
            s.putInt("shield",60);
            var caster=player(t);
            t.assertTrue(SkillManager.applySkillQiDrain(caster,p,36),"multi-hit cannot retry a shielded drain");
            t.assertTrue(s.getInt("shield")==24 && QiManager.getQi(p)==100,"shield only");
            var split=SkillManager.resolveDrain(caster,p,30,0);
            t.assertTrue(split.reserve()==24 && split.qi()==6 && QiManager.getQi(p)==94,"only overflow counts for recovery");
            t.assertTrue(s.getInt("shield")==0 && Balance.reserveMode(p),"empty shield keeps mode");
            t.succeed();
        });
    }

    @GameTest(template="spellcheck")
    public static void reserveActions(GameTestHelper t){
        t.runAfterDelay(2,()->{
            var p=player(t);
            var inv=CuriosApi.getCuriosInventory(p).resolve().orElseThrow();
            inv.setEquippedCurio("sevenstars_defense",0,new ItemStack(Road.LEVEL.get()));
            SkillManager.grantSkillDirect(p,"chain_whip");
            SkillManager.grantSkillDirect(p,"balance");
            Balance.learn(p);
            var s=Balance.state(p);
            s.putInt("charges",2);
            Balance.toggleLevel(p,-1);
            SkillManager.castDefense(p);
            t.assertTrue(!s.contains("guard") && s.getInt("charges")==2 && s.getInt("shield")==0
                    && !SkillDisableManager.isOnCooldown(p,"level_guard"),"no guard or charge consumption");
            Balance.toggleLevel(p,-1);
            SkillManager.castDefense(p);
            Balance.toggleLevel(p,-1);
            var book=new ItemStack(ModItems.SEVEN_STAR_SCROLL.get());
            SevenStarScrollHelper.setSkill(book,0,"series:balance");
            p.setItemInHand(InteractionHand.MAIN_HAND,book);
            SkillManager.castSlot(p,0,SkillRank.NORMAL);
            Balance.toggleLevel(p,0);
            t.assertTrue(Balance.reserveMode(p) && !s.contains("ready") && QiManager.getQi(p)==50 &&
                    s.getInt("shield")==60,"combo wins over toggle and spends real Qi only");
            Balance.toggleLevel(p,-1);
            t.assertTrue(s.getInt("shield")==60 && Balance.canGuard(p),"both directions keep shield");
            t.succeed();
        });
    }

    @GameTest(template="spellcheck")
    public static void charges(GameTestHelper t){
        var p=player(t);
        var mob=t.spawn(ModEntities.ARBITER.get(),3,1,5);
        mob.setNoAi(true);
        mob.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES,p.getEyePosition());
        for(int i=1;i<=2;i++){
            Balance.guard(mob,false);
            mob.hurt(p.damageSources().playerAttack(p),3);
            t.assertTrue(Balance.state(mob).getInt("charges")==i,"guard "+i);
        }
        Balance.guard(mob,true);
        t.assertTrue(Balance.state(mob).getInt("shield")==60&&mob.getAbsorptionAmount()==8,"strong");
        t.assertTrue(Balance.strike(39,5).cost()==39&&Balance.strike(32,40).drain()==39&&Balance.strike(55,10).multiplier()==1.875f,"cost curve");
        t.succeed();
    }
    @GameTest(template="spellcheck")
    public static void pump(GameTestHelper t){
        var s=new ItemStack(Road.GOURD.get());
        var tank=new FluidTank(10000);tank.setFluid(new FluidStack(Fluids.LAVA,8700));
        Gourd.transfer(s,tank);
        t.assertTrue(tank.isEmpty(),"drain");
        var dest=new FluidTank(5000);
        s.getTag().putBoolean("Pour",true);
        Gourd.transfer(s,dest);Gourd.transfer(s,tank);
        t.assertTrue(dest.getFluidAmount()==5000&&tank.getFluidAmount()==3700,"mass conservation");
        s.getTag().putBoolean("Pour",false);
        Gourd.transfer(s,tank);
        var water=new FluidTank(1_000_000);water.setFluid(new FluidStack(Fluids.WATER,900_000));
        Gourd.transfer(s,water);Gourd.transfer(s,water);
        t.assertTrue(Gourd.stored(s)==512000&&water.getFluidAmount()==391700,"mixed-fluid limit or partial drain");
        var old=new ItemStack(Road.GOURD.get());
        old.getOrCreateTagElement("Fluids").putInt("minecraft:water",530000);
        old.getTag().putString("Selected","minecraft:water");
        Gourd.transfer(old,water);
        t.assertTrue(Gourd.stored(old)==530000&&water.getFluidAmount()==391700,"legacy overflow");
        old.getTag().putBoolean("Pour",true);Gourd.transfer(old,water);
        var infinite=new ItemStack(Road.CREATIVE_GOURD.get());
        Gourd.transfer(infinite,water);
        t.assertTrue(water.isEmpty()&&Gourd.stored(old)==0&&Gourd.stored(infinite)==921700,"creative drain");
        t.succeed();
    }
    @GameTest(template="spellcheck")
    public static void cargo(GameTestHelper t){
        var p=player(t);var l=t.getLevel();
        var s=new ItemStack(Road.STAMP.get());
        var a=t.absolutePos(new BlockPos(4,3,3));var b=a.east(4);
        l.setBlockAndUpdate(b.south(),Blocks.AIR.defaultBlockState());
        l.setBlockAndUpdate(a,Blocks.CHEST.defaultBlockState());
        ((ChestBlockEntity)l.getBlockEntity(a)).setItem(5,new ItemStack(Items.GOLD_INGOT,7));
        t.assertTrue(Stamp.pack(p,s,a,a)&&l.isEmptyBlock(a),"packed");
        l.setBlockAndUpdate(b,Blocks.GLASS.defaultBlockState());
        t.assertTrue(!Stamp.place(p,s,b,Rotation.NONE),"occupied");
        t.assertTrue(l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new AABB(a).inflate(1),d->d.getItem().is(Items.GOLD_INGOT)).isEmpty(),"no extra drop");
        t.assertTrue(Stamp.place(p,s,b.south(),Rotation.CLOCKWISE_90),"restore at "+b.south()+" "+l.getBlockState(b.south()));
        t.assertTrue(!Stamp.place(p,s,b.north(),Rotation.NONE),"double restoration");
        t.assertTrue(((ChestBlockEntity)l.getBlockEntity(b.south())).getItem(5).getCount()==7,"inventory");
        t.succeed();
    }
    @GameTest(template="spellcheck")
    public static void tradeRoadCombat(GameTestHelper t){
        var p=player(t);p.moveTo(t.absolutePos(new BlockPos(3,3,3)),0,0);
        var victim=t.spawn(ModEntities.ARBITER.get(),3,3,6);
        victim.setNoAi(true);
        QiManager.setMaxQi(victim,100,true);
        Balance.state(victim).putInt("shield",12);
        Balance.fist(p);
        t.assertTrue(QiManager.getQi(victim)==87&&Balance.state(victim).getInt("shield")==0,"25 through, 12 reserve, 13 real");
        t.assertTrue(Balance.state(victim).getLong("sealed")==p.level().getGameTime()+300,"seal follows drain");
        var book=new ItemStack(ModItems.SEVEN_STAR_SCROLL.get());
        SevenStarScrollHelper.setSkill(book,0,"series:balance");
        p.setItemInHand(InteractionHand.MAIN_HAND,book);
        SkillManager.grantSkillDirect(p,"balance");
        SkillManager.castSlot(p,0,SkillRank.NORMAL);
        t.assertTrue(!Balance.state(p).getBoolean("combo") && Balance.state(p).contains("ready"),"no shield, normal only");
        victim.invulnerableTime=0;
        p.attack(victim);
        t.assertTrue(QiManager.getQi(p)==52 && QiManager.getQi(victim)==57,"normal cost and drain");
        victim.invulnerableTime=0;
        p.attack(victim);
        t.assertTrue(QiManager.getQi(p)==52 && QiManager.getQi(victim)==57,"one hit only");
        t.succeed();
    }
    @GameTest(template="spellcheck")
    public static void cargoCart(GameTestHelper t){
        var p=player(t);
        var l=t.getLevel();
        var stamp=new ItemStack(Road.STAMP.get());
        p.setItemInHand(InteractionHand.MAIN_HAND,stamp);
        var cart=t.spawn(EntityType.CHEST_MINECART,5,3,4);
        cart.setItem(3,new ItemStack(Items.EMERALD,9));
        var box=cart.getBoundingBox().inflate(1);
        Stamp.ride(new net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract(p,InteractionHand.MAIN_HAND,cart));
        t.assertTrue(cart.isRemoved()&&l.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,box,
                d->d.getItem().is(Items.EMERALD)).isEmpty(),"no scattered cargo");
        var q=t.absolutePos(new BlockPos(9,3,5));
        t.assertTrue(Stamp.place(p,stamp,q,Rotation.NONE),"unpack vehicle");
        var restored=l.getEntitiesOfClass(net.minecraft.world.entity.vehicle.MinecartChest.class,new AABB(q).inflate(1));
        t.assertTrue(restored.size()==1 && restored.get(0).getItem(3).getCount()==9,"restored cargo");
        t.succeed();
    }
    @GameTest(template="spellcheck")
    public static void valve(GameTestHelper t){
        var l=t.getLevel();
        var q=t.absolutePos(new BlockPos(5,3,6));
        var tank=com.example.examplemod.workshop.Workshop.TANK.get();
        var state=Road.VALVE.get().defaultBlockState();
        l.setBlockAndUpdate(q,state);
        for(var at:List.of(q.above(),q.north(),q.south()))l.setBlockAndUpdate(at,tank.defaultBlockState());
        var input=((com.example.examplemod.workshop.Reservoir)l.getBlockEntity(q.above())).tank;
        var north=((com.example.examplemod.workshop.Reservoir)l.getBlockEntity(q.north())).tank;
        var south=((com.example.examplemod.workshop.Reservoir)l.getBlockEntity(q.south())).tank;
        input.setFluid(new FluidStack(Fluids.WATER,800));
        state.tick(l,q,l.random);
        l.setBlockAndUpdate(q.east(),Blocks.REDSTONE_BLOCK.defaultBlockState());
        state.tick(l,q,l.random);
        t.assertTrue(north.getFluidAmount()==250&&south.getFluidAmount()==250&&input.getFluidAmount()==300,"both outputs");
        south.setFluid(new FluidStack(Fluids.LAVA,1000));
        state.tick(l,q,l.random);
        t.assertTrue(input.getFluidAmount()==300,"reject mismatched fluid");
        t.succeed();
    }
    @GameTest(template="spellcheck")
    public static void gear(GameTestHelper t){
        var l=t.getLevel();
        var boots=new ItemStack(Items.GOLDEN_BOOTS);
        boots.setDamageValue(11);
        boots.enchant(net.minecraft.world.item.enchantment.Enchantments.ALL_DAMAGE_PROTECTION,3);
        var inv=new SimpleContainer(new ItemStack(Road.SHORE.get()),boots,new ItemStack(com.example.examplemod.workshop.Workshop.STEEL.get()));
        var recipe=l.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.SMITHING,inv,l).orElseThrow();
        var result=recipe.assemble(inv,l.registryAccess());
        t.assertTrue(result.is(Road.BOOTS.get())&&result.getDamageValue()==11&&result.isEnchanted(),"preserve gear data");
        var trim=new SimpleContainer(new ItemStack(Road.TRIM.get()),result,new ItemStack(Items.AMETHYST_SHARD));
        var styled=l.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.SMITHING,trim,l).orElseThrow().assemble(trim,l.registryAccess());
        t.assertTrue(styled.is(Road.BOOTS.get())&&styled.getTag().contains("Trim"),"balance trim");
        t.succeed();
    }
    @GameTest(template="spellcheck")
    public static void netherSites(GameTestHelper t){
        var l=t.getLevel().getServer().getLevel(Level.NETHER);
        for(String key:List.of("balance_foundry","three_basin_sluice","chain_waystation","tilted_depot")){
            var id=ResourceLocation.fromNamespaceAndPath("sevenstars",key);
            t.assertTrue(l.findNearestMapStructure(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.STRUCTURE,id),BlockPos.ZERO,3,false)!=null,key);
            var center=RoadMap.find(l,BlockPos.ZERO,key);
            t.assertTrue(center!=null && center.getY()>25 && center.getY()<120,"site height "+key);
            l.getChunkAt(center);
            var start=l.structureManager().getStructureWithPieceAt(center,net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.STRUCTURE,id));
            t.assertTrue(start.isValid(),"actual generated site "+key);
            for(int i=0;i<3;i++)l.getStructureManager().get(ResourceLocation.fromNamespaceAndPath("sevenstars",key+"_"+i)).orElseThrow();
        }
        t.succeed();
    }
}
