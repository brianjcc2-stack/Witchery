package com.brianchirinos.witcheryexpansion.block;

import com.brianchirinos.witcheryexpansion.economy.WitchCurrencyHelper;
import com.brianchirinos.witcheryexpansion.item.OwlOrderScrollItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.jetbrains.annotations.Nullable;

/**
 * Owlery Perch (Posadero de Correo de Lechuzas — Harry Potter Owl Post).
 * Dispatches OwlOrderScrollItem orders paid in Witch Coins (or exports surplus herbs for Witch Coins)
 * and delivers the parcel when the owl returns after flight.
 */
public class OwleryPerchBlock extends BaseEntityBlock {
    public OwleryPerchBlock(Properties properties) {
        super(properties);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new OwleryPerchBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlocks.OWLERY_PERCH_BE.get(), OwleryPerchBlockEntity::serverTick);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(level.getBlockEntity(pos) instanceof OwleryPerchBlockEntity perch) || !(level instanceof ServerLevel sl)) {
            return InteractionResult.PASS;
        }

        // 1. Collect waiting parcel first if returned
        if (perch.hasArrivedParcel()) {
            perch.claimParcel(player);
            sl.playSound(null, pos, SoundEvents.BUNDLE_DROP_CONTENTS, SoundSource.BLOCKS, 1.0f, 1.1f);
            player.displayClientMessage(Component.literal("🦉 ¡La lechuza mensajera ha entregado tu saca del Aquelarre!")
                    .withStyle(ChatFormatting.GREEN), true);
            return InteractionResult.CONSUME;
        }

        // 2. Check if owl is currently flying
        if (perch.isOwlInFlight()) {
            int secs = Math.max(1, perch.getRemainingTicks() / 20);
            player.displayClientMessage(Component.literal("🦉 Tu lechuza está cruzando el cielo... regresará en " + secs + "s.")
                    .withStyle(ChatFormatting.GOLD), true);
            return InteractionResult.CONSUME;
        }

        // 3. Dispatch new Owl Order Scroll
        ItemStack held = player.getItemInHand(hand);
        if (held.getItem() instanceof OwlOrderScrollItem) {
            OwlOrderScrollItem.OrderCatalog order = OwlOrderScrollItem.getSelectedOrder(held);
            if (order.isExport) {
                if (!consumeSurplusFlowers(player, 8)) {
                    player.displayClientMessage(Component.literal("Necesitas al menos 8 flores o hierbas en tu inventario para exportar.")
                            .withStyle(ChatFormatting.RED), true);
                    return InteractionResult.FAIL;
                }
            } else {
                if (!WitchCurrencyHelper.trySpendObols(player, order.obolCost)) {
                    int cost = WitchCurrencyHelper.applyCharismaDiscount(player, order.obolCost);
                    player.displayClientMessage(Component.literal("Te faltan Óbolos del Aquelarre ("
                                    + WitchCurrencyHelper.countTotalObols(player) + "/" + cost + ").")
                            .withStyle(ChatFormatting.RED), true);
                    return InteractionResult.FAIL;
                }
            }

            if (!player.getAbilities().instabuild && !order.isExport) {
                held.shrink(1);
            }
            perch.dispatchOrder(order);
            sl.playSound(null, pos, SoundEvents.PARROT_FLY, SoundSource.BLOCKS, 1.2f, 0.75f);
            sl.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 16, 0.3, 0.4, 0.3, 0.05);
            player.displayClientMessage(Component.literal("🦉 La lechuza despega hacia el Callejón Oculto con tu encargo: " + order.displayName)
                    .withStyle(ChatFormatting.AQUA), true);
            return InteractionResult.CONSUME;
        }

        player.displayClientMessage(Component.literal("Usa un Pergamino de Encargo por Lechuza aquí para pedir suministros o vender hierbas.")
                .withStyle(ChatFormatting.GRAY), true);
        return InteractionResult.CONSUME;
    }

    private static boolean consumeSurplusFlowers(Player player, int needed) {
        int available = 0;
        for (ItemStack s : player.getInventory().items) {
            if (!s.isEmpty() && (s.is(ItemTags.FLOWERS) || s.is(ModBlocks.MOON_ROSE.get().asItem())
                    || s.is(ModBlocks.SUN_ROSE.get().asItem()) || s.is(ModBlocks.GRAVE_ROSE.get().asItem()))) {
                available += s.getCount();
            }
        }
        if (available < needed) return false;
        int rem = needed;
        for (ItemStack s : player.getInventory().items) {
            if (!s.isEmpty() && (s.is(ItemTags.FLOWERS) || s.is(ModBlocks.MOON_ROSE.get().asItem())
                    || s.is(ModBlocks.SUN_ROSE.get().asItem()) || s.is(ModBlocks.GRAVE_ROSE.get().asItem()))) {
                int take = Math.min(rem, s.getCount());
                s.shrink(take);
                rem -= take;
                if (rem <= 0) break;
            }
        }
        return true;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock())) {
            if (level.getBlockEntity(pos) instanceof OwleryPerchBlockEntity perch) {
                for (ItemStack s : perch.drainPendingParcel()) {
                    Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), s);
                }
            }
            super.onRemove(state, level, pos, newState, isMoving);
        }
    }
}
