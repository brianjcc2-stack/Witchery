package com.brianchirinos.witcheryexpansion.command;

import com.brianchirinos.witcheryexpansion.effect.ModEffects;
import com.brianchirinos.witcheryexpansion.symbology.SymbologyRegistry;
import com.brianchirinos.witcheryexpansion.symbology.SymbologySpell;
import com.brianchirinos.witcheryexpansion.world.DreamShrineStructure;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

/**
 * Ported 1.7.10 chat commands: /spells, /imperio, /crucio, and /dreamshrine.
 */
public final class LegacyExpansionCommands {
    private LegacyExpansionCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("spells")
                .executes(ctx -> {
                    var list = SymbologyRegistry.all();
                    ctx.getSource().sendSuccess(() -> Component.literal("✦ Hechizos de Simbología (" + list.size() + "):")
                            .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD), false);
                    StringBuilder sb = new StringBuilder();
                    int i = 0;
                    for (SymbologySpell s : list) {
                        if (i > 0) sb.append(", ");
                        sb.append(s.displayName()).append(" [").append(s.prettyStrokes()).append("]");
                        i++;
                        if (i % 6 == 0) {
                            String line = sb.toString();
                            ctx.getSource().sendSuccess(() -> Component.literal(line).withStyle(ChatFormatting.GRAY), false);
                            sb.setLength(0);
                        }
                    }
                    if (!sb.isEmpty()) {
                        String line = sb.toString();
                        ctx.getSource().sendSuccess(() -> Component.literal(line).withStyle(ChatFormatting.GRAY), false);
                    }
                    return 1;
                }));

        dispatcher.register(Commands.literal("imperio")
                .requires(src -> src.hasPermission(2))
                .then(Commands.argument("target", EntityArgument.entity())
                        .executes(ctx -> {
                            Entity e = EntityArgument.getEntity(ctx, "target");
                            if (e instanceof LivingEntity living) {
                                living.addEffect(new MobEffectInstance(ModEffects.MARIONETTE.get(), 400, 0));
                                living.addEffect(new MobEffectInstance(ModEffects.PACIFIED.get(), 400, 0));
                                if (living.level() instanceof ServerLevel sl) {
                                    sl.sendParticles(ParticleTypes.WITCH, living.getX(), living.getY() + 1.0, living.getZ(), 18, 0.4, 0.6, 0.4, 0.04);
                                }
                                ctx.getSource().sendSuccess(() -> Component.literal("✦ Imperio aplicado a " + living.getScoreboardName() + ".")
                                        .withStyle(ChatFormatting.DARK_PURPLE), true);
                                return 1;
                            }
                            return 0;
                        })));

        dispatcher.register(Commands.literal("crucio")
                .requires(src -> src.hasPermission(2))
                .then(Commands.argument("target", EntityArgument.entity())
                        .executes(ctx -> applyCrucio(ctx.getSource(), EntityArgument.getEntity(ctx, "target"), 6))
                        .then(Commands.argument("seconds", IntegerArgumentType.integer(1, 30))
                                .executes(ctx -> applyCrucio(ctx.getSource(),
                                        EntityArgument.getEntity(ctx, "target"),
                                        IntegerArgumentType.getInteger(ctx, "seconds"))))));

        dispatcher.register(Commands.literal("dreamshrine")
                .requires(src -> src.hasPermission(2))
                .executes(ctx -> {
                    ServerPlayer sp = ctx.getSource().getPlayerOrException();
                    BlockPos target = sp.blockPosition().offset(4, 0, 0);
                    DreamShrineStructure.generate(sp.serverLevel(), target);
                    ctx.getSource().sendSuccess(() -> Component.literal("✦ Santuario de los Sueños generado en ("
                                    + target.getX() + ", " + target.getY() + ", " + target.getZ() + ").")
                            .withStyle(ChatFormatting.AQUA), true);
                    return 1;
                }));
    }

    private static int applyCrucio(CommandSourceStack src, Entity e, int seconds) {
        if (e instanceof LivingEntity living) {
            int ticks = seconds * 20;
            living.addEffect(new MobEffectInstance(ModEffects.FRAILTY.get(), ticks, 1));
            living.addEffect(new MobEffectInstance(MobEffects.WITHER, ticks, 0));
            living.addEffect(new MobEffectInstance(ModEffects.ROOTED.get(), Math.min(ticks, 100), 0));
            if (living.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.DAMAGE_INDICATOR, living.getX(), living.getY() + 1.0, living.getZ(), 14, 0.35, 0.5, 0.35, 0.05);
            }
            src.sendSuccess(() -> Component.literal("☠ Crucio (" + seconds + "s) aplicado a " + living.getScoreboardName() + ".")
                    .withStyle(ChatFormatting.DARK_RED), true);
            return 1;
        }
        return 0;
    }
}
