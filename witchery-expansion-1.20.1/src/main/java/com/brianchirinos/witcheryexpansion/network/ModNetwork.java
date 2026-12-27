package com.brianchirinos.witcheryexpansion.network;

import com.brianchirinos.witcheryexpansion.WitcheryExpansion;
import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

public final class ModNetwork {
    private static final String PROTOCOL = "5";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(WitcheryExpansion.MOD_ID, "main"),
            () -> PROTOCOL,
            PROTOCOL::equals,
            PROTOCOL::equals
    );

    private static int nextId = 0;

    private ModNetwork() {
    }

    public static void register() {
        CHANNEL.registerMessage(nextId++, SyncMagicDataPacket.class,
                SyncMagicDataPacket::encode, SyncMagicDataPacket::decode,
                SyncMagicDataPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(nextId++, SyncSupremeWitchPacket.class,
                SyncSupremeWitchPacket::encode, SyncSupremeWitchPacket::decode,
                SyncSupremeWitchPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(nextId++, SyncPlayerMorphPacket.class,
                SyncPlayerMorphPacket::encode, SyncPlayerMorphPacket::decode,
                SyncPlayerMorphPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(nextId++, UnlockSkillPacket.class,
                UnlockSkillPacket::encode, UnlockSkillPacket::decode,
                UnlockSkillPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));

        CHANNEL.registerMessage(nextId++, CovenActionPacket.class,
                CovenActionPacket::encode, CovenActionPacket::decode,
                CovenActionPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));

        CHANNEL.registerMessage(nextId++, ToggleMorphPacket.class,
                ToggleMorphPacket::encode, ToggleMorphPacket::decode,
                ToggleMorphPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));

        CHANNEL.registerMessage(nextId++, PathActionPacket.class,
                PathActionPacket::encode, PathActionPacket::decode,
                PathActionPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));

        CHANNEL.registerMessage(nextId++, CastSymbolSpellPacket.class,
                CastSymbolSpellPacket::encode, CastSymbolSpellPacket::decode,
                CastSymbolSpellPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));

        CHANNEL.registerMessage(nextId++, BabaYagaAskPacket.class,
                BabaYagaAskPacket::encode, BabaYagaAskPacket::decode,
                BabaYagaAskPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));

        CHANNEL.registerMessage(nextId++, BabaYagaReplyPacket.class,
                BabaYagaReplyPacket::encode, BabaYagaReplyPacket::decode,
                BabaYagaReplyPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));

        CHANNEL.registerMessage(nextId++, ActivateCurioRelicPacket.class,
                ActivateCurioRelicPacket::encode, ActivateCurioRelicPacket::decode,
                ActivateCurioRelicPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    public static void syncToClient(ServerPlayer player) {
        MagicDataProvider.get(player).ifPresent(data ->
                CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new SyncMagicDataPacket(data.serializeNBT())));
    }
}
