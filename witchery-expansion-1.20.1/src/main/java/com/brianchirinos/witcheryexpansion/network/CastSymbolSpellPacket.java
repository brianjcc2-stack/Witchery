package com.brianchirinos.witcheryexpansion.network;

import com.brianchirinos.witcheryexpansion.item.MysticBranchItem;
import com.brianchirinos.witcheryexpansion.symbology.SymbologyRegistry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * C2S packet sent when the player releases right-click after tracing runic strokes with the Mystic Branch.
 */
public class CastSymbolSpellPacket {
    private final String strokes;

    public CastSymbolSpellPacket(String strokes) {
        this.strokes = strokes == null ? "" : strokes;
    }

    public static void encode(CastSymbolSpellPacket msg, FriendlyByteBuf buf) {
        buf.writeUtf(msg.strokes, 16);
    }

    public static CastSymbolSpellPacket decode(FriendlyByteBuf buf) {
        return new CastSymbolSpellPacket(buf.readUtf(16));
    }

    public static void handle(CastSymbolSpellPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null || msg.strokes.isEmpty()) return;

            ItemStack wand = player.getMainHandItem();
            if (!(wand.getItem() instanceof MysticBranchItem)) {
                wand = player.getOffhandItem();
            }
            if (wand.getItem() instanceof MysticBranchItem && !player.getCooldowns().isOnCooldown(wand.getItem())) {
                SymbologyRegistry.executeSpell(player, wand, msg.strokes);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
