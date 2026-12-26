package com.brianchirinos.witcheryexpansion.command;

import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.effect.ModEffects;
import com.brianchirinos.witcheryexpansion.entity.RivalWitchEntity;
import com.brianchirinos.witcheryexpansion.horrocrux.HorrocruxSavedData;
import com.brianchirinos.witcheryexpansion.network.ModNetwork;
import com.brianchirinos.witcheryexpansion.path.ActiveMorph;
import com.brianchirinos.witcheryexpansion.path.MajorPath;
import com.brianchirinos.witcheryexpansion.path.MorphManager;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.animal.IronGolem;

import java.util.List;

/**
 * Senda del Brujo Blanco / Auror (/auror and /brujoblanco, Levels 1-10):
 * Axis 1 Order counterpart to Dark Witch (/tenebroso).
 */
public final class WhiteWitchCommand {
    private WhiteWitchCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(build("auror"));
        dispatcher.register(build("brujoblanco"));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> build(String root) {
        return Commands.literal(root)
                .then(Commands.literal("sense")
                        .executes(ctx -> senseDarkness(ctx.getSource().getPlayerOrException())))
                .then(Commands.literal("smoke")
                        .executes(ctx -> toggleWhiteSmoke(ctx.getSource().getPlayerOrException())))
                .then(Commands.literal("bind")
                        .executes(ctx -> bindTarget(ctx.getSource().getPlayerOrException())))
                .then(Commands.literal("sentinel")
                        .executes(ctx -> summonDawnSentinel(ctx.getSource().getPlayerOrException())))
                .then(Commands.literal("patronus")
                        .executes(ctx -> castPatronus(ctx.getSource().getPlayerOrException())))
                .then(Commands.literal("judgment")
                        .executes(ctx -> castJudgment(ctx.getSource().getPlayerOrException())))
                .then(Commands.literal("level")
                        .requires(s -> s.hasPermission(2))
                        .then(Commands.argument("lvl", IntegerArgumentType.integer(0, 10))
                                .executes(ctx -> {
                                    ServerPlayer sp = ctx.getSource().getPlayerOrException();
                                    int lvl = IntegerArgumentType.getInteger(ctx, "lvl");
                                    MagicDataProvider.get(sp).ifPresent(d -> {
                                        if (lvl == 0) d.setMajorPath(MajorPath.NONE);
                                        else {
                                            d.setMajorPath(MajorPath.WHITE_WITCH);
                                            d.setMajorPathLevel(lvl);
                                            d.setNotoriety(0);
                                            d.setAurorSmokeStyle(true);
                                        }
                                        ModNetwork.syncToClient(sp);
                                    });
                                    sp.sendSystemMessage(Component.literal("Nivel de Brujo Blanco / Auror = " + lvl)
                                            .withStyle(ChatFormatting.YELLOW));
                                    return 1;
                                })))
                .then(Commands.literal("guia")
                        .executes(ctx -> PathCommands.showPathGuide(
                                ctx.getSource().getPlayerOrException(), MajorPath.WHITE_WITCH, ChatFormatting.YELLOW)));
    }

    private static boolean requireWhiteWitch(ServerPlayer sp, int minLvl) {
        return MagicDataProvider.get(sp).map(d -> {
            if (d.getMajorPath() != MajorPath.WHITE_WITCH || d.getMajorPathLevel() < minLvl) {
                sp.sendSystemMessage(Component.literal("Requiere Senda del Brujo Blanco / Auror Nivel " + minLvl + "+.")
                        .withStyle(ChatFormatting.RED));
                return false;
            }
            if (d.getNotoriety() >= 35) {
                sp.sendSystemMessage(Component.literal("Tu magia blanca está manchada por Notoriedad Oscura ("
                                + d.getNotoriety() + "/100). Purifícate con el Rito de la Llama Blanca.")
                        .withStyle(ChatFormatting.RED));
                return false;
            }
            return true;
        }).orElse(false);
    }

    private static int toggleWhiteSmoke(ServerPlayer sp) {
        if (!requireWhiteWitch(sp, 3)) return 0;
        MagicDataProvider.get(sp).ifPresent(d -> {
            d.setAurorSmokeStyle(true);
            ActiveMorph next = d.getActiveMorph() == ActiveMorph.SPIRIT_SMOKE_AUROR
                    ? ActiveMorph.HUMAN : ActiveMorph.SPIRIT_SMOKE_AUROR;
            MorphManager.setMorph(sp, next);
        });
        PathCommands.awardGenericPathXp(sp, MajorPath.WHITE_WITCH, 6f);
        return 1;
    }

