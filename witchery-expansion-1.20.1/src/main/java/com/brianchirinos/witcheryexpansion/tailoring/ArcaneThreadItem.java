package com.brianchirinos.witcheryexpansion.tailoring;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Spool of Arcane Thread (Bobina de Hilo Arcano):
 * Shift + Right-click selects which Major Lining or Minor Stitch Buff to embroider on a Spinning Wheel.
 */
public class ArcaneThreadItem extends Item {
    public record StitchPattern(String id, boolean isMajorLining) {}

    private static final StitchPattern[] PATTERNS = {
            new StitchPattern(GarmentStitchHelper.STITCH_OWL_FEATHER, false),
            new StitchPattern(GarmentStitchHelper.STITCH_LUNAR_ROSE, false),
            new StitchPattern(GarmentStitchHelper.STITCH_SOLAR_ROSE, false),
            new StitchPattern(GarmentStitchHelper.STITCH_ROWAN_WARD, false),
            new StitchPattern(GarmentStitchHelper.STITCH_APOTHECARY_POCKET, false),
            new StitchPattern(GarmentStitchHelper.STITCH_HEARTH_EMBER, false),
            new StitchPattern(GarmentStitchHelper.STITCH_CHARISMA, false),
            new StitchPattern(GarmentStitchHelper.LINING_BARK, true),
            new StitchPattern(GarmentStitchHelper.LINING_QUICKSILVER, true),
            new StitchPattern(GarmentStitchHelper.LINING_SOULBOUND, true)
    };

    public ArcaneThreadItem(Properties properties) {
        super(properties);
    }

    public static StitchPattern getSelectedPattern(ItemStack stack) {
        int idx = (stack.hasTag() && stack.getTag().contains("PatternIdx")) ? stack.getTag().getInt("PatternIdx") : 0;
        return PATTERNS[Math.floorMod(idx, PATTERNS.length)];
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player.isShiftKeyDown()) {
            int cur = (stack.hasTag() && stack.getTag().contains("PatternIdx")) ? stack.getTag().getInt("PatternIdx") : 0;
            int next = (cur + 1) % PATTERNS.length;
            stack.getOrCreateTag().putInt("PatternIdx", next);
            StitchPattern pat = PATTERNS[next];
            player.displayClientMessage(Component.literal("🧵 Patrón de Costura: " + GarmentStitchHelper.prettyName(pat.id()))
                    .withStyle(pat.isMajorLining() ? ChatFormatting.GOLD : ChatFormatting.AQUA), true);
            return InteractionResultHolder.success(stack);
        }
        return InteractionResultHolder.pass(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        StitchPattern pat = getSelectedPattern(stack);
        tooltip.add(Component.literal(GarmentStitchHelper.prettyName(pat.id()))
                .withStyle(pat.isMajorLining() ? ChatFormatting.GOLD : ChatFormatting.AQUA));
        tooltip.add(Component.translatable("item.witchery_expansion.arcane_thread.desc").withStyle(ChatFormatting.GRAY));
    }
}
