package com.brianchirinos.witcheryexpansion.coven;

import com.brianchirinos.witcheryexpansion.capability.IPlayerMagicData;
import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.network.ModNetwork;
import com.brianchirinos.witcheryexpansion.progression.MagicBranch;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Specialist Mastery & Arcane Milestone calculator (formerly SupremeWitchSavedData).
 * The single-throne Supreme Witch mechanic has been removed in favor of XP-driven Specialist Vocations
 * and Major Paths (1-10): every witch earns their own Specialist rank, Mastery Score, and personal Aura.
 */
public class SupremeWitchSavedData extends SavedData {
    public static final String DATA_KEY = "witchery_specialist_mastery";
    public static final int SPECIALIST_MASTERY_THRESHOLD = 1000;
    public static final int SUPREME_MASTERY_THRESHOLD = SPECIALIST_MASTERY_THRESHOLD;

    // Legacy static fields kept harmlessly so existing packet handlers compile without side effects
    public static String clientSupremeUUID = "";
    public static String clientSupremeName = "";
    public static boolean clientAuraEnabled = true;
    public static int clientAuraColor = 0x33CC00;
    public static int clientAuraAmount = 2;

    public SupremeWitchSavedData() {
    }

    public static SupremeWitchSavedData load(CompoundTag nbt) {
        return new SupremeWitchSavedData();
    }

    @Override
    public CompoundTag save(CompoundTag nbt) {
        return nbt;
    }

    public static SupremeWitchSavedData get(MinecraftServer server) {
        ServerLevel overworld = server.overworld();
        return overworld.getDataStorage().computeIfAbsent(
                SupremeWitchSavedData::load,
                SupremeWitchSavedData::new,
                DATA_KEY
        );
    }

    public static SupremeWitchSavedData get(Level level) {
        if (level instanceof ServerLevel serverLevel) {
            return get(serverLevel.getServer());
        }
        return null;
    }

    public boolean hasSupreme() {
        return false;
    }

    public String getSupremeUUID() {
        return "";
    }

    public String getSupremeName() {
        return "";
    }

    public void setSupreme(ServerPlayer player) {
        if (player != null) {
            MagicDataProvider.get(player).ifPresent(d -> d.setSupremeWitch(true));
        }
    }

    public void clearSupreme(MinecraftServer server) {
    }

    public boolean isAuraEnabled() {
        return clientAuraEnabled;
    }

    public void setAuraEnabled(MinecraftServer server, boolean enabled) {
        clientAuraEnabled = enabled;
    }

    public void setAuraColor(MinecraftServer server, int color) {
        clientAuraColor = color;
    }

    public void setAuraAmount(MinecraftServer server, int amount) {
        clientAuraAmount = amount;
    }

    public void syncTo(ServerPlayer player) {
        // Per-player specialist data syncs directly via PlayerMagicData
    }

    public void syncToAll(MinecraftServer server) {
    }

    /**
     * Checks whether this player has earned Grand Master Specialist status through Vocation XP or Path Rank.
     */
    public static boolean isPlayerSupreme(Player player) {
        if (player == null) return false;
        return MagicDataProvider.get(player).map(IPlayerMagicData::isGrandMasterSpecialist).orElse(false);
    }

    public static int parseColor(String str) {
        if (str == null) return -1;
        String s = str.trim().toLowerCase();
        if (s.startsWith("#")) s = s.substring(1);
        else if (s.startsWith("0x")) s = s.substring(2);

        return switch (s) {
            case "auto", "vocacion", "especialidad" -> 0;
            case "verde", "green", "altar", "naturaleza", "nature" -> 0x33CC00;
            case "morado", "purple", "violeta", "amatista" -> 0x9933FF;
            case "azul", "blue", "celeste", "cyan" -> 0x00CCFF;
            case "rojo", "red", "carmesi", "fuego" -> 0xFF2222;
            case "dorado", "gold", "amarillo", "yellow" -> 0xFFCC00;
            case "blanco", "white", "espectral", "luz" -> 0xFFFFFF;
            case "rosa", "pink", "magenta" -> 0xFF66CC;
            case "naranja", "orange" -> 0xFF7700;
            case "negro", "black", "sombra", "vacio" -> 0x222222;
            default -> {
                try {
                    yield (int) Long.parseLong(s, 16) & 0xFFFFFF;
                } catch (NumberFormatException e) {
                    yield -1;
                }
            }
        };
    }

    public static String getColorName(int color) {
        if (color == 0) return "Automático (Color de tu Especialidad / Senda)";
        int c = color & 0xFFFFFF;
        return switch (c) {
            case 0x33CC00 -> "Verde Botánico";
            case 0x9933FF -> "Morado Ritual";
            case 0x00CCFF -> "Azul Astral";
            case 0xFF2222 -> "Rojo Carmesí";
            case 0xFFCC00 -> "Dorado Hechicero";
            case 0xFFFFFF -> "Blanco del Alba";
            case 0xFF66CC -> "Rosa Místico";
            case 0xFF7700 -> "Naranja Alquímico";
            case 0x222222 -> "Sombra Tenebrosa";
            default -> String.format("#%06X", c);
        };
    }

