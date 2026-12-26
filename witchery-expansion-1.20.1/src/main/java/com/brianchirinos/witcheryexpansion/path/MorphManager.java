package com.brianchirinos.witcheryexpansion.path;

import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.network.ModNetwork;
import com.brianchirinos.witcheryexpansion.network.SyncPlayerMorphPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.network.PacketDistributor;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Manages physical & spectral player morphing across all 6 Major Paths:
 * Animagus forms, Spirit Walker smoke, Auror white smoke, Dark Witch black smoke, Vampire Bat/Mist, Werewolf Wolf/Beast.
 */
public final class MorphManager {
    private static final Map<UUID, ActiveMorph> CLIENT_MORPH_CACHE = new ConcurrentHashMap<>();

    private MorphManager() {
    }

    public static void setClientMorph(UUID playerId, ActiveMorph morph) {
        if (morph == null || morph == ActiveMorph.HUMAN) {
            CLIENT_MORPH_CACHE.remove(playerId);
        } else {
            CLIENT_MORPH_CACHE.put(playerId, morph);
        }
    }

    public static ActiveMorph getMorph(Player player) {
        if (player == null) return ActiveMorph.HUMAN;
        if (player.level().isClientSide) {
            ActiveMorph cached = CLIENT_MORPH_CACHE.get(player.getUUID());
            if (cached != null) return cached;
        }
        return MagicDataProvider.get(player).map(d -> d.getActiveMorph()).orElse(ActiveMorph.HUMAN);
    }

