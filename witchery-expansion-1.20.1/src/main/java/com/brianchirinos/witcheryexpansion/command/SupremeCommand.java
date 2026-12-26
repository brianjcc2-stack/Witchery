package com.brianchirinos.witcheryexpansion.command;

import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.coven.SevenWonder;
import com.brianchirinos.witcheryexpansion.coven.SupremeWitchSavedData;
import com.brianchirinos.witcheryexpansion.network.ModNetwork;
import com.brianchirinos.witcheryexpansion.progression.MagicBranch;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * Specialist Mastery & Personal Aura command (/especialista, /maestria, plus legacy /suprema & /supreme aliases).
 * Replaces the old single-throne Supreme Witch system with XP-driven Vocation Specialization!
 */
public final class SupremeCommand {
    private SupremeCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(build("especialista"));
        dispatcher.register(build("maestria"));
        dispatcher.register(build("suprema"));
        dispatcher.register(build("supreme"));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> build(String root) {
        return Commands.literal(root)
                .executes(ctx -> showStatus(ctx.getSource().getPlayerOrException()))
                .then(Commands.literal("status")
                        .executes(ctx -> showStatus(ctx.getSource().getPlayerOrException())))
                .then(Commands.literal("hitos")
                        .executes(ctx -> showWonders(ctx.getSource().getPlayerOrException())))
                .then(Commands.literal("maravillas")
                        .executes(ctx -> showWonders(ctx.getSource().getPlayerOrException())))
                .then(Commands.literal("elegir")
                        .then(Commands.argument("rama", StringArgumentType.word())
                                .executes(ctx -> chooseSpecialty(ctx.getSource().getPlayerOrException(),
                                        StringArgumentType.getString(ctx, "rama"), true))))
                .then(Commands.literal("secundaria")
                        .then(Commands.argument("rama", StringArgumentType.word())
                                .executes(ctx -> chooseSpecialty(ctx.getSource().getPlayerOrException(),
                                        StringArgumentType.getString(ctx, "rama"), false))))
                .then(Commands.literal("silence")
                        .executes(ctx -> DarkWitchCommand.castDarkSilence(ctx.getSource().getPlayerOrException())))
                .then(Commands.literal("aura")
                        .executes(ctx -> toggleAura(ctx.getSource().getPlayerOrException()))
                        .then(Commands.literal("on")
                                .executes(ctx -> setAura(ctx.getSource().getPlayerOrException(), true)))
                        .then(Commands.literal("off")
                                .executes(ctx -> setAura(ctx.getSource().getPlayerOrException(), false)))
                        .then(Commands.literal("color")
                                .then(Commands.argument("colorName", StringArgumentType.word())
                                        .executes(ctx -> setAuraColor(ctx.getSource().getPlayerOrException(),
                                                StringArgumentType.getString(ctx, "colorName")))))
                        .then(Commands.literal("densidad")
                                .then(Commands.argument("amount", IntegerArgumentType.integer(1, 10))
                                        .executes(ctx -> setAuraAmount(ctx.getSource().getPlayerOrException(),
                                                IntegerArgumentType.getInteger(ctx, "amount"))))));
    }

    private static int chooseSpecialty(ServerPlayer player, String branchStr, boolean primary) {
        MagicBranch branch = MagicBranch.byId(branchStr);
        if (branch == null) {
            player.sendSystemMessage(Component.literal("Vocación desconocida. Opciones: alchemy, herbology, sorcery, rituals, curses, spirit, blood, nature.")
                    .withStyle(ChatFormatting.RED));
            return 0;
        }
        MagicDataProvider.get(player).ifPresent(d -> {
            if (primary) {
                d.setPrimarySpecialty(branch);
                player.sendSystemMessage(Component.literal("★ Especialidad Principal consagrada: ")
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                        .append(Component.translatable(branch.getTranslationKey()).withStyle(ChatFormatting.AQUA))
                        .append(Component.literal(" (+25% ganancia de XP y acceso a Gran Maestría Tier 4)").withStyle(ChatFormatting.GRAY)));
            } else {
                d.setSecondarySpecialty(branch);
                player.sendSystemMessage(Component.literal("✦ Especialidad Secundaria consagrada: ")
                        .withStyle(ChatFormatting.LIGHT_PURPLE)
                        .append(Component.translatable(branch.getTranslationKey()).withStyle(ChatFormatting.AQUA))
                        .append(Component.literal(" (+10% ganancia de XP y acceso a Maestría Tier 3)").withStyle(ChatFormatting.GRAY)));
            }
            ModNetwork.syncToClient(player);
        });
        return 1;
    }

