package com.example.examplemod.relic;

import com.example.examplemod.Config;
import com.example.examplemod.registry.ModBlocks;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffects;
import com.example.examplemod.registry.ModEffects;
import com.example.examplemod.registry.ModEntities;
import com.example.examplemod.qi.QiManager;
import com.example.examplemod.skill.*;
import com.example.examplemod.stage2.QiDamageRules;
import com.example.examplemod.stage3.ArmorDisableManager;
import com.mojang.authlib.GameProfile;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayerFactory;
import top.theillusivec4.curios.api.CuriosApi;
import com.example.examplemod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

@GameTestHolder("sevenstars")
@PrefixGameTestTemplate(false)
public class RelicCheck {
    @GameTest(template = "spellcheck")
    public static void defenseKey(GameTestHelper test) {
        var p = FakePlayerFactory.get(test.getLevel(), new GameProfile(UUID.randomUUID(), "BowlKey"));
        var inv = CuriosApi.getCuriosInventory(p).resolve().orElseThrow();
        inv.setEquippedCurio(QiDamageRules.SLOT, 0, new ItemStack(ModItems.POTTERY_BOWL.get()));
        SkillManager.grantSkillDirect(p, RelicSkill.BOWL.id());
        test.assertTrue(SkillManager.findUsableScroll(p).isEmpty(), "Test requires no scroll");
        SkillManager.castDefense(p);
        test.assertTrue(BowlItem.guarding(p), "Defense key did not cast equipped spell");
        BowlItem.cancel(p);
        SkillManager.castDefense(p);
        test.assertTrue(!BowlItem.guarding(p), "Swapping inputs bypassed cooldown");
        test.succeed();
    }