    public static class MasteryScoreBreakdown {
        public int levelAndBranchesScore;
        public int codexScore;
        public int wondersScore;
        public int tasksScore;
        public int weeklyScore;
        public int horrocruxScore;
        public int bossScore;
        public int lineageScore;

        public int deathPenalty;
        public int stagnationPenalty;
        public int neglectPenalty;

        public int getTotalPositive() {
            return levelAndBranchesScore + codexScore + wondersScore + tasksScore
                    + weeklyScore + horrocruxScore + bossScore + lineageScore;
        }

        public int getTotalPenalties() {
            return deathPenalty + stagnationPenalty + neglectPenalty;
        }

        public int getNetScore() {
            return Math.max(0, getTotalPositive() - getTotalPenalties());
        }
    }

    public static MasteryScoreBreakdown getBreakdown(Player player) {
        MasteryScoreBreakdown b = new MasteryScoreBreakdown();
        if (player == null) return b;

        MagicDataProvider.get(player).ifPresent(data -> {
            int branchRanks = 0;
            for (MagicBranch br : MagicBranch.values()) {
                branchRanks += data.getBranchRank(br);
            }
            b.levelAndBranchesScore = data.getMagicLevel() * 8 + branchRanks * 10 + data.getUnlockedSkills().size() * 8;
            b.codexScore = data.getUnlockedCodexIds().size() * 8;
            b.wondersScore = data.getCompletedWonders().size() * 50;

            int tasks = data.getCovenTasksCompleted();
            b.tasksScore = tasks <= 20 ? tasks * 15 : (300 + (tasks - 20) * 5);
            b.weeklyScore = data.getWeeklyQuestsCompleted() * 75;
            b.horrocruxScore = data.hasHorrocrux() ? 80 : 0;
            b.bossScore = Math.min(450, data.getBossMasteryScore());
            b.lineageScore = data.getMajorPathLevel() * 25 + data.getFamiliarLevel() * 12;

            long gameTime = player.level().getGameTime();
            if (data.getLastDeathGameTime() > 0 && (gameTime - data.getLastDeathGameTime()) < 24000L) {
                b.deathPenalty = 50;
            }
        });
        return b;
    }

    public static int calculateMasteryScore(Player player) {
        return getBreakdown(player).getNetScore();
    }

    /**
     * Completes one of the 7 Arcane Mastery Milestones, awarding massive XP to its respective Vocation!
     */
    public static void completeWonder(ServerPlayer player, SevenWonder wonder) {
        if (player == null || wonder == null) return;
        MagicDataProvider.get(player).ifPresent(data -> {
            if (data.hasCompletedWonder(wonder.getKey())) return;
            data.completeWonder(wonder.getKey());
            data.recordMagicActivity(player.level().getGameTime());

            MagicBranch targetBranch = switch (wonder) {
                case TRANSMUTATION -> MagicBranch.ALCHEMY;
                case VITALUM_VITALIS -> MagicBranch.HERBOLOGY;
                case TELEKINESIS -> MagicBranch.SORCERY;
                case THERMOKINESIS -> MagicBranch.RITUALS;
                case CONCILIUM -> MagicBranch.CURSES;
                case DIVINATION -> MagicBranch.SPIRIT;
                case DESCENSUM -> MagicBranch.BLOOD;
            };
            data.addXp(140f, targetBranch);

            int count = data.getCompletedWonders().size();
            player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP,
                    SoundSource.PLAYERS, 0.9f, 1.0f);
            player.serverLevel().sendParticles(ParticleTypes.PORTAL,
                    player.getX(), player.getY() + 1.0, player.getZ(), 28, 0.6, 1.0, 0.6, 0.2);

            player.sendSystemMessage(Component.literal("✦ [Hito de Maestría Arcana - " + count + "/7] ")
                    .withStyle(ChatFormatting.GOLD)
                    .append(Component.literal("Has dominado " + wonder.getDisplayTitle() + " (+140 XP en ")
                            .withStyle(ChatFormatting.LIGHT_PURPLE))
                    .append(Component.translatable(targetBranch.getTranslationKey()).withStyle(ChatFormatting.AQUA))
                    .append(Component.literal(")").withStyle(ChatFormatting.LIGHT_PURPLE)));

            ModNetwork.syncToClient(player);
        });
    }

    public static void evaluateSupremeThrone(MinecraftServer server) {
        // Removed single-throne Supreme Witch evaluation: mastery is now purely XP & Specialist based per witch.
    }
}
