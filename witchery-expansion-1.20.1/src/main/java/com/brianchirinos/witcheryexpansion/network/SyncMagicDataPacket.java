package com.brianchirinos.witcheryexpansion.network;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class SyncMagicDataPacket {
    private final CompoundTag data;

    public SyncMagicDataPacket(CompoundTag data) {
        this.data = data;
    }

    public static void encode(SyncMagicDataPacket msg, FriendlyByteBuf buf) {
        buf.writeNbt(msg.data);
    }

    public static SyncMagicDataPacket decode(FriendlyByteBuf buf) {
        CompoundTag tag = buf.readNbt();
        return new SyncMagicDataPacket(tag != null ? tag : new CompoundTag());
    }

    public static void handle(SyncMagicDataPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandlers.handleSyncMagicData(msg.data)));
        ctx.get().setPacketHandled(true);
    }
}