    private static int senseDarkness(ServerPlayer sp) {
        if (!requireWhiteWitch(sp, 1)) return 0;
        ServerLevel sl = sp.serverLevel();
        int lvl = MagicDataProvider.get(sp).map(d -> d.getMajorPathLevel()).orElse(1);

        int detected = 0;
        for (ServerPlayer other : sl.getPlayers(p -> p != sp && p.distanceToSqr(sp) <= 64.0 * 64.0)) {
            // Dark Witch Level 2+ Shadow Occlumency shields them against lower-level Aurors!
            boolean shielded = MagicDataProvider.get(other).map(od ->
                    od.getMajorPath() == MajorPath.DARK_WITCH && od.getMajorPathLevel() >= 2 && od.getMajorPathLevel() > lvl
            ).orElse(false);
            if (shielded) continue;

            boolean dark = MagicDataProvider.get(other).map(d ->
                    d.getNotoriety() >= 25 || d.getMajorPath() == MajorPath.DARK_WITCH
                            || d.getMajorPath().isCursedBeast()
                            || d.hasHorrocrux() || d.getActiveMorph() != ActiveMorph.HUMAN).orElse(false);
            if (dark) {
                other.addEffect(new MobEffectInstance(MobEffects.GLOWING, 240, 0));
                int not = MagicDataProvider.get(other).map(d -> d.getNotoriety()).orElse(0);
                sp.sendSystemMessage(Component.literal("☀ [Revelio] Percibes rastro en " + other.getScoreboardName()
                                + " (Notoriedad: " + not + "/100)")
                        .withStyle(ChatFormatting.GOLD));
                detected++;
            }
        }
        for (RivalWitchEntity rw : sl.getEntitiesOfClass(RivalWitchEntity.class, sp.getBoundingBox().inflate(64.0))) {
            rw.addEffect(new MobEffectInstance(MobEffects.GLOWING, 300, 0));
            detected++;
        }

        if (lvl >= 8) {
            String dim = sl.dimension().location().toString();
            for (var h : HorrocruxSavedData.get(sp.server).getAll()) {
                if (dim.equals(h.dimensionId) && h.pos.distSqr(sp.blockPosition()) <= 96.0 * 96.0) {
                    int dist = (int) Math.sqrt(h.pos.distSqr(sp.blockPosition()));
                    sp.sendSystemMessage(Component.literal("⚔ [Rastro de Filacteria] Percibes un Horrocrux oculto de "
                                    + h.ownerName + " a ~" + dist + " bloques!")
                            .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
                    // Notify high-level Dark Witch owner (Level 8+ Horcrux Ward!)
                    ServerPlayer owner = sp.server.getPlayerList().getPlayer(java.util.UUID.fromString(h.ownerUUID));
                    if (owner != null) {
                        MagicDataProvider.get(owner).ifPresent(od -> {
                            if (od.getMajorPath() == MajorPath.DARK_WITCH && od.getMajorPathLevel() >= 8) {
                                owner.sendSystemMessage(Component.literal("☠ ¡Sientes un escalofrío en tu Horrocrux! Un Auror está rastreando tu filacteria.")
                                        .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD));
                            }
                        });
                    }
                    detected++;
                }
            }
        }

        if (detected == 0) {
            sp.displayClientMessage(Component.literal("☀ La luz blanca no detecta corrupción cercana.").withStyle(ChatFormatting.YELLOW), true);
        }
        sl.playSound(null, sp.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0f, 1.3f);
        PathCommands.awardGenericPathXp(sp, MajorPath.WHITE_WITCH, 8f);
        return 1;
    }

    private static int bindTarget(ServerPlayer sp) {
        if (!requireWhiteWitch(sp, 4)) return 0;
        LivingEntity target = PathCommands.findLookedTarget(sp, 18.0);
        if (target == null) {
            sp.displayClientMessage(Component.literal("Mira a un objetivo dentro de 18 bloques.").withStyle(ChatFormatting.RED), true);
            return 0;
        }
        if (target instanceof ServerPlayer tp) {
            MorphManager.forceRevealHuman(tp, sp);
        }
        target.addEffect(new MobEffectInstance(ModEffects.ETHEREAL_CHAINS.get(), 160, 1));
        target.addEffect(new MobEffectInstance(ModEffects.SILENCE.get(), 160, 0));
        sp.serverLevel().sendParticles(ParticleTypes.END_ROD, target.getX(), target.getY() + 1.0, target.getZ(), 28, 0.4, 0.8, 0.4, 0.06);
        sp.displayClientMessage(Component.literal("⛓ Cadenas de Luz Blanca sellan a " + target.getDisplayName().getString())
                .withStyle(ChatFormatting.YELLOW), true);
        PathCommands.awardGenericPathXp(sp, MajorPath.WHITE_WITCH, 12f);
        return 1;
    }

