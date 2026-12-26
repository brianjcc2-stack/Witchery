package com.brianchirinos.witcheryexpansion.world;

import com.brianchirinos.witcheryexpansion.block.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.server.level.ServerLevel;

/**
 * Ported 1.7.10 WorldGenDreamShrine: 5x5 quartz astral sanctuary with 4 cardinal pillars,
 * obsidian caps, astral loot chest, and mystical roses.
 */
public final class DreamShrineStructure {
    private DreamShrineStructure() {
    }

    public static boolean generate(ServerLevel level, BlockPos center) {
        int groundY = center.getY();
        RandomSource rand = level.random;

        // 5x5 rounded quartz platform
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.abs(dx) == 2 && Math.abs(dz) == 2) continue;
                BlockPos floor = new BlockPos(center.getX() + dx, groundY, center.getZ() + dz);
                level.setBlockAndUpdate(floor, Blocks.QUARTZ_BLOCK.defaultBlockState());
                for (int dy = -1; dy >= -3; dy--) {
                    BlockPos base = floor.offset(0, dy, 0);
                    if (level.getBlockState(base).isAir()) {
                        level.setBlockAndUpdate(base, Blocks.STONE.defaultBlockState());
                    }
                }
                for (int dy = 1; dy <= 4; dy++) {
                    level.setBlockAndUpdate(floor.offset(0, dy, 0), Blocks.AIR.defaultBlockState());
                }
            }
        }

        // 4 cardinal pillars with obsidian caps
        int[][] pillars = {{-2, 0}, {2, 0}, {0, -2}, {0, 2}};
        for (int[] p : pillars) {
            BlockPos base = new BlockPos(center.getX() + p[0], groundY, center.getZ() + p[1]);
            level.setBlockAndUpdate(base.above(1), Blocks.QUARTZ_PILLAR.defaultBlockState());
            level.setBlockAndUpdate(base.above(2), Blocks.QUARTZ_PILLAR.defaultBlockState());
            level.setBlockAndUpdate(base.above(3), Blocks.OBSIDIAN.defaultBlockState());
        }

        // Central pedestal + astral loot chest
        BlockPos chestPos = new BlockPos(center.getX(), groundY + 2, center.getZ());
        level.setBlockAndUpdate(chestPos.below(), Blocks.CHISELED_QUARTZ_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(chestPos, Blocks.CHEST.defaultBlockState());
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
        }

        // Mystical flora around the altar
        level.setBlockAndUpdate(new BlockPos(center.getX() - 1, groundY + 1, center.getZ()), ModBlocks.MOON_ROSE.get().defaultBlockState());
        level.setBlockAndUpdate(new BlockPos(center.getX() + 1, groundY + 1, center.getZ()), ModBlocks.HECATES_TEARS.get().defaultBlockState());
        level.setBlockAndUpdate(new BlockPos(center.getX(), groundY + 1, center.getZ() - 1), ModBlocks.BANSHEE_ROSE.get().defaultBlockState());
        return true;
    }
}
