package com.example.examplemod.event;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.skill.SkillManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.event.entity.living.ShieldBlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** Only the individual impact is marked. Other hits by the same boss stay ordinary. */
@Mod.EventBusSubscriber(modid = ExampleMod.MODID)
public final class BossImpact {
    private static final int DISABLE_TICKS = 100;

    private BossImpact() {}

    private static final class HeavyHit extends DamageSource {
        boolean blocked;

        HeavyHit(DamageSource source) {
            super(source.typeHolder(), source.getDirectEntity(), source.getEntity(), source.sourcePositionRaw());
        }
    }

    // Both vanilla shields and MagicShieldItem raise this event before durability is paid.
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBlock(ShieldBlockEvent event) {
        if (event.getDamageSource() instanceof HeavyHit hit && event.getBlockedDamage() > 0
                && event.getBlockedDamage() >= event.getOriginalBlockedDamage()) hit.blocked = true;
    }

    public static boolean hurt(LivingEntity target, DamageSource source, float damage, boolean heavy) {
        return apply(target, source, damage, heavy, false);
    }

    public static boolean hurtWithExplicitQi(LivingEntity target, DamageSource source, float damage, boolean heavy) {
        return apply(target, source, damage, heavy, true);
    }

    private static boolean apply(LivingEntity target, DamageSource source, float damage, boolean heavy, boolean explicitQi) {
        if (heavy && target instanceof ServerPlayer && target.isBlocking()) source = new HeavyHit(source);
        boolean hit = explicitQi ? SkillManager.hurtWithExplicitQi(target, source, damage) : target.hurt(source, damage);
        // A rejected hurt() also occurs for invulnerability, parries and the bowl.
        // Only stop using the shield after an actual block has finished settling.
        if (!hit && source instanceof HeavyHit impact && impact.blocked && target instanceof ServerPlayer player) {
            if (player.isBlocking()) player.disableShield(true);
            var inventory = player.getInventory();
            for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
                ItemStack stack = inventory.getItem(slot);
                if (stack.canPerformAction(ToolActions.SHIELD_BLOCK) && !player.getCooldowns().isOnCooldown(stack.getItem()))
                    player.getCooldowns().addCooldown(stack.getItem(), DISABLE_TICKS);
            }
        }
        return hit;
    }
}
