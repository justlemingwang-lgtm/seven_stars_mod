package com.example.examplemod;

import com.example.examplemod.block.AzureSealChainBlock;
import com.example.examplemod.block.SoulCalmingLampBlock;
import com.example.examplemod.entity.AzureEchoEntity;
import com.example.examplemod.entity.SkillEffectEntity;
import com.example.examplemod.registry.ModEffects;
import com.example.examplemod.registry.ModItems;
import com.example.examplemod.skill.SevenStarScrollHelper;
import com.example.examplemod.skill.SkillEntryHelper;
import com.example.examplemod.skill.SkillManager;
import com.example.examplemod.skill.SkillRank;
import com.example.examplemod.skill.SkillRegistry;
import com.example.examplemod.skill.SkillSeries;
import com.mojang.authlib.GameProfile;
import java.util.UUID;
import com.example.examplemod.qi.QiManager;
import com.example.examplemod.registry.ModBlocks;
import com.example.examplemod.registry.ModEntities;
import com.example.examplemod.skill.impl.ChopSkill;
import com.example.examplemod.skill.impl.LightWaveSkill;
import com.example.examplemod.skill.impl.SixMeridianSwordSkill;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

/** Run with gradlew runGameTestServer. The template is a 16 x 16 stone floor. */
@GameTestHolder("sevenstars")
@PrefixGameTestTemplate(false)
public class SpellCheck {
    private static Mob target(GameTestHelper test, double x, double z) {
        Mob mob = test.spawn(EntityType.IRON_GOLEM, new Vec3(x, 1, z));
        mob.setNoAi(true);
        QiManager.setQi(mob, 100);
        return mob;
    }

    @GameTest(template = "spellcheck")
    public static void iceEconomy(GameTestHelper test) {
        var player = FakePlayerFactory.get(test.getLevel(), new GameProfile(UUID.randomUUID(), "FrostCost"));
        var origin = test.absoluteVec(new Vec3(3.5, 1, 3.5));
        player.moveTo(origin.x, origin.y, origin.z, 0, 0);
        var scroll = new net.minecraft.world.item.ItemStack(ModItems.SEVEN_STAR_SCROLL.get());
        player.getInventory().setItem(5, scroll);
        SkillManager.grantSkillDirect(player, SkillRegistry.ICE_DIPPER_SHOT);
        SevenStarScrollHelper.setSkill(scroll, 0, SkillEntryHelper.seriesEntry(SkillSeries.ICE_DIPPER));
        var foe = target(test, 3.5, 7);
        int price = Config.iceDipperQiCost;
        QiManager.setQi(player, price - 1);
        SkillManager.castSlot(player, 0);
        test.assertTrue(QiManager.getQi(player) == price - 1, "Underfunded cast");
        QiManager.setQi(player, price);
        SkillManager.castSlot(player, 0);
        test.assertTrue(QiManager.getQi(player) == 0 && player.isAlive(), "Ice must consume its displayed cost");
        test.runAfterDelay(9, () -> {
            test.assertTrue(Math.abs(foe.getHealth() - (100 - Config.iceDipperMaxDamage)) < .01 && QiManager.getQi(foe) == 100 - Config.iceDipperDrainQi
                    && foe.hasEffect(ModEffects.QI_EXHAUSTION.get()), "Charged ice damage / drain");
            test.succeed();
        });
    }

    @GameTest(template = "spellcheck", timeoutTicks = 80)
    public static void combat(GameTestHelper test) {
        ServerPlayer player = FakePlayerFactory.get(test.getLevel(), new GameProfile(UUID.randomUUID(), "SixBlades"));
        Vec3 from = test.absoluteVec(new Vec3(2.5, 1, 2.5));
        player.moveTo(from.x, from.y, from.z, 0, 0);
        player.setYHeadRot(0);
        Mob foe = target(test, 2.5, 4.3);
        new SixMeridianSwordSkill().cast(player);
        int[] hits = {0};
        float[] last = {foe.getHealth()};
        for (int tick = 1; tick <= 16; tick++) {
            test.runAfterDelay(tick, () -> {
                if (foe.getHealth() < last[0]) hits[0]++;
                last[0] = foe.getHealth();
            });
        }
        test.runAfterDelay(17, () -> {
            test.assertTrue(hits[0] == 6, "Expected six distinct damage ticks, got " + hits[0]);
            test.assertTrue(Math.abs(foe.getHealth() - (100 - Config.sixMeridianSwordDamage)) < 0.01, "Incorrect total volley damage");
            test.assertTrue(QiManager.getQi(foe) == 100 - Config.sixMeridianSwordDrainQi, "Expected a single Qi drain");
            foe.discard();
            checkBeam(test, player);
            checkImpacts(test, player);
        });
    }

