package com.brianchirinos.witcheryexpansion.command;

import com.brianchirinos.witcheryexpansion.coven.BabaYagaLLMClient;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * In-game consultation commands: /babayaga [pregunta] and /baba [pregunta].
 */
public final class BabaYagaCommand {
    private BabaYagaCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        registerAlias(dispatcher, "babayaga");
        registerAlias(dispatcher, "baba");
    }

    private static void registerAlias(CommandDispatcher<CommandSourceStack> dispatcher, String name) {
        dispatcher.register(Commands.literal(name)
                .executes(ctx -> answer(ctx.getSource().getPlayerOrException(), ""))
                .then(Commands.argument("pregunta", StringArgumentType.greedyString())
                        .executes(ctx -> answer(
                                ctx.getSource().getPlayerOrException(),
                                StringArgumentType.getString(ctx, "pregunta")))));
    }

    private static int answer(ServerPlayer player, String question) {
        BabaYagaLLMClient.consultAsync(player, question, reply ->
                player.sendSystemMessage(Component.literal("✦ [Baba Yaga] ")
                        .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD)
                        .append(Component.literal(reply).withStyle(ChatFormatting.LIGHT_PURPLE))));
        return 1;
    }
}
