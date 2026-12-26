package com.brianchirinos.witcheryexpansion.ritual;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/**
 * Linear / axis ritual pattern (e.g. Unbreakable Vow & Inquisition Trial).
 */
public class PatternLine implements IRitualPattern {
    private final String id;
    private final List<BlockPos> offsets;
    private final int minNodes;

    public PatternLine(String id, int halfLength, int minNodes) {
        this.id = id;
        this.minNodes = minNodes;
        this.offsets = new ArrayList<>();
        for (int d = -halfLength; d <= halfLength; d++) {
            if (d == 0) continue;
            offsets.add(new BlockPos(d, 0, 0));
            offsets.add(new BlockPos(0, 0, d));
        }
    }

    @Override
    public String getId() {
        return id;
    }

    @Override
    public List<BlockPos> getRelativePositions() {
        return offsets;
    }

    @Override
    public boolean matches(Level level, BlockPos center) {
        int matched = 0;
        for (BlockPos off : offsets) {
            if (PatternPolygon.isRitualFocusBlock(level, center.offset(off))) {
                matched++;
            }
        }
        return matched >= minNodes;
    }
}
