package com.brianchirinos.witcheryexpansion.network;

import com.brianchirinos.witcheryexpansion.client.GrimoireScreen;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * S2C reply delivered directly to the open GrimoireScreen Historia tab.
 */
public class BabaYagaReplyPacket {
    private final String reply;

    public BabaYagaReplyPacket(String reply) {
        this.reply = reply == null ? "" : reply;
    }

    public static void encode(BabaYagaReplyPacket msg, FriendlyByteBuf buf) {
        buf.writeUtf(msg.reply, 1000);
    }

    public static BabaYagaReplyPacket decode(FriendlyByteBuf buf) {
        return new BabaYagaReplyPacket(buf.readUtf(1000));
    }

    public static void handle(BabaYagaReplyPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> GrimoireScreen.setBabaYagaReply(msg.reply)));
        ctx.get().setPacketHandled(true);
    }
}
