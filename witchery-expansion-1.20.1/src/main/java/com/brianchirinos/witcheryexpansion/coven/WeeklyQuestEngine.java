package com.brianchirinos.witcheryexpansion.coven;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraftforge.fml.loading.FMLPaths;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Calendar;
import java.util.Random;

/**
 * Procedural + optional JSON-driven (`config/witchery_weekly.json`) Weekly Coven Decree generator.
 */
public final class WeeklyQuestEngine {

    public record WeeklyDecree(int weekNumber, String title, String lore, String objective, int masteryBonus) {
    }

    private static WeeklyDecree cached = null;

    private WeeklyQuestEngine() {
    }

    public static int getCurrentWeekNumber() {
        Calendar cal = Calendar.getInstance();
        return cal.get(Calendar.YEAR) * 100 + cal.get(Calendar.WEEK_OF_YEAR);
    }

    public static synchronized WeeklyDecree getWeeklyDecree() {
        int currentWeek = getCurrentWeekNumber();
        if (cached != null && cached.weekNumber() == currentWeek) {
            return cached;
        }
        WeeklyDecree fromConfig = loadFromConfig(currentWeek);
        cached = (fromConfig != null) ? fromConfig : generateProcedural(currentWeek);
        return cached;
    }

    private static WeeklyDecree generateProcedural(int weekNumber) {
        Random rand = new Random((long) weekNumber * 314159L);
        String[] prefixes = {
                "El Gran Decreto de", "La Profecía Oculta de", "El Despertar de", "El Juicio de",
                "La Convergencia de", "El Pacto de Sangre de", "La Rebelión de"
        };
        String[] subjects = {
                "la Luna de Sangre", "las Sombras de Baba Yaga", "los Aldeanos Olvidados",
                "los Espíritus del Velo", "la Noche Eterna", "los Cazadores Caídos",
                "la Niebla de Lilith", "el Aquelarre Esmeralda"
        };
        String[] lores = {
                "Las brujas ancestrales han visto presagios en el humo de la salvia. La energía del plano espiritual se desborda.",
                "Una sombra antigua recorre las fronteras del mundo. El aquelarre debe unir sus fuerzas para preservar los secretos.",
                "Lilith y los espíritus reclaman un gran tributo. Esta semana los círculos rituales resuenan con doble intensidad.",
                "Los inquisidores han jurado destruir todo caldero en pie. Es hora de demostrar la soberanía de la Bruja Suprema."
        };
        String[] objectives = {
                "Completa 3 tareas del aquelarre y consagra un círculo ritual bajo la noche.",
                "Derrota una incursión del Aquelarre Rival o entrega esencias raras a tus hermanas.",
                "Cultiva rosas místicas (Lunar, Solar o Banshee) y alcanza un nuevo rango en tus ramas.",
                "Forja un pacto ritual o supera una de las Siete Maravillas del Aquelarre."
        };

        String title = prefixes[rand.nextInt(prefixes.length)] + " " + subjects[rand.nextInt(subjects.length)];
        String lore = lores[rand.nextInt(lores.length)];
        String objective = objectives[rand.nextInt(objectives.length)];
        int bonus = 80 + rand.nextInt(41);
        return new WeeklyDecree(weekNumber, title, lore, objective, bonus);
    }

    private static WeeklyDecree loadFromConfig(int weekNumber) {
        try {
            Path path = FMLPaths.CONFIGDIR.get().resolve("witchery_weekly.json");
            if (!Files.exists(path)) return null;
            String raw = Files.readString(path, StandardCharsets.UTF_8);
            JsonObject obj = JsonParser.parseString(raw).getAsJsonObject();
            String title = obj.has("title") ? obj.get("title").getAsString() : "Decreto del Aquelarre";
            String lore = obj.has("lore") ? obj.get("lore").getAsString() : "Una nueva semana mística comienza.";
            String objective = obj.has("objective") ? obj.get("objective").getAsString() : "Cumple los mandatos del aquelarre.";
            int bonus = obj.has("masteryBonus") ? obj.get("masteryBonus").getAsInt() : 100;
            return new WeeklyDecree(weekNumber, title, lore, objective, bonus);
        } catch (Exception ignored) {
            return null;
        }
    }

    public static void displayToPlayer(ServerPlayer player) {
        WeeklyDecree d = getWeeklyDecree();
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.NOTE_BLOCK_HARP.value(),
                SoundSource.PLAYERS, 0.8f, 0.9f);
        player.sendSystemMessage(Component.literal("══════════════════════════════════════════════")
                .withStyle(ChatFormatting.GOLD));
        player.sendSystemMessage(Component.literal("🌙 [GRAN DECRETO SEMANAL DEL AQUELARRE]")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        player.sendSystemMessage(Component.literal("Título: ").withStyle(ChatFormatting.YELLOW)
                .append(Component.literal(d.title()).withStyle(ChatFormatting.WHITE, ChatFormatting.BOLD)));
        player.sendSystemMessage(Component.literal("\"" + d.lore() + "\"")
                .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        player.sendSystemMessage(Component.literal("Objetivo: ").withStyle(ChatFormatting.GREEN)
                .append(Component.literal(d.objective()).withStyle(ChatFormatting.LIGHT_PURPLE)));
        player.sendSystemMessage(Component.literal("★ Recompensa: +" + d.masteryBonus() + " pts de Maestría Suprema")
                .withStyle(ChatFormatting.GOLD));
        player.sendSystemMessage(Component.literal("══════════════════════════════════════════════")
                .withStyle(ChatFormatting.GOLD));
    }
}
