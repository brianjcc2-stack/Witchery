package com.brianchirinos.witcheryexpansion.item;

import com.brianchirinos.witcheryexpansion.WitcheryExpansion;
import com.brianchirinos.witcheryexpansion.brewing.BrewDispersalType;
import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.entity.ThrownCustomBrewEntity;
import com.brianchirinos.witcheryexpansion.network.ModNetwork;
import com.brianchirinos.witcheryexpansion.progression.MagicBranch;
import com.brianchirinos.witcheryexpansion.tailoring.GarmentStitchHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Custom Witchery Expansion cauldron brew flask carrying one of the 42 refined MobEffects
 * or 14 classic 1.7.10 BrewActions, paired with a Dispersal (Chain / Mantle / Spirit).
 * Must be brewed at a heated cauldron (imprint Dispersal at the cauldron with a reagent — no free cycling!):
 * - Right-click: throw the brew flask using its Dispersal.
 * - Shift + Right-click: drink the brew yourself.
 */
public class CustomBrewFlaskItem extends Item {
    public CustomBrewFlaskItem(Properties properties) {
        super(properties);
    }

    public static BrewDispersalType getDispersal(ItemStack stack) {
        if (stack.hasTag() && stack.getTag().contains("Dispersal")) {
            return BrewDispersalType.byId(stack.getTag().getString("Dispersal"));
        }
        return BrewDispersalType.CHAIN;
    }

    public static String getEffectId(ItemStack stack) {
        if (stack.hasTag() && stack.getTag().contains("BrewEffect")) {
            return stack.getTag().getString("BrewEffect");
        }
        return WitcheryExpansion.MOD_ID + ":frailty";
    }

    public static int getDurationTier(ItemStack stack) {
        if (stack.hasTag() && stack.getTag().contains("DurationTier")) {
            return Math.max(0, Math.min(2, stack.getTag().getInt("DurationTier")));
        }
        return 0;
    }

    public static float getDurationMultiplier(ItemStack stack) {
        return switch (getDurationTier(stack)) {
            case 1 -> 1.5f;
            case 2 -> 2.0f;
            default -> 1.0f;
        };
    }

    public static int getStrengthBonus(ItemStack stack) {
        if (stack.hasTag() && stack.getTag().contains("StrengthBonus")) {
            return Math.max(0, Math.min(1, stack.getTag().getInt("StrengthBonus")));
        }
        return 0;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp && level instanceof ServerLevel sl) {
            String effectId = getEffectId(stack);
            float powerMult = 1.0f + MagicDataProvider.get(sp).map(d -> d.getBrewPowerBonus()).orElse(0f);

            // Shift + Right-click: drink the brew personally
            if (sp.isShiftKeyDown()) {
                int duration = Math.min(18000, Math.round(1200 * powerMult * getDurationMultiplier(stack)));
                int amp = Math.min(2, (powerMult >= 1.35f ? 1 : 0) + getStrengthBonus(stack));
                if (effectId.startsWith("action:")) {
                    ThrownCustomBrewEntity.applyBrewAction(sl, effectId.substring("action:".length()),
                            sp, sp, Math.min(1800, Math.round(240 * powerMult * getDurationMultiplier(stack))), amp);
                } else {
                    MobEffect effect = ThrownCustomBrewEntity.resolveEffect(effectId);
                    ThrownCustomBrewEntity.applyEffectWithAttribution(sp, effect, duration, amp, sp);
                    com.brianchirinos.witcheryexpansion.event.TrollAndUtilityBrewEvents.onInstantBrewImpact(
                            sl, sp.blockPosition(), effectId, sp, amp);
                }
                sl.playSound(null, sp.blockPosition(), SoundEvents.GENERIC_DRINK, SoundSource.PLAYERS, 0.8f, 1.0f);
                consumeFlask(sp, stack);
                return InteractionResultHolder.success(stack);
            }

            // Right-click: throw the splash flask using its imprinted Dispersal
            ThrownCustomBrewEntity proj = new ThrownCustomBrewEntity(level, sp);
            proj.setItem(stack.copyWithCount(1));
            proj.shootFromRotation(sp, sp.getXRot(), sp.getYRot(), -20.0F, 0.65F, 1.0F);
            level.addFreshEntity(proj);
            level.playSound(null, sp.blockPosition(), SoundEvents.SPLASH_POTION_THROW, SoundSource.PLAYERS, 0.7f, 0.9f);
            MagicDataProvider.get(sp).ifPresent(d -> {
                d.addXp(9f, MagicBranch.ALCHEMY);
                ModNetwork.syncToClient(sp);
            });
            consumeFlask(sp, stack);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    private static void consumeFlask(ServerPlayer sp, ItemStack stack) {
        if (sp.getAbilities().instabuild) return;
        float saveChance = GarmentStitchHelper.hasEquippedStitch(sp, GarmentStitchHelper.STITCH_APOTHECARY_POCKET) ? 0.15f : 0f;
        saveChance += MagicDataProvider.get(sp).map(d ->
                d.getPrimarySpecialty() == MagicBranch.ALCHEMY
                        ? d.getBranchRank(MagicBranch.ALCHEMY) * 0.025f
                        : 0f).orElse(0f);
        if (sp.getRandom().nextFloat() >= saveChance) {
            stack.shrink(1);
        }
    }

    private static Component prettyEffectName(String effectId) {
        if (effectId.startsWith("action:")) {
            String action = effectId.substring("action:".length());
            return Component.translatable("codex.witchery_expansion.brew_" + action);
        }
        int colon = effectId.indexOf(':');
        String path = colon >= 0 ? effectId.substring(colon + 1) : effectId;
        return Component.translatable("effect.witchery_expansion." + path);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Dispersal: " + getDispersal(stack).getId().toUpperCase())
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("Efecto: ").withStyle(ChatFormatting.GRAY)
                .append(prettyEffectName(getEffectId(stack)).copy().withStyle(ChatFormatting.LIGHT_PURPLE)));
        int dTier = getDurationTier(stack);
        if (dTier > 0) {
            tooltip.add(Component.translatable("tooltip.witchery_expansion.brew.duration", dTier == 2 ? "×2.0" : "×1.5")
                    .withStyle(ChatFormatting.YELLOW));
        }
        int sBonus = getStrengthBonus(stack);
        if (sBonus > 0) {
            tooltip.add(Component.translatable("tooltip.witchery_expansion.brew.strength", sBonus)
                    .withStyle(ChatFormatting.GOLD));
        }
        tooltip.add(Component.translatable("item.witchery_expansion.custom_brew_flask.desc")
                .withStyle(ChatFormatting.DARK_GRAY));
    }
}
