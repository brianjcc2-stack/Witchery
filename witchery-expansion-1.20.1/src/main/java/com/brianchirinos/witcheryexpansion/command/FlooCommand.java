package com.brianchirinos.witcheryexpansion.command;

import com.brianchirinos.witcheryexpansion.block.ModBlocks;
import com.brianchirinos.witcheryexpansion.floo.FlooNetworkSavedData;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Floo Network travel & listing command (/floo list, /floo <destino>).
 */
public final class FlooCommand {
    private FlooCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("floo")
                .then(Commands.literal("list")
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            var all = FlooNetworkSavedData.get(player.server).getAll();
                            if (all.isEmpty()) {
                                player.sendSystemMessage(Component.literal("No hay chimeneas registradas en la Red Flu.")
                                        .withStyle(ChatFormatting.GRAY));
                            } else {
                                String names = String.join(", ", all.stream().map(FlooNetworkSavedData.FireplaceLocation::name).toList());
                                player.sendSystemMessage(Component.literal("🔥 Chimeneas en la Red Flu: " + names)
                                        .withStyle(ChatFormatting.GREEN));
                            }
                            return 1;
                        }))
                .then(Commands.argument("destination", StringArgumentType.greedyString())
                        .executes(ctx -> {
                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                            boolean inFloo = player.level().getBlockState(player.blockPosition()).is(ModBlocks.FLOO_FIRE.get());
                            if (!inFloo && !player.hasPermissions(2)) {
                                player.sendSystemMessage(Component.literal("Debes estar dentro de una llama verde de Red Flu para viajar.")
                                        .withStyle(ChatFormatting.RED));
                                return 0;
                            }
                            String dest = StringArgumentType.getString(ctx, "destination");
                            return FlooNetworkSavedData.teleportPlayer(player, dest) ? 1 : 0;
                        })));
    }
}
