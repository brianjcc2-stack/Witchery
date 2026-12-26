package com.brianchirinos.witcheryexpansion.item;

import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.economy.WitchCurrencyHelper;
import com.brianchirinos.witcheryexpansion.effect.ModEffects;
import com.brianchirinos.witcheryexpansion.network.ModNetwork;
import com.brianchirinos.witcheryexpansion.progression.MagicBranch;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Witch's Major Arcana Tarot Deck + Oomancy Curse Diagnosis:
 * - Right-click: draws a daily Tarot Arcana omen (once per dawn free, or spend 2 Obols to force a new reading!).
 * - Shift + Right-click: Oomancy / Divination Scan — diagnoses every active curse/hex on you and hints how to reverse it.
 */
public class TarotDeckItem extends Item {
    private record ArcanaCard(String numeral, String title, String omen) {}

    private static final ArcanaCard[] MAJOR_ARCANA = {
            new ArcanaCard("0", "El Loco del Sendero", "Agilidad del viento y caída ligera."),
            new ArcanaCard("I", "La Bruja del Caldero", "Restaura tu energía espiritual y potencia alquímica."),
            new ArcanaCard("II", "La Suma Sacerdotisa", "Visión Espectral y claridad tras el velo."),
            new ArcanaCard("III", "La Emperatriz del Serbal", "Regeneración vital y floración fecunda."),
            new ArcanaCard("IX", "El Ermitaño de la Linterna", "Visión nocturna e invisibilidad pasajera."),
            new ArcanaCard("X", "La Rueda de la Fortuna", "La suerte sonríe: encuentras Óbolos extraviados."),
            new ArcanaCard("XIII", "La Muerte y Binky", "Toque segador: robo de vida en tus ataques."),
            new ArcanaCard("XV", "Maître Léonard (El Sabbat)", "Fuerza ígnea y resistencia a las llamas."),
            new ArcanaCard("XVII", "La Estrella del Aquelarre", "Escudo de absorción astral luminoso."),
            new ArcanaCard("XVIII", "La Luna de Acónito", "Velocidad nocturna y comunión con familiares."),
            new ArcanaCard("XIX", "El Sol de Oro", "Purga maleficios menores y calienta el alma."),
            new ArcanaCard("XXI", "La Corona de la Suprema", "Inspiración arcana (+XP en Simbología y Rituales).")
    };

    public TarotDeckItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            if (sp.isShiftKeyDown()) {
                // Oomancy Curse Diagnostic
                var harmful = sp.getActiveEffects().stream().filter(e -> !e.getEffect().isBeneficial()).toList();
                if (harmful.isEmpty()) {
                    sp.sendSystemMessage(Component.literal("🔮 [Lectura de Limpia] Tu aura está limpia de maldiciones activas.")
                            .withStyle(ChatFormatting.GREEN));
                } else {
                    sp.sendSystemMessage(Component.literal("🔮 [Diagnóstico de Maldiciones — " + harmful.size() + " detectadas]:")
                            .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                    for (MobEffectInstance eff : harmful) {
                        sp.sendSystemMessage(Component.literal("  • ")
                                .append(eff.getEffect().getDisplayName())
                                .append(Component.literal(" (Nivel " + (eff.getAmplifier() + 1) + ", "
                                        + (eff.getDuration() / 20) + "s) — Rebótala con Espejo de Azogue o Finite Incantatem."))
                                .withStyle(ChatFormatting.LIGHT_PURPLE));
                    }
                }
                return InteractionResultHolder.success(stack);
            }

            long today = level.getDayTime() / 24000L;
            long lastDraw = sp.getPersistentData().getLong("WITCLastTarotDay");
            if (lastDraw == today && !WitchCurrencyHelper.trySpendObols(sp, 2)) {
                sp.displayClientMessage(Component.literal("🃏 Ya leíste tu destino al alba. Ofrece 2 Óbolos para forzar una nueva tirada.")
                        .withStyle(ChatFormatting.YELLOW), true);
                return InteractionResultHolder.fail(stack);
            }
            sp.getPersistentData().putLong("WITCLastTarotDay", today);

            int idx = sp.getRandom().nextInt(MAJOR_ARCANA.length);
            ArcanaCard card = MAJOR_ARCANA[idx];
            stack.getOrCreateTag().putString("LastCard", card.numeral + " - " + card.title);

            applyArcanaBlessing(sp, idx);
            level.playSound(null, sp.blockPosition(), SoundEvents.BOOK_PAGE_TURN, SoundSource.PLAYERS, 1.0f, 1.1f);
            level.playSound(null, sp.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9f, 1.25f);
            sp.sendSystemMessage(Component.literal("🃏 [Arcano " + card.numeral + ": " + card.title + "] ")
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                    .append(Component.literal(card.omen).withStyle(ChatFormatting.AQUA)));
            return InteractionResultHolder.success(stack);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    private static void applyArcanaBlessing(ServerPlayer sp, int idx) {
        int dur = 12000; // 10 minutes
        switch (idx) {
            case 0 -> {
                sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, dur, 1));
                sp.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, dur, 0));
            }
            case 1 -> MagicDataProvider.get(sp).ifPresent(d -> {
                d.setInfusionEnergy(d.getMaxInfusionEnergy());
                ModNetwork.syncToClient(sp);
            });
            case 2 -> sp.addEffect(new MobEffectInstance(ModEffects.SPECTRAL_SIGHT.get(), dur, 0));
            case 3 -> sp.addEffect(new MobEffectInstance(MobEffects.REGENERATION, dur, 0));
            case 4 -> {
                sp.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, dur, 0));
                sp.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 1200, 0));
            }
            case 5 -> {
                sp.addEffect(new MobEffectInstance(MobEffects.LUCK, dur, 1));
                WitchCurrencyHelper.giveObols(sp, 6);
            }
            case 6 -> sp.addEffect(new MobEffectInstance(ModEffects.LIFESTEAL.get(), 6000, 0));
            case 7 -> {
                sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, dur, 0));
                sp.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, dur, 0));
            }
            case 8 -> sp.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, dur, 2));
            case 9 -> sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, dur, 0));
            case 10 -> {
                var neg = sp.getActiveEffects().stream().filter(e -> !e.getEffect().isBeneficial()).toList();
                for (var e : neg) sp.removeEffect(e.getEffect());
                sp.heal(8.0f);
            }
            default -> MagicDataProvider.get(sp).ifPresent(d -> {
                d.addXp(30f, MagicBranch.SPIRIT);
                ModNetwork.syncToClient(sp);
            });
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        if (stack.hasTag() && stack.getTag().contains("LastCard")) {
            tooltip.add(Component.literal("Último Arcano: " + stack.getTag().getString("LastCard")).withStyle(ChatFormatting.GOLD));
        }
        tooltip.add(Component.translatable("item.witchery_expansion.tarot_deck.desc").withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.witchery_expansion.tarot_deck.desc2").withStyle(ChatFormatting.AQUA));
    }
}
