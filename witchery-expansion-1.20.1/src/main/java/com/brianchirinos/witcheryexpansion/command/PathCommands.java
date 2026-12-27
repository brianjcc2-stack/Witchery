package com.brianchirinos.witcheryexpansion.command;

import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.effect.ModEffects;
import com.brianchirinos.witcheryexpansion.network.ModNetwork;
import com.brianchirinos.witcheryexpansion.path.ActiveMorph;
import com.brianchirinos.witcheryexpansion.path.AnimagusForm;
import com.brianchirinos.witcheryexpansion.path.AnimagusSubsystem;
import com.brianchirinos.witcheryexpansion.path.MajorPath;
import com.brianchirinos.witcheryexpansion.path.MorphManager;
import com.brianchirinos.witcheryexpansion.path.SpiritSubsystem;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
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
import net.minecraft.world.entity.ambient.Bat;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;

/**
 * Commands for Animagus (Axis 3 Nature), Spirit Walker (Axis 3 Ethereal Veil),
 * Vampire (Axis 2 Night), and Werewolf (Axis 2 Lunar).
 */
public final class PathCommands {
    private PathCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        registerAnimagus(dispatcher, "animago");
        registerAnimagus(dispatcher, "animagus");

        registerSpirit(dispatcher, "spirit");
        registerSpirit(dispatcher, "espiritu");

        registerVampire(dispatcher, "vampire");
        registerVampire(dispatcher, "vampiro");

