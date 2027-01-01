package com.example.examplemod.network;

import com.example.examplemod.client.ClientQiData;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

/** The UUID is the vanilla boss bar ID, independent of the crosshair target. */
public record SyncBossQiPacket(UUID bar, int qi, int maxQi, int collapseTicks, int crashes) {
    public static void encode(SyncBossQiPacket packet, FriendlyByteBuf buf) {
        buf.writeUUID(packet.bar);
        buf.writeVarInt(packet.qi);
        buf.writeVarInt(packet.maxQi);
        buf.writeVarInt(packet.collapseTicks);
        buf.writeVarInt(packet.crashes + 1);
    }

    public static SyncBossQiPacket decode(FriendlyByteBuf buf) {
        return new SyncBossQiPacket(buf.readUUID(), buf.readVarInt(), buf.readVarInt(),
                buf.readVarInt(), buf.readVarInt() - 1);
    }

    public static void handle(SyncBossQiPacket packet, Supplier<NetworkEvent.Context> ctx) {
        ClientQiData.updateBoss(packet);
        ctx.get().setPacketHandled(true);
    }
}
