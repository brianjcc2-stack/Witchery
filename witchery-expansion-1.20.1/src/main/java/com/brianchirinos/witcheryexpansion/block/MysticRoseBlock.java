package com.brianchirinos.witcheryexpansion.block;

import com.brianchirinos.witcheryexpansion.effect.ModEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

/**
 * Mystical Witchery flora: Moon Rose, Sun Rose, Grave Rose, Banshee Rose, and Hecate's Tears.
 */
public class MysticRoseBlock extends BushBlock {
    public enum RoseType {
        MOON,
        SUN,
        GRAVE,
        BANSHEE,
        HECATE
    }

    private static final VoxelShape SHAPE = Block.box(4.0, 0.0, 4.0, 12.0, 11.0, 12.0);
    private final RoseType roseType;

    public MysticRoseBlock(RoseType roseType, Properties properties) {
        super(properties);
        this.roseType = roseType;
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        if (roseType == RoseType.HECATE && state.is(net.minecraft.world.level.block.Blocks.WATER)
                && state.getFluidState().isSource()) {
            return true;
        }
        return super.mayPlaceOn(state, level, pos);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    public boolean isRandomlyTicking(BlockState state) {
        return roseType == RoseType.BANSHEE;
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (roseType == RoseType.BANSHEE) {
            List<Monster> monsters = level.getEntitiesOfClass(Monster.class, new AABB(pos).inflate(8.0));
            if (!monsters.isEmpty()) {
                level.playSound(null, pos, SoundEvents.GHAST_SCREAM, SoundSource.BLOCKS, 0.8f, 1.5f);
                for (Monster m : monsters) {
                    m.addEffect(new MobEffectInstance(ModEffects.FRAILTY.get(), 200, 0));
                    m.addEffect(new MobEffectInstance(ModEffects.ROOTED.get(), 60, 0));
                }
            }
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource rand) {
        if (rand.nextInt(4) != 0) return;
        double x = pos.getX() + 0.35 + rand.nextDouble() * 0.3;
        double y = pos.getY() + 0.4 + rand.nextDouble() * 0.4;
        double z = pos.getZ() + 0.35 + rand.nextDouble() * 0.3;

        switch (roseType) {
            case MOON -> level.addParticle(ParticleTypes.END_ROD, x, y, z, 0, 0.02, 0);
            case SUN -> level.addParticle(ParticleTypes.SMALL_FLAME, x, y, z, 0, 0.02, 0);
            case GRAVE -> level.addParticle(ParticleTypes.SOUL, x, y, z, 0, 0.03, 0);
            case BANSHEE -> level.addParticle(ParticleTypes.SCULK_SOUL, x, y, z, 0, 0.03, 0);
            case HECATE -> level.addParticle(ParticleTypes.WITCH, x, y, z, 0, 0.04, 0);
        }
    }
}
