package com.brianchirinos.witcheryexpansion.block;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HalfTransparentBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Ephemeral hard-light forcefield & photonic bridge block created by Ghost of the Light Infusion.
 * Automatically dissolves after its scheduled lifetime ticks.
 */
public class LightBridgeBlock extends HalfTransparentBlock {
    public LightBridgeBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean isMoving) {
        super.onPlace(state, level, pos, oldState, isMoving);
        if (!level.isClientSide) {
            level.scheduleTick(pos, this, 160); // Dissolves cleanly after 8 seconds by default
        }
    }

    public static void placeTemporary(ServerLevel level, BlockPos pos, int durationTicks) {
        BlockState cur = level.getBlockState(pos);
        if (cur.isAir() || cur.canBeReplaced()) {
            level.setBlockAndUpdate(pos, ModBlocks.LIGHT_FORCE_FIELD.get().defaultBlockState());
            level.scheduleTick(pos, ModBlocks.LIGHT_FORCE_FIELD.get(), Math.max(20, durationTicks));
        }
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
    }

    @Override
    public float getShadeBrightness(BlockState state, BlockGetter level, BlockPos pos) {
        return 1.0F;
    }

    @Override
    public boolean propagatesSkylightDown(BlockState state, BlockGetter reader, BlockPos pos) {
        return true;
    }
}
