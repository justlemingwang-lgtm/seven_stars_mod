package com.example.examplemod.network;

import com.example.examplemod.ExampleMod;
import com.example.examplemod.workshop.Jetpack;
import com.example.examplemod.balance.Balance;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.simple.SimpleChannel;

public class ModNetwork {
    private static final String PROTOCOL_VERSION = "14";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            ResourceLocation.fromNamespaceAndPath(ExampleMod.MODID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    private static int packetId;

    public static void register() {
        CHANNEL.messageBuilder(SyncBossQiPacket.class, nextId(), NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncBossQiPacket::encode).decoder(SyncBossQiPacket::decode)
                .consumerMainThread(SyncBossQiPacket::handle).add();
        CHANNEL.messageBuilder(SyncSelfQiPacket.class, nextId())
                .encoder(SyncSelfQiPacket::encode)
                .decoder(SyncSelfQiPacket::decode)
                .consumerMainThread(SyncSelfQiPacket::handle)
                .add();
        CHANNEL.messageBuilder(SyncTargetQiPacket.class, nextId())
                .encoder(SyncTargetQiPacket::encode)
                .decoder(SyncTargetQiPacket::decode)
                .consumerMainThread(SyncTargetQiPacket::handle)
                .add();
        CHANNEL.messageBuilder(RequestTargetQiPacket.class, nextId())
                .encoder(RequestTargetQiPacket::encode)
                .decoder(RequestTargetQiPacket::decode)
                .consumerMainThread(RequestTargetQiPacket::handle)
                .add();
        CHANNEL.messageBuilder(SyncPlayerSkillDataPacket.class, nextId())
                .encoder(SyncPlayerSkillDataPacket::encode)
                .decoder(SyncPlayerSkillDataPacket::decode)
                .consumerMainThread(SyncPlayerSkillDataPacket::handle)
                .add();
        CHANNEL.messageBuilder(UnlockSkillPacket.class, nextId())
                .encoder(UnlockSkillPacket::encode)
                .decoder(UnlockSkillPacket::decode)
                .consumerMainThread(UnlockSkillPacket::handle)
                .add();
        CHANNEL.messageBuilder(WriteSkillToScrollPacket.class, nextId())
                .encoder(WriteSkillToScrollPacket::encode)
                .decoder(WriteSkillToScrollPacket::decode)
                .consumerMainThread(WriteSkillToScrollPacket::handle)
                .add();
        CHANNEL.messageBuilder(RemoveSkillFromScrollPacket.class, nextId())
                .encoder(RemoveSkillFromScrollPacket::encode)
                .decoder(RemoveSkillFromScrollPacket::decode)
                .consumerMainThread(RemoveSkillFromScrollPacket::handle)
                .add();
        CHANNEL.messageBuilder(CastSkillPacket.class, nextId())
                .encoder(CastSkillPacket::encode)
                .decoder(CastSkillPacket::decode)
                .consumerMainThread(CastSkillPacket::handle)
                .add();
        CHANNEL.messageBuilder(WriteScrollPacket.class, nextId())
                .encoder(WriteScrollPacket::encode)
                .decoder(WriteScrollPacket::decode)
                .consumerMainThread(WriteScrollPacket::handle)
                .add();
        CHANNEL.messageBuilder(SyncSkillStatePacket.class, nextId())
                .encoder(SyncSkillStatePacket::encode)
                .decoder(SyncSkillStatePacket::decode)
                .consumerMainThread(SyncSkillStatePacket::handle)
                .add();
        CHANNEL.messageBuilder(SyncCodexProgressPacket.class, nextId())
                .encoder(SyncCodexProgressPacket::encode)
                .decoder(SyncCodexProgressPacket::decode)
                .consumerMainThread(SyncCodexProgressPacket::handle)
                .add();
        CHANNEL.messageBuilder(SyncArmorDisablePacket.class, nextId(), NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncArmorDisablePacket::encode)
                .decoder(SyncArmorDisablePacket::decode)
                .consumerMainThread(SyncArmorDisablePacket::handle)
                .add();
        CHANNEL.messageBuilder(QinglongIllusionPacket.class, nextId(), NetworkDirection.PLAY_TO_CLIENT)
                .encoder(QinglongIllusionPacket::encode)
                .decoder(QinglongIllusionPacket::decode)
                .consumerMainThread(QinglongIllusionPacket::handle)
                .add();
        CHANNEL.messageBuilder(CastDefensePacket.class, nextId(), NetworkDirection.PLAY_TO_SERVER)
                .encoder((packet, buf) -> {}).decoder(buf -> new CastDefensePacket())
                .consumerMainThread(CastDefensePacket::handle).add();
        CHANNEL.messageBuilder(Jetpack.Input.class, nextId(), NetworkDirection.PLAY_TO_SERVER)
                .encoder((packet, buf) -> buf.writeBoolean(packet.thrust())).decoder(buf -> new Jetpack.Input(buf.readBoolean()))
                .consumerMainThread(Jetpack.Input::handle).add();
        CHANNEL.messageBuilder(Balance.State.class, nextId(), NetworkDirection.PLAY_TO_CLIENT)
                .encoder((packet,buf)->buf.writeVarInt(packet.bits())).decoder(buf->new Balance.State(buf.readVarInt()))
                .consumerMainThread((packet,ctx)->{Balance.client=packet.bits();ctx.get().setPacketHandled(true);}).add();
        CHANNEL.messageBuilder(Balance.ToggleLevel.class, nextId(), NetworkDirection.PLAY_TO_SERVER)
                .encoder((packet,buf)->buf.writeVarInt(packet.slot()))
                .decoder(buf->new Balance.ToggleLevel(buf.readVarInt()))
                .consumerMainThread((packet,ctx)->{
                    if(packet.slot()==-2)com.example.examplemod.disorder.FourfoldArmor.cycle(ctx.get().getSender());
                    else Balance.toggleLevel(ctx.get().getSender(),packet.slot());
                    ctx.get().setPacketHandled(true);
                }).add();
        CHANNEL.messageBuilder(Balance.Miss.class,nextId(),NetworkDirection.PLAY_TO_SERVER)
                .encoder((packet,buf)->{}).decoder(buf->new Balance.Miss())
                .consumerMainThread((packet,ctx)->{Balance.miss(ctx.get().getSender());ctx.get().setPacketHandled(true);}).add();
        CHANNEL.messageBuilder(ChainPacket.class, nextId(), NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ChainPacket::encode).decoder(ChainPacket::decode).consumerMainThread(ChainPacket::handle).add();
    }

    private static int nextId() {
        return packetId++;
    }
}
