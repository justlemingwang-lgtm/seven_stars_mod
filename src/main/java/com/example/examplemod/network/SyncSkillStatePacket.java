package com.example.examplemod.network;

import com.example.examplemod.client.ClientSkillStateData;
import com.example.examplemod.stage2.SkillDisableManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

public record SyncSkillStatePacket(Map<String, Integer> cooldowns, Map<String, Integer> disabled, Map<String, Integer> durations) {
    public static void send(ServerPlayer player) {
        ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new SyncSkillStatePacket(SkillDisableManager.getCooldownTicks(player),
                        SkillDisableManager.getDisabledSkillTicks(player), SkillDisableManager.getCooldownDurations(player)));
    }
    public static void encode(SyncSkillStatePacket packet, FriendlyByteBuf buffer) {
        writeMap(buffer, packet.cooldowns);
        writeMap(buffer, packet.disabled);
        writeMap(buffer, packet.durations);
    }

    public static SyncSkillStatePacket decode(FriendlyByteBuf buffer) {
        return new SyncSkillStatePacket(readMap(buffer), readMap(buffer), readMap(buffer));
    }

    public static void handle(SyncSkillStatePacket packet, Supplier<NetworkEvent.Context> contextSupplier) {
        NetworkEvent.Context context = contextSupplier.get();
        context.enqueueWork(() -> ClientSkillStateData.set(packet.cooldowns, packet.disabled, packet.durations));
        context.setPacketHandled(true);
    }

    private static void writeMap(FriendlyByteBuf buffer, Map<String, Integer> map) {
        buffer.writeVarInt(map.size());
        map.forEach((skillId, ticks) -> {
            buffer.writeUtf(skillId);
            buffer.writeVarInt(ticks);
        });
    }

    private static Map<String, Integer> readMap(FriendlyByteBuf buffer) {
        int size = buffer.readVarInt();
        Map<String, Integer> map = new HashMap<>();
        for (int i = 0; i < size; i++) {
            map.put(buffer.readUtf(), buffer.readVarInt());
        }
        return map;
    }
}
