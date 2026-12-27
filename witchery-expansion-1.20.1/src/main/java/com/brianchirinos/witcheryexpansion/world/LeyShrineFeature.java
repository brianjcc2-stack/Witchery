package com.brianchirinos.witcheryexpansion.world;

import com.brianchirinos.witcheryexpansion.progression.Affinity;
import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Subtle natural Biome Ley Nodes / Sacred Groves (Arboledas Sagradas), inspired by
 * Mana and Artifice's Eldrin Wellsprings reinterpreted with rustic vanilla stone & flora.
 * Places a small 3x3 ring of biome stone around a central Amethyst focus + lantern/flower.
 * Never touches SavedData during chunk generation — Crystal Balls detect them on link!
 */
public class LeyShrineFeature extends Feature<NoneFeatureConfiguration> {
    public LeyShrineFeature(Codec<NoneFeatureConfiguration> codec) {
        super(codec);
    }

    public static Affinity resolveBiomeAffinity(Holder<Biome> biome) {
        if (biome.is(BiomeTags.IS_BADLANDS) || biome.is(BiomeTags.IS_SAVANNA)
                || biome.is(BiomeTags.IS_NETHER)
                || biome.unwrapKey().map(k -> k.location().getPath().contains("desert")).orElse(false)) {
            return Affinity.FLAME;
        }
        if (biome.unwrapKey().map(k -> {
            String p = k.location().getPath();
            return p.contains("snow") || p.contains("ice") || p.contains("frozen") || p.contains("grove");
        }).orElse(false)) {
            return Affinity.FROST;
        }
        if (biome.is(BiomeTags.IS_MOUNTAIN) || biome.is(BiomeTags.IS_HILL)
                || biome.unwrapKey().map(k -> k.location().getPath().contains("windswept") || k.location().getPath().contains("peak")).orElse(false)) {
            return Affinity.STORM;
        }
        if (biome.unwrapKey().map(k -> {
            String p = k.location().getPath();
            return p.contains("dark_forest") || p.contains("swamp") || p.contains("deep_dark") || p.contains("mangrove");
        }).orElse(false)) {
            return Affinity.SHADOW;
        }
        if (biome.is(BiomeTags.IS_OCEAN) || biome.is(BiomeTags.IS_END)
                || biome.unwrapKey().map(k -> k.location().getPath().contains("cherry") || k.location().getPath().contains("mushroom")).orElse(false)) {
            return Affinity.SPIRIT;
        }
        return Affinity.NATURE;
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        BlockPos origin = ctx.origin();
        int y = ctx.level().getHeight(Heightmap.Types.WORLD_SURFACE_WG, origin.getX(), origin.getZ());
        if (y <= ctx.level().getSeaLevel() + 1) return false;
        BlockPos center = new BlockPos(origin.getX(), y - 1, origin.getZ());
        BlockState ground = ctx.level().getBlockState(center);
        if (!ground.isSolid() || ground.is(Blocks.WATER) || ground.is(Blocks.LAVA)) return false;

        Holder<Biome> biome = ctx.level().getBiome(center);
        Affinity affinity = resolveBiomeAffinity(biome);

        Block ringStone = switch (affinity) {
            case FLAME -> Blocks.TERRACOTTA;
            case FROST -> Blocks.PACKED_ICE;
            case STORM -> Blocks.POLISHED_ANDESITE;
            case SHADOW -> Blocks.COBBLED_DEEPSLATE;
            case SPIRIT -> Blocks.CALCITE;
            case NATURE -> Blocks.MOSSY_COBBLESTONE;
        };
        Block flora = switch (affinity) {
            case FLAME -> Blocks.DEAD_BUSH;
            case FROST -> Blocks.BLUE_ORCHID;
            case STORM -> Blocks.CORNFLOWER;
            case SHADOW -> Blocks.RED_MUSHROOM;
            case SPIRIT -> Blocks.CHERRY_SAPLING;
            case NATURE -> Blocks.FERN;
        };

        // Check flatness lightly so we don't float off cliffs
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(ctx.level().getHeight(Heightmap.Types.WORLD_SURFACE_WG, origin.getX() + dx, origin.getZ() + dz) - y) > 2) {
                    return false;
                }
            }
        }

        // 3x3 rustic ring with central Amethyst focus & 4 cardinal standing stones
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                BlockPos bp = center.offset(dx, 0, dz);
                if (dx == 0 && dz == 0) {
                    ctx.level().setBlock(bp, Blocks.AMETHYST_BLOCK.defaultBlockState(), 2);
                    ctx.level().setBlock(bp.above(), Blocks.AMETHYST_CLUSTER.defaultBlockState(), 2);
                } else {
                    ctx.level().setBlock(bp, ringStone.defaultBlockState(), 2);
                }
            }
        }
        BlockPos[] pillars = {center.north(2), center.south(2), center.east(2), center.west(2)};
        for (BlockPos p : pillars) {
            ctx.level().setBlock(p, ringStone.defaultBlockState(), 2);
            if (ctx.level().isEmptyBlock(p.above())) {
                ctx.level().setBlock(p.above(), (ctx.random().nextBoolean() ? flora : Blocks.MOSS_CARPET).defaultBlockState(), 2);
            }
        }
        return true;
    }
}
