package com.brianchirinos.witcheryexpansion.ritual;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CandleBlock;
import net.minecraft.world.level.block.SkullBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

/**
 * Sacred polygon / circle ritual pattern (4-point cardinal seal, 8-point octagon, or 12-point grand circle).
 * Accepts Ritual Candles, Skull Candles, vanilla lit Candles, Skulls, or Witchery chalk glyphs.
 */
public class PatternPolygon implements IRitualPattern {
    private final String id;
    private final List<BlockPos> offsets;
    private final int minRequiredNodes;

    public PatternPolygon(String id, int radius, int vertices, int minRequiredNodes) {
        this.id = id;
        this.minRequiredNodes = minRequiredNodes;
        this.offsets = new ArrayList<>();
        for (int i = 0; i < vertices; i++) {
            double angle = (Math.PI * 2.0 * i) / vertices;
            int dx = (int) Math.round(Math.cos(angle) * radius);
            int dz = (int) Math.round(Math.sin(angle) * radius);
            BlockPos pos = new BlockPos(dx, 0, dz);
            if (!offsets.contains(pos) && !pos.equals(BlockPos.ZERO)) {
                offsets.add(pos);
            }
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
            if (isRitualFocusBlock(level, center.offset(off))) {
                matched++;
            }
        }
        return matched >= minRequiredNodes;
    }

    public static boolean isRitualFocusBlock(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir()) return false;
        if (state.getBlock() instanceof CandleBlock || state.getBlock() instanceof SkullBlock) {
            return true;
        }
        ResourceLocation key = ForgeRegistries.BLOCKS.getKey(state.getBlock());
        if (key == null) return false;
        String path = key.getPath();
        return path.contains("candle") || path.contains("candelabra") || path.contains("chalk") || path.contains("glyph")
                || path.contains("circle") || path.contains("skull") || path.contains("rose");
    }
}
