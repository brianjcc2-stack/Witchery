package com.brianchirinos.witcheryexpansion.block;

import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.network.ModNetwork;
import com.brianchirinos.witcheryexpansion.progression.MagicBranch;
import com.brianchirinos.witcheryexpansion.tailoring.ArcaneThreadItem;
import com.brianchirinos.witcheryexpansion.tailoring.GarmentStitchHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Witch's Spinning Wheel & Tailoring Loom (Rueca de Sastrería Oculta):
 * Hold an Arcane Thread Spool in main hand and any Witch Garment / Armor in offhand,
 * then Right-click to weave Major Linings & Minor Stitch Buffs into the garment!
 */
public class SpinningWheelBlock extends Block {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public SpinningWheelBlock(Properties properties) {
        super(properties);
        this.registerDefaultState(this.stateDefinition.any().setValue(FACING, Direction.NORTH));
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
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        ItemStack main = player.getMainHandItem();
        ItemStack off = player.getOffhandItem();

        if (main.getItem() instanceof ArcaneThreadItem && GarmentStitchHelper.isValidGarment(off)) {
            if (!level.isClientSide && level instanceof ServerLevel sl) {
                ArcaneThreadItem.StitchPattern pat = ArcaneThreadItem.getSelectedPattern(main);
                if (GarmentStitchHelper.applyUpgrade(off, pat.id(), pat.isMajorLining())) {
                    if (!player.getAbilities().instabuild) main.shrink(1);
                    sl.playSound(null, pos, SoundEvents.UI_LOOM_TAKE_RESULT, SoundSource.BLOCKS, 1.0f, 1.15f);
                    sl.sendParticles(ParticleTypes.ENCHANT, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 22, 0.3, 0.3, 0.3, 0.2);
                    if (player instanceof ServerPlayer sp) {
                        MagicDataProvider.get(sp).ifPresent(d -> {
                            d.addXp(16f, MagicBranch.RITUALS);
                            ModNetwork.syncToClient(sp);
                        });
                    }
                    player.displayClientMessage(Component.literal("🧵 Bordado cosido en ")
                            .withStyle(ChatFormatting.GREEN)
                            .append(off.getHoverName())
                            .append(Component.literal(": " + GarmentStitchHelper.prettyName(pat.id())).withStyle(ChatFormatting.GOLD)), true);
                } else {
                    player.displayClientMessage(Component.literal("Esa prenda ya posee esta puntada exacta.")
                            .withStyle(ChatFormatting.YELLOW), true);
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        if (!level.isClientSide) {
            player.displayClientMessage(Component.literal("Sostén una Bobina de Hilo Arcano en tu mano principal y la prenda/túnica en la mano secundaria para bordarla.")
                    .withStyle(ChatFormatting.GRAY), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
