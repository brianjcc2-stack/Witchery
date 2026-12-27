package com.brianchirinos.witcheryexpansion.command;

import com.brianchirinos.witcheryexpansion.devotion.Deity;
import com.brianchirinos.witcheryexpansion.devotion.DeityDevotionManager;
import com.brianchirinos.witcheryexpansion.devotion.DeityMentor;
import com.brianchirinos.witcheryexpansion.devotion.DevotionSavedData;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Pantheon Devotion command (/rezar, /devocion, /dios):
 * status, miracle activation, and complete deity offering guide.
 * Consecration and prayer happen physically with offerings at an Altar, lit Candle, or Cauldron!
 */
public final class DevotionCommand {
    private DevotionCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        registerRoot(dispatcher, "rezar");
        registerRoot(dispatcher, "devocion");
        registerRoot(dispatcher, "dios");
    }

    private static void registerRoot(CommandDispatcher<CommandSourceStack> dispatcher, String name) {
        dispatcher.register(Commands.literal(name)
                .executes(ctx -> showStatus(ctx.getSource().getPlayerOrException()))
                .then(Commands.literal("status").executes(ctx -> showStatus(ctx.getSource().getPlayerOrException())))
                .then(Commands.literal("milagro").executes(ctx -> {
                    ServerPlayer sp = ctx.getSource().getPlayerOrException();
                    return DeityDevotionManager.invokeMiracle(sp.serverLevel(), sp) ? 1 : 0;
                }))
                .then(Commands.literal("hablar")
                        .executes(ctx -> speakToDeity(ctx.getSource().getPlayerOrException(), ""))
                        .then(Commands.argument("pregunta", StringArgumentType.greedyString())
                                .executes(ctx -> speakToDeity(
                                        ctx.getSource().getPlayerOrException(),
                                        StringArgumentType.getString(ctx, "pregunta")))))
                .then(Commands.literal("dioses").executes(ctx -> showGods(ctx.getSource().getPlayerOrException())))
                .then(Commands.literal("guia").executes(ctx -> showGods(ctx.getSource().getPlayerOrException()))));
    }

    private static int showStatus(ServerPlayer sp) {
        DevotionSavedData.DevotionRecord rec = DevotionSavedData.get(sp.serverLevel()).getOrCreate(sp.getUUID());
        if (rec.deity == null) {
            sp.sendSystemMessage(Component.translatable("message.witchery_expansion.devotion.none")
                    .withStyle(ChatFormatting.GRAY));
            return showGods(sp);
        }
        Deity d = rec.deity;
        int rank = rec.getRank();
        sp.sendSystemMessage(Component.translatable("message.witchery_expansion.devotion.status_header",
                        Component.translatable(d.getNameKey()),
                        Component.translatable(d.getTitleKey()))
                .withStyle(d.getColor(), ChatFormatting.BOLD));
        sp.sendSystemMessage(Component.translatable("message.witchery_expansion.devotion.status_rank",
                        rank, Component.translatable(d.getRankKey(rank)), rec.xp, rec.getNextRankXp(), rec.totalPrayers)
                .withStyle(ChatFormatting.GOLD));
        sp.sendSystemMessage(Component.translatable(d.getOfferingsKey()).withStyle(ChatFormatting.GRAY));
        sp.sendSystemMessage(Component.translatable("message.witchery_expansion.devotion.status_miracle_hint")
                .withStyle(ChatFormatting.AQUA));
        return 1;
    }

    private static int showGods(ServerPlayer sp) {
        sp.sendSystemMessage(Component.translatable("message.witchery_expansion.devotion.guide_header")
                .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD));
        for (Deity d : Deity.values()) {
            sp.sendSystemMessage(Component.literal("• ")
                    .append(Component.translatable(d.getNameKey()).withStyle(d.getColor(), ChatFormatting.BOLD))
                    .append(Component.literal(" — ").withStyle(ChatFormatting.DARK_GRAY))
                    .append(Component.translatable(d.getTitleKey()).withStyle(ChatFormatting.GRAY)));
            sp.sendSystemMessage(Component.literal("   ").append(Component.translatable(d.getOfferingsKey()).withStyle(ChatFormatting.YELLOW)));
        }
        sp.sendSystemMessage(Component.translatable("message.witchery_expansion.devotion.guide_footer")
                .withStyle(ChatFormatting.DARK_GRAY));
        return 1;
    }

    private static int speakToDeity(ServerPlayer sp, String question) {
        DevotionSavedData.DevotionRecord rec = DevotionSavedData.get(sp.serverLevel()).getOrCreate(sp.getUUID());
        Deity target = rec.deity != null ? rec.deity : Deity.LEONARD;
        DeityMentor.speakAsync(sp, target, question);
        return 1;
    }
}
