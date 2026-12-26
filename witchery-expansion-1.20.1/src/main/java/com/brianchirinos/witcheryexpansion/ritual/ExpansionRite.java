package com.brianchirinos.witcheryexpansion.ritual;

import com.brianchirinos.witcheryexpansion.progression.Affinity;
import com.brianchirinos.witcheryexpansion.progression.MagicBranch;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;

import java.util.List;

/**
 * Definition of a physical circle ritual requiring dropped reagents, a valid circle pattern,
 * optional night requirement, and optional Codex unlock.
 */
public record ExpansionRite(
        String id,
        String displayName,
        MagicBranch branch,
        Affinity affinity,
        String requiredCodexId,
        IRitualPattern pattern,
        List<Item> sacrificeItems,
        boolean requiresNight,
        float xpReward,
        RiteAction action
) {
    @FunctionalInterface
    public interface RiteAction {
        boolean execute(ServerLevel level, BlockPos center, ServerPlayer caster);
    }
}