    private static int showWonders(ServerPlayer player) {
        var b = SupremeWitchSavedData.getBreakdown(player);
        player.sendSystemMessage(Component.literal("★ HITOS DE MAESTRÍA POR ESPECIALIDAD (" + (b.wondersScore / 50) + "/7) ★")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        for (SevenWonder w : SevenWonder.values()) {
            boolean done = MagicDataProvider.get(player)
                    .map(d -> d.hasCompletedWonder(w.getKey())).orElse(false);
            player.sendSystemMessage(Component.literal((done ? "✔ " : "✘ ") + w.getDisplayTitle() + " ")
                    .withStyle(done ? ChatFormatting.GREEN : ChatFormatting.GRAY)
                    .append(Component.literal(w.getLoreQuote()).withStyle(ChatFormatting.DARK_PURPLE)));
        }
        return 1;
    }

    private static int showStatus(ServerPlayer player) {
        var b = SupremeWitchSavedData.getBreakdown(player);
        MagicDataProvider.get(player).ifPresent(d -> {
            String prim = d.getPrimarySpecialty() != null
                    ? Component.translatable(d.getPrimarySpecialty().getTranslationKey()).getString()
                    + " (Rango " + d.getBranchRank(d.getPrimarySpecialty()) + "/10)"
                    : "Sin elegir (/especialista elegir <rama> o en el Grimorio 'G')";
            String sec = d.getSecondarySpecialty() != null
                    ? Component.translatable(d.getSecondarySpecialty().getTranslationKey()).getString()
                    + " (Rango " + d.getBranchRank(d.getSecondarySpecialty()) + "/10)"
                    : "Sin elegir";

            player.sendSystemMessage(Component.literal("═══ Maestría de Especialista & Progresión XP ═══")
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            player.sendSystemMessage(Component.literal("• Especialidad Principal: " + prim).withStyle(ChatFormatting.AQUA));
            player.sendSystemMessage(Component.literal("• Especialidad Secundaria: " + sec).withStyle(ChatFormatting.LIGHT_PURPLE));
            player.sendSystemMessage(Component.literal(String.format(
                    "• Puntuación de Maestría Total: %d pts  (Nivel/Vocaciones: +%d | Códice: +%d | Hitos: +%d | Tareas: +%d | Senda/Familiar: +%d)",
                    b.getNetScore(), b.levelAndBranchesScore, b.codexScore, b.wondersScore, b.tasksScore, b.lineageScore))
                    .withStyle(ChatFormatting.YELLOW));
            player.sendSystemMessage(Component.literal("• Comandos: /especialista elegir <rama> | secundaria <rama> | hitos | aura [on|off|color|densidad]")
                    .withStyle(ChatFormatting.GRAY));
        });
        return 1;
    }

    private static boolean checkAuraAuth(ServerPlayer player) {
        boolean unlocked = MagicDataProvider.get(player).map(d -> d.isGrandMasterSpecialist()).orElse(false);
        if (!unlocked && !player.hasPermissions(2)) {
            player.sendSystemMessage(Component.literal("El Aura de Especialista se desbloquea al alcanzar Rango 7+ en tu Especialidad, Nivel 8+ en tu Senda o Nivel 25 de Brujería.")
                    .withStyle(ChatFormatting.RED));
            return false;
        }
        return true;
    }

    private static int toggleAura(ServerPlayer player) {
        if (!checkAuraAuth(player)) return 0;
        boolean next = MagicDataProvider.get(player).map(d -> !d.isAuraEnabled()).orElse(true);
        return setAura(player, next);
    }

    private static int setAura(ServerPlayer player, boolean enabled) {
        if (!checkAuraAuth(player)) return 0;
        MagicDataProvider.get(player).ifPresent(d -> {
            d.setAuraEnabled(enabled);
            ModNetwork.syncToClient(player);
        });
        player.sendSystemMessage(Component.literal(enabled
                        ? "✦ Aura de Especialista ACTIVADA."
                        : "✦ Aura de Especialista DESACTIVADA.")
                .withStyle(enabled ? ChatFormatting.GOLD : ChatFormatting.GRAY));
        return 1;
    }

    private static int setAuraColor(ServerPlayer player, String colorStr) {
        if (!checkAuraAuth(player)) return 0;
        int parsed = SupremeWitchSavedData.parseColor(colorStr);
        if (parsed == -1) {
            player.sendSystemMessage(Component.literal("Color inválido. Usa: auto, verde, morado, azul, rojo, dorado, blanco, rosa, naranja, negro o #RRGGBB.")
                    .withStyle(ChatFormatting.RED));
            return 0;
        }
        MagicDataProvider.get(player).ifPresent(d -> {
            d.setAuraColor(parsed);
            ModNetwork.syncToClient(player);
        });
        player.sendSystemMessage(Component.literal("✦ Color de aura cambiado a: " + SupremeWitchSavedData.getColorName(parsed))
                .withStyle(ChatFormatting.GOLD));
        return 1;
    }

    private static int setAuraAmount(ServerPlayer player, int amount) {
        if (!checkAuraAuth(player)) return 0;
        MagicDataProvider.get(player).ifPresent(d -> {
            d.setAuraDensity(amount);
            ModNetwork.syncToClient(player);
        });
        player.sendSystemMessage(Component.literal("✦ Densidad de aura ajustada a " + amount + "/10.")
                .withStyle(ChatFormatting.GOLD));
        return 1;
    }
}
