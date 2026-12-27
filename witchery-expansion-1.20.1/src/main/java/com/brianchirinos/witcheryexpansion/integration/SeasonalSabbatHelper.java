package com.brianchirinos.witcheryexpansion.integration;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;

import java.lang.reflect.Method;

/**
 * Lightweight, zero-dependency bridge for optional ecosystem mods installed on the server
 * (Serene Seasons & Farmer's Delight) plus native Witchery attire inspection.
 */
public final class SeasonalSabbatHelper {
    public enum Season {
        SPRING("Primavera (Ostara)", "🌱"),
        SUMMER("Verano (Litha)", "☀"),
        AUTUMN("Otoño (Samhain)", "🍂"),
        WINTER("Invierno (Yule)", "❄"),
        NONE("", "");

        public final String sabbatLabel;
        public final String icon;

        Season(String sabbatLabel, String icon) {
            this.sabbatLabel = sabbatLabel;
            this.icon = icon;
        }
    }

    private static boolean sereneChecked = false;
    private static Method getSeasonStateMethod = null;
    private static Method getSeasonMethod = null;

    private SeasonalSabbatHelper() {
    }

    /**
     * Resolves the active season from Serene Seasons via reflection if loaded,
     * falling back cleanly to NONE if absent.
     */
    public static Season getCurrentSeason(ServerLevel level) {
        if (!ModList.get().isLoaded("sereneseasons")) return Season.NONE;
        try {
            if (!sereneChecked) {
                sereneChecked = true;
                Class<?> helperCls = Class.forName("sereneseasons.api.season.SeasonHelper");
                getSeasonStateMethod = helperCls.getMethod("getSeasonState", net.minecraft.world.level.Level.class);
            }
            if (getSeasonStateMethod == null) return Season.NONE;
            Object state = getSeasonStateMethod.invoke(null, level);
            if (state == null) return Season.NONE;
            if (getSeasonMethod == null) {
                getSeasonMethod = state.getClass().getMethod("getSeason");
            }
            Object seasonEnum = getSeasonMethod.invoke(state);
            if (seasonEnum == null) return Season.NONE;
            return switch (seasonEnum.toString()) {
                case "SPRING" -> Season.SPRING;
                case "SUMMER" -> Season.SUMMER;
                case "AUTUMN" -> Season.AUTUMN;
                case "WINTER" -> Season.WINTER;
                default -> Season.NONE;
            };
        } catch (Throwable ignored) {
            return Season.NONE;
        }
    }

    public static boolean isFullMoonSabbat(ServerLevel level) {
        long dayTime = level.getDayTime() % 24000L;
        boolean isNight = dayTime >= 13000L && dayTime <= 23000L;
        return isNight && ((level.getDayTime() / 24000L) % 8L == 0L);
    }

    /**
     * Counts how many native Witchery or Expansion witch garments (hat, robe, slippers, belt)
     * the player is currently wearing across the 4 armor slots (0..4).
     */
    public static int countWornWitchGarments(Player player) {
        int count = 0;
        for (EquipmentSlot slot : new EquipmentSlot[]{
                EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            ItemStack piece = player.getItemBySlot(slot);
            if (WitcheryCompat.isWitcheryGarment(piece)) {
                count++;
            }
        }
        return count;
    }
}
