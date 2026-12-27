package com.brianchirinos.witcheryexpansion.world;

import com.brianchirinos.witcheryexpansion.block.ModBlocks;
import com.brianchirinos.witcheryexpansion.integration.WitcheryCompat;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;

/**
 * Ported 1.7.10 WorldGenDreamShrine: 5x5 quartz astral sanctuary with 4 cardinal pillars,
 * obsidian caps, astral loot chest, mystical flora, and a flowing spirit spring.
 */
public final class DreamShrineStructure {
    private DreamShrineStructure() {
    }

    public static boolean generate(ServerLevel level, BlockPos center) {
        return generateInternal(level, level.random, center, 3);
    }

    public static boolean generateWorldgen(WorldGenLevel level, RandomSource rand, BlockPos center) {
        BlockPos ground = center;
        while (ground.getY() > 16 && level.isEmptyBlock(ground)) {
            ground = ground.below();
        }
        var st = level.getBlockState(ground);
        if (st.isAir() || st.is(Blocks.WATER) || st.is(Blocks.LAVA) || st.is(Blocks.ICE)) {
            return false;
        }
        return generateInternal(level, rand, ground, 2);
    }

    private static boolean generateInternal(WorldGenLevel level, RandomSource rand, BlockPos center, int flags) {
        int groundY = center.getY();

        // 5x5 rounded quartz platform
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(dx) == 2 && Math.abs(dz) == 2) continue;
                BlockPos floor = new BlockPos(center.getX() + dx, groundY, center.getZ() + dz);
                level.setBlock(floor, Blocks.QUARTZ_BLOCK.defaultBlockState(), flags);
                for (int dy = -1; dy >= -3; dy--) {
                    BlockPos base = floor.offset(0, dy, 0);
                    if (level.isEmptyBlock(base)) {
                        level.setBlock(base, Blocks.STONE.defaultBlockState(), flags);
                    }
                }
                for (int dy = 1; dy <= 4; dy++) {
                    level.setBlock(floor.offset(0, dy, 0), Blocks.AIR.defaultBlockState(), flags);
                }
            }
        }

        // 4 cardinal pillars with obsidian caps
        int[][] pillars = {{-2, 0}, {2, 0}, {0, -2}, {0, 2}};
        for (int[] p : pillars) {
            BlockPos base = new BlockPos(center.getX() + p[0], groundY, center.getZ() + p[1]);
            level.setBlock(base.above(1), Blocks.QUARTZ_PILLAR.defaultBlockState(), flags);
            level.setBlock(base.above(2), Blocks.QUARTZ_PILLAR.defaultBlockState(), flags);
            level.setBlock(base.above(3), Blocks.OBSIDIAN.defaultBlockState(), flags);
        }

        // Central pedestal + astral loot chest
        BlockPos chestPos = new BlockPos(center.getX(), groundY + 2, center.getZ());
        level.setBlock(chestPos.below(), Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState(), flags);
        level.setBlock(chestPos, Blocks.CHEST.defaultBlockState(), flags);
        if (level.getBlockEntity(chestPos) instanceof ChestBlockEntity chest) {
            chest.setItem(0, new ItemStack(Items.ENDER_PEARL, 1 + rand.nextInt(3)));
            chest.setItem(1, new ItemStack(Items.AMETHYST_SHARD, 2 + rand.nextInt(4)));
            chest.setItem(2, new ItemStack(Items.EXPERIENCE_BOTTLE, 2 + rand.nextInt(4)));
            chest.setItem(3, new ItemStack(Items.GOLD_INGOT, 2 + rand.nextInt(5)));
            if (rand.nextFloat() < 0.65f) {
                chest.setItem(4, new ItemStack(Items.DIAMOND, 1 + rand.nextInt(2)));
            }
            chest.setItem(5, new ItemStack(ModBlocks.MOON_ROSE.get(), 1 + rand.nextInt(2)));
            chest.setItem(6, new ItemStack(ModBlocks.RITUAL_CANDLE.get(), 2));
            chest.setItem(7, WitcheryCompat.createResolvedStack(2 + rand.nextInt(3), Items.GLOWSTONE_DUST, "witchery:spectral_dust"));
        }

        // Mystical flora around the altar (prefers native witchery:glintweed where available)
        Block glint = WitcheryCompat.resolveBlock("witchery:glintweed");
        level.setBlock(new BlockPos(center.getX() - 1, groundY + 1, center.getZ()),
                (glint != null ? glint : ModBlocks.MOON_ROSE.get()).defaultBlockState(), flags);
        level.setBlock(new BlockPos(center.getX() + 1, groundY + 1, center.getZ()),
                ModBlocks.MOON_ROSE.get().defaultBlockState(), flags);
        level.setBlock(new BlockPos(center.getX(), groundY + 1, center.getZ() - 1),
                ModBlocks.BANSHEE_ROSE.get().defaultBlockState(), flags);

        // Small Flowing Spirit spring beside the shrine (1.7.10 WorldGenDreamShrine)
        Block spiritFlow = WitcheryCompat.resolveBlock("witchery:spiritflowing");
        BlockPos springPos = new BlockPos(center.getX() + 3, groundY + 1, center.getZ());
        if (spiritFlow != null && level.isEmptyBlock(springPos)) {
            level.setBlock(springPos.below(), Blocks.QUARTZ_BLOCK.defaultBlockState(), flags);
            level.setBlock(springPos, spiritFlow.defaultBlockState(), flags);
        }
        return true;
    }
}
