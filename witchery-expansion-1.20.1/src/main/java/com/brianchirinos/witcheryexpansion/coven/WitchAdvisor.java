package com.brianchirinos.witcheryexpansion.coven;

import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.path.MajorPath;
import com.brianchirinos.witcheryexpansion.progression.MagicBranch;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.Arrays;
import java.util.Comparator;

/**
 * The Coven's mystic diagnostic oracle that whispers personalized XP, Vocation Specialty, and Major Path guidance.
 */
public final class WitchAdvisor {
    private WitchAdvisor() {
    }

    public static void whisperProgression(ServerPlayer player) {
        MagicDataProvider.get(player).ifPresent(data -> {
            int score = SupremeWitchSavedData.calculateMasteryScore(player);
            int wonders = data.getCompletedWonders().size();

            player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                    SoundSource.PLAYERS, 0.9f, 0.85f);
            player.sendSystemMessage(Component.literal("🔮 ═══ [Oráculo de Especialidades & Sendas] ═══")
                    .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD));

            String prim = data.getPrimarySpecialty() != null
                    ? Component.translatable(data.getPrimarySpecialty().getTranslationKey()).getString()
                    + " (Rango " + data.getBranchRank(data.getPrimarySpecialty()) + "/10)"
                    : "Ninguna aún (conságrala en la pestaña Vocaciones del Grimorio 'G')";
            player.sendSystemMessage(Component.literal("★ Especialidad Principal: " + prim
                            + " | Maestría Total: " + score + " pts | Hitos: " + wonders + "/7")
                    .withStyle(ChatFormatting.GOLD));

            if (data.getMajorPath() == MajorPath.NONE) {
                player.sendSystemMessage(Component.literal("• Aún no has elegido una de las 6 Sendas Mayores (Auror, Tenebroso, Vampiro, Licántropo, Animago o Espiritual). Revisa la pestaña Sendas en el Grimorio ('G').")
                        .withStyle(ChatFormatting.AQUA));
            } else {
                player.sendSystemMessage(Component.literal("• Senda Activa: "
                                + Component.translatable(data.getMajorPath().getTranslationKey()).getString()
                                + " Nivel " + data.getMajorPathLevel() + "/10 (XP: "
                                + Math.round(data.getPathXp()) + "/" + Math.round(data.getPathXpForNextLevel()) + ")")
                        .withStyle(ChatFormatting.GREEN));
            }

            if (data.getSkillPoints() > 0) {
                player.sendSystemMessage(Component.literal("• Tienes " + data.getSkillPoints()
                                + " Punto(s) de Talento sin gastar en tus 8 Vocaciones.")
                        .withStyle(ChatFormatting.YELLOW));
            } else {
                MagicBranch top = Arrays.stream(MagicBranch.values())
                        .max(Comparator.comparingInt(data::getBranchXp))
                        .orElse(MagicBranch.ALCHEMY);
                player.sendSystemMessage(Component.literal("• Vocación con mayor XP: "
                                + Component.translatable(top.getTranslationKey()).getString()
                                + " (" + data.getBranchXp(top) + " XP, Rango " + data.getBranchRank(top) + "/10).")
                        .withStyle(ChatFormatting.LIGHT_PURPLE));
            }

            CovenTask task = CovenTaskManager.get(data.getActiveCovenTaskId());
            if (task == null) {
                player.sendSystemMessage(Component.literal("• Sin contrato activo del Aquelarre. Pulsa 'Pedir Tarea' en el Grimorio.")
                        .withStyle(ChatFormatting.GRAY));
            } else {
                boolean ready = task.canComplete(player);
                player.sendSystemMessage(Component.literal("• Tarea «" + task.getTitle() + "»: "
                                + (ready ? "¡Lista para entregar!" : task.getDescription()))
                        .withStyle(ready ? ChatFormatting.GREEN : ChatFormatting.WHITE));
            }
        });
    }
}