    private static int summonDawnSentinel(ServerPlayer sp) {
        if (!requireWhiteWitch(sp, 5)) return 0;
        ServerLevel sl = sp.serverLevel();
        IronGolem guardian = EntityType.IRON_GOLEM.create(sl);
        if (guardian != null) {
            guardian.moveTo(sp.getX() + 1.5, sp.getY(), sp.getZ(), sp.getYRot(), 0f);
            guardian.setPlayerCreated(true);
            guardian.setCustomName(Component.literal("Custodio de la Llama Blanca").withStyle(ChatFormatting.YELLOW));
            guardian.addEffect(new MobEffectInstance(MobEffects.GLOWING, 1200, 0));
            guardian.getPersistentData().putLong("WITCAnimagusPackExpire", sl.getGameTime() + 1200L);
            guardian.getPersistentData().putUUID("WITCAnimagusPackOwner", sp.getUUID());
            sl.addFreshEntity(guardian);
        }
        sp.sendSystemMessage(Component.literal("☀ ¡Un Custodio de la Llama Blanca desciende para proteger el santuario!")
                .withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD));
        PathCommands.awardGenericPathXp(sp, MajorPath.WHITE_WITCH, 14f);
        return 1;
    }

    private static int castPatronus(ServerPlayer sp) {
        if (!requireWhiteWitch(sp, 6)) return 0;
        ServerLevel sl = sp.serverLevel();
        List<ServerPlayer> allies = sl.getEntitiesOfClass(ServerPlayer.class, sp.getBoundingBox().inflate(10.0));
        for (ServerPlayer ally : allies) {
            ally.removeEffect(ModEffects.SILENCE.get());
            ally.removeEffect(ModEffects.FRAILTY.get());
            ally.removeEffect(ModEffects.VOODOO_LINK.get());
            ally.removeEffect(MobEffects.WITHER);
            ally.removeEffect(MobEffects.POISON);
            ally.removeEffect(MobEffects.DARKNESS);
            ally.setTicksFrozen(0);
            ally.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 1200, 2));
            ally.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 400, 1));
        }
        for (LivingEntity foe : sl.getEntitiesOfClass(LivingEntity.class, sp.getBoundingBox().inflate(10.0), e -> e != sp)) {
            if (foe.getMobType() == MobType.UNDEAD || foe instanceof RivalWitchEntity) {
                foe.hurt(sl.damageSources().indirectMagic(sp, sp), 10.0f);
                foe.knockback(1.5, sp.getX() - foe.getX(), sp.getZ() - foe.getZ());
            }
        }
        sl.sendParticles(ParticleTypes.END_ROD, sp.getX(), sp.getY() + 1.0, sp.getZ(), 70, 2.0, 1.2, 2.0, 0.15);
        sl.playSound(null, sp.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0f, 1.4f);
        sp.displayClientMessage(Component.literal("☀ ¡Égida Blanca del Patronus desplegada!").withStyle(ChatFormatting.AQUA), true);
        PathCommands.awardGenericPathXp(sp, MajorPath.WHITE_WITCH, 15f);
        return 1;
    }

    private static int castJudgment(ServerPlayer sp) {
        if (!requireWhiteWitch(sp, 10)) return 0;
        LivingEntity target = PathCommands.findLookedTarget(sp, 24.0);
        if (target == null) {
            sp.displayClientMessage(Component.literal("Mira a un enemigo oscuro dentro de 24 bloques.").withStyle(ChatFormatting.RED), true);
            return 0;
        }
        float dmg = 10.0f;
        if (target instanceof ServerPlayer tp) {
            MorphManager.forceRevealHuman(tp, sp);
            int not = MagicDataProvider.get(tp).map(d -> d.getNotoriety()).orElse(0);
            boolean cursed = MagicDataProvider.get(tp).map(d ->
                    d.getMajorPath() == MajorPath.DARK_WITCH || d.getMajorPath().isCursedBeast() || d.hasHorrocrux()).orElse(false);
            dmg += not * 0.22f + (cursed ? 6.0f : 0f);
        } else if (target instanceof RivalWitchEntity || target.getMobType() == MobType.UNDEAD) {
            dmg += 14.0f;
        }
        target.hurt(sp.level().damageSources().indirectMagic(sp, sp), dmg);
        target.addEffect(new MobEffectInstance(ModEffects.SILENCE.get(), 200, 1));
        sp.serverLevel().sendParticles(ParticleTypes.FLASH, target.getX(), target.getY() + 1.0, target.getZ(), 2, 0, 0, 0, 0);
        sp.serverLevel().sendParticles(ParticleTypes.END_ROD, target.getX(), target.getY() + 1.0, target.getZ(), 45, 0.5, 1.2, 0.5, 0.12);
        sp.serverLevel().playSound(null, target.blockPosition(), SoundEvents.TRIDENT_THUNDER, SoundSource.PLAYERS, 1.2f, 1.3f);
        sp.sendSystemMessage(Component.literal("⚡ ¡JUICIO DEL ALBA ejecutado sobre "
                        + target.getDisplayName().getString() + " (" + String.format("%.1f", dmg) + " daño sagrado)!")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        PathCommands.awardGenericPathXp(sp, MajorPath.WHITE_WITCH, 20f);
        return 1;
    }
}
