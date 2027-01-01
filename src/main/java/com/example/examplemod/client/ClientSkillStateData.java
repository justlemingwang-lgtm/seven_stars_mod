package com.example.examplemod.client;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import java.util.HashMap;
import java.util.Map;

public final class ClientSkillStateData {
    private static final Map<String, Integer> COOLDOWNS = new HashMap<>();
    private static final Map<String, Integer> DISABLED = new HashMap<>();
    private static final Map<String, Integer> DURATIONS = new HashMap<>();
    private static int received;

    private ClientSkillStateData() {
    }

    public static void set(Map<String, Integer> cooldowns, Map<String, Integer> disabled, Map<String, Integer> durations) {
        var player = Minecraft.getInstance().player;
        received = player == null ? 0 : player.tickCount;
        COOLDOWNS.clear();
        COOLDOWNS.putAll(cooldowns);
        DURATIONS.clear();
        DURATIONS.putAll(durations);
        DISABLED.clear();
        DISABLED.putAll(disabled);
    }

    public static int getCooldownTicks(String skillId) {
        return COOLDOWNS.getOrDefault(skillId, 0);
    }

    static float recovery(String id, float partialTick) {
        int left = getCooldownTicks(id);
        if (left <= 0) return 1;
        int total = Math.max(left, DURATIONS.getOrDefault(id, left));
        var player = Minecraft.getInstance().player;
        float elapsed = player == null ? 0 : Mth.clamp(player.tickCount - received + partialTick, 0f, 5f);
        return Mth.clamp(1f - (left - elapsed) / total, 0f, 1f);
    }

    public static int getDisabledTicks(String skillId) {
        return DISABLED.getOrDefault(skillId, 0);
    }
}