    public static void setMorph(ServerPlayer player, ActiveMorph next) {
        MagicDataProvider.get(player).ifPresent(data -> {
            ActiveMorph prev = data.getActiveMorph();
            data.setActiveMorph(next);

            if (!player.isCreative() && !player.isSpectator()) {
                boolean allowFlight = next.isFlyingMorph();
                player.getAbilities().mayfly = allowFlight;
                if (allowFlight) {
                    player.getAbilities().flying = true;
                } else if (prev.isFlyingMorph()) {
                    player.getAbilities().flying = false;
                }
                player.onUpdateAbilities();
            }

            AnimagusSubsystem.applyAnimalHealthBalance(player, data);
            player.refreshDimensions();
            ModNetwork.syncToClient(player);
            ModNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                    new SyncPlayerMorphPacket(player.getUUID(), next.getId()));

            ServerLevel sl = player.serverLevel();
            sl.sendParticles(next == ActiveMorph.SPIRIT_SMOKE_DEMENTOR ? ParticleTypes.LARGE_SMOKE : ParticleTypes.CLOUD,
                    player.getX(), player.getY() + 0.8, player.getZ(), 18, 0.35, 0.5, 0.35, 0.04);
            sl.playSound(null, player.blockPosition(), SoundEvents.BAT_TAKEOFF, SoundSource.PLAYERS, 0.8f, 1.15f);
        });
    }

    public static void toggleQuickMorph(ServerPlayer player) {
        MagicDataProvider.get(player).ifPresent(data -> {
            if (data.getActiveMorph() != ActiveMorph.HUMAN) {
                if (data.getMajorPath() == MajorPath.WEREWOLF
                        && data.getMajorPathLevel() < 6
                        && isFullMoonNight(player.serverLevel())) {
                    player.displayClientMessage(Component.literal("¡La Luna Llena encadena tu bestia interior hasta el alba!")
                            .withStyle(ChatFormatting.RED), true);
                    return;
                }
                setMorph(player, ActiveMorph.HUMAN);
                player.displayClientMessage(Component.literal("Has regresado a tu forma humana.")
                        .withStyle(ChatFormatting.YELLOW), true);
                return;
            }

            switch (data.getMajorPath()) {
                case ANIMAGUS -> {
                    ActiveMorph target = ActiveMorph.fromAnimagus(data.getAnimagusForm());
                    setMorph(player, target);
                    player.displayClientMessage(Component.literal("✦ [Animago Nvl " + data.getMajorPathLevel() + "] Forma: ")
                            .withStyle(ChatFormatting.GREEN)
                            .append(Component.translatable(data.getAnimagusForm().getTranslationKey())
                                    .withStyle(ChatFormatting.GOLD)), true);
                }
                case SPIRIT_WALKER -> {
                    if (data.getMajorPathLevel() >= 3) {
                        boolean light = data.isAurorSmokeStyle();
                        setMorph(player, light ? ActiveMorph.SPIRIT_SMOKE_AUROR : ActiveMorph.SPIRIT_SMOKE_DEMENTOR);
                        player.displayClientMessage(Component.literal("👻 [Senda Espiritual] Vuelo Ectoplásmico activo.")
                                .withStyle(ChatFormatting.AQUA), true);
                    } else {
                        player.displayClientMessage(Component.literal("Requiere Senda Espiritual Nivel 3 para el Vuelo de Humo.")
                                .withStyle(ChatFormatting.RED), true);
                    }
                }
                case WHITE_WITCH -> {
                    if (data.getMajorPathLevel() >= 3) {
                        data.setAurorSmokeStyle(true);
                        setMorph(player, ActiveMorph.SPIRIT_SMOKE_AUROR);
                        player.displayClientMessage(Component.literal("☀ [Auror] Vuelo de Luz Blanca activo.")
                                .withStyle(ChatFormatting.YELLOW), true);
                    } else {
                        player.displayClientMessage(Component.literal("Requiere Auror Nivel 3 para el Vuelo de Luz Blanca.")
                                .withStyle(ChatFormatting.RED), true);
                    }
                }
                case DARK_WITCH -> {
                    if (data.getMajorPathLevel() >= 3) {
                        data.setAurorSmokeStyle(false);
                        setMorph(player, ActiveMorph.SPIRIT_SMOKE_DEMENTOR);
                        player.displayClientMessage(Component.literal("☠ [Mortífago] Vuelo de Humo Negro activo.")
                                .withStyle(ChatFormatting.DARK_PURPLE), true);
                    } else {
                        player.displayClientMessage(Component.literal("Requiere Brujo Tenebroso Nivel 3 para el Vuelo de Humo Negro.")
                                .withStyle(ChatFormatting.RED), true);
                    }
                }
                case VAMPIRE -> {
                    if (data.getMajorPathLevel() >= 7) {
                        setMorph(player, ActiveMorph.VAMPIRE_BAT);
                        player.displayClientMessage(Component.literal("🦇 Forma de Murciélago Vampírico activa.")
                                .withStyle(ChatFormatting.DARK_RED), true);
                    } else if (data.getMajorPathLevel() >= 5) {
                        setMorph(player, ActiveMorph.VAMPIRE_MIST);
                        player.displayClientMessage(Component.literal("🌫 Forma de Niebla Carmesí activa.")
                                .withStyle(ChatFormatting.RED), true);
                    } else {
                        player.displayClientMessage(Component.literal("Requiere Vampiro Nivel 5 (Niebla) o Nivel 7 (Murciélago).")
                                .withStyle(ChatFormatting.RED), true);
                    }
                }
                case WEREWOLF -> {
                    if (data.getMajorPathLevel() >= 5 && player.isShiftKeyDown()) {
                        setMorph(player, ActiveMorph.WEREWOLF_BEAST);
                        player.displayClientMessage(Component.literal("🐺 ¡Forma de Hombre Bestia desatada!")
                                .withStyle(ChatFormatting.GOLD), true);
                    } else if (data.getMajorPathLevel() >= 2) {
                        setMorph(player, ActiveMorph.WEREWOLF_WOLF);
                        player.displayClientMessage(Component.literal("🐺 Forma de Lobo Veloz activa.")
                                .withStyle(ChatFormatting.YELLOW), true);
                    } else {
                        player.displayClientMessage(Component.literal("Requiere Licántropo Nivel 2 para transformarte a voluntad.")
                                .withStyle(ChatFormatting.RED), true);
                    }
                }
                case NONE -> {
                    if (data.getEffectiveSpiritLevel() >= 3) {
                        boolean light = data.isAurorSmokeStyle();
                        setMorph(player, light ? ActiveMorph.SPIRIT_SMOKE_AUROR : ActiveMorph.SPIRIT_SMOKE_DEMENTOR);
                        player.displayClientMessage(Component.literal("☁ Vuelo Etéreo de Médium activo.")
                                .withStyle(ChatFormatting.AQUA), true);
                    } else {
                        player.displayClientMessage(Component.literal("Aún eres mortal sin metamorfosis. Elige una de las 6 Sendas en el Grimorio ('G').")
                                .withStyle(ChatFormatting.GRAY), true);
                    }
                }
            }
        });
    }

    public static boolean forceRevealHuman(ServerPlayer target, ServerPlayer revealer) {
        return MagicDataProvider.get(target).map(data -> {
            if (data.getActiveMorph() != ActiveMorph.HUMAN) {
                setMorph(target, ActiveMorph.HUMAN);
                target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 160, 0));
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 2));
                target.sendSystemMessage(Component.literal("⚡ ¡La Luz Reveladora de " + revealer.getScoreboardName()
                                + " ha quebrado tu transformación y te ha forzado a volver a forma humana!")
                        .withStyle(ChatFormatting.GOLD));
                return true;
            }
            return false;
        }).orElse(false);
    }

    public static boolean isFullMoonNight(ServerLevel level) {
        long time = level.getDayTime() % 24000L;
        return time >= 13000L && time <= 23000L && level.getMoonPhase() == 0;
    }
}
