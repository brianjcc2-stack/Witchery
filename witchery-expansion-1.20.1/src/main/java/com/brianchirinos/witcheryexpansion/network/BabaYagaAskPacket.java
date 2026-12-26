package com.brianchirinos.witcheryexpansion.network;

import com.brianchirinos.witcheryexpansion.coven.BabaYagaLLMClient;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.function.Supplier;

/**
 * C2S consultation sent from the Baba Yaga query box in GrimoireScreen.
 */
public class BabaYagaAskPacket {
    private final String question;

    public BabaYagaAskPacket(String question) {
        this.question = question == null ? "" : question;
    }

    public static void encode(BabaYagaAskPacket msg, FriendlyByteBuf buf) {
        buf.writeUtf(msg.question, 200);
    }

    public static BabaYagaAskPacket decode(FriendlyByteBuf buf) {
        return new BabaYagaAskPacket(buf.readUtf(200));
    }

    public static void handle(BabaYagaAskPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;
            BabaYagaLLMClient.consultAsync(player, msg.question, reply -> {
                ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new BabaYagaReplyPacket(reply));
                player.sendSystemMessage(Component.literal("✦ [Baba Yaga] ")
                        .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD)
                        .append(Component.literal(reply).withStyle(ChatFormatting.LIGHT_PURPLE)));
            });
        });
        ctx.get().setPacketHandled(true);
    }
}
