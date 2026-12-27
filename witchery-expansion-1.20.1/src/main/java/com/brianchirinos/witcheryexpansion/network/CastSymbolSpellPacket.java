package com.brianchirinos.witcheryexpansion.network;

import art.arcane.witchery.infusion.SymbolSpell;
import com.brianchirinos.witcheryexpansion.integration.WitcheryCompat;
import com.brianchirinos.witcheryexpansion.symbology.SymbologyRegistry;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * C2S packet sent when a unique prefix-free Mystic Branch stroke locks (to cancel native
 * WITCMysticBranchDrawing so aiming never mutates the gesture or double-casts) and when
 * right-click is released to cast the locked spell at the player's Shift-selected level.
 */
public class CastSymbolSpellPacket {
    private final String strokes;
    private final int selectedLevel;
    private final boolean lockOnly;

    public CastSymbolSpellPacket(String strokes) {
        this(strokes, 1, false);
    }

    public CastSymbolSpellPacket(String strokes, int selectedLevel, boolean lockOnly) {
        this.strokes = strokes == null ? "" : strokes;
        this.selectedLevel = Math.max(1, selectedLevel);
        this.lockOnly = lockOnly;
    }

    public static void encode(CastSymbolSpellPacket msg, FriendlyByteBuf buf) {
        buf.writeUtf(msg.strokes, 16);
        buf.writeVarInt(msg.selectedLevel);
        buf.writeBoolean(msg.lockOnly);
    }

    public static CastSymbolSpellPacket decode(FriendlyByteBuf buf) {
        return new CastSymbolSpellPacket(buf.readUtf(16), buf.readVarInt(), buf.readBoolean());
    }

    public static String toWitcheryArrows(String udlr) {
        StringBuilder sb = new StringBuilder(udlr.length());
        for (int i = 0; i < udlr.length(); i++) {
            sb.append(switch (udlr.charAt(i)) {
                case 'U' -> '↑';
                case 'D' -> '↓';
                case 'L' -> '←';
                case 'R' -> '→';
                default -> udlr.charAt(i);
            });
        }
        return sb.toString();
    }

    public static void handle(CastSymbolSpellPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null || msg.strokes.isEmpty()) return;

            ItemStack wand = player.getMainHandItem();
            if (!WitcheryCompat.isMysticBranch(wand)) {
                wand = player.getOffhandItem();
            }
            if (!WitcheryCompat.isMysticBranch(wand)) return;

            // Cancel native AuramMods/Witchery drawing tracker cleanly on lock so aiming never alters or double-fires
            player.getPersistentData().remove("WITCMysticBranchDrawing");
            if (msg.lockOnly) return;

            if (player.getCooldowns().isOnCooldown(wand.getItem())) return;

            SymbolSpell nativeSpell = SymbolSpell.match(toWitcheryArrows(msg.strokes));
            if (nativeSpell != null) {
                int maxLevel = Math.max(1, nativeSpell.gestures().size());
                int lvl = Math.min(maxLevel, Math.max(1, msg.selectedLevel));
                nativeSpell.cast(player.serverLevel(), player, lvl);
                return;
            }
            SymbologyRegistry.executeSpell(player, wand, msg.strokes, msg.selectedLevel);
        });
        ctx.get().setPacketHandled(true);
    }
}