    @GameTest(template = "spellcheck", timeoutTicks = 340)
    public static void unlimitedBond(GameTestHelper test) {
        var level = test.getLevel();
        var p = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "BondCheck"));
        var origin = test.absoluteVec(new Vec3(4.5, 1, 4.5));
        p.moveTo(origin.x, origin.y, origin.z, 0, 0);
        var a = test.spawn(EntityType.WITHER, new Vec3(4.5, 1, 8.5));
        var b = test.spawn(EntityType.WITHER, new Vec3(9.5, 1, 4.5));
        for (var boss : java.util.List.of(a,b)) {
            boss.setNoAi(true);
            boss.setInvulnerableTicks(0);
            boss.getAttribute(Attributes.ARMOR).setBaseValue(0);
            boss.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
            QiManager.setQi(boss, 100);
        }
        var previous = Config.ironChainBlacklist;
        try {
            Config.ironChainBlacklist = java.util.Set.of(ResourceLocation.fromNamespaceAndPath("minecraft", "wither"));
            ChainLinks.select(p);
        } finally {
            Config.ironChainBlacklist = previous;
        }
        ChainLinks.select(p);
        p.setYRot(-90);
        test.runAfterDelay(110, () -> test.assertTrue(ChainLinks.select(p) && ChainLinks.bind(p), "First hook expired or blacklist failed"));
        test.runAfterDelay(118, () -> test.assertTrue(a.getHealth() == 300 && b.getHealth() == 300, "Early pulse"));
        test.runAfterDelay(122, () -> test.assertTrue(a.getHealth() == 298.5F && b.getHealth() == 298.5F,
                "Expected 1.5 damage on tick 10, got " + a.getHealth() + "/" + b.getHealth()));
        test.runAfterDelay(294, () -> {
            test.assertTrue(a.getHealth() == 276 && b.getHealth() == 276,
                    "Boss damage must stop at 24 per end, got " + a.getHealth() + "/" + b.getHealth());
            test.assertTrue(a.hasEffect(MobEffects.GLOWING) && b.hasEffect(MobEffects.GLOWING), "Bond expired after damage window");
            b.setPos(a.getX()+18, a.getY(), a.getZ());
        });
        test.runAfterDelay(305, () -> {
            test.assertTrue(!a.hasEffect(MobEffects.GLOWING) && a.getHealth() == 276, "Distance break or duplicate damage");
            b.discard();
            test.succeed();
        });
    }

    @GameTest(template = "spellcheck")
    public static void warshipRewards(GameTestHelper test) {
        var level = test.getLevel();
        var p = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "RewardCheck"));
        for (int i = 0; i < 32; i++) {
            p.getInventory().clearContent();
            ShipTrial.reward(p);
            int iron = p.getInventory().countItem(Items.IRON_INGOT);
            test.assertTrue(iron >= 6 && iron <= 12, "Missing guaranteed iron");
            test.assertTrue(p.getInventory().items.stream().filter(item -> !item.isEmpty()).count() == 2, "Expected one bonus");
        }
        var pos = new BlockPos(7, 0, 14);
        test.setBlock(pos, ModBlocks.SHIP_SEAL.get());
        var trial = (ShipTrial) level.getBlockEntity(test.absolutePos(pos));
        var center = trial.center();
        level.setBlockAndUpdate(center, ModBlocks.SEALED_HULL.get().defaultBlockState());
        p.getPersistentData().put(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG, new net.minecraft.nbt.CompoundTag());
        p.getPersistentData().getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG)
                .putBoolean("sevenstars_azure_dragon_reward", true);
        p.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.POTTERY_BOWL.get()));
        p.setPos(Vec3.atBottomCenterOf(center.above()));
        trial.open(p);
        test.assertTrue(level.getBlockState(center).is(ModBlocks.TRIAL_ALTAR.get()) && !trial.saveWithoutMetadata().getBoolean("Armed"),
                "Entry should upgrade the old hold without auto-starting");
        trial.activate(p);
        test.assertTrue(trial.saveWithoutMetadata().getBoolean("Armed") && p.getMainHandItem().getCount() == 1,
                "Altar should activate without consuming the bowl");
        test.succeed();
    }

    @GameTest(template = "spellcheck")
    public static void captainAndChains(GameTestHelper test) {
        var level = test.getLevel();
        var pos = new BlockPos(7, 0, 15);
        test.setBlock(pos, ModBlocks.SHIP_SEAL.get());
        var trial = (ShipTrial) level.getBlockEntity(test.absolutePos(pos));
        var saved = trial.saveWithoutMetadata();
        saved.putInt("Wave", 1);
        trial.load(saved);
        var p = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "TrialRoster"));
        var progress = new net.minecraft.nbt.CompoundTag();
        progress.putBoolean("sevenstars_azure_dragon_reward", true);
        p.getPersistentData().put(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG, progress);
        p.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.POTTERY_BOWL.get()));
        p.setPos(Vec3.atBottomCenterOf(trial.center().above()));
        level.addNewPlayer(p);
        try {
            trial.activate(p);
            for (int tick = 0; tick < 70; tick++) trial.tick();
            var roster = trial.saveWithoutMetadata().getList("Roster", net.minecraft.nbt.Tag.TAG_COMPOUND);
            int mounts = 0, linked = 0;
            for (int i = 0; i < roster.size(); i++) {
                var row = roster.getCompound(i);
                var fighter = level.getEntity(row.getUUID("Mob"));
                test.assertTrue(fighter != null && fighter.getType() == EntityType.WITHER_SKELETON, "Expected wither skeleton");
                if (row.hasUUID("Mount")) {
                    mounts++;
                    var mount = level.getEntity(row.getUUID("Mount"));
                    test.assertTrue(mount != null && mount.getType() == EntityType.HOGLIN
                            && fighter.getVehicle() == mount && fighter.hasCustomName(), "Expected mounted captain");
                } else {
                    test.assertTrue(!fighter.isPassenger(), "Infantry should fight on foot");
                }
                if (row.getUUID("Owner").equals(p.getUUID())) linked++;
            }
            test.assertTrue(roster.size() == 6 && mounts == 1 && linked == 4, "Expected 6 fighters, 1 mount and 4 links");
        } finally {
            level.removePlayerImmediately(p, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
            trial.tick();
        }
        test.succeed();
    }

    @GameTest(template = "spellcheck")
    public static void trialRoster(GameTestHelper test) {
        var level = test.getLevel();
        for (int wave = 0; wave < 3; wave++) {
            int riders = 0;
            for (int i = 0; i < 4 + 2*wave; i++) {
                Mob fighter = TrialWave.fighter(level, wave, i);
                var type = wave == 0 ? EntityType.ZOMBIE : wave == 1 ? EntityType.WITHER_SKELETON
                        : i < 2 ? ModEntities.GOAT_HUNTER_BUTCHER.get() : EntityType.SKELETON;
                test.assertTrue(fighter != null && fighter.getType() == type, "Wrong trial fighter");
                if (wave == 0) test.assertTrue(fighter.getMainHandItem().is(Items.IRON_SWORD), "Unarmed trial zombie");
                for (var stack : fighter.getArmorSlots()) {
                    test.assertTrue(!stack.isEmpty() && stack.isEnchanted() == (wave == 0), "Missing armor/enchantment");
                    test.assertTrue(stack.getDescriptionId().contains(wave == 0 ? "iron_" : "diamond_"), "Wrong armor");
                }
                Mob mount = TrialWave.mount(level, wave, i);
                if (wave == 1) {
                    test.assertTrue(fighter.hasCustomName() == (mount != null), "Only the captain should ride");
                    test.assertTrue(fighter.getMainHandItem().is(Items.STONE_SWORD), "Missing wither skeleton weapon");
                }
                if (wave == 2) test.assertTrue((mount != null) == (i >= 2), "Only skeletons ride phantoms");
                if (mount != null) {
                    riders++;
                    test.assertTrue(mount.getType() == (wave == 1 ? EntityType.HOGLIN : EntityType.PHANTOM),
                            "Wrong trial mount");
                    test.assertTrue(fighter.startRiding(mount, true) && fighter.getVehicle() == mount, "Riding rejected");
                    fighter.stopRiding();
                    mount.discard();
                }
                fighter.discard();
            }
            test.assertTrue(riders == (wave == 0 ? 0 : wave == 1 ? 1 : 6), "Wrong mount count in wave " + (wave + 1));
        }
        test.succeed();
    }

    @GameTest(template = "spellcheck")
    public static void wheel(GameTestHelper test) {
        var p = FakePlayerFactory.get(test.getLevel(), new GameProfile(UUID.randomUUID(), "Whip"));
        var from = test.absoluteVec(new Vec3(4.5, 1, 4.5));
        p.moveTo(from.x, from.y, from.z, 0, 0);
        var scroll = new ItemStack(ModItems.SEVEN_STAR_SCROLL.get());
        p.getInventory().setItem(5, scroll);
        SkillManager.grantSkillDirect(p, RelicSkill.WHIP.id());
        SevenStarScrollHelper.setSkill(scroll, 0, SkillEntryHelper.seriesEntry(SkillSeries.IRON_CHAIN));
        var mob = test.spawn(EntityType.ZOMBIE, new Vec3(4.5, 1, 6.5));
        mob.setNoAi(true);
        QiManager.setQi(mob, 100);
        SkillManager.castSlot(p, 0, SkillRank.NORMAL);
        test.assertTrue(p.getMainHandItem().isEmpty() && mob.hasEffect(ModEffects.BOWL_SEALED.get())
                && QiManager.getQi(mob) == 92, "Empty hand wheel cast failed");
        var other = test.spawn(EntityType.ZOMBIE, new Vec3(7.5, 1, 4.5));
        other.setNoAi(true);
        QiManager.setQi(other, 100);
        QiManager.setQi(p, 100);
        SkillManager.castSlot(p, 0, SkillRank.ULTIMATE);
        test.assertTrue(QiManager.getQi(p) == 100, "First hook charged Qi");
        p.setYRot(-90);
        SkillManager.castSlot(p, 0, SkillRank.ULTIMATE);
        test.assertTrue(QiManager.getQi(p) == 55 && QiManager.getQi(other) == 55
                && QiManager.getQi(mob) == 47, "Bond did not charge both targets once");
        test.succeed();
    }

    @GameTest(template = "spellcheck", timeoutTicks = 130)
    public static void defense(GameTestHelper test) {
        // Forge's stock FakePlayer reports invulnerability to every attack.
        var p = new net.minecraftforge.common.util.FakePlayer(test.getLevel(), new GameProfile(UUID.randomUUID(), "Defense")) {
            @Override public boolean isInvulnerableTo(net.minecraft.world.damagesource.DamageSource source) { return false; }
        };
        var inv = CuriosApi.getCuriosInventory(p).resolve().orElseThrow();
        test.assertTrue(inv.getStacksHandler(QiDamageRules.SLOT).orElseThrow().getSlots() == 1, "Expected one Defense slot");
        QiManager.setMaxQi(p, 100, true);
        for (var item : java.util.List.of(ModItems.GOAT_HORN_ARMOR.get(), ModItems.TRIANGLE_ARMOR.get(), ModItems.POTTERY_BOWL.get())) {
            inv.setEquippedCurio(QiDamageRules.SLOT, 0, new ItemStack(item));
            SkillManager.applyCombatQiDrain(p, 36);
            test.assertTrue(QiDamageRules.wears(p, item) && QiManager.getQi(p) == 100, "Defense did not prevent Qi damage");
        }
        ArmorDisableManager.disableArmor(p, 40);
        SkillManager.applyCombatQiDrain(p, 36);
        test.assertTrue(QiManager.getQi(p) == 64 && !BowlItem.canActivate(p), "Disabled defense still protects");
        ArmorDisableManager.clear(p);
        for (int i = 0; i < 3; i++) test.runAfterDelay(1 + 21*i, () -> {
            BowlItem.tick(p);
            test.assertTrue(BowlItem.canActivate(p), "Blocked guard");
            BowlItem.activate(p);
            test.assertTrue(BowlItem.guarding(p) && !BowlItem.isChanting(p), "Charged more than once");
            for (int hit = 0; hit < 3; hit++) {
                var event = new net.minecraftforge.event.entity.living.LivingAttackEvent(p, p.damageSources().magic(), 10);
                net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(event);
                test.assertTrue(event.isCanceled(), "Guard must stop every hit in the same window");
            }
        });
        test.runAfterDelay(65, () -> {
            BowlItem.tick(p);
            BowlItem.activate(p);
            test.assertTrue(BowlItem.isChanting(p), "Third guard did not unlock chant");
        });
        test.runAfterDelay(94, () -> {
            BowlItem.tick(p);
            test.assertTrue(BowlItem.isChanting(p) && QiManager.getQi(p) == 64, "Early completion");
        });
        test.runAfterDelay(95, () -> {
            BowlItem.tick(p);
            test.assertTrue(!BowlItem.isChanting(p) && QiManager.getQi(p) == 150
                    && p.getEffect(ModEffects.GOLDEN_BOWL.get()).getDuration() == 150, "Golden Bowl fill or duration");
            p.removeEffect(ModEffects.GOLDEN_BOWL.get());
            BowlItem.tick(p);
            test.assertTrue(QiManager.getMaxQi(p) == 100 && QiManager.getQi(p) == 100, "Bonus persisted");
            for (int n = 0; n < 3; n++) {
                BowlItem.activate(p);
                BowlItem.charge(p);
                BowlItem.cancel(p);
            }
            BowlItem.activate(p);
            test.assertTrue(BowlItem.isChanting(p), "Could not start second chant");
            net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new net.minecraftforge.event.entity.living.LivingHurtEvent(p, p.damageSources().magic(), 1));
            test.assertTrue(!BowlItem.isChanting(p), "Interrupted chant still active");
            BowlItem.activate(p);
            test.assertTrue(BowlItem.guarding(p), "Interrupted chant did not clear charges");
            test.succeed();
        });
    }

    @GameTest(template = "spellcheck")
    public static void collapse(GameTestHelper test) {
        var mob = test.spawn(EntityType.IRON_GOLEM, new BlockPos(2, 1, 2));
        mob.setNoAi(true);
        mob.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
        mob.invulnerableTime = 19;
        QiManager.setMaxQi(mob, 100, true);
        SkillManager.applyCombatQiDrain(mob, 100);
        test.assertTrue(QiManager.getQi(mob) == 50 && Math.abs(mob.getHealth() - 67) < .01,
                "Collapse must bypass armor and hit cooldown at exactly zero Qi");
        test.succeed();
    }

    @GameTest(template = "spellcheck", timeoutTicks = 40)
    public static void backlash(GameTestHelper test) {
        var victim = test.spawn(EntityType.IRON_GOLEM, new BlockPos(4, 1, 4));
        victim.setNoAi(true);
        victim.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.TOTEM_OF_UNDYING));
        ShipTrial trial = new ShipTrial(BlockPos.ZERO, ModBlocks.SHIP_SEAL.get().defaultBlockState());
        var a = test.spawn(EntityType.SNOWBALL, new BlockPos(6, 2, 4));
        var b = test.spawn(EntityType.SNOWBALL, new BlockPos(7, 2, 4));
        try (var attack = TrialAttack.begin()) {
            TrialAttack.inherit(a);
            TrialAttack.inherit(b);
        }
        try (var part = TrialAttack.resume(a)) {
            test.assertTrue(trial.backlash(victim, TrialAttack.current()), "First linked death missed");
            test.assertTrue(victim.isAlive() && victim.getOffhandItem().isEmpty(), "Totem must save the victim");
        }
        try (var part = TrialAttack.resume(b)) {
            test.assertTrue(!trial.backlash(victim, TrialAttack.current()) && victim.isAlive(), "Double backlash from one cast");
        }
        test.assertTrue(trial.backlash(victim, UUID.randomUUID()), "A separate attack must trigger independently");
        test.succeed();
    }

    @GameTest(template = "spellcheck", timeoutTicks = 260)
    public static void furnace(GameTestHelper test) {
        for (int x = 3; x <= 5; x++) for (int z = 3; z <= 5; z++) {
            test.setBlock(x, 1, z, Blocks.BRICKS);
            if (x == 4 && z == 4) continue;
            test.setBlock(x, 2, z, z == 4 ? ModBlocks.QI_CRYSTAL_BRICKS.get() : Blocks.BRICKS);
            test.setBlock(x, 3, z, Blocks.BRICKS);
        }
        test.setBlock(4, 2, 5, ModBlocks.MAGIC_KILN.get());
        BlockPos mouth = test.absolutePos(new BlockPos(4, 2, 5));
        var kiln = (MagicKiln.Furnace) test.getLevel().getBlockEntity(mouth);
        test.assertTrue(MagicKiln.formed(test.getLevel(), mouth), "Frame not detected");
        test.assertTrue(!kiln.canPlaceItem(1, new ItemStack(Items.COAL)), "Raw coal should not burn");
        kiln.setItem(0, new ItemStack(ModItems.MAGIC_CLAY.get(), 2));
        kiln.setItem(1, new ItemStack(ModItems.AZURE_FLAME.get()));
        test.runAfterDelay(50, () -> test.setBlock(4, 3, 4, Blocks.BRICKS));
        test.runAfterDelay(75, () -> {
            test.assertTrue(!MagicKiln.formed(test.getLevel(), mouth), "Flue must be clear");
            test.setBlock(4, 3, 4, Blocks.AIR);
        });
        test.runAfterDelay(237, () -> {
            test.assertTrue(kiln.getItem(2).is(ModItems.MAGIC_POTTERY_SHERD.get())
                    && kiln.getItem(2).getCount() == 2 && kiln.getItem(1).isEmpty(), "Expected two sherds per flame");
            test.succeed();
        });
    }
}
