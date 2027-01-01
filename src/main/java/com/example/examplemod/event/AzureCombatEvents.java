package com.example.examplemod.event;

import com.example.examplemod.Config;
import com.example.examplemod.ExampleMod;
import com.example.examplemod.entity.AzureEchoEntity;
import com.example.examplemod.qi.QiManager;
import com.example.examplemod.registry.ModEffects;
import com.example.examplemod.registry.ModItems;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.TridentItem;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.*;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ExampleMod.MODID)
public final class AzureCombatEvents {
    private static final String SUPPRESSED = "sevenstars_suppressed_qi_helmet";

    public static boolean cannotAttack(LivingEntity entity) {
        return QiManager.collapsed(entity) || entity.hasEffect(ModEffects.TREMBLING.get())
                || entity instanceof Player player && AzureEchoEntity.locked(player);
    }

    private static boolean cannotUse(LivingEntity entity, ItemStack stack) {
        if (QiManager.collapsed(entity) || entity instanceof Player player && AzureEchoEntity.locked(player)) return true;
        if (entity.hasEffect(ModEffects.ARMOR_BREAK.get())
                && (stack.canPerformAction(ToolActions.SHIELD_BLOCK) || stack.getItem() instanceof ArmorItem)) return true;
        return entity.hasEffect(ModEffects.TREMBLING.get())
                && (stack.getItem() instanceof ProjectileWeaponItem || stack.getItem() instanceof TridentItem);
    }

    @SubscribeEvent public static void melee(AttackEntityEvent event) {
        if (cannotAttack(event.getEntity())) event.setCanceled(true);
    }

    @SubscribeEvent public static void attack(LivingAttackEvent event) {
        if (!(event.getSource().getEntity() instanceof LivingEntity attacker)) return;
        // Breath is attributed to its caster on the dragon. Rooting must not suppress that spell itself.
        if (QiManager.collapsed(attacker) || attacker.hasEffect(ModEffects.TREMBLING.get()) || attacker instanceof Player player
                && AzureEchoEntity.locked(player) && !event.getSource().is(DamageTypes.INDIRECT_MAGIC)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent public static void acquire(LivingChangeTargetEvent event) {
        if (event.getNewTarget() != null && (QiManager.collapsed(event.getEntity())
                || event.getEntity().hasEffect(ModEffects.TREMBLING.get()))) event.setCanceled(true);
    }

    @SubscribeEvent public static void launch(EntityJoinLevelEvent event) {
        if (!event.loadedFromDisk() && !event.getLevel().isClientSide() && event.getEntity() instanceof Projectile shot
                && shot.getOwner() instanceof LivingEntity owner && cannotAttack(owner)) event.setCanceled(true);
    }

    @SubscribeEvent public static void block(ShieldBlockEvent event) {
        if (event.getEntity().hasEffect(ModEffects.ARMOR_BREAK.get())) event.setCanceled(true);
    }

    @SubscribeEvent public static void use(LivingEntityUseItemEvent.Start event) {
        if (cannotUse(event.getEntity(), event.getItem())) event.setCanceled(true);
    }

    @SubscribeEvent public static void interact(PlayerInteractEvent event) {
        if (event.isCancelable() && (QiManager.collapsed(event.getEntity()) || AzureEchoEntity.locked(event.getEntity())
                || event instanceof PlayerInteractEvent.RightClickItem && cannotUse(event.getEntity(), event.getItemStack()))) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent public static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        AzureEchoEntity echo = AzureEchoEntity.current(player);
        if (echo != null && echo.transformed()) {
            if (player.isPassenger()) player.stopRiding();
            echo.holdPosition();
        }
        boolean suppressed = player.getPersistentData().getBoolean(SUPPRESSED);
        boolean helmet = player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.QI_HELMET.get());
        if (!player.isCreative()) {
            // Return old test gear after a mode switch, including items from older saves.
            if (helmet) {
                QiManager.setMaxQi(player, Config.getMaxQiDefaultInt(), false);
                returnTestGear(player, EquipmentSlot.HEAD);
                helmet = false;
            }
            if (player.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.COOLDOWN_CHESTPLATE.get()))
                returnTestGear(player, EquipmentSlot.CHEST);
        }
        if (player.hasEffect(ModEffects.ARMOR_BREAK.get()) && helmet) {
            if (!suppressed) {
                player.getPersistentData().putBoolean(SUPPRESSED, true);
                QiManager.setMaxQi(player, Config.getMaxQiDefaultInt(), false);
            }
        } else if (suppressed) {
            player.getPersistentData().remove(SUPPRESSED);
            if (helmet) QiManager.setMaxQi(player, Config.qiHelmetMaxQi, false);
        }
    }

    private static void returnTestGear(ServerPlayer player, EquipmentSlot slot) {
        var gear = player.getItemBySlot(slot);
        player.setItemSlot(slot, net.minecraft.world.item.ItemStack.EMPTY);
        player.getInventory().placeItemBackInInventory(gear);
    }

    @SubscribeEvent public static void leave(PlayerEvent.PlayerLoggedOutEvent event) {
        AzureEchoEntity echo = AzureEchoEntity.current(event.getEntity());
        if (echo != null) echo.discard();
    }
}
