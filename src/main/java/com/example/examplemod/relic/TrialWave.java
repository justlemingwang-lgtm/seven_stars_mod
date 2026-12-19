package com.example.examplemod.relic;

import com.example.examplemod.registry.ModEntities;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.monster.hoglin.Hoglin;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.phys.Vec3;

/** A rider owns the trial link. A mount can be killed independently to dismount it. */
final class TrialWave {
    private TrialWave() {}

    // Rear center. The shuffled spawn order still decides which two fighters start unbound.
    private static boolean captain(int wave, int slot) {
        return wave == 1 && slot == 4;
    }

    static Mob fighter(ServerLevel level, int wave, int slot) {
        Mob mob = switch (wave) {
            case 0 -> EntityType.ZOMBIE.create(level);
            case 1 -> EntityType.WITHER_SKELETON.create(level);
            case 2 -> slot < 2 ? ModEntities.GOAT_HUNTER_BUTCHER.get().create(level) : EntityType.SKELETON.create(level);
            default -> null;
        };
        if (mob == null) return null;
        // Supply a deterministic loadout instead of rolling random gear, babies or extra jockeys.
        boolean iron = wave == 0;
        armor(mob, EquipmentSlot.HEAD, iron ? Items.IRON_HELMET : Items.DIAMOND_HELMET, iron);
        armor(mob, EquipmentSlot.CHEST, iron ? Items.IRON_CHESTPLATE : Items.DIAMOND_CHESTPLATE, iron);
        armor(mob, EquipmentSlot.LEGS, iron ? Items.IRON_LEGGINGS : Items.DIAMOND_LEGGINGS, iron);
        armor(mob, EquipmentSlot.FEET, iron ? Items.IRON_BOOTS : Items.DIAMOND_BOOTS, iron);
        if (wave == 0) mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.IRON_SWORD));
        if (wave == 1) mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.STONE_SWORD));
        if (captain(wave, slot)) {
            mob.setCustomName(Component.translatable("entity.sevenstars.warship_captain"));
            mob.setCustomNameVisible(true);
        }
        if (wave == 2 && slot >= 2) mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
        if (mob instanceof Raider raider) raider.setCanJoinRaid(false);
        mob.setCanPickUpLoot(false);
        return mob;
    }

    private static void armor(Mob mob, EquipmentSlot slot, Item item, boolean enchanted) {
        ItemStack stack = new ItemStack(item);
        if (enchanted) stack.enchant(Enchantments.ALL_DAMAGE_PROTECTION, 2);
        mob.setItemSlot(slot, stack);
        mob.setDropChance(slot, 0);
    }

    static Mob mount(ServerLevel level, int wave, int slot) {
        if (captain(wave, slot)) {
            Hoglin hoglin = EntityType.HOGLIN.create(level);
            if (hoglin != null) hoglin.setImmuneToZombification(true);
            return hoglin;
        }
        if (wave != 2 || slot < 2) return null;
        Phantom phantom = EntityType.PHANTOM.create(level);
        if (phantom != null) {
            // Vanilla phantoms circle above the open sky. Steer these inside the sealed hold.
            phantom.setNoAi(true);
            phantom.setNoGravity(true);
        }
        return phantom;
    }

    static void steer(Mob mount, Mob rider, ServerPlayer target, Vec3 center, long now) {
        if (mount instanceof Hoglin hoglin) {
            if (now % 10 == 0 || hoglin.getTarget() != target) {
                hoglin.getBrain().eraseMemory(MemoryModuleType.AVOID_TARGET);
                hoglin.getBrain().setMemoryWithExpiry(MemoryModuleType.ATTACK_TARGET, target, 60);
            }
        } else if (mount instanceof Phantom phantom) {
            double angle = now * 0.026 + rider.getId() * 2.39996;
            Vec3 goal = center.add(5.8 * Math.cos(angle), 1.65 + .6 * Math.sin(angle * 3), 6.2 * Math.sin(angle));
            Vec3 delta = goal.subtract(phantom.position());
            phantom.setDeltaMovement(Vec3.ZERO);
            phantom.move(MoverType.SELF, delta.scale(.18 / Math.max(.18, delta.length())));
            phantom.setYRot((float) Math.toDegrees(Math.atan2(-delta.x, delta.z)));
            phantom.setYBodyRot(phantom.getYRot());
            phantom.resetFallDistance();
        }
    }
}
