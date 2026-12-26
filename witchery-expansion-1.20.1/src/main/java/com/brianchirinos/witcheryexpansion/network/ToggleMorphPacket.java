package com.brianchirinos.witcheryexpansion.network;

import com.brianchirinos.witcheryexpansion.path.MorphManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * C2S packet sent when pressing keybind 'V' or clicking the Transform button in the Paths tab.
 */
public class ToggleMorphPacket {
    public ToggleMorphPacket() {
    }

    public static void encode(ToggleMorphPacket msg, FriendlyByteBuf buf) {
    }

    public static ToggleMorphPacket decode(FriendlyByteBuf buf) {
        return new ToggleMorphPacket();
    }

    public static void handle(ToggleMorphPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null) {
                MorphManager.toggleQuickMorph(player);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
