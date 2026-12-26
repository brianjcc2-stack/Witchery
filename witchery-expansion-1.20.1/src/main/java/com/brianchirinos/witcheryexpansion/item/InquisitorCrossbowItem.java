package com.brianchirinos.witcheryexpansion.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Witch Hunter's Inquisitor Crossbow — twice as durable as a regular crossbow;
 * shots fired while holding it deal bonus anti-witch & anti-undead judgment damage (handled in EffectGameplayEvents).
 */
public class InquisitorCrossbowItem extends CrossbowItem {
    public InquisitorCrossbowItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, level, tooltip, flag);
        tooltip.add(Component.translatable("item.witchery_expansion.inquisitor_crossbow.desc")
                .withStyle(ChatFormatting.GOLD));
    }
}
