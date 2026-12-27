package com.brianchirinos.witcheryexpansion.ritual;

import art.arcane.witchery.ritual.RitualCircle;
import com.brianchirinos.witcheryexpansion.progression.Affinity;
import com.brianchirinos.witcheryexpansion.progression.MagicBranch;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;

import java.util.List;

/**
 * Definition of a Witchery Expansion ritual anchored on AuramMods/Witchery's native
 * chalk RitualCircle + golden heart glyph + AltarBlockEntity power, with an optional
 * sacred candle IRitualPattern focus boost.
 */
public record ExpansionRite(
        String id,
        String displayName,
        MagicBranch branch,
        Affinity affinity,
        String requiredCodexId,
        IRitualPattern pattern,
        RitualCircle nativeCircle,
        String nativeGlyphId,
        float altarPowerCost,
        List<Item> sacrificeItems,
        boolean requiresNight,
        float xpReward,
        RiteAction action
) {
    @FunctionalInterface
    public interface RiteAction {
        boolean execute(ServerLevel level, BlockPos center, ServerPlayer caster);
    }

    public String describeCircleRequirement() {
        String size = switch (nativeCircle) {
            case SMALL_RITE -> "7×7";
            case MEDIUM_RITE -> "11×11";
            case LARGE_RITE -> "15×15";
            default -> "3×3";
        };
        String chalk = switch (nativeGlyphId) {
            case "witchery:circleglyphinfernal" -> "Tiza Infernal";
            case "witchery:circleglyphotherwhere" -> "Tiza del Otro Lado";
            default -> "Tiza Ritual Blanca";
        };
        return size + " con " + chalk + " y Altar ≥" + Math.round(altarPowerCost);
    }
}
