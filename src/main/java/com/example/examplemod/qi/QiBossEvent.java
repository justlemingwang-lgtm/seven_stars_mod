package com.example.examplemod.qi;

import com.example.examplemod.network.ModNetwork;
import com.example.examplemod.network.SyncBossQiPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.network.PacketDistributor;

/** Send the second meter only to the players watching this health bar. */
public final class QiBossEvent extends ServerBossEvent {
    private final LivingEntity owner;
    private SyncBossQiPacket last;

    public QiBossEvent(LivingEntity owner, Component name, BossBarColor color, BossBarOverlay overlay) {
        super(name, color, overlay);
        this.owner = owner;
    }

    private SyncBossQiPacket snapshot() {
        return new SyncBossQiPacket(getId(), QiManager.getQi(owner), QiManager.getMaxQi(owner),
                QiManager.collapseTicks(owner), -1);
    }

    private static void send(ServerPlayer player, SyncBossQiPacket value) {
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), value);
    }

    @Override public void addPlayer(ServerPlayer player) {
        super.addPlayer(player);
        last = null;
        send(player, snapshot());
    }

    @Override public void removePlayer(ServerPlayer player) {
        if (!getPlayers().contains(player)) return;
        super.removePlayer(player);
        send(player, new SyncBossQiPacket(getId(), 0, 0, 0, -1));
    }

    @Override public void setProgress(float health) {
        super.setProgress(health);
        if (getPlayers().isEmpty()) return;
        var current = snapshot();
        if (current.equals(last)) return;
        last = current;
        for (var player : getPlayers()) send(player, current);
    }
}
