package com.brianchirinos.witcheryexpansion.network;

import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.coven.SupremeWitchSavedData;
import com.brianchirinos.witcheryexpansion.path.ActiveMorph;
import com.brianchirinos.witcheryexpansion.path.MorphManager;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;

import java.util.UUID;

public final class ClientPacketHandlers {
    private ClientPacketHandlers() {
    }

    public static void handleSyncMagicData(CompoundTag tag) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            MagicDataProvider.get(mc.player).ifPresent(data -> {
                data.deserializeNBT(tag);
                MorphManager.setClientMorph(mc.player.getUUID(), data.getActiveMorph());
                mc.player.refreshDimensions();
            });
        }
    }

    public static void handleSyncSupremeWitch(String uuid, String name, boolean auraEnabled, int auraColor, int auraAmount) {
        SupremeWitchSavedData.clientSupremeUUID = uuid;
        SupremeWitchSavedData.clientSupremeName = name;
        SupremeWitchSavedData.clientAuraEnabled = auraEnabled;
        SupremeWitchSavedData.clientAuraColor = auraColor;
        SupremeWitchSavedData.clientAuraAmount = auraAmount;
    }

    public static void handleSyncPlayerMorph(UUID playerId, String morphId) {
        ActiveMorph morph = ActiveMorph.byId(morphId);
        MorphManager.setClientMorph(playerId, morph);
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            var player = mc.level.getPlayerByUUID(playerId);
            if (player != null) {
                player.refreshDimensions();
            }
        }
    }
}
