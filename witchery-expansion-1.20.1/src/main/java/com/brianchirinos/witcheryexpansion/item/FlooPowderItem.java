package com.brianchirinos.witcheryexpansion.item;

import com.brianchirinos.witcheryexpansion.block.ModBlocks;
import com.brianchirinos.witcheryexpansion.floo.FlooNetworkSavedData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Floo Powder: ignites verdant Floo Fire inside valid non-combustible fireplaces and registers nearby Sign destinations.
 */
public class FlooPowderItem extends Item {
    public FlooPowderItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        BlockPos clicked = ctx.getClickedPos();
        BlockPos firePos = level.getBlockState(clicked).getBlock() instanceof BaseFireBlock
                ? clicked
                : clicked.relative(ctx.getClickedFace());

        if (!FlooNetworkSavedData.isValidFireplace(level, firePos)) {
            if (!level.isClientSide && ctx.getPlayer() != null) {
                ctx.getPlayer().displayClientMessage(Component.literal(
                        "Los Polvos Flu requieren una chimenea cerrada de bloques no inflamables.")
                        .withStyle(ChatFormatting.RED), true);
            }
            return InteractionResult.FAIL;
        }

        if (!level.isClientSide) {
            level.setBlockAndUpdate(firePos, ModBlocks.FLOO_FIRE.get().defaultBlockState());
            level.playSound(null, firePos, SoundEvents.FIRECHARGE_USE, SoundSource.BLOCKS, 0.9f, 1.25f);
            if (ctx.getPlayer() == null || !ctx.getPlayer().getAbilities().instabuild) {
                boolean saved = ctx.getPlayer() != null
                        && com.brianchirinos.witcheryexpansion.tailoring.GarmentStitchHelper.hasEquippedStitch(
                        ctx.getPlayer(), com.brianchirinos.witcheryexpansion.tailoring.GarmentStitchHelper.STITCH_APOTHECARY_POCKET)
                        && level.random.nextFloat() < 0.15f;
                if (!saved) {
                    ctx.getItemInHand().shrink(1);
                }
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.witchery_expansion.floo_powder.desc").withStyle(ChatFormatting.GREEN));
    }
}
