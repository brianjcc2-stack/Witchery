package com.brianchirinos.witcheryexpansion.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class SyncSupremeWitchPacket {
    private final String uuid;
    private final String name;
    private final boolean auraEnabled;
    private final int auraColor;
    private final int auraAmount;

    public SyncSupremeWitchPacket(String uuid, String name, boolean auraEnabled, int auraColor, int auraAmount) {
        this.uuid = uuid != null ? uuid : "";
        this.name = name != null ? name : "";
        this.auraEnabled = auraEnabled;
        this.auraColor = auraColor;
        this.auraAmount = auraAmount;
    }

    public static void encode(SyncSupremeWitchPacket msg, FriendlyByteBuf buf) {
        buf.writeUtf(msg.uuid, 64);
        buf.writeUtf(msg.name, 64);
        buf.writeBoolean(msg.auraEnabled);
        buf.writeInt(msg.auraColor);
        buf.writeVarInt(msg.auraAmount);
    }

    public static SyncSupremeWitchPacket decode(FriendlyByteBuf buf) {
        return new SyncSupremeWitchPacket(
                buf.readUtf(64),
                buf.readUtf(64),
                buf.readBoolean(),
                buf.readInt(),
                buf.readVarInt()
        );
    }

    public static void handle(SyncSupremeWitchPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                        ClientPacketHandlers.handleSyncSupremeWitch(
                                msg.uuid, msg.name, msg.auraEnabled, msg.auraColor, msg.auraAmount)));
        ctx.get().setPacketHandled(true);
    }
}
