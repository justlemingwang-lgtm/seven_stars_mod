package com.example.examplemod.workshop;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.qi.QiManager;
import com.example.examplemod.registry.ModEffects;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.EntityEvent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ExampleMod.MODID)
public final class MagicShieldItem extends ShieldItem {
    private static final TagKey<DamageType> SPELLS = TagKey.create(Registries.DAMAGE_TYPE,
            ResourceLocation.fromNamespaceAndPath(ExampleMod.MODID, "shield_blockable_magic"));
    private static final TagKey<Item> STEEL = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath("forge", "ingots/magic_steel"));

    MagicShieldItem() {
        super(new Properties().durability(672).fireResistant());
    }

    @Override public boolean isValidRepairItem(ItemStack shield, ItemStack material) {
        return material.is(STEEL);
    }

    // Magic normally skips the vanilla shield check entirely. Intercept it before
    // hurt() succeeds, so spells also skip their on-hit drains and secondary effects.
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void blockMagic(LivingAttackEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !player.isBlocking()) return;
        ItemStack shield = player.getUseItem();
        if (!(shield.getItem() instanceof MagicShieldItem) || player.getCooldowns().isOnCooldown(shield.getItem())
                || player.hasEffect(ModEffects.ARMOR_BREAK.get()) || QiManager.collapsed(player)) return;

        var source = event.getSource();
        float amount = event.getAmount();
        if (amount <= 0 || !source.is(SPELLS) || !source.is(DamageTypeTags.BYPASSES_SHIELD)
                || source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || player.isInvulnerableTo(source)
                || source.getEntity() == player || !player.isAlive()) return;
        // Match the horizontal front arc of a shield. Poison and other internal
        // effects also use the magic type, but have no point of origin.
        var from = source.getSourcePosition();
        if (from == null || from.subtract(player.position()).multiply(1, 0, 1).dot(player.getLookAngle()) <= 0) return;

        var block = ForgeHooks.onShieldBlock(player, source, amount);
        if (block.isCanceled() || block.getBlockedDamage() < amount) return;
        event.setCanceled(true);
        player.level().broadcastEntityEvent(player, EntityEvent.ATTACK_BLOCKED);
        player.awardStat(Stats.CUSTOM.get(Stats.DAMAGE_BLOCKED_BY_SHIELD), Math.round(amount * 10));
        if (!block.shieldTakesDamage()) return;
        player.awardStat(Stats.ITEM_USED.get(shield.getItem()));
        if (amount < MINIMUM_DURABILITY_DAMAGE) return;
        var hand = player.getUsedItemHand();
        shield.hurtAndBreak(1 + Mth.floor(amount), player, p -> {
            p.broadcastBreakEvent(hand);
            ForgeEventFactory.onPlayerDestroyItem(p, shield, hand);
            if (p.getUseItem() == shield) p.stopUsingItem();
        });
        if (shield.isEmpty()) {
            if (player.getItemInHand(hand) == shield) player.setItemInHand(hand, ItemStack.EMPTY);
            player.playSound(SoundEvents.SHIELD_BREAK, .8F, 1F);
        }
    }
}
