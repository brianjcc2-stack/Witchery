package com.brianchirinos.witcheryexpansion.block;

import com.brianchirinos.witcheryexpansion.floo.FlooNetworkSavedData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Verdant Floo Fire block placed inside enclosed fireplaces using Floo Powder.
 */
public class FlooFireBlock extends Block {
    private static final VoxelShape SHAPE = Block.box(0.0, 0.0, 0.0, 16.0, 1.0, 16.0);

    public FlooFireBlock(Properties properties) {
        super(properties);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return Shapes.empty();
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean isMoving) {
        if (!level.isClientSide && level instanceof ServerLevel sl) {
            String signName = FlooNetworkSavedData.findNearbySignName(sl, pos);
            if (!signName.isBlank()) {
                FlooNetworkSavedData.get(sl.getServer()).addFireplace(signName, sl.dimension(), pos);
                sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5,
                        18, 0.4, 0.6, 0.4, 0.05);
            }
            if (!sl.getBlockState(pos.below()).is(Blocks.NETHERRACK) && !sl.getBlockState(pos.below()).is(Blocks.SOUL_SOIL)) {
                sl.scheduleTick(pos, this, 1200); // Burns for 60 seconds unless on Netherrack/Soul Soil
            }
        }
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!level.getBlockState(pos.below()).is(Blocks.NETHERRACK) && !level.getBlockState(pos.below()).is(Blocks.SOUL_SOIL)) {
            level.removeBlock(pos, false);
        }
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        entity.clearFire();
        if (!level.isClientSide && entity instanceof ServerPlayer player && player.tickCount % 60 == 0) {
            player.displayClientMessage(Component.literal("🔥 Llama de Red Flu activa — usa /floo <destino> para viajar.")
                    .withStyle(ChatFormatting.GREEN), true);
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource rand) {
        if (rand.nextInt(16) == 0) {
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    SoundEvents.FIRE_AMBIENT, SoundSource.BLOCKS, 0.8f, 1.1f, false);
        }
        for (int i = 0; i < 3; i++) {
            double x = pos.getX() + 0.15 + rand.nextDouble() * 0.7;
            double y = pos.getY() + rand.nextDouble() * 0.6;
            double z = pos.getZ() + 0.15 + rand.nextDouble() * 0.7;
            level.addParticle(ParticleTypes.HAPPY_VILLAGER, x, y, z, 0.0, 0.06, 0.0);
            level.addParticle(ParticleTypes.FLAME, x, y, z, 0.0, 0.02, 0.0);
        }
    }
}
