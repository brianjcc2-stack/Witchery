package com.brianchirinos.witcheryexpansion.network;

import com.brianchirinos.witcheryexpansion.integration.CuriosCompat;
import com.brianchirinos.witcheryexpansion.item.DowsingCompassItem;
import com.brianchirinos.witcheryexpansion.item.PocketTalismanItem;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * C2S packet triggered by the 'Activate Equipped Talisman / Compass' keybind ('R' / 'Z'),
 * activating an inscribed Pocket Talisman or attuned Dowsing Compass directly from Curios
 * slots (or offhand/inventory fallback) without occupying the main hotbar.
 */
public class ActivateCurioRelicPacket {
    public ActivateCurioRelicPacket() {
    }

    public static void encode(ActivateCurioRelicPacket msg, FriendlyByteBuf buf) {
    }

    public static ActivateCurioRelicPacket decode(FriendlyByteBuf buf) {
        return new ActivateCurioRelicPacket();
    }

    public static void handle(ActivateCurioRelicPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sp = ctx.get().getSender();
            if (sp == null) return;

            List<ItemStack> candidates = new ArrayList<>(CuriosCompat.findEquippedStacks(sp,
                    s -> s.getItem() instanceof PocketTalismanItem || s.getItem() instanceof DowsingCompassItem));
            if (sp.getOffhandItem().getItem() instanceof PocketTalismanItem
                    || sp.getOffhandItem().getItem() instanceof DowsingCompassItem) {
                candidates.add(sp.getOffhandItem());
            }

            for (ItemStack st : candidates) {
                if (st.getItem() instanceof PocketTalismanItem talisman && !sp.getCooldowns().isOnCooldown(talisman)) {
                    if (PocketTalismanItem.activateStack(sp, st)) return;
                } else if (st.getItem() instanceof DowsingCompassItem compass && !sp.getCooldowns().isOnCooldown(compass)) {
                    if (DowsingCompassItem.activateStack(sp, st)) return;
                }
            }

            sp.displayClientMessage(Component.translatable("message.witchery_expansion.curio_relic_none")
                    .withStyle(ChatFormatting.GRAY), true);
        });
        ctx.get().setPacketHandled(true);
    }
}
