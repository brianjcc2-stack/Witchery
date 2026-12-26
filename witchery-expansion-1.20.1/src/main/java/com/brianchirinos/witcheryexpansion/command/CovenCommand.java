package com.brianchirinos.witcheryexpansion.command;

import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.coven.CovenRaidManager;
import com.brianchirinos.witcheryexpansion.coven.CovenTask;
import com.brianchirinos.witcheryexpansion.coven.CovenTaskManager;
import com.brianchirinos.witcheryexpansion.coven.WeeklyQuestEngine;
import com.brianchirinos.witcheryexpansion.coven.WitchAdvisor;
import com.brianchirinos.witcheryexpansion.network.ModNetwork;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.Random;

/**
 * Coven management command (/coven and /aquelarre) for tasks, weekly decrees, oracle advice, and rival raids.
 */
public final class CovenCommand {
    private CovenCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(build("coven"));
        dispatcher.register(build("aquelarre"));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> build(String root) {
        return Commands.literal(root)
                .then(Commands.literal("task")
                        .executes(ctx -> showTask(ctx.getSource().getPlayerOrException())))
                .then(Commands.literal("newtask")
                        .executes(ctx -> requestTask(ctx.getSource().getPlayerOrException())))
                .then(Commands.literal("deliver")
                        .executes(ctx -> deliverTask(ctx.getSource().getPlayerOrException())))
                .then(Commands.literal("advisor")
                        .executes(ctx -> {
                            WitchAdvisor.whisperProgression(ctx.getSource().getPlayerOrException());
                            return 1;
                        }))
                .then(Commands.literal("weekly")
                        .executes(ctx -> {
                            WeeklyQuestEngine.displayToPlayer(ctx.getSource().getPlayerOrException());
                            return 1;
                        }))
                .then(Commands.literal("raid")
                        .requires(src -> src.hasPermission(2))
                        .executes(ctx -> {
                            CovenRaidManager.triggerRaid(ctx.getSource().getPlayerOrException(), true);
                            return 1;
                        }));
    }

    private static int showTask(ServerPlayer player) {
        MagicDataProvider.get(player).ifPresent(data -> {
            CovenTask task = CovenTaskManager.get(data.getActiveCovenTaskId());
            if (task == null) {
                player.sendSystemMessage(Component.literal("No tienes ninguna tarea activa. Usa /coven newtask o el Grimorio.")
                        .withStyle(ChatFormatting.YELLOW));
                return;
            }
            player.sendSystemMessage(Component.literal("📜 [" + task.getTitle() + "] " + task.getDescription()
                            + " (" + task.countInInventory(player) + "/" + task.getRequiredAmount() + ")")
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
        });
        return 1;
    }

    private static int requestTask(ServerPlayer player) {
        MagicDataProvider.get(player).ifPresent(data -> {
            CovenTask next = CovenTaskManager.assignRandomTask(new Random(), data.getActiveCovenTaskId());
            if (next != null) {
                data.setActiveCovenTaskId(next.getId());
                ModNetwork.syncToClient(player);
                player.sendSystemMessage(Component.literal("📜 Nueva tarea asignada: " + next.getTitle() + " — " + next.getDescription())
                        .withStyle(ChatFormatting.LIGHT_PURPLE));
            }
        });
        return 1;
    }

    private static int deliverTask(ServerPlayer player) {
        MagicDataProvider.get(player).ifPresent(data -> {
            CovenTask task = CovenTaskManager.get(data.getActiveCovenTaskId());
            if (task == null) {
                player.sendSystemMessage(Component.literal("No tienes ninguna tarea activa.").withStyle(ChatFormatting.RED));
                return;
            }
            if (!task.completeAndReward(player)) {
                player.sendSystemMessage(Component.literal("Tributos insuficientes ("
                        + task.countInInventory(player) + "/" + task.getRequiredAmount() + ").")
                        .withStyle(ChatFormatting.RED));
            }
        });
        return 1;
    }
}