    private static void checkBeam(GameTestHelper test, ServerPlayer player) {
        Mob far = target(test, 2.5, 8.6);
        LightWaveSkill beam = new LightWaveSkill();
        beam.cast(player);
        test.assertTrue(far.getHealth() == 100, "Beam exceeded five blocks");
        Mob near = target(test, 2.5, 7.3);
        test.setBlock(2, 2, 4, Blocks.STONE);
        beam.cast(player);
        test.assertTrue(near.getHealth() == 100, "Beam crossed solid wall");
        test.setBlock(2, 2, 4, ModBlocks.SOUL_CALMING_LAMP.get());
        beam.cast(player);
        test.assertTrue(test.getLevel().getBlockState(test.absolutePos(new BlockPos(2, 2, 4)))
                .getValue(SoulCalmingLampBlock.ACTIVE), "Beam did not light lamp");
        test.setBlock(2, 2, 4, Blocks.AIR);
        beam.cast(player);
        test.assertTrue(QiManager.getQi(near) == 100 - Config.lightWaveDrainQi, "Missing beam drain");
        test.assertTrue(Math.abs(near.getHealth() - (100 - Config.lightWaveDamage)) < .01, "Beam missed close target");
        test.assertTrue(far.getHealth() == 100, "Beam pierced target");
    }

    private static void checkImpacts(GameTestHelper test, ServerPlayer player) {
        var level = test.getLevel();
        test.setBlock(2, 2, 4, ModBlocks.AZURE_SEAL_CHAIN.get());
        QiManager.setQi(player, 100);
        var scroll = new net.minecraft.world.item.ItemStack(ModItems.SEVEN_STAR_SCROLL.get());
        player.getInventory().setItem(5, scroll);
        SkillManager.grantSkillDirect(player, SkillRegistry.SIX_MERIDIAN_SWORD);
        SevenStarScrollHelper.setSkill(scroll, 0, SkillRegistry.SIX_MERIDIAN_SWORD);
        SkillManager.castSlot(player, 0);
        test.assertTrue(QiManager.getQi(player) == 100 - Config.sixMeridianSwordQiCost, "Six swords must charge once");
        Mob left = target(test, 6.1, 8.5);
        Mob right = target(test, 8.9, 8.5);
        Mob outside = target(test, 7.5, 10.2);
        var gold = ModEntities.GOLDEN_FINGER_PROJECTILE.get().create(level);
        gold.setOwner(player);
        gold.setPos(test.absoluteVec(new Vec3(7.5, 4, 8.5)));
        gold.setSkillValues((float) Config.goldenFingerDamage, Config.goldenFingerRange, Config.goldenFingerDrainQi);
        gold.setDeltaMovement(0, -1, 0);
        level.addFreshEntity(gold);
        test.runAfterDelay(17, () -> {
            test.assertTrue(level.getBlockState(test.absolutePos(new BlockPos(2, 2, 4)))
                    .getValue(AzureSealChainBlock.BROKEN), "Volley did not break chain");
            test.assertTrue(Math.abs(left.getHealth() - (100 - Config.goldenFingerDamage)) < .01
                    && Math.abs(right.getHealth() - (100 - Config.goldenFingerDamage)) < .01 && outside.getHealth() == 100,
                    "Gold spike should hit at 1.4 blocks and miss at 1.7");
            test.assertTrue(QiManager.getQi(player) == 100, "Seal did not refund the volley");
            test.assertTrue(QiManager.getQi(left) == 100 - Config.goldenFingerDrainQi && QiManager.getQi(right) == 100 - Config.goldenFingerDrainQi, "Wrong area drain");
            Mob victim = target(test, 2.5, 3.9);
            new ChopSkill().cast(player);
            test.assertTrue(QiManager.getQi(victim) == 90, "Missing chop drain");
            test.assertTrue(victim.getHealth() == 96, "Missing chop damage");
            test.assertTrue(level.getEntitiesOfClass(SkillEffectEntity.class, player.getBoundingBox().inflate(5))
                    .stream().anyMatch(f -> f.art() == SkillEffectEntity.Art.CHOP), "Missing chop animation");
            test.succeed();
        });
    }

