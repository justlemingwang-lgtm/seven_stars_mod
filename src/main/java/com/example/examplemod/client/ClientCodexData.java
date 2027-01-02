package com.example.examplemod.client;

import com.example.examplemod.codex.CodexProgress;

import java.util.Set;

public final class ClientCodexData {
    private static Set<String> unlocked = Set.of();

    private ClientCodexData() {
    }

    public static void setUnlocked(Set<String> chapters) {
        unlocked = Set.copyOf(chapters);
    }

    public static String visited(String key) {
        String prefix = "road/"+key+"/";
        return unlocked.stream().filter(k->k.startsWith(prefix)).map(k->k.substring(prefix.length())).findFirst().orElse("");
    }

    public static boolean canReadPath(String pathId) {
        return CodexProgress.canReadPath(pathId, unlocked);
    }
}