        registerWerewolf(dispatcher, "werewolf");
        registerWerewolf(dispatcher, "licantropo");
    }

    private static void registerAnimagus(CommandDispatcher<CommandSourceStack> dispatcher, String root) {
        dispatcher.register(Commands.literal(root)
                .executes(ctx -> {
                    MorphManager.toggleQuickMorph(ctx.getSource().getPlayerOrException());
                    return 1;
                })
                .then(Commands.literal("human")
                        .executes(ctx -> {
                            MorphManager.setMorph(ctx.getSource().getPlayerOrException(), ActiveMorph.HUMAN);
                            return 1;
                        }))
                .then(Commands.literal("talk")
                        .executes(ctx -> AnimagusSubsystem.beastTongue(ctx.getSource().getPlayerOrException())))
                .then(Commands.literal("ability")
                        .executes(ctx -> AnimagusSubsystem.triggerSpeciesInstinct(ctx.getSource().getPlayerOrException())))
                .then(Commands.literal("pack")
                        .executes(ctx -> AnimagusSubsystem.summonSpeciesPack(ctx.getSource().getPlayerOrException(), false)))
                .then(Commands.literal("hunt")
                        .executes(ctx -> AnimagusSubsystem.commandPackHunt(ctx.getSource().getPlayerOrException())))
                .then(Commands.literal("totem")
                        .executes(ctx -> AnimagusSubsystem.totemicPulse(ctx.getSource().getPlayerOrException())))
                .then(Commands.literal("stampede")
                        .executes(ctx -> AnimagusSubsystem.summonSpeciesPack(ctx.getSource().getPlayerOrException(), true)))
                .then(Commands.literal("form")
                        .then(Commands.argument("animal", StringArgumentType.word())
                                .executes(ctx -> setAnimagusForm(ctx.getSource().getPlayerOrException(),
                                        StringArgumentType.getString(ctx, "animal")))))
                .then(Commands.literal("level")
                        .requires(s -> s.hasPermission(2))
                        .then(Commands.argument("lvl", IntegerArgumentType.integer(0, 10))
                                .executes(ctx -> {
                                    ServerPlayer sp = ctx.getSource().getPlayerOrException();
                                    int lvl = IntegerArgumentType.getInteger(ctx, "lvl");
                                    MagicDataProvider.get(sp).ifPresent(d -> {
                                        if (lvl == 0) d.setMajorPath(MajorPath.NONE);
                                        else {
                                            d.setMajorPath(MajorPath.ANIMAGUS);
                                            d.setMajorPathLevel(lvl);
                                        }
                                        AnimagusSubsystem.applyAnimalHealthBalance(sp, d);
                                        ModNetwork.syncToClient(sp);
                                    });
                                    sp.sendSystemMessage(Component.literal("Nivel de Animago = " + lvl).withStyle(ChatFormatting.GREEN));
                                    return 1;
                                })))
                .then(Commands.literal("guia")
                        .executes(ctx -> showPathGuide(ctx.getSource().getPlayerOrException(), MajorPath.ANIMAGUS, ChatFormatting.GREEN))));
    }

    /**
     * Distributed from old Supreme Witch: Animagus Level 9+ (Chimeric Adaptation) unlocks free species switching!
     */
    private static int setAnimagusForm(ServerPlayer player, String animal) {
        boolean canShift = MagicDataProvider.get(player)
                .map(d -> d.getMajorPath() == MajorPath.ANIMAGUS && d.getMajorPathLevel() >= 9)
                .orElse(false);
        if (!canShift && !player.hasPermissions(2)) {
            player.sendSystemMessage(Component.literal("Requiere Animago Nivel 9 (Mutación Quimérica) para remodelar libremente tu espíritu animal.")
                    .withStyle(ChatFormatting.RED));
            return 0;
        }
        AnimagusForm form = AnimagusForm.byId(animal);
        MagicDataProvider.get(player).ifPresent(d -> {
            d.setMajorPath(MajorPath.ANIMAGUS);
            if (d.getMajorPathLevel() < 1) d.setMajorPathLevel(1);
            d.setAnimagusForm(form);
            if (d.getActiveMorph().isAnimagus()) {
                MorphManager.setMorph(player, ActiveMorph.fromAnimagus(form));
            }
            ModNetwork.syncToClient(player);
        });
        player.sendSystemMessage(Component.literal("✦ Forma de Animago sintonizada a: ")
                .withStyle(ChatFormatting.GREEN)
                .append(Component.translatable(form.getTranslationKey()).withStyle(ChatFormatting.GOLD)));
        return 1;
    }

    private static void registerSpirit(CommandDispatcher<CommandSourceStack> dispatcher, String root) {
        dispatcher.register(Commands.literal(root)
                .then(Commands.literal("sight")
                        .executes(ctx -> SpiritSubsystem.castVeilSight(ctx.getSource().getPlayerOrException()) ? 1 : 0))
                .then(Commands.literal("smoke")
                        .executes(ctx -> toggleSmoke(ctx.getSource().getPlayerOrException(), null))
                        .then(Commands.literal("auror")
                                .executes(ctx -> toggleSmoke(ctx.getSource().getPlayerOrException(), true)))
                        .then(Commands.literal("dementor")
                                .executes(ctx -> toggleSmoke(ctx.getSource().getPlayerOrException(), false))))
                .then(Commands.literal("style")
                        .then(Commands.argument("id", IntegerArgumentType.integer(0, 3))
                                .executes(ctx -> {
                                    ServerPlayer sp = ctx.getSource().getPlayerOrException();
                                    int id = IntegerArgumentType.getInteger(ctx, "id");
                                    sp.getPersistentData().putInt("WITCSpiritStyle", id);
                                    String label = switch (id) {
                                        case 1 -> "Ánima Cian";
                                        case 2 -> "Fuego Fatuo Dorado";
                                        case 3 -> "Espectro Carmesí";
                                        default -> "Clásico";
                                    };
                                    sp.sendSystemMessage(Component.literal("✦ Estilo de Espíritu / Nube: " + label)
                                            .withStyle(ChatFormatting.AQUA));
                                    return 1;
                                })))
                .then(Commands.literal("human")
                        .executes(ctx -> {
                            MorphManager.setMorph(ctx.getSource().getPlayerOrException(), ActiveMorph.HUMAN);
                            return 1;
                        }))
                .then(Commands.literal("wisps")
                        .executes(ctx -> SpiritSubsystem.summonChoirOfWisps(ctx.getSource().getPlayerOrException()) ? 1 : 0))
                .then(Commands.literal("summon")
                        .executes(ctx -> SpiritSubsystem.summonGuardianSpirits(ctx.getSource().getPlayerOrException()) ? 1 : 0))
                .then(Commands.literal("stealth")
                        .executes(ctx -> {
                            ServerPlayer sp = ctx.getSource().getPlayerOrException();
                            return MagicDataProvider.get(sp).map(d -> {
                                if (d.getEffectiveSpiritLevel() < 6) {
                                    sp.sendSystemMessage(Component.literal("Requiere Senda Espiritual Nivel 6.").withStyle(ChatFormatting.RED));
                                    return 0;
                                }
                                sp.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 600, 0));
                                sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 300, 1));
                                sp.displayClientMessage(Component.literal("👻 Velo Inmaterial activo.").withStyle(ChatFormatting.AQUA), true);
                                SpiritSubsystem.awardSpiritXp(sp, 10f);
                                return 1;
                            }).orElse(0);
                        }))
                .then(Commands.literal("siphon")
                        .executes(ctx -> SpiritSubsystem.siphonEctoplasm(ctx.getSource().getPlayerOrException()) ? 1 : 0))
                .then(Commands.literal("vault")
                        .executes(ctx -> {
                            ServerPlayer sp = ctx.getSource().getPlayerOrException();
                            return MagicDataProvider.get(sp).map(d -> {
                                if (d.getEffectiveSpiritLevel() < 8 && !sp.hasPermissions(2)) {
                                    sp.sendSystemMessage(Component.literal("Requiere Senda Espiritual Nivel 8 (o usar un Relicario del Vacío).").withStyle(ChatFormatting.RED));
                                    return 0;
                                }
                                SpiritSubsystem.openDedicatedVoidVault(sp);
                                return 1;
                            }).orElse(0);
                        }))
                .then(Commands.literal("phase")
                        .executes(ctx -> SpiritSubsystem.phaseStepThroughWall(ctx.getSource().getPlayerOrException()) ? 1 : 0))
                .then(Commands.literal("possess")
                        .executes(ctx -> SpiritSubsystem.possessLookedTarget(ctx.getSource().getPlayerOrException()) ? 1 : 0))
                .then(Commands.literal("level")
                        .requires(s -> s.hasPermission(2))
                        .then(Commands.argument("lvl", IntegerArgumentType.integer(0, 10))
                                .executes(ctx -> {
                                    ServerPlayer sp = ctx.getSource().getPlayerOrException();
                                    int lvl = IntegerArgumentType.getInteger(ctx, "lvl");
                                    MagicDataProvider.get(sp).ifPresent(d -> {
                                        if (lvl == 0) {
                                            if (d.getMajorPath() == MajorPath.SPIRIT_WALKER) d.setMajorPath(MajorPath.NONE);
                                            d.setSpiritLevel(0);
                                        } else {
                                            d.setMajorPath(MajorPath.SPIRIT_WALKER);
                                            d.setMajorPathLevel(lvl);
                                        }
                                        ModNetwork.syncToClient(sp);
                                    });
                                    sp.sendSystemMessage(Component.literal("Nivel de Senda Espiritual = " + lvl).withStyle(ChatFormatting.AQUA));
                                    return 1;
                                })))
                .then(Commands.literal("guia")
                        .executes(ctx -> showPathGuide(ctx.getSource().getPlayerOrException(), MajorPath.SPIRIT_WALKER, ChatFormatting.AQUA))));
    }

    private static int toggleSmoke(ServerPlayer sp, Boolean aurorOverride) {
        return MagicDataProvider.get(sp).map(d -> {
            if (d.getEffectiveSpiritLevel() < 3) {
                sp.sendSystemMessage(Component.literal("Necesitas Nivel Espiritual 3+ para el Vuelo de Humo.").withStyle(ChatFormatting.RED));
                return 0;
            }
            if (aurorOverride != null) {
                d.setAurorSmokeStyle(aurorOverride);
            }
            boolean auror = d.isAurorSmokeStyle();
            MorphManager.setMorph(sp, auror ? ActiveMorph.SPIRIT_SMOKE_AUROR : ActiveMorph.SPIRIT_SMOKE_DEMENTOR);
            sp.sendSystemMessage(Component.literal("☁ Vuelo de Humo [" + (auror ? "Luminoso" : "Sombrío") + "] activado.")
                    .withStyle(ChatFormatting.AQUA));
            SpiritSubsystem.awardSpiritXp(sp, 6f);
            return 1;
        }).orElse(0);
    }

    private static void registerVampire(CommandDispatcher<CommandSourceStack> dispatcher, String root) {
        dispatcher.register(Commands.literal(root)
                .then(Commands.literal("feed")
                        .executes(ctx -> vampireFeed(ctx.getSource().getPlayerOrException())))
                .then(Commands.literal("vision")
                        .executes(ctx -> {
                            ServerPlayer sp = ctx.getSource().getPlayerOrException();
                            if (!requirePath(sp, MajorPath.VAMPIRE, 1)) return 0;
                            sp.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 2400, 0));
                            return 1;
                        }))
                .then(Commands.literal("mesmerize")
                        .executes(ctx -> {
                            ServerPlayer sp = ctx.getSource().getPlayerOrException();
                            if (!requirePath(sp, MajorPath.VAMPIRE, 2)) return 0;
                            LivingEntity target = findLookedTarget(sp, 10.0);
                            if (target == null) return 0;
                            target.addEffect(new MobEffectInstance(ModEffects.PACIFIED.get(), 240, 0));
                            target.addEffect(new MobEffectInstance(ModEffects.ROOTED.get(), 160, 0));
                            sp.displayClientMessage(Component.literal("🩸 Hipnosis Vampírica sobre " + target.getDisplayName().getString())
                                    .withStyle(ChatFormatting.RED), true);
                            awardGenericPathXp(sp, MajorPath.VAMPIRE, 10f);
                            return 1;
                        }))
                .then(Commands.literal("speed")
                        .executes(ctx -> {
                            ServerPlayer sp = ctx.getSource().getPlayerOrException();
                            if (!requirePath(sp, MajorPath.VAMPIRE, 4)) return 0;
                            sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600, 2));
                            sp.addEffect(new MobEffectInstance(MobEffects.JUMP, 600, 1));
                            awardGenericPathXp(sp, MajorPath.VAMPIRE, 8f);
                            return 1;
                        }))
                .then(Commands.literal("mist")
                        .executes(ctx -> {
                            ServerPlayer sp = ctx.getSource().getPlayerOrException();
                            if (!requirePath(sp, MajorPath.VAMPIRE, 5)) return 0;
                            MorphManager.setMorph(sp, ActiveMorph.VAMPIRE_MIST);
                            return 1;
                        }))
                .then(Commands.literal("bat")
                        .executes(ctx -> {
                            ServerPlayer sp = ctx.getSource().getPlayerOrException();
                            if (!requirePath(sp, MajorPath.VAMPIRE, 7)) return 0;
                            MorphManager.setMorph(sp, ActiveMorph.VAMPIRE_BAT);
                            return 1;
                        }))
                .then(Commands.literal("storm")
                        .executes(ctx -> vampireStorm(ctx.getSource().getPlayerOrException())))
                .then(Commands.literal("ultimate")
                        .executes(ctx -> vampireStorm(ctx.getSource().getPlayerOrException())))
                .then(Commands.literal("level")
                        .requires(s -> s.hasPermission(2))
                        .then(Commands.argument("lvl", IntegerArgumentType.integer(0, 10))
                                .executes(ctx -> {
                                    ServerPlayer sp = ctx.getSource().getPlayerOrException();
                                    int lvl = IntegerArgumentType.getInteger(ctx, "lvl");
                                    MagicDataProvider.get(sp).ifPresent(d -> {
                                        if (lvl == 0) d.setMajorPath(MajorPath.NONE);
                                        else {
                                            d.setMajorPath(MajorPath.VAMPIRE);
                                            d.setMajorPathLevel(lvl);
                                        }
                                        ModNetwork.syncToClient(sp);
                                    });
                                    sp.sendSystemMessage(Component.literal("Nivel de Vampiro = " + lvl).withStyle(ChatFormatting.RED));
                                    return 1;
                                })))
                .then(Commands.literal("guia")
                        .executes(ctx -> showPathGuide(ctx.getSource().getPlayerOrException(), MajorPath.VAMPIRE, ChatFormatting.RED))));
    }

    private static int vampireStorm(ServerPlayer sp) {
        if (!requirePath(sp, MajorPath.VAMPIRE, 10)) return 0;
        ServerLevel sl = sp.serverLevel();
        sl.setWeatherParameters(0, 6000, true, true);
        for (int i = 0; i < 6; i++) {
            Bat bat = EntityType.BAT.create(sl);
            if (bat != null) {
                bat.moveTo(sp.getX(), sp.getY() + 1.2, sp.getZ(), 0f, 0f);
                sl.addFreshEntity(bat);
            }
        }
        sp.sendSystemMessage(Component.literal("🦇 ¡TORMENTA DE SANGRE Y ENJAMBRE NOCTURNO DESATADOS!")
                .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
        return 1;
    }

    private static int vampireFeed(ServerPlayer sp) {
        if (!requirePath(sp, MajorPath.VAMPIRE, 1)) return 0;
        LivingEntity victim = findLookedTarget(sp, 4.0);
        if (victim == null) {
            sp.displayClientMessage(Component.literal("Acércate a una presa viva para beber su sangre.").withStyle(ChatFormatting.RED), true);
            return 0;
        }
        int gain = (victim instanceof Villager || victim instanceof ServerPlayer) ? 80 : 35;
        victim.hurt(sp.level().damageSources().magic(), 3.0f);
        sp.heal(3.0f);
        MagicDataProvider.get(sp).ifPresent(d -> {
            d.setBloodPool(d.getBloodPool() + gain);
            d.addNotoriety(4);
            sp.displayClientMessage(Component.literal("🩸 Sangre: " + d.getBloodPool() + "/500").withStyle(ChatFormatting.DARK_RED), true);
        });
        awardGenericPathXp(sp, MajorPath.VAMPIRE, (victim instanceof Villager || victim instanceof ServerPlayer) ? 18f : 10f);
        return 1;
    }

    private static void registerWerewolf(CommandDispatcher<CommandSourceStack> dispatcher, String root) {
        dispatcher.register(Commands.literal(root)
                .then(Commands.literal("wolf")
                        .executes(ctx -> {
                            ServerPlayer sp = ctx.getSource().getPlayerOrException();
                            if (!requirePath(sp, MajorPath.WEREWOLF, 2)) return 0;
                            MorphManager.setMorph(sp, ActiveMorph.WEREWOLF_WOLF);
                            return 1;
                        }))
                .then(Commands.literal("beast")
                        .executes(ctx -> {
                            ServerPlayer sp = ctx.getSource().getPlayerOrException();
                            if (!requirePath(sp, MajorPath.WEREWOLF, 5)) return 0;
                            MorphManager.setMorph(sp, ActiveMorph.WEREWOLF_BEAST);
                            return 1;
                        }))
                .then(Commands.literal("human")
                        .executes(ctx -> {
                            MorphManager.toggleQuickMorph(ctx.getSource().getPlayerOrException());
                            return 1;
                        }))
                .then(Commands.literal("leap")
                        .executes(ctx -> {
                            ServerPlayer sp = ctx.getSource().getPlayerOrException();
                            if (!requirePath(sp, MajorPath.WEREWOLF, 2)) return 0;
                            Vec3 v = sp.getLookAngle().scale(1.7);
                            sp.setDeltaMovement(v.x, 0.62, v.z);
                            sp.hurtMarked = true;
                            sp.resetFallDistance();
                            awardGenericPathXp(sp, MajorPath.WEREWOLF, 6f);
                            return 1;
                        }))
                .then(Commands.literal("scent")
                        .executes(ctx -> {
                            ServerPlayer sp = ctx.getSource().getPlayerOrException();
                            if (!requirePath(sp, MajorPath.WEREWOLF, 3)) return 0;
                            List<LivingEntity> list = sp.level().getEntitiesOfClass(LivingEntity.class, sp.getBoundingBox().inflate(32.0), e -> e != sp);
                            for (LivingEntity e : list) e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 240, 0));
                            sp.displayClientMessage(Component.literal("🐺 Olfato Licántropo: " + list.size() + " presas rastreadas.")
                                    .withStyle(ChatFormatting.GOLD), true);
                            awardGenericPathXp(sp, MajorPath.WEREWOLF, 8f);
                            return 1;
                        }))
                .then(Commands.literal("howl")
                        .executes(ctx -> {
                            ServerPlayer sp = ctx.getSource().getPlayerOrException();
                            if (!requirePath(sp, MajorPath.WEREWOLF, 5)) return 0;
                            sp.serverLevel().playSound(null, sp.blockPosition(), SoundEvents.WOLF_HOWL, SoundSource.PLAYERS, 1.5f, 0.8f);
                            for (LivingEntity foe : sp.level().getEntitiesOfClass(LivingEntity.class, sp.getBoundingBox().inflate(12.0),
                                    e -> e != sp && !AnimagusSubsystem.isAlliedPack(e, sp))) {
                                foe.addEffect(new MobEffectInstance(ModEffects.FRAILTY.get(), 240, 0));
                                foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 160, 1));
                            }
                            sp.addEffect(new MobEffectInstance(ModEffects.BERSERK.get(), 300, 0));
                            awardGenericPathXp(sp, MajorPath.WEREWOLF, 12f);
                            return 1;
                        }))
                .then(Commands.literal("pack")
                        .executes(ctx -> {
                            ServerPlayer sp = ctx.getSource().getPlayerOrException();
                            if (!requirePath(sp, MajorPath.WEREWOLF, 7)) return 0;
                            ServerLevel sl = sp.serverLevel();
                            int count = MagicDataProvider.get(sp).map(d -> d.getMajorPathLevel() >= 10 ? 5 : 3).orElse(3);
                            for (int i = 0; i < count; i++) {
                                Wolf w = EntityType.WOLF.create(sl);
                                if (w != null) {
                                    w.moveTo(sp.getX() + (i - 1) * 1.3, sp.getY(), sp.getZ() + 1.1, sp.getYRot(), 0f);
                                    w.tame(sp);
                                    w.setCustomName(Component.literal("Sabueso Lunar").withStyle(ChatFormatting.GOLD));
                                    w.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 1200, 1));
                                    w.getPersistentData().putUUID(AnimagusSubsystem.TAG_PACK_OWNER, sp.getUUID());
                                    w.getPersistentData().putLong(AnimagusSubsystem.TAG_PACK_EXPIRE, sl.getGameTime() + 1200L);
                                    sl.addFreshEntity(w);
                                }
                            }
                            sp.sendSystemMessage(Component.literal("🐺 ¡" + count + " Sabuesos Lunares acuden a tu aullido!")
                                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                            awardGenericPathXp(sp, MajorPath.WEREWOLF, 15f);
                            return 1;
                        }))
                .then(Commands.literal("level")
                        .requires(s -> s.hasPermission(2))
                        .then(Commands.argument("lvl", IntegerArgumentType.integer(0, 10))
                                .executes(ctx -> {
                                    ServerPlayer sp = ctx.getSource().getPlayerOrException();
                                    int lvl = IntegerArgumentType.getInteger(ctx, "lvl");
                                    MagicDataProvider.get(sp).ifPresent(d -> {
                                        if (lvl == 0) d.setMajorPath(MajorPath.NONE);
                                        else {
                                            d.setMajorPath(MajorPath.WEREWOLF);
                                            d.setMajorPathLevel(lvl);
                                        }
                                        ModNetwork.syncToClient(sp);
                                    });
                                    sp.sendSystemMessage(Component.literal("Nivel de Licántropo = " + lvl).withStyle(ChatFormatting.GOLD));
                                    return 1;
                                })))
                .then(Commands.literal("guia")
                        .executes(ctx -> showPathGuide(ctx.getSource().getPlayerOrException(), MajorPath.WEREWOLF, ChatFormatting.GOLD))));
    }

    public static void awardGenericPathXp(ServerPlayer player, MajorPath expected, float amount) {
        MagicDataProvider.get(player).ifPresent(d -> {
            if (d.getMajorPath() != expected) return;
            if (d.addPathXp(amount)) {
                int lvl = d.getMajorPathLevel();
                player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP,
                        SoundSource.PLAYERS, 1.0f, 0.95f);
                player.sendSystemMessage(Component.literal("★ ¡Has ascendido al Nivel " + lvl + "/10 en ")
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                        .append(Component.translatable(expected.getTranslationKey()))
                        .append(Component.literal("! "))
                        .append(Component.translatable(expected.getLevelFeatureKey(lvl))
                                .withStyle(ChatFormatting.YELLOW)));
            }
            ModNetwork.syncToClient(player);
        });
    }

    public static int showPathGuide(ServerPlayer sp, MajorPath path, ChatFormatting color) {
        sp.sendSystemMessage(Component.literal("═══ ")
                .withStyle(color, ChatFormatting.BOLD)
                .append(Component.translatable(path.getTranslationKey()))
                .append(Component.literal(" (Niveles 1-10) ═══")));
        sp.sendSystemMessage(Component.translatable(path.getInitiationKey()).withStyle(ChatFormatting.AQUA));
        for (int i = 1; i <= 10; i++) {
            sp.sendSystemMessage(Component.literal("• Nvl " + i + ": ").withStyle(color)
                    .append(Component.translatable(path.getLevelFeatureKey(i)).withStyle(ChatFormatting.GRAY)));
        }
        return 1;
    }

    private static boolean requirePath(ServerPlayer player, MajorPath path, int minLvl) {
        return MagicDataProvider.get(player).map(d -> {
            if (d.getMajorPath() != path || d.getMajorPathLevel() < minLvl) {
                player.sendSystemMessage(Component.literal("Requiere "
                                + Component.translatable(path.getTranslationKey()).getString()
                                + " Nivel " + minLvl + "+.")
                        .withStyle(ChatFormatting.RED));
                return false;
            }
            return true;
        }).orElse(false);
    }

    public static LivingEntity findLookedTarget(ServerPlayer player, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        AABB box = player.getBoundingBox().expandTowards(look.scale(range)).inflate(1.0);
        return player.level().getEntitiesOfClass(LivingEntity.class, box, e -> e != player && e.isAlive())
                .stream()
                .filter(e -> e.getBoundingBox().inflate(0.35).clip(eye, eye.add(look.scale(range))).isPresent())
                .min(Comparator.comparingDouble(e -> e.distanceToSqr(player)))
                .orElse(null);
    }
}
