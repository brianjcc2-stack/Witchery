package com.brianchirinos.witcheryexpansion.item;

import com.brianchirinos.witcheryexpansion.effect.ModEffects;
import com.brianchirinos.witcheryexpansion.economy.WitchCurrencyHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Physical Witch Coins (Óbolos del Aquelarre):
 * - Shift + Right-click: exchanges denominations (8 Lunar -> 1 Silver, 8 Silver -> 1 Crown, or unpacks 1 -> 8).
 * - Right-click with Silver Coin: Tribute to Charon — appeases Phantoms/Vexes nearby & grants Spectral Sight.
 */
public class WitchCoinItem extends Item {
    public enum CoinTier {
        LUNAR(1, ChatFormatting.GOLD),
        SILVER(8, ChatFormatting.AQUA),
        CROWN(64, ChatFormatting.LIGHT_PURPLE);

        public final int obolValue;
        public final ChatFormatting color;

        CoinTier(int obolValue, ChatFormatting color) {
            this.obolValue = obolValue;
            this.color = color;
        }
    }

    private final CoinTier tier;

    public WitchCoinItem(CoinTier tier, Properties properties) {
        super(properties);
        this.tier = tier;
    }

    public CoinTier getTier() {
        return tier;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            if (player.isShiftKeyDown()) {
                if (tier == CoinTier.LUNAR && stack.getCount() >= 8) {
                    stack.shrink(8);
                    WitchCurrencyHelper.giveStack(player, new ItemStack(ModItems.SILVER_WITCH_COIN.get(), 1));
                    level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8f, 1.4f);
                    return InteractionResultHolder.success(stack);
                } else if (tier == CoinTier.SILVER) {
                    if (stack.getCount() >= 8) {
                        stack.shrink(8);
                        WitchCurrencyHelper.giveStack(player, new ItemStack(ModItems.BLOOD_CROWN_COIN.get(), 1));
                    } else {
                        stack.shrink(1);
                        WitchCurrencyHelper.giveStack(player, new ItemStack(ModItems.LUNAR_OBOL.get(), 8));
                    }
                    level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8f, 1.2f);
                    return InteractionResultHolder.success(stack);
                } else if (tier == CoinTier.CROWN) {
                    stack.shrink(1);
                    WitchCurrencyHelper.giveStack(player, new ItemStack(ModItems.SILVER_WITCH_COIN.get(), 8));
                    level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8f, 1.0f);
                    return InteractionResultHolder.success(stack);
                }
            } else if (tier == CoinTier.SILVER) {
                // Charon's Tribute: banishes Phantoms/Vexes within 16 blocks and grants Spectral Sight
                List<Phantom> phantoms = level.getEntitiesOfClass(Phantom.class, new AABB(player.blockPosition()).inflate(16.0));
                List<Vex> vexes = level.getEntitiesOfClass(Vex.class, new AABB(player.blockPosition()).inflate(16.0));
                for (Phantom ph : phantoms) ph.discard();
                for (Vex vx : vexes) vx.discard();
                player.addEffect(new MobEffectInstance(ModEffects.SPECTRAL_SIGHT.get(), 2400, 0));
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                }
                level.playSound(null, player.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 0.8f, 1.3f);
                player.displayClientMessage(Component.literal("✦ El Óbolo de Plata aplaca a los espíritus errantes del velo.")
                        .withStyle(ChatFormatting.AQUA), true);
                return InteractionResultHolder.success(stack);
            }
        }
        return InteractionResultHolder.pass(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Valor Arcano: " + tier.obolValue + " Óbolo(s)")
                .withStyle(tier.color));
        tooltip.add(Component.translatable("item.witchery_expansion.witch_coin.desc")
                .withStyle(ChatFormatting.GRAY));
        if (tier == CoinTier.SILVER) {
            tooltip.add(Component.translatable("item.witchery_expansion.silver_witch_coin.tribute")
                    .withStyle(ChatFormatting.DARK_AQUA));
        }
    }
}
