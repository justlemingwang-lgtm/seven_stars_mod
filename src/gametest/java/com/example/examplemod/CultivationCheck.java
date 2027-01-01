package com.example.examplemod;

import com.example.examplemod.disorder.DisorderCombat;
import com.example.examplemod.hunt.Hunt;
import com.example.examplemod.qi.QiEvents;
import com.example.examplemod.qi.QiManager;
import com.example.examplemod.light.Radiance;
import com.example.examplemod.registry.*;
import com.example.examplemod.skill.*;
import com.example.examplemod.workshop.*;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.*;
import net.minecraft.world.item.alchemy.*;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.*;
import net.minecraftforge.common.Tags;
import net.minecraftforge.common.brewing.BrewingRecipeRegistry;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.gametest.*;
import net.minecraftforge.registries.ForgeRegistries;
import java.util.UUID;

@GameTestHolder("sevenstars")
@PrefixGameTestTemplate(false)
public class CultivationCheck {
    @GameTest(template = "spellcheck")
    public static void irrigation(GameTestHelper t) {
        var l = t.getLevel();
        var center = t.absolutePos(new BlockPos(2,2,2));
        var crop = center.offset(4,2,3);
        l.setBlockAndUpdate(center.above(), Workshop.CONDENSER.get().defaultBlockState());
        var tank = ((Reservoir)l.getBlockEntity(center.above())).tank;
        tank.fill(new FluidStack(LiquidQi.SOURCE.get(), 20), IFluidHandler.FluidAction.EXECUTE);
        l.setBlockAndUpdate(crop.below(), Cultivation.FIELD.get().defaultBlockState().setValue(FarmBlock.MOISTURE,7));
        l.setBlockAndUpdate(crop, Blocks.WHEAT.defaultBlockState());
        t.assertTrue(l.getBlockState(crop.below()).canSustainPlant(l,crop.below(),net.minecraft.core.Direction.UP,
                (CropBlock)Blocks.WHEAT), "magical farmland does not support wheat");
        for (var engine : new Block[]{Cultivation.ENGINE.get(), Cultivation.RAPID.get()}) {
            var state = engine.defaultBlockState();
            l.setBlockAndUpdate(center,state);
            int before = tank.getFluidAmount();
            l.setBlockAndUpdate(center.west(),Blocks.REDSTONE_BLOCK.defaultBlockState());
            state.tick(l,center,l.random);
            t.assertTrue(tank.getFluidAmount()==before,"powered engine ran");
            l.removeBlock(center.west(),false);
            state.tick(l,center,l.random);
            t.assertTrue(tank.getFluidAmount()==before-(engine==Cultivation.ENGINE.get()?2:1),"wrong engine rate");
        }
        l.setBlockAndUpdate(crop, Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE,7));
        l.getBlockState(center).tick(l,center,l.random);
        t.assertTrue(tank.getFluidAmount()==17,"mature wheat wasted fuel");
        t.succeed();
    }

    @GameTest(template = "spellcheck")
    public static void resources(GameTestHelper t) {
        var l = t.getLevel();
        t.assertTrue(new ItemStack(Radiance.INGOT.get()).is(Tags.Items.INGOTS)
                && new ItemStack(Cultivation.NUGGET.get()).is(Tags.Items.NUGGETS)
                && new ItemStack(Cultivation.SOLAR.get()).is(Tags.Items.STORAGE_BLOCKS)
                && new ItemStack(Hunt.NUGGET.get()).is(Tags.Items.NUGGETS), "missing metal tags");
        for (String id : new String[]{"holy_lamp","absorber","consumer","qi_helmet","cooldown_chestplate"})
            t.assertTrue(l.getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath("sevenstars",id)).isEmpty(),id);
        var at = t.absolutePos(new BlockPos(3,1,3));
        var tool = new ItemStack(Items.NETHERITE_PICKAXE);
        var lamp = ModBlocks.SOUL_CALMING_LAMP.get().defaultBlockState();
        t.assertTrue(Block.getDrops(lamp,l,at,null,null,tool).isEmpty(),"plain pick dropped lamp");
        tool.enchant(Enchantments.SILK_TOUCH,1);
        t.assertTrue(!Block.getDrops(lamp,l,at,null,null,tool).isEmpty(),"silk pick failed");
        t.assertTrue(Block.getDrops(Radiance.LAMP.get().defaultBlockState(),l,at,null,null,tool).isEmpty(),"holy lamp dropped");
        var fruit = new ItemStack(Hunt.FRUIT.get());
        var bottle = PotionUtils.setPotion(new ItemStack(Items.POTION),Potions.AWKWARD);
        var out = BrewingRecipeRegistry.getOutput(bottle,fruit);
        t.assertTrue(PotionUtils.getPotion(out)==ModPotions.ARCANE_POWER.get(),"fruit brewing");
        t.assertTrue(PotionUtils.getPotion(BrewingRecipeRegistry.getOutput(out,new ItemStack(Items.GLOWSTONE_DUST)))
                ==ModPotions.STRONG_ARCANE_POWER.get(),"glowstone brewing");
        t.succeed();
    }

    @GameTest(template = "spellcheck")
    public static void ranks(GameTestHelper t) {
        var p = FakePlayerFactory.get(t.getLevel(),new GameProfile(UUID.randomUUID(),"EarlyRanks"));
        p.moveTo(t.absolutePos(new BlockPos(2,1,2)),0,0);
        var scroll = new ItemStack(ModItems.SEVEN_STAR_SCROLL.get());
        p.setItemInHand(InteractionHand.MAIN_HAND,scroll);
        SkillManager.grantSkillDirect(p,"chop");
        SevenStarScrollHelper.setSkill(scroll,0,"chop");
        com.example.examplemod.qi.QiManager.setMaxQi(p,100,true);
        SkillManager.castSlot(p,0,SkillRank.MEDIUM);
        var data = SkillManager.getData(p).orElseThrow();
        t.assertTrue(data.isOnCooldown("chop_double",p.level().getGameTime()),"old scroll rank routing");
        for (var series : new SkillSeries[]{SkillSeries.HOUND_CLAW,SkillSeries.PEGASUS,SkillSeries.ICE_DIPPER})
            for (var rank : new SkillRank[]{SkillRank.MEDIUM,SkillRank.ULTIMATE})
                t.assertTrue(SkillRegistry.getBySeriesRank(series,rank).orElseThrow() instanceof EarlyArt,"missing art");
        t.succeed();
    }

    @GameTest(template = "spellcheck", timeoutTicks = 225)
    public static void fieldwork(GameTestHelper t) {
        var l = t.getLevel();
        var p = FakePlayerFactory.get(l,new GameProfile(UUID.randomUUID(),"Fieldwork"));
        var origin = t.absolutePos(new BlockPos(3,1,2)).atY(180);
        p.moveTo(origin,0,0);
        var mature = origin.east(2);
        for (var pos : new BlockPos[]{mature,mature.south()}) {
            l.setBlockAndUpdate(pos.below(),Blocks.FARMLAND.defaultBlockState());
            l.setBlockAndUpdate(pos,Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE,pos.equals(mature)?7:3));
        }
        t.assertTrue(l.getBlockState(mature).is(Blocks.WHEAT) && l.getBlockState(mature.south()).is(Blocks.WHEAT)
                && l.getBlockState(mature.south()).canSurvive(l,mature.south()), "wheat fixture before harvest "+l.getBlockState(mature)+" light "+l.getRawBrightness(mature,0));
        t.assertTrue(p.mayBuild() && l.mayInteract(p,mature), "test field protected "+mature);
        Fieldwork.harvest(p);
        t.assertTrue(l.isEmptyBlock(mature) && l.getBlockState(mature.south()).is(Blocks.WHEAT),"harvest returned "+l.getBlockState(mature)+" / "+l.getBlockState(mature.south()));
        var wall = origin.south(3).above();
        l.setBlockAndUpdate(wall,Blocks.OBSIDIAN.defaultBlockState());
        l.setBlockAndUpdate(wall.east(),Blocks.CHEST.defaultBlockState());
        l.setBlockAndUpdate(wall.west(),Blocks.BEDROCK.defaultBlockState());
        l.setBlockAndUpdate(wall.above(),Blocks.DIAMOND_ORE.defaultBlockState());
        var scroll = new ItemStack(ModItems.SEVEN_STAR_SCROLL.get());
        p.setItemInHand(InteractionHand.MAIN_HAND,scroll);
        SkillManager.grantSkillDirect(p,"chop");
        SevenStarScrollHelper.setSkill(scroll,0,"chop");
        com.example.examplemod.qi.QiManager.setMaxQi(p,100,true);
        var tool = new ItemStack(Items.NETHERITE_PICKAXE);
        int ticks = Fieldwork.miningTicks(p,wall,l.getBlockState(wall),tool);
        t.assertTrue(ticks > 100 && ticks < 167,"obsidian mining speed");
        SkillManager.castSlot(p,0,SkillRank.ULTIMATE);
        t.assertTrue(Fieldwork.mining(p) && l.getBlockState(wall).is(Blocks.OBSIDIAN), "missing work delay");
        t.runAfterDelay(ticks-1, () -> {
            Fieldwork.advance(p);
            t.assertTrue(!l.isEmptyBlock(wall), "mined too soon");
        });
        t.runAfterDelay(ticks+1, () -> {
            Fieldwork.advance(p);
            t.assertTrue(l.isEmptyBlock(wall) && l.isEmptyBlock(wall.above()),"netherite harvest level");
            t.assertTrue(l.getBlockState(wall.east()).is(Blocks.CHEST) && l.getBlockState(wall.west()).is(Blocks.BEDROCK)
                    && p.getMainHandItem().is(ModItems.SEVEN_STAR_SCROLL.get()), "mining damaged container, bedrock or held item");
            t.assertTrue(com.example.examplemod.qi.QiManager.getQi(p)==92,"charged per block");
            for (var at : new BlockPos[]{mature.below(),mature.south(),mature.south().below(),wall.east(),wall.west()})
                l.removeBlock(at,false);
            t.succeed();
        });
    }

    @GameTest(template = "spellcheck", batch = "rematch")
    public static void dragonRematch(GameTestHelper t) {
        var l = t.getLevel();
        var pos = t.absolutePos(new BlockPos(3,2,3));
        var p = FakePlayerFactory.get(l,new GameProfile(UUID.randomUUID(),"Rematch"));
        p.moveTo(pos.south(),0,0);
        l.setBlockAndUpdate(pos,ModBlocks.AZURE_SOUL_CONTAINER.get().defaultBlockState());
        var heart = (com.example.examplemod.block.AzureSoulContainerBlockEntity)l.getBlockEntity(pos);
        for(int i=-3;i<=3;i++) l.setBlockAndUpdate(pos.offset(i,0,2),
                ModBlocks.AZURE_SEAL_CHAIN.get().defaultBlockState().setValue(com.example.examplemod.block.AzureSealChainBlock.BROKEN,true));
        var tag = heart.saveWithoutMetadata();
        tag.putBoolean("Summoned",true);
        heart.load(tag);
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(ModItems.AZURE_DRAGON_SCALE.get(),2));
        t.assertTrue(!heart.challenge(p,InteractionHand.MAIN_HAND),"rematch before victory");
        heart.victory();
        t.assertTrue(l.getBlockState(pos.above()).is(Radiance.REMATCH.get()),"missing dragon beacon");
        heart.load(heart.saveWithoutMetadata());
        t.assertTrue(heart.challenge(p,InteractionHand.MAIN_HAND) && !heart.challenge(p,InteractionHand.MAIN_HAND)
                && p.getMainHandItem().getCount()==1 && l.isEmptyBlock(pos.above()),"dragon rematch duplicated or not saved");
        heart.resetForDebug();
        t.succeed();
    }

    @GameTest(template = "spellcheck")
    public static void arcaneDamage(GameTestHelper t) {
        var l = t.getLevel();
        var p = FakePlayerFactory.get(l,new GameProfile(UUID.randomUUID(),"MagicDamage"));
        p.moveTo(t.absolutePos(new BlockPos(2,1,2)),0,0);
        var cow = t.spawn(net.minecraft.world.entity.EntityType.COW,3,1,2);
        p.addEffect(new MobEffectInstance(ModPotions.ARCANE_POWER.get().getEffects().get(0)));
        SkillManager.applySkillDamage(p,cow,5);
        t.assertTrue(Math.abs(cow.getHealth()-4.75f)<.01,"Arcane Power I should grant 5%");
        cow.discard();
        p.addEffect(new MobEffectInstance(ModPotions.STRONG_ARCANE_POWER.get().getEffects().get(0)));
        var target=t.spawn(net.minecraft.world.entity.EntityType.COW,4,1,2);
        target.hurt(p.damageSources().indirectMagic(p,p),5);
        t.assertTrue(Math.abs(target.getHealth()-4.5f)<.01,"Arcane Power II should grant 10% once");
        target.discard();
        p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST,new ItemStack(ModItems.COOLDOWN_CHESTPLATE.get()));
        t.assertTrue(!SkillManager.hasCooldownOverride(p),"survival test chestplate");
        p.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(ModItems.CONSUMER.get()));
        t.assertTrue(ModItems.CONSUMER.get().use(l,p,InteractionHand.MAIN_HAND).getResult()==net.minecraft.world.InteractionResult.FAIL,
                "survival test tool");
        t.succeed();
    }

    @GameTest(template = "spellcheck", batch = "isolatedAzure")
    public static void archmageEightfold(GameTestHelper t) {
        var p = FakePlayerFactory.get(t.getLevel(), new GameProfile(UUID.randomUUID(), "AzurePower"));
        var start = t.absoluteVec(new net.minecraft.world.phys.Vec3(7.5, 1, 5.5));
        p.moveTo(start.x, start.y, start.z, 0, 0);
        for (var type : ArmorItem.Type.values()) {
            var id = ResourceLocation.fromNamespaceAndPath("sevenstars", "archmage_" + type.getName());
            p.setItemSlot(type.getSlot(), new ItemStack(ForgeRegistries.ITEMS.getValue(id)));
        }
        new ItemStack(Hunt.FRUIT.get()).finishUsingItem(t.getLevel(), p);
        QiManager.syncGolden(p);
        t.assertTrue(QiManager.getMaxQi(p) == 120, "Mana Fruit cap");
        // This fake player is not in the server tick list. Sample one regeneration pulse per tier.
        QiManager.setQi(p, 0);
        p.tickCount = 20;
        QiEvents.onLivingTick(new LivingEvent.LivingTickEvent(p));
        t.assertTrue(QiManager.getQi(p) == 4, "Natural regeneration changed");
        p.addEffect(new MobEffectInstance(ModPotions.QI_SURGE.get().getEffects().get(0)));
        p.tickCount = 40;
        QiEvents.onLivingTick(new LivingEvent.LivingTickEvent(p));
        t.assertTrue(QiManager.getQi(p) == 4 + 6, "Qi Surge I should recover six");
        p.addEffect(new MobEffectInstance(ModPotions.STRONG_QI_SURGE.get().getEffects().get(0)));
        p.tickCount = 60;
        QiEvents.onLivingTick(new LivingEvent.LivingTickEvent(p));
        t.assertTrue(QiManager.getQi(p) == 4 + 6 + 7, "Qi Surge II should recover seven");
        p.addEffect(new MobEffectInstance(ModPotions.STRONG_ARCANE_POWER.get().getEffects().get(0)));
        var boss = t.spawn(DisorderCombat.SENTINEL.get(), new net.minecraft.world.phys.Vec3(7.5, 1, 8.5));
        boss.setNoAi(true);
        // Keep the training target in the arc for the entire damage measurement.
        boss.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
        QiManager.setMaxQi(boss, 140, true);
        var scroll = new ItemStack(ModItems.SEVEN_STAR_SCROLL.get());
        SevenStarScrollHelper.setSkill(scroll, 0, SkillEntryHelper.seriesEntry(SkillSeries.AZURE_DRAGON));
        p.getInventory().setItem(0, scroll);
        SkillManager.grantSkillDirect(p, SkillRegistry.AZURE_CLEAVE);
        QiManager.setQi(p, 120);
        SkillManager.castSlot(p, 0, SkillRank.ULTIMATE);
        t.assertTrue(QiManager.getQi(p) == 30, "Eightfold must still cost 90 Qi");
        t.runAfterDelay(8, () -> t.assertTrue(QiManager.getQi(boss) == 50, "First hit drains 90 Qi"));
        t.runAfterDelay(50, () -> {
            float damage = boss.getMaxHealth() - boss.getHealth();
            t.assertTrue(Math.abs(damage - 71.28f) < .01f, "Buffed Eightfold damage " + damage);
            t.assertTrue(boss.hasEffect(ModEffects.ARMOR_BREAK.get()) && QiManager.getQi(boss) >= 50,
                    "Eightfold should break armor and drain only once");
            t.succeed();
        });
    }
}
