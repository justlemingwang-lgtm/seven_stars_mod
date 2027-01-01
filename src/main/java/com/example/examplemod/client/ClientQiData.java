package com.example.examplemod.client;

import com.example.examplemod.network.SyncBossQiPacket;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class ClientQiData {
    private static final Map<UUID, SyncBossQiPacket> BOSSES = new HashMap<>();

    public static void updateBoss(SyncBossQiPacket packet) {
        if (packet.maxQi() <= 0) BOSSES.remove(packet.bar());
        else BOSSES.put(packet.bar(), packet);
    }

    static SyncBossQiPacket boss(UUID id) { return BOSSES.get(id); }
    static void clearBosses() { BOSSES.clear(); }

    private static int selfQi;
    private static int selfCollapseTicks, targetCollapseTicks;
    private static int selfMaxQi = 100;
    private static int targetEntityId = -1;
    private static int targetQi;
    private static int targetMaxQi = 100;
    private static long targetUpdatedAt;

    public static int getSelfQi() {
        return selfQi;
    }

    public static int getSelfMaxQi() {
        return selfMaxQi;
    }

    public static int selfCollapseTicks() { return selfCollapseTicks; }
    public static int targetCollapseTicks() { return targetCollapseTicks; }

    public static void setSelf(int qi, int maxQi, int collapseTicks) {
        selfCollapseTicks = collapseTicks;
        selfQi = qi;
        selfMaxQi = maxQi;
    }

    public static void setTarget(int entityId, int qi, int maxQi, int collapseTicks) {
        targetCollapseTicks = collapseTicks;
        targetEntityId = entityId;
        targetQi = qi;
        targetMaxQi = maxQi;
        targetUpdatedAt = System.currentTimeMillis();
    }

    public static void clearTarget() {
        targetEntityId = -1;
    }

    public static boolean hasTarget(int entityId) {
        return targetEntityId == entityId && System.currentTimeMillis() - targetUpdatedAt < 1500L;
    }

    public static int getTargetQi() {
        return targetQi;
    }

    public static int getTargetMaxQi() {
        return targetMaxQi;
    }
}
