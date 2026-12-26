package com.brianchirinos.witcheryexpansion.item;

import com.brianchirinos.witcheryexpansion.entity.FlyingMortarEntity;
import com.brianchirinos.witcheryexpansion.entity.ModEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Baba Yaga's Flying Mortar item: places the Flying Mortar mount or fires shells while piloting it.
 */
public class FlyingMortarItem extends Item {
    public FlyingMortarItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos().relative(ctx.getClickedFace());
        if (!level.isClientSide) {
            FlyingMortarEntity mortar = ModEntities.FLYING_MORTAR.get().create(level);
            if (mortar != null) {
                mortar.moveTo(pos.getX() + 0.5, pos.getY() + 0.1, pos.getZ() + 0.5,
                        ctx.getPlayer() != null ? ctx.getPlayer().getYRot() : 0f, 0f);
                level.addFreshEntity(mortar);
                level.playSound(null, pos, SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.5f, 1.35f);
                if (ctx.getPlayer() == null || !ctx.getPlayer().getAbilities().instabuild) {
                    ctx.getItemInHand().shrink(1);
                }
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getVehicle() instanceof FlyingMortarEntity mortar) {
            mortar.fireMortarShell(player);
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
        }
        return InteractionResultHolder.pass(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.witchery_expansion.flying_mortar.desc").withStyle(ChatFormatting.GOLD));
    }
}
