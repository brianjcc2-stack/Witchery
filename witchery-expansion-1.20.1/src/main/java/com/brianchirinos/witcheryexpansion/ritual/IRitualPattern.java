package com.brianchirinos.witcheryexpansion.ritual;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Geometric circle/line/polygon pattern validator for physical Witchery rituals.
 */
public interface IRitualPattern {
    String getId();
    List<BlockPos> getRelativePositions();
    boolean matches(Level level, BlockPos center);
}
