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
import com.example.examplemod.stage2.SkillDisableManager;
import com.example.examplemod.stage2.SkillIds;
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
    public static void equippedScroll(GameTestHelper test) {
        var p = FakePlayerFactory.get(test.getLevel(), new GameProfile(UUID.randomUUID(), "ScrollCheck"));
        var inventory = CuriosApi.getCuriosInventory(p).resolve().orElseThrow();
        var worn = SevenStarScrollHelper.Source.EQUIPPED;
        var slots = inventory.getStacksHandler(SevenStarScrollHelper.SLOT).orElseThrow().getStacks();
        var scroll = new ItemStack(ModItems.SEVEN_STAR_SCROLL.get());
        test.assertTrue(slots.getSlots() == 1 && slots.isItemValid(0, scroll)
                && !slots.isItemValid(0, new ItemStack(ModItems.POTTERY_BOWL.get())), "Incorrect scroll slot");
        inventory.setEquippedCurio(SevenStarScrollHelper.SLOT, 0, scroll);
        var hand = scroll.copy();
        p.setItemSlot(EquipmentSlot.MAINHAND, hand);
        SkillManager.grantSkillDirect(p, SkillRegistry.LIGHT_WAVE);
        SkillManager.writeSkill(p, worn, 0, SkillRegistry.LIGHT_WAVE);
        var active = SkillManager.findUsableScroll(p);
        test.assertTrue(SevenStarScrollHelper.getSkill(active, 0).equals(SkillRegistry.LIGHT_WAVE)
                && SevenStarScrollHelper.getSkill(hand, 0).isEmpty(), "Wrong scroll edited");
        SkillManager.removeSkill(p, worn, 0);
        test.assertTrue(SevenStarScrollHelper.getSkill(worn.get(p), 0).isEmpty(), "Clear failed");
        inventory.setEquippedCurio(SevenStarScrollHelper.SLOT, 0, ItemStack.EMPTY);
        test.assertTrue(SkillManager.findUsableScroll(p) == hand, "No handheld fallback");
        test.succeed();
    }

    private static net.minecraftforge.common.util.FakePlayer combatPlayer(GameTestHelper test) {
        // Forge fake players never tick down vanilla spawn protection.
        return new net.minecraftforge.common.util.FakePlayer(test.getLevel(), new GameProfile(UUID.randomUUID(), "DuelCheck")) {
            @Override public boolean isInvulnerableTo(net.minecraft.world.damagesource.DamageSource source) { return false; }
            @Override public boolean hurt(net.minecraft.world.damagesource.DamageSource source, float amount) {
                if (net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(
                        new net.minecraftforge.event.entity.living.LivingAttackEvent(this, source, amount))) return false;
                float before = getHealth();
                actuallyHurt(source, amount);
                return getHealth() < before;
            }
        };
    }

    @GameTest(template = "spellcheck")
    public static void roamingWarden(GameTestHelper test) {
        var level = test.getLevel();
        var p = combatPlayer(test);
        var w = ModEntities.CHAIN_WARDEN.get().create(level);
        w.setPos(Vec3.atBottomCenterOf(test.absolutePos(new BlockPos(5, 2, 5))));
        w.setNoGravity(true);
        p.setPos(w.position().add(2, 0, 0));
        CuriosApi.getCuriosInventory(p).resolve().orElseThrow().setEquippedCurio(QiDamageRules.SLOT, 0,
                new ItemStack(ModItems.POTTERY_BOWL.get()));
        QiManager.setMaxQi(p, 100, true);
        QiManager.setMaxQi(w, 100, true);
        level.addNewPlayer(p);
        level.addFreshEntity(w);
        try {
            w.aiStep();
            test.assertTrue(w.moveType() == ChainWarden.Move.SLASH && p.getHealth() == 12 && QiManager.getQi(p) == 84,
                    "Close slash must resolve immediately and drain 16");
            test.assertTrue(p.getActiveEffects().isEmpty() && SkillDisableManager.getDisabledTicks(p, SkillIds.FULL_BOWL) == 300,
                    "Instant slash must disable the bowl without applying a potion effect");
            for (int i = 0; i < ChainWarden.SLASH_RECOVERY; i++) w.aiStep();
            test.assertTrue(p.getHealth() == 12 && w.moveType() == ChainWarden.Move.SEEK, "Slash double hit");
            p.setHealth(20);
            QiManager.setQi(p, 100);
            SkillDisableManager.clearDisabledSkill(p, SkillIds.FULL_BOWL);
            w.aiStep();
            test.assertTrue(w.moveType() == ChainWarden.Move.SWEEP, "Slash must have its own cooldown");
            for (int i = 0; i < 18; i++) w.aiStep();
            test.assertTrue(p.getHealth() == 7 && QiManager.getQi(p) == 88 && !BowlItem.canActivate(p),
                    "Sweep should seal and drain on the first hit");
            QiManager.setQi(w, 35);
            p.setPos(w.position().add(12, 0, 0));
            for (int i = 0; i < 21; i++) w.aiStep();
            test.assertTrue(w.moveType() == ChainWarden.Move.SEEK && QiManager.getQi(w) == 35,
                    "Warden cast without enough Qi");
            QiManager.setQi(w, 36);
            w.aiStep();
            test.assertTrue(w.moveType() == ChainWarden.Move.PYRE && QiManager.getQi(w) == 0, "Missing sweep follow-up");
        } finally {
            w.discard();
            level.removePlayerImmediately(p, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
        }
        test.succeed();
    }

    @GameTest(template = "spellcheck")
    public static void bowlDisable(GameTestHelper test) {
        var p = combatPlayer(test);
        var inv = CuriosApi.getCuriosInventory(p).resolve().orElseThrow();
        var bowl = new ItemStack(ModItems.POTTERY_BOWL.get());
        inv.setEquippedCurio(QiDamageRules.SLOT, 0, bowl);
        test.assertTrue(BowlItem.canActivate(p), "Expected an active bowl");
        SkillManager.grantSkillDirect(p, RelicSkill.BOWL.id());
        ChainLinks.seal(p);
        p.removeAllEffects();
        SkillManager.castDefense(p);
        test.assertTrue(!BowlItem.guarding(p) && !BowlItem.isChanting(p)
                && !SkillDisableManager.isOnCooldown(p, SkillIds.FULL_BOWL), "Disabled key consumed a cast");
        test.assertTrue(!BowlItem.canActivate(p) && !BowlItem.activate(p) && !QiDamageRules.blocksRegularQiDrain(p),
                "Potion clearing bypassed disable");
        inv.setEquippedCurio(QiDamageRules.SLOT, 0, new ItemStack(ModItems.TRIANGLE_ARMOR.get()));
        test.assertTrue(QiDamageRules.blocksRegularQiDrain(p) && !ArmorDisableManager.isArmorDisabled(p),
                "Bowl break disabled unrelated gear");
        inv.setEquippedCurio(QiDamageRules.SLOT, 0, bowl);
        test.assertTrue(!BowlItem.canActivate(p), "Swapping bowls cleared disable");
        SkillDisableManager.tickDisabledSkills(p);
        ChainLinks.seal(p);
        for (int i = 0; i < 299; i++) SkillDisableManager.tickDisabledSkills(p);
        test.assertTrue(!BowlItem.canActivate(p) && SkillDisableManager.getDisabledTicks(p, SkillIds.FULL_BOWL) == 1,
                "Second chain hit should refresh the lock to 15 s");
        SkillDisableManager.tickDisabledSkills(p);
        test.assertTrue(BowlItem.canActivate(p) && QiDamageRules.blocksRegularQiDrain(p), "Bowl failed to recover");
        test.succeed();
    }

    @GameTest(template = "spellcheck")
    public static void slashCounter(GameTestHelper test) {
        var p = combatPlayer(test);
        var other = combatPlayer(test);
        var w = ModEntities.CHAIN_WARDEN.get().create(test.getLevel());
        w.setPos(Vec3.atBottomCenterOf(test.absolutePos(new BlockPos(5, 2, 5))));
        p.setPos(w.position().add(0, 0, 2));
        other.setPos(w.position().add(2.5, 0, 0));
        CuriosApi.getCuriosInventory(p).resolve().orElseThrow().setEquippedCurio(QiDamageRules.SLOT, 0,
                new ItemStack(ModItems.POTTERY_BOWL.get()));
        BowlItem.activate(p);
        w.fight(java.util.List.of(other, p));
        test.assertTrue(w.moveType() == ChainWarden.Move.SLASH && p.getHealth() == 20 && other.getHealth() == 20
                && !SkillDisableManager.isSkillDisabled(p, SkillIds.FULL_BOWL)
                && p.getPersistentData().getInt("sevenstars_bowl_charges") == 1,
                "Slash should hit only the nearest visible target and allow a timed guard");
        var barrier = w.blockPosition().south();
        for (int y = 0; y < 3; y++) test.getLevel().setBlockAndUpdate(barrier.above(y), Blocks.STONE.defaultBlockState());
        var second = ModEntities.CHAIN_WARDEN.get().create(test.getLevel());
        second.setPos(w.position());
        second.fight(java.util.List.of(p, other));
        test.assertTrue(other.getHealth() == 12, "Closer target behind a wall intercepted the slash");
        test.succeed();
    }

    @GameTest(template = "sunken_warship")
    public static void wardenCollision(GameTestHelper test) {
        var level = test.getLevel();
        var ship = (ShipTrial) level.getBlockEntity(test.absolutePos(new BlockPos(13, 5, 36)));
        var p = combatPlayer(test);
        p.setPos(Vec3.atBottomCenterOf(ship.local(0, 16, 1)));
        p.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.NETHERITE_CHESTPLATE));
        CuriosApi.getCuriosInventory(p).resolve().orElseThrow().setEquippedCurio(QiDamageRules.SLOT, 0,
                new ItemStack(ModItems.POTTERY_BOWL.get()));
        QiManager.setMaxQi(p, 100, true);
        var w = ModEntities.CHAIN_WARDEN.get().create(level);
        w.setPos(Vec3.atBottomCenterOf(ship.local(0, 10, 1)));
        // Exercise the independent combat clock without a trial, team, or mooring post.
        for (int i = 0; i < 27; i++) w.fight(java.util.List.of(p));
        var pillar = w.pillar();
        test.assertTrue(pillar != null && pillar.targetId() == p.getId() && level.getEntity(pillar.getId()) == pillar,
                "No physical pillar in world");
        var start = pillar.position();
        for (int i = 0; i < ChainWarden.WINCH_TICKS; i++) w.fight(java.util.List.of(p));
        test.assertTrue(pillar.position().distanceTo(start) > .5 && p.getDeltaMovement().dot(start.subtract(p.position())) > 0,
                "Pillar and victim must move together");
        test.assertTrue(p.getHealth() == 20 && QiManager.getQi(p) == 100 && BowlItem.canActivate(p),
                "Tether alone caused damage or sealed the bowl");
        for (int i = 0; i < 20; i++) w.fight(java.util.List.of(p));
        test.assertTrue(pillar.isRemoved() && w.pillar() == null && p.getHealth() == 8 && QiManager.getQi(p) == 56,
                "Collision must deal 12 magic damage and drain 44 once, hp " + p.getHealth() + " Qi " + QiManager.getQi(p));
        test.assertTrue(!BowlItem.canActivate(p) && SkillDisableManager.getDisabledTicks(p, SkillIds.FULL_BOWL) == 300,
                "Collision did not seal for 15 seconds");
        test.succeed();
    }

    @GameTest(template = "sunken_warship")
    public static void wardenCounters(GameTestHelper test) {
        var level = test.getLevel();
        var ship = (ShipTrial) level.getBlockEntity(test.absolutePos(new BlockPos(13, 5, 36)));
        var p = combatPlayer(test);
        var origin = Vec3.atBottomCenterOf(ship.local(0, 16, 1));
        CuriosApi.getCuriosInventory(p).resolve().orElseThrow().setEquippedCurio(QiDamageRules.SLOT, 0,
                new ItemStack(ModItems.POTTERY_BOWL.get()));
        QiManager.setMaxQi(p, 100, true);
        for (String mode : java.util.List.of("dodge", "wall", "leave", "guard")) {
            p.setPos(origin);
            p.setDeltaMovement(Vec3.ZERO);
            var w = ModEntities.CHAIN_WARDEN.get().create(level);
            w.setPos(Vec3.atBottomCenterOf(ship.local(0, 10, 1)));
            for (int i = 0; i < 27; i++) w.fight(java.util.List.of(p));
            var post = w.pillar();
            var wall = BlockPos.containing(post.position().lerp(origin, .5));
            if (mode.equals("leave")) w.discard();
            else {
                for (int i = 0; i < ChainWarden.WINCH_TICKS; i++) w.fight(java.util.List.of(p));
                if (mode.equals("dodge")) p.setPos(origin.add(3, 0, 0));
                if (mode.equals("wall")) for (int h = 0; h < 3; h++) level.setBlockAndUpdate(wall.above(h), Blocks.STONE.defaultBlockState());
                if (mode.equals("guard")) BowlItem.activate(p);
                for (int i = 0; i < 25; i++) w.fight(java.util.List.of(p));
                if (mode.equals("wall")) for (int h = 0; h < 3; h++) level.removeBlock(wall.above(h), false);
            }
            test.assertTrue(post.isRemoved() && p.getHealth() == 20 && QiManager.getQi(p) == 100
                    && !SkillDisableManager.isSkillDisabled(p, SkillIds.FULL_BOWL), "Pillar counter failed " + mode);
        }
        test.assertTrue(p.getPersistentData().getInt("sevenstars_bowl_charges") == 1, "Guard failed to charge");
        test.succeed();
    }

    @GameTest(template = "sunken_warship")
    public static void wardenMagic(GameTestHelper test) {
        var level = test.getLevel();
        var ship = (ShipTrial) level.getBlockEntity(test.absolutePos(new BlockPos(13, 5, 36)));
        var w = ModEntities.CHAIN_WARDEN.get().create(level);
        w.setPos(Vec3.atBottomCenterOf(ship.local(0, 7, 1)));
        QiManager.setMaxQi(w, 100, true);
        var p = combatPlayer(test);
        var spare = combatPlayer(test);
        var dodger = combatPlayer(test);
        var group = java.util.List.<net.minecraft.server.level.ServerPlayer>of(p, spare, dodger);
        for (var target : group) {
            target.setPos(Vec3.atBottomCenterOf(ship.local(0, 19, 1)));
            target.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.NETHERITE_CHESTPLATE));
            QiManager.setMaxQi(target, 100, true);
        }
        CuriosApi.getCuriosInventory(spare).resolve().orElseThrow().setEquippedCurio(QiDamageRules.SLOT, 0,
                new ItemStack(ModItems.TRIANGLE_ARMOR.get()));
        w.fight(group);
        test.assertTrue(w.moveType() == ChainWarden.Move.PYRE && QiManager.getQi(w) == 64, "Spell did not consume Qi");
        dodger.setPos(dodger.position().add(3, 0, 0));
        for (int i = 0; i < ChainWarden.PYRE_TICKS - 1; i++) w.fight(group);
        test.assertTrue(p.getHealth() == 20, "Early detonation");
        for (int i = 0; i < 10; i++) w.fight(group);
        test.assertTrue(p.getHealth() == 12 && QiManager.getQi(p) == 68 && !SkillDisableManager.isSkillDisabled(p, SkillIds.FULL_BOWL),
                "Fire spell must deal 8 magic and drain 32 once");
        test.assertTrue(spare.getHealth() == 12 && QiManager.getQi(spare) == 100 && dodger.getHealth() == 20,
                "Defense or dodge failed");
        test.succeed();
    }

    @GameTest(template = "sunken_warship")
    public static void wardenDuel(GameTestHelper test) {
        var level = test.getLevel();
        var trial = (ShipTrial) level.getBlockEntity(test.absolutePos(new BlockPos(13,5,36)));
        var p = combatPlayer(test);
        var progress = new net.minecraft.nbt.CompoundTag();
        progress.putBoolean("sevenstars_azure_dragon_reward", true);
        p.getPersistentData().put(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG, progress);
        p.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.POTTERY_BOWL.get()));
        p.setPos(Vec3.atBottomCenterOf(trial.local(0,16,1)));
        level.addNewPlayer(p);
        try {
            var bell = trial.local(0,22,2);
            var state = level.getBlockState(bell);
            test.assertTrue(state.is(ModBlocks.DUEL_BELL.get()) &&
                    level.getBlockState(trial.local(8,13,1)).is(ModBlocks.MOORING_POST.get()), "Missing fixtures");
            Runnable ring = () -> state.use(level, p, net.minecraft.world.InteractionHand.MAIN_HAND,
                    new net.minecraft.world.phys.BlockHitResult(bell.getCenter(), net.minecraft.core.Direction.SOUTH, bell, false));
            ring.run();
            test.assertTrue(!trial.saveWithoutMetadata().getBoolean("Armed"), "Bell opened early");
            var tag = trial.saveWithoutMetadata();
            tag.putBoolean("Cleared", true);
            trial.load(tag);
            ring.run();
            trial.activate(p);
            for (int i = 0; i < 70; i++) trial.tick();
            var duel = trial.saveWithoutMetadata();
            test.assertTrue(duel.hasUUID("Warden") && duel.getList("Roster", 10).isEmpty(), "Overlapping encounters");
            var guard = (ChainWarden) level.getEntity(duel.getUUID("Warden"));
            test.assertTrue(guard.moveType() == ChainWarden.Move.HOOK, "Missing hook windup");
            for (int i = 0; i < 26; i++) trial.tick();
            test.assertTrue(guard.exposed() && guard.pillar().targetId() == p.getId(), "Hook did not bind");
            QiManager.setQi(guard, 100);
            p.setPos(guard.position().add(0,0,2));
            trial.tick();
            test.assertTrue(guard.moveType() == ChainWarden.Move.WINCH, "Expected winch");
            var pillar = guard.pillar();
            ChainLinks.whip(p, guard);
            test.assertTrue(pillar.isRemoved(), "Broken ring left a pillar");
            test.assertTrue(guard.moveType() == ChainWarden.Move.KNEEL && QiManager.getQi(guard) == 58,
                    "Whip should break the ring and drain 12 + 30 Qi once");
            // Leaving the room clears the duel without spending this ship's first victory.
            p.setPos(Vec3.atBottomCenterOf(trial.local(0, 2, 1)));
            trial.tick();
            test.assertTrue(guard.isRemoved() && !trial.saveWithoutMetadata().getBoolean("WardenDefeated"), "Duel could not reset");
            p.setPos(Vec3.atBottomCenterOf(trial.local(0, 16, 1)));
            ring.run();
            for (int i = 0; i < 96; i++) trial.tick();
            guard = (ChainWarden) level.getEntity(trial.saveWithoutMetadata().getUUID("Warden"));
            test.assertTrue(guard.exposed(), "Retry did not reach exposed hook");
            var post = trial.local(8, 13, 1);
            level.getBlockState(post).attack(level, post, p);
            test.assertTrue(guard.moveType() == ChainWarden.Move.KNEEL && level.getBlockState(post).is(ModBlocks.MOORING_POST.get()),
                    "Attached post must break the hook and remain usable");
            guard.kill();
            trial.tick();
            trial.load(trial.saveWithoutMetadata());
            ring.run();
            var done = trial.saveWithoutMetadata();
            test.assertTrue(done.getBoolean("WardenDefeated") && !done.getBoolean("Armed"), "Repeated trophy");
            var chest = (net.minecraft.world.level.block.entity.ChestBlockEntity)
                    level.getBlockEntity(trial.local(2,21,1));
            chest.unpackLootTable(p);
            test.assertTrue(chest.countItem(Items.RED_BANNER) == 1 && chest.countItem(Items.ENCHANTED_BOOK) == 1
                    && chest.countItem(ModItems.QI_CRYSTAL_SHARD.get()) >= 8, "Incomplete trophy");
            trial.activate(p);
            test.assertTrue(trial.saveWithoutMetadata().getBoolean("Armed"), "Repeat trial blocked by duel");
        } finally {
            level.removePlayerImmediately(p, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
        }
        test.succeed();
    }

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

    @GameTest(template = "sunken_warship")
    public static void captainAndChains(GameTestHelper test) {
        var level = test.getLevel();
        var trial = (ShipTrial) level.getBlockEntity(test.absolutePos(new BlockPos(13,5,36)));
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
            var fighters = new java.util.ArrayList<Mob>();
            int mounts = 0, linked = 0;
            for (int i = 0; i < roster.size(); i++) {
                var row = roster.getCompound(i);
                var fighter = level.getEntity(row.getUUID("Mob"));
                test.assertTrue(fighter != null && fighter.getType() == EntityType.WITHER_SKELETON, "Expected wither skeleton");
                for (var previous : fighters) test.assertTrue(previous.distanceToSqr(fighter) >= 36, "Crowded initial formation");
                fighters.add((Mob) fighter);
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
            var feet = fighters.stream().filter(m -> !m.isPassenger()).toList();
            var a = feet.get(0);
            var b = feet.get(1);
            var anchor = p.position();
            a.setPos(anchor.add(-.35,0,0));
            b.setPos(anchor.add(.35,0,0));
            a.setOnGround(true);
            a.setDeltaMovement(.12, -.08, 0);
            for (int i = 0; i < 15; i++) trial.tick();
            test.assertTrue(a.distanceTo(b) >= 2.8 && a.onGround(), "Infantry did not spread on deck");
            test.assertTrue(Math.abs(a.getDeltaMovement().x) < .01, "Momentum still pushing into the group");
            // Force a soldier against the port wall. It must slide instead of clipping through.
            var wall = Vec3.atBottomCenterOf(trial.local(-8, 13, 1));
            var across = anchor.subtract(wall).normalize();
            a.setPos(wall.add(across.scale(.9)));
            b.setPos(wall.add(across.scale(1.65)));
            for (int i = 0; i < 20; i++) {
                trial.tick();
                test.assertTrue(level.noCollision(a) && level.noCollision(b), "Separation crossed bulkhead");
            }
            test.assertTrue(a.distanceTo(b) >= 2.6 && anchor.equals(p.position()), "Failed to slide without moving player");
            var after = trial.saveWithoutMetadata().getList("Roster", 10);
            for (int i = 0; i < roster.size(); i++)
                test.assertTrue(after.getCompound(i).getUUID("Owner").equals(roster.getCompound(i).getUUID("Owner")),
                        "Spacing changed chain ownership");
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
        SkillManager.castSlot(p, 0, SkillRank.NORMAL);
        test.assertTrue(QiManager.getQi(p) == 100, "Empty whip consumed Qi");
        var mob = test.spawn(EntityType.ZOMBIE, new Vec3(4.5, 1, 6.5));
        mob.setNoAi(true);
        QiManager.setQi(mob, 100);
        SkillManager.castSlot(p, 0, SkillRank.NORMAL);
        test.assertTrue(p.getMainHandItem().isEmpty() && mob.getActiveEffects().isEmpty()
                && QiManager.getQi(mob) == 88 && QiManager.getQi(p) == 88, "Empty hand wheel cast failed");
        var other = test.spawn(EntityType.ZOMBIE, new Vec3(7.5, 1, 4.5));
        other.setNoAi(true);
        QiManager.setQi(other, 100);
        QiManager.setQi(p, 100);
        SkillManager.castSlot(p, 0, SkillRank.ULTIMATE);
        test.assertTrue(QiManager.getQi(p) == 100, "First hook charged Qi");
        p.setYRot(-90);
        SkillManager.castSlot(p, 0, SkillRank.ULTIMATE);
        test.assertTrue(QiManager.getQi(p) == 32 && QiManager.getQi(other) == 52
                && QiManager.getQi(mob) == 40, "Bond did not charge both targets once");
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
        test.assertTrue(QiManager.getQi(mob) == 0 && mob.getHealth() == 100 && mob.invulnerableTime == 19
                && QiManager.collapseTicks(mob) == 120, "A break at zero should stagger without damage");
        for (int i = 0; i < 60; i++) test.getLevel().tickNonPassenger(mob);
        test.assertTrue(QiManager.getQi(mob) == 50 && QiManager.collapseTicks(mob) == 60, "Halfway Qi");
        test.assertTrue(QiManager.addQi(mob, 90) == 0 && QiManager.drainQi(mob, 30) == 0
                && !QiManager.consumeQi(mob, 1), "Recovery Qi must be reserved");
        SkillManager.applyCombatQiDrain(mob, 999);
        test.assertTrue(mob.hurt(mob.damageSources().magic(), 6) && mob.getHealth() == 94,
                "The stagger window must still accept normal damage");
        for (int i = 0; i < 60; i++) test.getLevel().tickNonPassenger(mob);
        test.assertTrue(QiManager.getQi(mob) == 100 && !QiManager.collapsed(mob) && mob.isNoAi(),
                "Full Qi after exactly six seconds, preserving pre-existing NoAI");
        test.succeed();
    }

    @GameTest(template = "spellcheck")
    public static void reloadBreak(GameTestHelper test) {
        var mob = test.spawn(EntityType.HUSK, new BlockPos(2, 1, 2));
        QiManager.setMaxQi(mob, 137, true);
        SkillManager.applyCombatQiDrain(mob, 145);
        test.assertTrue(mob.isNoAi() && mob.getHealth() == mob.getMaxHealth(), "AI was not paused");
        var copy = EntityType.HUSK.create(test.getLevel());
        copy.load(mob.saveWithoutId(new net.minecraft.nbt.CompoundTag()));
        mob.discard();
        for (int i = 0; i < 119; i++) test.getLevel().tickNonPassenger(copy);
        test.assertTrue(copy.isNoAi() && QiManager.collapseTicks(copy) == 1 && QiManager.getQi(copy) == 135,
                "Reload must keep the remaining stun");
        test.getLevel().tickNonPassenger(copy);
        test.assertTrue(!copy.isNoAi() && QiManager.getQi(copy) == 137, "AI did not resume with full Qi");
        copy.discard();
        test.succeed();
    }

    @GameTest(template = "spellcheck")
    public static void playerBreak(GameTestHelper test) {
        var p = FakePlayerFactory.get(test.getLevel(), new GameProfile(UUID.randomUUID(), "QiBreak"));
        p.moveTo(test.absolutePos(new BlockPos(3, 1, 3)), 0, 0);
        p.addEffect(new net.minecraft.world.effect.MobEffectInstance(ModEffects.QI_SURGE.get(), 300, 1));
        p.addEffect(new net.minecraft.world.effect.MobEffectInstance(ModEffects.MANA_FRUIT.get(), 300));
        QiManager.syncGolden(p);
        QiManager.setQi(p, 22);
        test.assertTrue(QiManager.consumeQi(p, 22) && !QiManager.collapsed(p), "Self-spending triggered a break");
        SkillManager.applyCombatQiDrain(p, 1);
        var tick = new net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent(p);
        for (int i = 0; i < 60; i++) com.example.examplemod.qi.QiEvents.onLivingTick(tick);
        test.assertTrue(QiManager.getQi(p) == 60 && p.getHealth() == 20
                && com.example.examplemod.event.AzureCombatEvents.cannotAttack(p), "Player stagger or regen");
        test.assertTrue(!SkillManager.applySkillDamage(p, test.spawn(EntityType.COW, 2, 1, 2), 1),
                "Skill damage during stagger");
        p.removeEffect(ModEffects.MANA_FRUIT.get());
        QiManager.syncGolden(p);
        SkillManager.applyCombatQiDrain(p, 500);
        for (int i = 0; i < 60; i++) com.example.examplemod.qi.QiEvents.onLivingTick(tick);
        test.assertTrue(QiManager.getQi(p) == 100 && !com.example.examplemod.event.AzureCombatEvents.cannotAttack(p)
                && QiManager.consumeQi(p, 100), "Player must recover at current cap");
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
