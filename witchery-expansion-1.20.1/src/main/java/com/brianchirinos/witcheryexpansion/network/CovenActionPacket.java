package com.brianchirinos.witcheryexpansion.network;

import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.coven.CovenTask;
import com.brianchirinos.witcheryexpansion.coven.CovenTaskManager;
import com.brianchirinos.witcheryexpansion.coven.WeeklyQuestEngine;
import com.brianchirinos.witcheryexpansion.coven.WitchAdvisor;
import net.minecraft.ChatFormatting;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.Random;
import java.util.function.Supplier;

/**
 * C2S actions triggered from the Coven tab inside GrimoireScreen.
 */
public class CovenActionPacket {
    public static final int ACTION_REQUEST_TASK = 0;
    public static final int ACTION_DELIVER_TASK = 1;
    public static final int ACTION_SHOW_WEEKLY = 2;
    public static final int ACTION_ADVISOR = 3;

    private final int action;

    public CovenActionPacket(int action) {
        this.action = action;
    }

    public static void encode(CovenActionPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.action);
    }

    public static CovenActionPacket decode(FriendlyByteBuf buf) {
        return new CovenActionPacket(buf.readVarInt());
    }

    public static void handle(CovenActionPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;

            if (msg.action == ACTION_SHOW_WEEKLY) {
                WeeklyQuestEngine.displayToPlayer(player);
                return;
            }
            if (msg.action == ACTION_ADVISOR) {
                WitchAdvisor.whisperProgression(player);
                return;
            }

            MagicDataProvider.get(player).ifPresent(data -> {
                if (msg.action == ACTION_REQUEST_TASK) {
                    CovenTask next = CovenTaskManager.assignRandomTask(new Random(), data.getActiveCovenTaskId());
                    if (next != null) {
                        data.setActiveCovenTaskId(next.getId());
                        player.sendSystemMessage(Component.literal("📜 [Nueva Tarea del Aquelarre] ")
                                .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD)
                                .append(Component.literal(next.getTitle() + ": " + next.getDescription())
                                        .withStyle(ChatFormatting.LIGHT_PURPLE)));
                        ModNetwork.syncToClient(player);
                    }
                } else if (msg.action == ACTION_DELIVER_TASK) {
                    CovenTask active = CovenTaskManager.get(data.getActiveCovenTaskId());
                    if (active == null) {
                        player.displayClientMessage(Component.literal("No tienes ninguna tarea activa.")
                                .withStyle(ChatFormatting.RED), true);
                        return;
                    }
                    if (!active.completeAndReward(player)) {
                        player.displayClientMessage(Component.literal("Aún no reúnes los tributos requeridos ("
                                        + active.countInInventory(player) + "/" + active.getRequiredAmount() + ").")
                                .withStyle(ChatFormatting.RED), true);
                    }
                }
            });
        });
        ctx.get().setPacketHandled(true);
    }
}
