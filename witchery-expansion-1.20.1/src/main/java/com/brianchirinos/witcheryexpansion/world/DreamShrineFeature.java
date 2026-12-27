package com.brianchirinos.witcheryexpansion.world;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Natural surface worldgen feature placing the 1.7.10 Dream Shrine rarely across the Overworld.
 */
public class DreamShrineFeature extends Feature<NoneFeatureConfiguration> {
    public DreamShrineFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        BlockPos origin = ctx.origin();
        int y = ctx.level().getHeight(Heightmap.Types.WORLD_SURFACE_WG, origin.getX(), origin.getZ());
        if (y <= ctx.level().getSeaLevel()) return false;
        BlockPos center = new BlockPos(origin.getX(), y - 1, origin.getZ());
        return DreamShrineStructure.generateWorldgen(ctx.level(), ctx.random(), center);
    }
}
