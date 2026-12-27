package com.brianchirinos.witcheryexpansion.block;

import com.brianchirinos.witcheryexpansion.devotion.Deity;
import com.brianchirinos.witcheryexpansion.devotion.DeityDevotionManager;
import com.brianchirinos.witcheryexpansion.devotion.DeityMentor;
import com.brianchirinos.witcheryexpansion.devotion.DevotionSavedData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Physical Shrine Statue for each of the 5 Witchery Pantheon deities:
 * - Normal Right-Click: talk to this deity (living mentor voice + live growth guidance!)
 * - Shift + Right-Click with offering: pray directly to this deity (×1.5 Statue bonus!)
 * - Shift + Right-Click with empty hand: invoke this deity's Miracle (Rank III+)
 * - Placed Statues register in DevotionSavedData for O(1) Sanctum Aura particles & buffs!
 */
public class DeityStatueBlock extends HorizontalDirectionalBlock {
    private static final VoxelShape SHAPE = Block.box(2.0, 0.0, 2.0, 14.0, 16.0, 14.0);
    private final Deity deity;

    public DeityStatueBlock(Deity deity, Properties properties) {
        super(properties);
        this.deity = deity;
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    public Deity getDeity() {
        return deity;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return this.defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean isMoving) {
        super.onPlace(state, level, pos, oldState, isMoving);
        if (!level.isClientSide && level instanceof ServerLevel sl && !oldState.is(state.getBlock())) {
            DevotionSavedData.get(sl).addStatue(sl.dimension().location().toString(), pos, deity);
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!level.isClientSide && level instanceof ServerLevel sl && !newState.is(state.getBlock())) {
            DevotionSavedData.get(sl).removeStatue(sl.dimension().location().toString(), pos);
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.sidedSuccess(true);
        if (!(player instanceof ServerPlayer sp) || !(level instanceof ServerLevel sl)) {
            return InteractionResult.PASS;
        }

        ItemStack held = sp.getItemInHand(hand);
        if (sp.isShiftKeyDown()) {
            if (held.isEmpty()) {
                DeityDevotionManager.invokeMiracleForDeity(sl, sp, deity);
                return InteractionResult.CONSUME;
            }
            Deity.OfferingMatch match = Deity.matchOffering(held);
            if (match != null) {
                DeityDevotionManager.handlePrayerOffering(sl, sp, pos, held, match, false, true);
                return InteractionResult.CONSUME;
            }
        }

        // Normal Right-Click (or non-offering): talk to the deity for live personalized growth guidance!
        DeityMentor.speakAsync(sp, deity, "");
        return InteractionResult.CONSUME;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource rand) {
        if (rand.nextInt(4) != 0) return;
        var particle = switch (deity) {
            case LEONARD -> ParticleTypes.SOUL_FIRE_FLAME;
            case LILITH -> ParticleTypes.CRIMSON_SPORE;
            case HUNTSMAN -> ParticleTypes.HAPPY_VILLAGER;
            case DEATH -> ParticleTypes.SOUL;
            case TORMENT -> ParticleTypes.SMALL_FLAME;
        };
        double x = pos.getX() + 0.25 + rand.nextDouble() * 0.5;
        double y = pos.getY() + 0.6 + rand.nextDouble() * 0.6;
        double z = pos.getZ() + 0.25 + rand.nextDouble() * 0.5;
        level.addParticle(particle, x, y, z, 0, 0.015, 0);
    }
}
