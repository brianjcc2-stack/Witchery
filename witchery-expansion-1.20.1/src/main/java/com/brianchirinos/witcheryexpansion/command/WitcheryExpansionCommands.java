package com.brianchirinos.witcheryexpansion.command;

import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.network.ModNetwork;
import com.brianchirinos.witcheryexpansion.progression.MagicBranch;
import com.brianchirinos.witcheryexpansion.updater.AddonUpdateManager;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

public final class WitcheryExpansionCommands {
    private WitcheryExpansionCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("witcheryexp")
                .requires(src -> src.hasPermission(2))
                .then(Commands.literal("info")
                        .executes(ctx -> showInfo(ctx.getSource(), ctx.getSource().getPlayerOrException()))
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> showInfo(ctx.getSource(), EntityArgument.getPlayer(ctx, "player")))))
                .then(Commands.literal("level")
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("value", IntegerArgumentType.integer(1, 200))
                                        .executes(ctx -> {
                                            ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                            int val = IntegerArgumentType.getInteger(ctx, "value");
                                            MagicDataProvider.get(target).ifPresent(data -> {
                                                data.setMagicLevel(val);
                                                ModNetwork.syncToClient(target);
                                            });
                                            ctx.getSource().sendSuccess(() -> Component.literal(
                                                    "Nivel de brujería de " + target.getScoreboardName() + " = " + val), true);
                                            return 1;
                                        }))))
                .then(Commands.literal("xp")
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("amount", FloatArgumentType.floatArg(1f))
                                        .executes(ctx -> {
                                            ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                            float amount = FloatArgumentType.getFloat(ctx, "amount");
                                            MagicDataProvider.get(target).ifPresent(data -> {
                                                data.addXp(amount, MagicBranch.RITUALS);
                                                ModNetwork.syncToClient(target);
                                            });
                                            ctx.getSource().sendSuccess(() -> Component.literal(
                                                    "Se añadieron " + amount + " XP de brujería a " + target.getScoreboardName()), true);
                                            return 1;
                                        }))))
                .then(Commands.literal("points")
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("amount", IntegerArgumentType.integer(0, 100))
                                        .executes(ctx -> {
                                            ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                            int amount = IntegerArgumentType.getInteger(ctx, "amount");
                                            MagicDataProvider.get(target).ifPresent(data -> {
                                                data.setSkillPoints(amount);
                                                ModNetwork.syncToClient(target);
                                            });
                                            ctx.getSource().sendSuccess(() -> Component.literal(
                                                    "Puntos de habilidad de " + target.getScoreboardName() + " = " + amount), true);
                                            return 1;
                                        }))))
                .then(Commands.literal("unlockall")
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> {
                                    ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                    MagicDataProvider.get(target).ifPresent(data -> {
                                        data.unlockAll();
                                        ModNetwork.syncToClient(target);
                                    });
                                    ctx.getSource().sendSuccess(() -> Component.literal(
                                            "Todas las ramas y conocimientos del Códice desbloqueados para " + target.getScoreboardName()), true);
                                    return 1;
                                })))
                .then(Commands.literal("reset")
                        .then(Commands.argument("player", EntityArgument.player())
                                .executes(ctx -> {
                                    ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                                    MagicDataProvider.get(target).ifPresent(data -> {
                                        data.reset();
                                        ModNetwork.syncToClient(target);
                                    });
                                    ctx.getSource().sendSuccess(() -> Component.literal(
                                            "Progreso de brujería reiniciado para " + target.getScoreboardName()), true);
                                    return 1;
                                })))
                .then(Commands.literal("update")
                        .executes(ctx -> showUpdateStatus(ctx.getSource()))
                        .then(Commands.literal("status")
                                .executes(ctx -> showUpdateStatus(ctx.getSource())))
                        .then(Commands.literal("check")
                                .executes(ctx -> checkUpdateOnline(ctx.getSource())))
                        .then(Commands.literal("apply")
                                .executes(ctx -> downloadAndStageUpdate(ctx.getSource(), false, 30)))
                        .then(Commands.literal("restart")
                                .executes(ctx -> downloadAndStageUpdate(ctx.getSource(), true, 15))
                                .then(Commands.argument("seconds", IntegerArgumentType.integer(5, 300))
                                        .executes(ctx -> downloadAndStageUpdate(
                                                ctx.getSource(),
                                                true,
                                                IntegerArgumentType.getInteger(ctx, "seconds")))))));
    }

    private static int showUpdateStatus(CommandSourceStack source) {
        String ver = AddonUpdateManager.getLocalVersion();
        String sha = AddonUpdateManager.shortHash(AddonUpdateManager.getLocalJarSha256());
        boolean staged = AddonUpdateManager.isUpdateStaged();
        source.sendSuccess(() -> Component.translatable("message.witchery_expansion.updater.status", ver, sha)
                .withStyle(ChatFormatting.GOLD), false);
        if (staged) {
            String sVer = AddonUpdateManager.getStagedVersion() != null ? AddonUpdateManager.getStagedVersion() : "latest";
            String sSha = AddonUpdateManager.shortHash(AddonUpdateManager.getStagedSha256());
            source.sendSuccess(() -> Component.translatable("message.witchery_expansion.updater.status_staged", sVer, sSha)
                    .withStyle(ChatFormatting.GREEN), false);
        }
        return 1;
    }

    private static int checkUpdateOnline(CommandSourceStack source) {
        MinecraftServer server = source.getServer();
        source.sendSuccess(() -> Component.translatable("message.witchery_expansion.updater.checking")
                .withStyle(ChatFormatting.YELLOW), false);
        AddonUpdateManager.checkOnlineAsync().thenAccept(res -> server.execute(() -> {
            if (!res.success()) {
                source.sendFailure(Component.literal("[Updater] " + res.message()));
                return;
            }
            if (!res.updateAvailable()) {
                source.sendSuccess(() -> Component.translatable("message.witchery_expansion.updater.up_to_date",
                                res.localVersion(), AddonUpdateManager.shortHash(res.localSha256()))
                        .withStyle(ChatFormatting.GREEN), false);
            } else if (res.remote() != null) {
                source.sendSuccess(() -> Component.translatable("message.witchery_expansion.updater.found",
                                res.remote().version(),
                                AddonUpdateManager.shortHash(res.remote().sha256()),
                                res.remote().sourceName())
                        .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD), false);
                if (!res.remote().notes().isBlank()) {
                    source.sendSuccess(() -> Component.literal("  • " + res.remote().notes())
                            .withStyle(ChatFormatting.GRAY), false);
                }
            }
        }));
        return 1;
    }

    private static int downloadAndStageUpdate(CommandSourceStack source, boolean restartAfter, int restartSeconds) {
        MinecraftServer server = source.getServer();
        if (restartAfter && AddonUpdateManager.isUpdateStaged()) {
            if (AddonUpdateManager.scheduleGracefulServerRestart(server, restartSeconds)) {
                return 1;
            }
        }

        source.sendSuccess(() -> Component.translatable("message.witchery_expansion.updater.checking")
                .withStyle(ChatFormatting.YELLOW), false);

        AddonUpdateManager.checkOnlineAsync().thenAccept(res -> {
            if (!res.success() || res.remote() == null) {
                server.execute(() -> source.sendFailure(Component.literal("[Updater] " + res.message())));
                return;
            }
            if (!res.updateAvailable() && !AddonUpdateManager.isUpdateStaged()) {
                server.execute(() -> source.sendSuccess(() -> Component.translatable("message.witchery_expansion.updater.up_to_date",
                                res.localVersion(), AddonUpdateManager.shortHash(res.localSha256()))
                        .withStyle(ChatFormatting.GREEN), false));
                return;
            }

            AddonUpdateManager.downloadAndStageAsync(res.remote(), msg ->
                    server.execute(() -> source.sendSuccess(() -> Component.literal("[Updater] " + msg)
                            .withStyle(ChatFormatting.GRAY), false))
            ).thenAccept(ok -> server.execute(() -> {
                if (!ok) {
                    source.sendFailure(Component.translatable("message.witchery_expansion.updater.failed"));
                    return;
                }
                source.sendSuccess(() -> Component.translatable("message.witchery_expansion.updater.staged_ready",
                                res.remote().version())
                        .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD), true);
                if (restartAfter) {
                    AddonUpdateManager.scheduleGracefulServerRestart(server, restartSeconds);
                }
            }));
        });
        return 1;
    }

    private static int showInfo(CommandSourceStack source, ServerPlayer target) {
        MagicDataProvider.get(target).ifPresent(data -> source.sendSuccess(() -> Component.literal(
                String.format("[%s] Nivel: %d | XP: %.0f/%.0f | Puntos: %d | Ahorro Altar: %.0f%% | Códice: %d | Ramas: %d",
                        target.getScoreboardName(),
                        data.getMagicLevel(),
                        data.getXp(),
                        data.getXpForNextLevel(),
                        data.getSkillPoints(),
                        data.getAltarCostReduction() * 100f,
                        data.getUnlockedCodexIds().size(),
                        data.getUnlockedSkills().size())
        ), false));
        return 1;
    }
}
