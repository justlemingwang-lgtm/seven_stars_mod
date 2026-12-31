package com.example.examplemod.relic;

import net.minecraft.world.entity.Entity;

import java.util.UUID;

/** A delayed projectile or echo inherits the cast id even if its victims die on different ticks. */
public final class TrialAttack implements AutoCloseable {
    private static final ThreadLocal<UUID> CURRENT = new ThreadLocal<>();
    private static final String KEY = "sevenstars_cast";
    private final UUID previous;

    private TrialAttack(UUID id) {
        previous = CURRENT.get();
        CURRENT.set(id);
    }
    public static TrialAttack begin() { return new TrialAttack(UUID.randomUUID()); }
    public static TrialAttack resume(UUID id) { return new TrialAttack(id); }
    public static UUID currentOrNew() { return CURRENT.get() == null ? UUID.randomUUID() : CURRENT.get(); }
    public static TrialAttack resume(Entity entity) {
        var tag = entity.getPersistentData();
        return new TrialAttack(tag.hasUUID(KEY) ? tag.getUUID(KEY) : entity.getUUID());
    }
    static void inherit(Entity e) {
        if (CURRENT.get() != null) e.getPersistentData().putUUID(KEY, CURRENT.get());
    }
    static UUID current() { return CURRENT.get(); }
    @Override public void close() {
        if (previous == null) CURRENT.remove();
        else CURRENT.set(previous);
    }
}
