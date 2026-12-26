package com.brianchirinos.witcheryexpansion.infusion;

import com.brianchirinos.witcheryexpansion.block.ModBlocks;
import com.brianchirinos.witcheryexpansion.block.RitualFocusCandleBlock;
import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.network.ModNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Tactile Focus / Witch's Hand channeler for the 4 Soul Infusions & Portable Astral Energy Condenser:
 * - Shift + Right-click on a lit Ritual Candle / Skull Candle: attunes your Soul Infusion
 *   (Ghost of the Light -> Soul of the World -> Spirit of Otherwhere -> Infernal Animus) or recharges +120 energy!
 * - Hold Right-click: channels your active Soul Infusion (Light speed/bridges/force dome, Overworld guardian/vines/lifetouch, Otherwhere blink, Infernal nova).
 * - Left-click entity: triggers melee Infusion power (Light stasis cage, Overworld biome leaf prison, Infernal subjugation, Otherwhere swap).
 */
public class SoulInfusionFocusItem extends Item {
    private static final String[] INFUSION_CYCLE = {"light", "overworld", "otherwhere", "infernal"};

    public SoulInfusionFocusItem(Properties properties) {
        super(properties);
    }

    public static String prettyInfusionName(String id) {
        return switch (id) {
            case "light" -> "Fantasma de la Luz (Campos de Fuerza y Puentes)";
            case "overworld" -> "Alma del Mundo (Druídica y Telúrica)";
            case "otherwhere" -> "Espíritu del Otro Lado (Translocación)";
            case "infernal" -> "Ánima Infernal (Dominio Ígneo)";
            default -> "Sin Infusión";
        };
    }

    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        BlockPos pos = ctx.getClickedPos();
        BlockState state = level.getBlockState(pos);
        Player player = ctx.getPlayer();
        if (player == null) return InteractionResult.PASS;

        boolean isFocusBlock = com.brianchirinos.witcheryexpansion.integration.WitcheryCompat.isWitchChalkOrCandle(state);
        boolean isLit = !(state.getBlock() instanceof RitualFocusCandleBlock) || state.getValue(RitualFocusCandleBlock.LIT);
        if (isFocusBlock && isLit) {
            if (!level.isClientSide && player instanceof ServerPlayer sp) {
                MagicDataProvider.get(sp).ifPresent(data -> {
                    if (sp.isShiftKeyDown()) {
                        String cur = data.getInfusionType();
                        int nextIdx = 0;
                        for (int i = 0; i < INFUSION_CYCLE.length; i++) {
                            if (INFUSION_CYCLE[i].equals(cur)) {
                                nextIdx = (i + 1) % INFUSION_CYCLE.length;
                                break;
                            }
                        }
                        String next = INFUSION_CYCLE[nextIdx];
                        data.setInfusionType(next);
                        data.setInfusionEnergy(data.getMaxInfusionEnergy());
                        level.playSound(null, pos, SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.9f, 1.25f);
                        sp.sendSystemMessage(Component.literal("✦ Infusión del Alma consagrada: " + prettyInfusionName(next))
                                .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
                    } else {
                        data.setInfusionEnergy(data.getMaxInfusionEnergy());
                        level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, 1.4f);
                        sp.displayClientMessage(Component.literal("⚡ Energía de Infusión restaurada al máximo ("
                                        + Math.round(data.getMaxInfusionEnergy()) + ").")
                                .withStyle(ChatFormatting.GREEN), true);
                    }
                    ModNetwork.syncToClient(sp);
                });
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public boolean onLeftClickEntity(ItemStack stack, Player player, net.minecraft.world.entity.Entity entity) {
        if (!player.level().isClientSide && player instanceof ServerPlayer sp && entity instanceof LivingEntity target) {
            SoulInfusionManager.onLeftClickEntityWithFocus(sp, target);
            return true;
        }
        return false;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 72000;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW;
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        if (!level.isClientSide && entity instanceof ServerPlayer sp) {
            int elapsed = getUseDuration(stack) - timeLeft;
            SoulInfusionManager.onReleaseFocus(sp, elapsed);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.witchery_expansion.soul_infusion_focus.desc").withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("item.witchery_expansion.soul_infusion_focus.desc2").withStyle(ChatFormatting.GRAY));
    }
}