    @GameTest(template = "spellcheck", timeoutTicks = 245)
    public static void dragon(GameTestHelper test) {
        ServerPlayer caster = FakePlayerFactory.get(test.getLevel(), new GameProfile(UUID.randomUUID(), "AzureTest"));
        Vec3 from = test.absoluteVec(new Vec3(7.5, 1, 5.5));
        caster.moveTo(from.x, from.y, from.z, 0, 0);
        Mob front = target(test, 7.5, 8);
        Mob rear = target(test, 7.5, 3);
        SkillRegistry.getBySeriesRank(SkillSeries.AZURE_DRAGON, SkillRank.NORMAL).orElseThrow().cast(caster);
        test.runAfterDelay(11, () -> {
            test.assertTrue(front.getHealth() == 90 && rear.getHealth() == 100, "Expected one forward cleave");
            test.assertTrue(QiManager.getQi(front) == 78, "Cleave drain must equal cost");
            front.invulnerableTime = 0;
            SkillRegistry.getBySeriesRank(SkillSeries.AZURE_DRAGON, SkillRank.MEDIUM).orElseThrow().cast(caster);
            test.assertTrue(!AzureEchoEntity.locked(caster) && rear.getHealth() == 100, "Early sweep");
        });
        int[] tailHits = {0};
        float[] lastHp = {90};
        for (int t = 40; t <= 60; ++t) {
            test.runAfterDelay(t, () -> {
                if (front.getHealth() < lastHp[0]) tailHits[0]++;
                lastHp[0] = front.getHealth();
            });
        }
        test.runAfterDelay(38, () -> {
            test.assertTrue(front.hasEffect(ModEffects.TREMBLING.get()) && !rear.hasEffect(ModEffects.TREMBLING.get()), "Opening cut should only tremble targets in front");
            test.assertTrue(front.getHealth() == 90 && rear.getHealth() == 100, "Sweep hit before the turn finished");
        });
        test.runAfterDelay(61, () -> {
            test.assertTrue(QiManager.getQi(front) >= 20 && QiManager.getQi(front) < 40
                    && QiManager.getQi(rear) >= 42 && QiManager.getQi(rear) < 56, "Tail drain per target");
            test.assertTrue(tailHits[0] == 3, "Expected three distinct tail impacts");
            test.assertTrue(front.getHealth() == 82 && rear.getHealth() == 92, "Breath started before ascent ended");
            test.assertTrue(AzureEchoEntity.locked(caster) && rear.hasEffect(ModEffects.TREMBLING.get())
                    && front.hasEffect(ModEffects.TREMBLING.get()), "Sweep should root caster and tremble both victims");
            test.assertTrue(!AzureEchoEntity.cast(caster, SkillRank.NORMAL), "Cleave interrupted breath");
        });
        test.runAfterDelay(131, () -> {
            test.assertTrue(QiManager.getQi(front) >= 20 && QiManager.getQi(front) < 50, "Breath drained twice");
            test.assertTrue(front.getHealth() == 52 && rear.hasEffect(ModEffects.TREMBLING.get()), "Tremble should cover the last pulse");
        });
        test.runAfterDelay(142, () -> {
            test.assertTrue(front.getHealth() == 52 && rear.getHealth() == 92, "Expected six forward breath pulses");
            test.assertTrue(!AzureEchoEntity.busy(caster) && !rear.hasEffect(ModEffects.TREMBLING.get()), "Breath failed to expire");
            front.discard();
            rear.discard();
            Mob full = target(test, 6, 9);
            Mob partial = target(test, 9, 9);
            SkillRegistry.getBySeriesRank(SkillSeries.AZURE_DRAGON, SkillRank.ULTIMATE).orElseThrow().cast(caster);
            test.runAfterDelay(32, () -> {
                test.assertTrue(full.getHealth() == 64 && !full.hasEffect(ModEffects.ARMOR_BREAK.get()),
                        "Six strikes should not break armor");
                partial.setPos(test.absoluteVec(new Vec3(9, 1, 2)));
            });
            test.runAfterDelay(37, () -> test.assertTrue(full.getHealth() == 58
                    && full.hasEffect(ModEffects.ARMOR_BREAK.get()), "Seventh strike should break armor"));
            test.runAfterDelay(47, () -> {
                test.assertTrue(QiManager.getQi(full) >= 10 && QiManager.getQi(full) < 25, "Eightfold drain once");
                test.assertTrue(full.getHealth() == 52 && full.hasEffect(ModEffects.ARMOR_BREAK.get()), "Expected eight strikes");
                test.assertTrue(partial.getHealth() == 64 && !partial.hasEffect(ModEffects.ARMOR_BREAK.get()),
                        "The two targets' hit counts must not combine");
                full.discard();
                partial.discard();
                Mob weak = target(test, 7.5, 8);
                weak.setHealth(1);
                AzureEchoEntity.cast(caster, SkillRank.MEDIUM);
                test.runAfterDelay(50, () -> {
                    test.assertTrue(!weak.isAlive() && !AzureEchoEntity.busy(caster), "Lethal sweep should skip transformation");
                    test.succeed();
                });
            });
        });
    }
}
