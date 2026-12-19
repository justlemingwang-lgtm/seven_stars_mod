package com.example.examplemod.network;

import com.example.examplemod.skill.SkillManager;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record CastDefensePacket() {
    public static void handle(CastDefensePacket packet, Supplier<NetworkEvent.Context> supplier) {
        var context = supplier.get();
        var sender = context.getSender();
        if (sender != null) SkillManager.castDefense(sender);
        context.setPacketHandled(true);
    }
}
