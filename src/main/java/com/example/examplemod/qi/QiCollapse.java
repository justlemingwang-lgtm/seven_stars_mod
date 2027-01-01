package com.example.examplemod.qi;

import com.example.examplemod.disorder.FourfoldArmor;
import com.example.examplemod.disorder.Warform;
import com.example.examplemod.ember.NestMob;
import com.example.examplemod.ember.RedDragon;
import com.example.examplemod.entity.AzureDragonEntity;
import com.example.examplemod.entity.AzureEchoEntity;
import com.example.examplemod.light.LightMob;
import com.example.examplemod.relic.BowlItem;
import com.example.examplemod.skill.CastStateManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

/** A combat break owns the Qi bar until the last recovery tick. */
public final class QiCollapse {
    public static final int TICKS = 6 * 20;
    private static final String RESUME_AI = "sevenstars_resume_after_break";

    private QiCollapse() {}

    public static void start(LivingEntity entity) {
        var data = QiManager.getData(entity).orElse(null);
        if (data == null || data.collapseTicks() > 0 || !entity.isAlive()) return;
        if (!interrupt(entity)) {
            // A protected boss still loses Qi down to its last point.
            QiManager.setQi(entity, 1);
            return;
        }
        entity.stopUsingItem();
        entity.setSprinting(false);
        if (entity instanceof Mob mob) {
            mob.getNavigation().stop();
            mob.setTarget(null);
            mob.setDeltaMovement(0, mob.getDeltaMovement().y, 0);
        }
        data.setCollapseTicks(TICKS);
        QiManager.syncChanged(entity);
    }

    private static boolean interrupt(LivingEntity entity) {
        if (entity instanceof Warform suit) return suit.collapse();
        if (entity instanceof RedDragon red) return red.collapse();
        if (entity instanceof LightMob light) return light.collapse();
        if (entity instanceof AzureDragonEntity azure) return azure.collapse();
        if (entity instanceof ServerPlayer player) {
            var echo = AzureEchoEntity.current(player);
            if (echo != null) echo.discard();
            CastStateManager.interrupt(player);
            BowlItem.cancel(player);
            FourfoldArmor.stop(player);
        } else if (entity instanceof Mob mob && !mob.isNoAi()) {
            // Pause goals, not living ticks. Gravity, damage cooldowns and effects keep ticking.
            if (mob instanceof NestMob nest) nest.stagger();
            mob.getPersistentData().putBoolean(RESUME_AI, true);
            mob.setNoAi(true);
        }
        return true;
    }

    static boolean tick(LivingEntity entity) {
        var data = entity.getCapability(QiProvider.QI_CAPABILITY).orElse(null);
        if (data == null || data.collapseTicks() == 0) return false;
        int left = data.collapseTicks() - 1;
        data.setCollapseTicks(left);
        if (left == 0 && entity instanceof Mob mob && mob.getPersistentData().getBoolean(RESUME_AI)) {
            mob.getPersistentData().remove(RESUME_AI);
            mob.setNoAi(false);
        }
        if (left % 2 == 0) QiManager.syncChanged(entity);
        return true;
    }
}
