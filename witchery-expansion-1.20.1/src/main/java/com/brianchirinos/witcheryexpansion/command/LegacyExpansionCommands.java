package com.brianchirinos.witcheryexpansion.command;

import com.brianchirinos.witcheryexpansion.effect.ModEffects;
import com.brianchirinos.witcheryexpansion.integration.WitcheryCompat;
import com.brianchirinos.witcheryexpansion.symbology.SymbologyRegistry;
import com.brianchirinos.witcheryexpansion.symbology.SymbologySpell;
import com.brianchirinos.witcheryexpansion.world.DreamShrineStructure;
import com.brianchirinos.witcheryexpansion.world.LegacyWorldSavedData;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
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
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.Locale;

/**
 * Ported 1.7.10 chat commands:
 * - /spells (todos|combate|defensa|utilidad|oscuras|naturaleza|consultar <nombre>|guia)
 * - /hobgoblin (seguir|quedarse|liberar|estado)
 * - /imperio, /crucio, /dreamshrine
 */
public final class LegacyExpansionCommands {
    private LegacyExpansionCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("spells")
                .executes(ctx -> listSpells(ctx.getSource(), "todos"))
                .then(Commands.literal("todos").executes(ctx -> listSpells(ctx.getSource(), "todos")))
                .then(Commands.literal("combate").executes(ctx -> listSpells(ctx.getSource(), "combate")))
                .then(Commands.literal("defensa").executes(ctx -> listSpells(ctx.getSource(), "defensa")))
                .then(Commands.literal("utilidad").executes(ctx -> listSpells(ctx.getSource(), "utilidad")))
                .then(Commands.literal("oscuras").executes(ctx -> listSpells(ctx.getSource(), "oscuras")))
                .then(Commands.literal("naturaleza").executes(ctx -> listSpells(ctx.getSource(), "naturaleza")))
                .then(Commands.literal("guia").executes(ctx -> {
                    ctx.getSource().sendSuccess(() -> Component.literal(
                            "✦ Uso: /spells <todos|combate|defensa|utilidad|oscuras|naturaleza|consultar <nombre>>\n"
                                    + "Mantén clic derecho con la Rama Mística y mueve el ratón (↑ ↓ ← →) para trazar.")
                            .withStyle(ChatFormatting.AQUA), false);
                    return 1;
                }))
                .then(Commands.literal("consultar")
                        .then(Commands.argument("nombre", StringArgumentType.greedyString())
                                .executes(ctx -> consultSpell(ctx.getSource(), StringArgumentType.getString(ctx, "nombre"))))));

        dispatcher.register(Commands.literal("hobgoblin")
                .then(Commands.literal("seguir").executes(ctx -> setGoblinMode(ctx.getSource(), true, false)))
                .then(Commands.literal("quedarse").executes(ctx -> setGoblinMode(ctx.getSource(), false, true)))
                .then(Commands.literal("liberar").executes(ctx -> releaseGoblin(ctx.getSource())))
                .then(Commands.literal("estado").executes(ctx -> goblinStatus(ctx.getSource()))));

        dispatcher.register(Commands.literal("ritual")
                .then(Commands.literal("proyectar")
                        .executes(ctx -> projectCircleCmd(ctx.getSource(), "pequeno"))
                        .then(Commands.argument("tamano", StringArgumentType.word())
                                .executes(ctx -> projectCircleCmd(ctx.getSource(), StringArgumentType.getString(ctx, "tamano"))))));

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

    private static int listSpells(CommandSourceStack src, String filter) {
        List<SymbologySpell> list = SymbologyRegistry.all().stream().filter(s -> switch (filter) {
            case "combate" -> s.school() == SymbologySpell.School.DUELING;
            case "defensa" -> s.school() == SymbologySpell.School.CHARMS
                    && (s.id().contains("protego") || s.id().contains("shield") || s.id().contains("ward") || s.summary().toLowerCase(Locale.ROOT).contains("escudo"));
            case "utilidad" -> s.school() == SymbologySpell.School.CHARMS;
            case "oscuras" -> s.school() == SymbologySpell.School.DARK_ARTS;
            case "naturaleza" -> s.school() == SymbologySpell.School.TRANSFIGURATION;
            default -> true;
        }).toList();

        src.sendSuccess(() -> Component.literal("✦ Hechizos de Simbología [" + filter + "] (" + list.size() + "):")
                .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD), false);
        StringBuilder sb = new StringBuilder();
        int i = 0;
        for (SymbologySpell s : list) {
            if (i > 0) sb.append(", ");
            sb.append(s.displayName()).append(" [").append(s.prettyStrokes()).append("]");
            i++;
            if (i % 5 == 0) {
                String line = sb.toString();
                src.sendSuccess(() -> Component.literal(line).withStyle(ChatFormatting.GRAY), false);
                sb.setLength(0);
            }
        }
        if (!sb.isEmpty()) {
            String line = sb.toString();
            src.sendSuccess(() -> Component.literal(line).withStyle(ChatFormatting.GRAY), false);
        }
        return list.size();
    }

    private static int consultSpell(CommandSourceStack src, String query) {
        String q = query.trim().toLowerCase(Locale.ROOT);
        for (SymbologySpell s : SymbologyRegistry.all()) {
            if (s.displayName().toLowerCase(Locale.ROOT).contains(q) || s.id().toLowerCase(Locale.ROOT).contains(q)) {
                src.sendSuccess(() -> Component.literal("✦ " + s.displayName() + " [" + s.prettyStrokes() + "]")
                        .withStyle(s.school().format, ChatFormatting.BOLD), false);
                src.sendSuccess(() -> Component.literal("  Escuela: " + s.school().label
                                + " | Coste: " + (int) s.energyCost()
                                + " | CD: " + (s.cooldownTicks() / 20) + "s")
                        .withStyle(ChatFormatting.GRAY), false);
                src.sendSuccess(() -> Component.literal("  " + s.summary()).withStyle(ChatFormatting.WHITE), false);
                return 1;
            }
        }
        src.sendFailure(Component.literal("No se encontró ningún hechizo que coincida con '" + query + "'."));
        return 0;
    }

    private static int setGoblinMode(CommandSourceStack src, boolean follow, boolean sit) {
        try {
            ServerPlayer sp = src.getPlayerOrException();
            ServerLevel sl = sp.serverLevel();
            LegacyWorldSavedData data = LegacyWorldSavedData.get(sl);
            List<Mob> goblins = sl.getEntitiesOfClass(Mob.class,
                    new AABB(sp.blockPosition()).inflate(10.0), WitcheryCompat::isGoblinEntity);
            if (goblins.isEmpty()) {
                src.sendFailure(Component.literal("No hay ningún Hobgoblin en 10 bloques a la redonda."));
                return 0;
            }
            for (Mob g : goblins) {
                data.setGoblinState(new LegacyWorldSavedData.GoblinState(
                        g.getUUID(), sp.getUUID(), sp.getScoreboardName(), follow, sit));
                if (sit) g.getNavigation().stop();
            }
            String mode = follow ? "siguiéndote" : "quieto vigilando";
            src.sendSuccess(() -> Component.literal("✦ " + goblins.size() + " Hobgoblin(s) ahora están " + mode + ".")
                    .withStyle(ChatFormatting.GREEN), false);
            return goblins.size();
        } catch (Exception ex) {
            return 0;
        }
    }

    private static int releaseGoblin(CommandSourceStack src) {
        try {
            ServerPlayer sp = src.getPlayerOrException();
            ServerLevel sl = sp.serverLevel();
            LegacyWorldSavedData data = LegacyWorldSavedData.get(sl);
            int removed = 0;
            for (Mob g : sl.getEntitiesOfClass(Mob.class,
                    new AABB(sp.blockPosition()).inflate(10.0), WitcheryCompat::isGoblinEntity)) {
                data.removeGoblinState(g.getUUID());
                removed++;
            }
            int finalRemoved = removed;
            src.sendSuccess(() -> Component.literal("✦ Liberado(s) " + finalRemoved + " Hobgoblin(s).")
                    .withStyle(ChatFormatting.YELLOW), false);
            return removed;
        } catch (Exception ex) {
            return 0;
        }
    }

    private static int goblinStatus(CommandSourceStack src) {
        try {
            ServerPlayer sp = src.getPlayerOrException();
            LegacyWorldSavedData data = LegacyWorldSavedData.get(sp.serverLevel());
            long owned = data.allGoblinStates().stream()
                    .filter(gs -> gs.ownerUuid().equals(sp.getUUID())).count();
            src.sendSuccess(() -> Component.literal("✦ Tienes " + owned + " Hobgoblin(s) vinculados (/hobgoblin seguir|quedarse|liberar). "
                    + "Cosechan y replantan cultivos maduros automáticamente (Shift+Clic con palo/boline en cofre o tarro marca su almacén).")
                    .withStyle(ChatFormatting.AQUA), false);
            return (int) owned;
        } catch (Exception ex) {
            return 0;
        }
    }

    private static int projectCircleCmd(CommandSourceStack src, String size) {
        try {
            ServerPlayer sp = src.getPlayerOrException();
            ServerLevel sl = sp.serverLevel();
            String s = size.toLowerCase(Locale.ROOT);
            art.arcane.witchery.ritual.RitualCircle circle;
            String label;
            if (s.startsWith("med")) {
                circle = art.arcane.witchery.ritual.RitualCircle.MEDIUM_RITE;
                label = "11×11 (Mediano)";
            } else if (s.startsWith("gran") || s.startsWith("lar")) {
                circle = art.arcane.witchery.ritual.RitualCircle.LARGE_RITE;
                label = "15×15 (Grande)";
            } else {
                circle = art.arcane.witchery.ritual.RitualCircle.SMALL_RITE;
                label = "7×7 (Pequeño)";
            }
            int missing = com.brianchirinos.witcheryexpansion.ritual.RiteRegistry.projectCircleGuide(
                    sl, sp.blockPosition(), circle, "witchery:circleglyphritual");
            src.sendSuccess(() -> Component.translatable("message.witchery_expansion.circle_guide", label, missing)
                    .withStyle(ChatFormatting.AQUA), false);
            return 1;
        } catch (Exception ex) {
            return 0;
        }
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
