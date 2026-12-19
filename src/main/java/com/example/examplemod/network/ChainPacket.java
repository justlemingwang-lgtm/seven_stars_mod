package com.example.examplemod.network;

import com.example.examplemod.client.renderer.LinkRenderer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;
import java.util.function.Supplier;

public record ChainPacket(int start, int end) {
    public void encode(FriendlyByteBuf buf) { buf.writeVarInt(start).writeVarInt(end); }
    public static ChainPacket decode(FriendlyByteBuf buf) { return new ChainPacket(buf.readVarInt(), buf.readVarInt()); }
    public void handle(Supplier<NetworkEvent.Context> context) {
        LinkRenderer.show(start, end);
        context.get().setPacketHandled(true);
    }
}
