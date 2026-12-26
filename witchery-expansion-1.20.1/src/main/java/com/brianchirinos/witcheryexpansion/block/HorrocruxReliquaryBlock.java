package com.brianchirinos.witcheryexpansion.block;

import com.brianchirinos.witcheryexpansion.horrocrux.HorrocruxSavedData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Physical Horrocrux Reliquary / Phylactery block that a dark witch must hide and guard in the world!
 */
public class HorrocruxReliquaryBlock extends Block {
    private static final VoxelShape SHAPE = Block.box(4.0, 0.0, 4.0, 12.0, 10.0, 12.0);

    public HorrocruxReliquaryBlock(Properties properties) {
        super(properties);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide && level instanceof ServerLevel sl && placer instanceof ServerPlayer sp) {
            int charges = stack.hasTag() && stack.getTag().contains("SoulCharges")
                    ? stack.getTag().getInt("SoulCharges")
                    : 3;
            HorrocruxSavedData.get(sl.getServer()).registerPlaced(sp, sl, pos, charges);
            sp.sendSystemMessage(Component.literal("☠ Relicario de Horrocrux anclado en ("
                            + pos.getX() + ", " + pos.getY() + ", " + pos.getZ()
                            + ") con " + charges + " fragmentos de alma. ¡Escóndelo bien!")
                    .withStyle(ChatFormatting.DARK_PURPLE));
        }
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (!level.isClientSide && level instanceof ServerLevel sl && player instanceof ServerPlayer sp) {
            var entry = HorrocruxSavedData.get(sl.getServer()).getForOwner(sp.getStringUUID());
            if (entry != null && entry.pos.equals(pos)) {
                sp.displayClientMessage(Component.literal("☠ Tu Horrocrux late con " + entry.charges + " fragmento(s) de alma.")
                        .withStyle(ChatFormatting.LIGHT_PURPLE), true);
            } else {
                sp.displayClientMessage(Component.literal("Un susurro frío y oscuro emana de esta filacteria ajena...")
                        .withStyle(ChatFormatting.RED), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && level instanceof ServerLevel sl) {
            ServerPlayer sp = player instanceof ServerPlayer s ? s : null;
            HorrocruxSavedData.get(sl.getServer()).onReliquaryDestroyed(sl, pos, sp);
        }
        super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource rand) {
        if (rand.nextInt(4) == 0) {
            level.addParticle(ParticleTypes.SOUL_FIRE_FLAME,
                    pos.getX() + 0.35 + rand.nextDouble() * 0.3,
                    pos.getY() + 0.55,
                    pos.getZ() + 0.35 + rand.nextDouble() * 0.3,
                    0, 0.02, 0);
        }
    }
}
