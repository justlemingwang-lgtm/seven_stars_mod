package com.example.examplemod.client;

import com.example.examplemod.entity.AzureDragonEntity;
import com.example.examplemod.stage3.AzureDragonAscension;
import net.minecraft.client.multiplayer.ClientLevel;

public final class ClientQinglongIllusion {
    private static int bossEntityId = -1;
    private static int missingTicks;
    private static int ritualTick = -1;
    private static long visualTicks;

    private ClientQinglongIllusion() {}

    public static void set(boolean enabled, int entityId) {
        if (!enabled) {
            if (entityId == -1 || entityId == bossEntityId) clear();
        } else if (bossEntityId != entityId) {
            clear();
            bossEntityId = entityId;
        }
    }

    public static void clear() {
        bossEntityId = -1;
        missingTicks = 0;
        ritualTick = -1;
        visualTicks = 0;
    }

    public static boolean isActive() {
        return ritualTick >= 0;
    }

    public static double ritualTime(double partial) {
        return ritualTick + partial;
    }

    public static long getVisualTicks() {
        return visualTicks;
    }

    public static void tick(ClientLevel level) {
        if (bossEntityId < 0) return;
        // The tracking packet can precede the spawn packet and its synchronized entity data.
        if (!(level.getEntity(bossEntityId) instanceof AzureDragonEntity dragon)) {
            ritualTick = -1;
            if (++missingTicks > 20) clear();
            return;
        }
        missingTicks = 0;
        if (dragon.isDefeated()) {
            clear();
            return;
        }
        ritualTick = dragon.isAscending() ? dragon.getAttackTick()
                : dragon.getPhase() == 3 ? AzureDragonAscension.DURATION : -1;
        if (isActive()) visualTicks++;
    }
}
