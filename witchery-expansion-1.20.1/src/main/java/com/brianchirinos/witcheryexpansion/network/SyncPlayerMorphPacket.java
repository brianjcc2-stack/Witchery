package com.brianchirinos.witcheryexpansion.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

/**
 * Broadcasts a player's active physical/spectral morph to all tracking clients so animal/smoke forms render in multiplayer.
 */
public class SyncPlayerMorphPacket {
    private final UUID playerId;
    private final String morphId;

    public SyncPlayerMorphPacket(UUID playerId, String morphId) {
        this.playerId = playerId;
        this.morphId = morphId;
    }

    public static void encode(SyncPlayerMorphPacket msg, FriendlyByteBuf buf) {
        buf.writeUUID(msg.playerId);
        buf.writeUtf(msg.morphId, 64);
    }

    public static SyncPlayerMorphPacket decode(FriendlyByteBuf buf) {
        return new SyncPlayerMorphPacket(buf.readUUID(), buf.readUtf(64));
    }

    public static void handle(SyncPlayerMorphPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                        ClientPacketHandlers.handleSyncPlayerMorph(msg.playerId, msg.morphId)));
        ctx.get().setPacketHandled(true);
    }
}
