package com.brianchirinos.witcheryexpansion.command;

import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.effect.ModEffects;
import com.brianchirinos.witcheryexpansion.horrocrux.HorrocruxSavedData;
import com.brianchirinos.witcheryexpansion.network.ModNetwork;
import com.brianchirinos.witcheryexpansion.path.ActiveMorph;
import com.brianchirinos.witcheryexpansion.path.AnimagusSubsystem;
import com.brianchirinos.witcheryexpansion.path.MajorPath;
import com.brianchirinos.witcheryexpansion.path.MorphManager;
import com.brianchirinos.witcheryexpansion.progression.MagicBranch;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.monster.WitherSkeleton;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/**
 * Senda del Brujo Tenebroso / Mortífago (/tenebroso, /mortifago, Levels 1-10):
 * Exact human dark-magic counterpart to the White Witch / Auror on Axis 1!
 */
public final class DarkWitchCommand {
    private DarkWitchCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(build("tenebroso"));
        dispatcher.register(build("mortifago"));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> build(String root) {
        return Commands.literal(root)
                .then(Commands.literal("smoke")
                        .executes(ctx -> toggleDarkSmoke(ctx.getSource().getPlayerOrException())))
                .then(Commands.literal("summon")
                        .executes(ctx -> summonDarkAcolytes(ctx.getSource().getPlayerOrException())))
                .then(Commands.literal("dread")
                        .executes(ctx -> castDreadAura(ctx.getSource().getPlayerOrException())))
                .then(Commands.literal("silence")
                        .executes(ctx -> castDarkSilence(ctx.getSource().getPlayerOrException())))
                .then(Commands.literal("horrocrux")
                        .executes(ctx -> guardHorrocrux(ctx.getSource().getPlayerOrException())))
                .then(Commands.literal("command")
                        .executes(ctx -> commandUndead(ctx.getSource().getPlayerOrException())))
                .then(Commands.literal("eclipse")
                        .executes(ctx -> castDarkEclipse(ctx.getSource().getPlayerOrException())))
                .then(Commands.literal("level")
                        .requires(s -> s.hasPermission(2))
                        .then(Commands.argument("lvl", IntegerArgumentType.integer(0, 10))
                                .executes(ctx -> {
                                    ServerPlayer sp = ctx.getSource().getPlayerOrException();
                                    int lvl = IntegerArgumentType.getInteger(ctx, "lvl");
                                    MagicDataProvider.get(sp).ifPresent(d -> {
                                        if (lvl == 0) d.setMajorPath(MajorPath.NONE);
                                        else {
                                            d.setMajorPath(MajorPath.DARK_WITCH);
                                            d.setMajorPathLevel(lvl);
                                            d.setAurorSmokeStyle(false);
                                        }
                                        ModNetwork.syncToClient(sp);
                                    });
                                    sp.sendSystemMessage(Component.literal("Nivel de Brujo Tenebroso = " + lvl)
                                            .withStyle(ChatFormatting.DARK_PURPLE));
                                    return 1;
                                })))
                .then(Commands.literal("guia")
                        .executes(ctx -> {
                            ServerPlayer sp = ctx.getSource().getPlayerOrException();
                            sp.sendSystemMessage(Component.literal("☠ SENDA DEL BRUJO TENEBROSO / MORTÍFAGO (Niveles 1-10) ☠")
                                    .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD));
                            for (int i = 1; i <= 10; i++) {
                                sp.sendSystemMessage(Component.literal("• Nvl " + i + ": ")
                                        .withStyle(ChatFormatting.LIGHT_PURPLE)
                                        .append(Component.translatable(MajorPath.DARK_WITCH.getLevelFeatureKey(i))
                                                .withStyle(ChatFormatting.GRAY)));
                            }
                            return 1;
                        }));
    }

    public static void awardDarkXp(ServerPlayer sp, float amount) {
        MagicDataProvider.get(sp).ifPresent(d -> {
            if (d.getMajorPath() != MajorPath.DARK_WITCH) return;
            boolean up = d.addPathXp(amount);
            d.addXp(amount * 0.45f, MagicBranch.CURSES);
            if (up) {
                int lvl = d.getMajorPathLevel();
                sp.serverLevel().playSound(null, sp.blockPosition(), SoundEvents.WITHER_AMBIENT, SoundSource.PLAYERS, 0.8f, 1.1f);
                sp.sendSystemMessage(Component.literal("☠ ¡Has ascendido al Nivel " + lvl
                                + "/10 de Brujo Tenebroso! ")
                        .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD)
                        .append(Component.translatable(MajorPath.DARK_WITCH.getLevelFeatureKey(lvl))
                                .withStyle(ChatFormatting.LIGHT_PURPLE)));
            }
            ModNetwork.syncToClient(sp);
        });
    }

    private static boolean requireDarkWitch(ServerPlayer sp, int minLvl) {
        return MagicDataProvider.get(sp).map(d -> {
            if (d.getMajorPath() != MajorPath.DARK_WITCH || d.getMajorPathLevel() < minLvl) {
                sp.sendSystemMessage(Component.literal("Requiere Senda del Brujo Tenebroso Nivel " + minLvl + "+.")
                        .withStyle(ChatFormatting.RED));
                return false;
            }
            return true;
        }).orElse(false);
    }

    private static int toggleDarkSmoke(ServerPlayer sp) {
        if (!requireDarkWitch(sp, 3)) return 0;
        MagicDataProvider.get(sp).ifPresent(d -> {
            d.setAurorSmokeStyle(false);
            ActiveMorph next = d.getActiveMorph() == ActiveMorph.SPIRIT_SMOKE_DEMENTOR
                    ? ActiveMorph.HUMAN : ActiveMorph.SPIRIT_SMOKE_DEMENTOR;
            MorphManager.setMorph(sp, next);
        });
        awardDarkXp(sp, 6f);
        return 1;
    }

    private static int summonDarkAcolytes(ServerPlayer sp) {
        if (!requireDarkWitch(sp, 4)) return 0;
        ServerLevel sl = sp.serverLevel();
        int lvl = MagicDataProvider.get(sp).map(d -> d.getMajorPathLevel()).orElse(4);
        int count = lvl >= 9 ? 4 : 2;
        long expire = sl.getGameTime() + 1200L;

        for (int i = 0; i < count; i++) {
            WitherSkeleton acolyte = EntityType.WITHER_SKELETON.create(sl);
            if (acolyte != null) {
                acolyte.moveTo(sp.getX() + (i - 1) * 1.4, sp.getY(), sp.getZ() + 1.2, sp.getYRot(), 0f);
                acolyte.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.STONE_SWORD));
                acolyte.setCustomName(Component.literal("Acólito de la Marca").withStyle(ChatFormatting.DARK_GREEN));
                acolyte.getPersistentData().putUUID(AnimagusSubsystem.TAG_PACK_OWNER, sp.getUUID());
                acolyte.getPersistentData().putLong(AnimagusSubsystem.TAG_PACK_EXPIRE, expire);
                sl.addFreshEntity(acolyte);
            }
        }
        sl.sendParticles(ParticleTypes.LARGE_SMOKE, sp.getX(), sp.getY() + 2.0, sp.getZ(), 40, 1.0, 1.2, 1.0, 0.05);
        sl.playSound(null, sp.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 0.7f, 1.2f);
        sp.sendSystemMessage(Component.literal("☠ [Morsmordre] " + count + " Acólitos de la Marca responden a tu tatuaje oscuro.")
                .withStyle(ChatFormatting.DARK_GREEN, ChatFormatting.BOLD));
        MagicDataProvider.get(sp).ifPresent(d -> d.addNotoriety(5));
        awardDarkXp(sp, 14f);
        return 1;
    }

    private static int castDreadAura(ServerPlayer sp) {
        if (!requireDarkWitch(sp, 5)) return 0;
        ServerLevel sl = sp.serverLevel();
        // Extinguishes torches nearby & chills enemies
        BlockPos center = sp.blockPosition();
        for (BlockPos bp : BlockPos.betweenClosed(center.offset(-5, -2, -5), center.offset(5, 3, 5))) {
            BlockState st = sl.getBlockState(bp);
            if (st.is(Blocks.TORCH) || st.is(Blocks.WALL_TORCH)) {
                sl.destroyBlock(bp, true);
            }
        }
        for (LivingEntity foe : sl.getEntitiesOfClass(LivingEntity.class, sp.getBoundingBox().inflate(12.0),
                e -> e != sp && !AnimagusSubsystem.isAlliedPack(e, sp))) {
            foe.setTicksFrozen(260);
            foe.addEffect(new MobEffectInstance(ModEffects.FRAILTY.get(), 240, 1));
            foe.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 200, 0));
            foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 1));
        }
        sl.sendParticles(ParticleTypes.SOUL, sp.getX(), sp.getY() + 1.0, sp.getZ(), 45, 2.5, 1.0, 2.5, 0.04);
        sp.displayClientMessage(Component.literal("❄ ¡Aura de Pavor desatada! Las luces se apagan y el frío cala los huesos.")
                .withStyle(ChatFormatting.DARK_PURPLE), true);
        awardDarkXp(sp, 14f);
        return 1;
    }

    /**
     * Distributed from old Supreme Witch: Dark Witch Lvl 6+ OR Grand Master Malefactor (CURSES) can decree arcane silence!
     */
    public static int castDarkSilence(ServerPlayer sp) {
        boolean canCast = MagicDataProvider.get(sp).map(d ->
                (d.getMajorPath() == MajorPath.DARK_WITCH && d.getMajorPathLevel() >= 6)
                        || (d.getPrimarySpecialty() == MagicBranch.CURSES && d.getBranchRank(MagicBranch.CURSES) >= 7)
        ).orElse(false);

        if (!canCast) {
            sp.sendSystemMessage(Component.literal("Requiere Brujo Tenebroso Nivel 6+ o Especialista en Maleficios (Rango 7+).")
                    .withStyle(ChatFormatting.RED));
            return 0;
        }
        LivingEntity target = PathCommands.findLookedTarget(sp, 22.0);
        if (target == null) {
            sp.displayClientMessage(Component.literal("Mira a un objetivo dentro de 22 bloques para sellar su voz.")
                    .withStyle(ChatFormatting.RED), true);
            return 0;
        }
        target.addEffect(new MobEffectInstance(ModEffects.SILENCE.get(), 260, 1));
        target.addEffect(new MobEffectInstance(ModEffects.FRAILTY.get(), 200, 0));
        sp.serverLevel().sendParticles(ParticleTypes.WITCH, target.getX(), target.getY() + 1.0, target.getZ(),
                30, 0.4, 0.8, 0.4, 0.05);
        sp.sendSystemMessage(Component.literal("🔇 ¡Decreto de Lengua Sellada impuesto sobre "
                        + target.getDisplayName().getString() + "!")
                .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD));
        awardDarkXp(sp, 12f);
        return 1;
    }

    private static int guardHorrocrux(ServerPlayer sp) {
        if (!requireDarkWitch(sp, 8)) return 0;
        var entry = HorrocruxSavedData.get(sp.server).getForOwner(sp.getStringUUID());
        if (entry == null) {
            sp.sendSystemMessage(Component.literal("No posees un Relicario de Horrocrux colocado en el mundo.")
                    .withStyle(ChatFormatting.RED));
            return 0;
        }
        ServerLevel sl = sp.serverLevel();
        if (!sl.dimension().location().toString().equals(entry.dimensionId)) {
            sp.sendSystemMessage(Component.literal("Tu Horrocrux reposa en otra dimensión (" + entry.dimensionId
                            + ", cargas: " + entry.charges + ").")
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
            return 1;
        }
        List<ServerPlayer> intruders = sl.getPlayers(p -> p != sp && p.blockPosition().distSqr(entry.pos) <= 32.0 * 32.0);
        if (sp.isShiftKeyDown()) {
            sp.teleportTo(entry.pos.getX() + 0.5, entry.pos.getY() + 1.0, entry.pos.getZ() + 0.5);
            sl.playSound(null, entry.pos, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0f, 0.8f);
            sp.sendSystemMessage(Component.literal("☠ ¡Aparición Tenebrosa junto a tu Relicario de Horrocrux!")
                    .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD));
        } else {
            sp.sendSystemMessage(Component.literal("☠ [Vínculo de Filacteria] Cargas: " + entry.charges
                            + " | Intrusos en 32 bloques: " + intruders.size()
                            + " (Agáchate + /tenebroso horrocrux para aparecer junto a él).")
                    .withStyle(intruders.isEmpty() ? ChatFormatting.LIGHT_PURPLE : ChatFormatting.RED));
        }
        awardDarkXp(sp, 10f);
        return 1;
    }

    private static int commandUndead(ServerPlayer sp) {
        if (!requireDarkWitch(sp, 9)) return 0;
        LivingEntity target = PathCommands.findLookedTarget(sp, 24.0);
        if (target == null) {
            sp.displayClientMessage(Component.literal("Mira a un enemigo para enviar a los no-muertos contra él.")
                    .withStyle(ChatFormatting.RED), true);
            return 0;
        }
        int rallied = 0;
        for (Mob undead : sp.serverLevel().getEntitiesOfClass(Mob.class, sp.getBoundingBox().inflate(24.0),
                m -> m.getMobType() == MobType.UNDEAD && m != target)) {
            undead.setTarget(target);
            undead.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 300, 1));
            rallied++;
        }
        sp.displayClientMessage(Component.literal("☠ [Soberanía Impía] " + rallied + " no-muertos marchan contra "
                        + target.getDisplayName().getString() + "!")
                .withStyle(ChatFormatting.DARK_GREEN), true);
        awardDarkXp(sp, 15f);
        return 1;
    }

    private static int castDarkEclipse(ServerPlayer sp) {
        if (!requireDarkWitch(sp, 10)) return 0;
        ServerLevel sl = sp.serverLevel();
        sl.setWeatherParameters(0, 4800, true, true);
        sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 600, 1));
        sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 1));
        for (LivingEntity foe : sl.getEntitiesOfClass(LivingEntity.class, sp.getBoundingBox().inflate(16.0),
                e -> e != sp && !AnimagusSubsystem.isAlliedPack(e, sp))) {
            foe.hurt(sl.damageSources().indirectMagic(sp, sp), 14.0f);
            foe.addEffect(new MobEffectInstance(ModEffects.FRAILTY.get(), 300, 1));
            foe.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 240, 0));
        }
        sl.sendParticles(ParticleTypes.LARGE_SMOKE, sp.getX(), sp.getY() + 3.0, sp.getZ(), 120, 5.0, 2.5, 5.0, 0.06);
        sl.playSound(null, sp.blockPosition(), SoundEvents.LIGHTNING_BOLT_THUNDER, SoundSource.WEATHER, 1.5f, 0.65f);
        sp.sendSystemMessage(Component.literal("🌑 ¡ECLIPSE DEL SEÑOR TENEBROSO! Los cielos se oscurecen ante tu Marca!")
                .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD));
        awardDarkXp(sp, 25f);
        return 1;
    }
}
