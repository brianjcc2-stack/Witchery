package com.brianchirinos.witcheryexpansion.network;

import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class UnlockSkillPacket {
    private final String skillId;

    public UnlockSkillPacket(String skillId) {
        this.skillId = skillId;
    }

    public static void encode(UnlockSkillPacket msg, FriendlyByteBuf buf) {
        buf.writeUtf(msg.skillId, 128);
    }

    public static UnlockSkillPacket decode(FriendlyByteBuf buf) {
        return new UnlockSkillPacket(buf.readUtf(128));
    }

    public static void handle(UnlockSkillPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;
            MagicDataProvider.get(player).ifPresent(data -> {
                if (data.unlockSkill(msg.skillId)) {
                    player.level().playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE,
                            SoundSource.PLAYERS, 0.8f, 1.2f);
                    ModNetwork.syncToClient(player);
                }
            });
        });
        ctx.get().setPacketHandled(true);
    }
}
