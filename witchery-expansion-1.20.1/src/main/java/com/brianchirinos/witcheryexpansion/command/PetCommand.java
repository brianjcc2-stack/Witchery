package com.brianchirinos.witcheryexpansion.command;

import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.coven.SevenWonder;
import com.brianchirinos.witcheryexpansion.coven.SupremeWitchSavedData;
import com.brianchirinos.witcheryexpansion.network.ModNetwork;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.Parrot;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.animal.frog.Frog;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Complete Familiar & Pet Tactical Command System (/pet, /familiar, /mascota) ported from 1.7.10:
 * - /pet bind: consecrates a Cat, Frog (Toad), Parrot (Owl), or Wolf as a 50-HP Arcane Familiar
 * - /pet pocket: stores or summons the Familiar from the persistent Spiritual Pocket
 * - /pet follow | stay | attack | goto | summon | status | guia
 */
public final class PetCommand {
    public static final String FAMILIAR_TAG = "WitcheryBoundFamiliarOwner";

    private PetCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(build("pet"));
        dispatcher.register(build("familiar"));
        dispatcher.register(build("mascota"));
    }

    private static LiteralArgumentBuilder<CommandSourceStack> build(String root) {
        return Commands.literal(root)
                .then(Commands.literal("bind")
                        .executes(ctx -> bindFamiliar(ctx.getSource().getPlayerOrException())))
                .then(Commands.literal("pocket")
                        .executes(ctx -> togglePocket(ctx.getSource().getPlayerOrException())))
                .then(Commands.literal("follow")
                        .executes(ctx -> setSittingAll(ctx.getSource().getPlayerOrException(), false)))
                .then(Commands.literal("stay")
                        .executes(ctx -> setSittingAll(ctx.getSource().getPlayerOrException(), true)))
                .then(Commands.literal("attack")
                        .executes(ctx -> orderAttack(ctx.getSource().getPlayerOrException())))
                .then(Commands.literal("goto")
                        .executes(ctx -> orderGoto(ctx.getSource().getPlayerOrException())))
                .then(Commands.literal("summon")
                        .executes(ctx -> summonNearbyPets(ctx.getSource().getPlayerOrException())))
                .then(Commands.literal("status")
                        .executes(ctx -> showStatus(ctx.getSource().getPlayerOrException())))
                .then(Commands.literal("guia")
                        .executes(ctx -> {
                            ServerPlayer sp = ctx.getSource().getPlayerOrException();
                            sp.sendSystemMessage(Component.literal("🐾 === Guía de Familiares y Mascotas === 🐾")
                                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                            sp.sendSystemMessage(Component.literal("• /pet bind: Mira a un Gato, Rana/Sapo, Loro/Búho o Lobo domesticado para vincularlo como Familiar (50 HP + absorbe 10% daño).").withStyle(ChatFormatting.LIGHT_PURPLE));
                            sp.sendSystemMessage(Component.literal("  ↳ Gato: Nueve Vidas (te salva de morir) y -10% coste de Altar.").withStyle(ChatFormatting.AQUA));
                            sp.sendSystemMessage(Component.literal("  ↳ Sapo/Rana: Envenena agresores y +15% potencia de brebajes.").withStyle(ChatFormatting.GREEN));
                            sp.sendSystemMessage(Component.literal("  ↳ Búho/Loro: Ciega agresores y reduce 50% daño de caída.").withStyle(ChatFormatting.YELLOW));
                            sp.sendSystemMessage(Component.literal("• /pet pocket: Guarda o invoca a tu Familiar desde el Bolsillo Espiritual.").withStyle(ChatFormatting.WHITE));
                            sp.sendSystemMessage(Component.literal("• /pet follow | stay | attack | goto | summon").withStyle(ChatFormatting.GRAY));
                            return 1;
                        }));
    }

    private static int bindFamiliar(ServerPlayer player) {
        LivingEntity looked = PathCommands.findLookedTarget(player, 10.0);
        if (looked == null) {
            player.sendSystemMessage(Component.literal("Mira de cerca a un Gato, Rana/Sapo, Loro/Búho o Lobo para vincularlo.")
                    .withStyle(ChatFormatting.RED));
            return 0;
        }

        if (looked instanceof TamableAnimal tamable) {
            if (!tamable.isTame()) tamable.tame(player);
            else if (!player.getUUID().equals(tamable.getOwnerUUID())) {
                player.sendSystemMessage(Component.literal("Esa criatura pertenece a otra bruja.").withStyle(ChatFormatting.RED));
                return 0;
            }
        } else if (!(looked instanceof Frog)) {
            player.sendSystemMessage(Component.literal("Solo puedes vincular un Gato, Rana/Sapo, Loro/Búho o Lobo como Familiar.")
                    .withStyle(ChatFormatting.RED));
            return 0;
        }

        String famType = (looked instanceof Cat) ? "cat"
                : (looked instanceof Frog) ? "toad"
                : (looked instanceof Parrot) ? "owl"
                : "wolf";
        String famName = looked.hasCustomName() ? looked.getCustomName().getString() : switch (famType) {
            case "cat" -> "Gato Familiar";
            case "toad" -> "Sapo Familiar";
            case "owl" -> "Búho Familiar";
            default -> "Sabueso Familiar";
        };

        if (looked.getAttribute(Attributes.MAX_HEALTH) != null) {
            looked.getAttribute(Attributes.MAX_HEALTH).setBaseValue(50.0D);
        }
        looked.setHealth(50.0f);
        looked.setCustomName(Component.literal("✦ " + famName).withStyle(ChatFormatting.LIGHT_PURPLE));
        looked.getPersistentData().putString(FAMILIAR_TAG, player.getStringUUID());

        MagicDataProvider.get(player).ifPresent(d -> {
            d.setFamiliarType(famType);
            d.setFamiliarName(famName);
            d.setPocketedFamiliarTag(new CompoundTag());
            ModNetwork.syncToClient(player);
        });

        player.serverLevel().sendParticles(ParticleTypes.WITCH, looked.getX(), looked.getY() + 0.6, looked.getZ(),
                30, 0.4, 0.5, 0.4, 0.08);
        player.serverLevel().playSound(null, looked.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0f, 1.2f);
        player.sendSystemMessage(Component.literal("✦ ¡Has sellado el pacto de Familiar con " + famName + " (" + famType.toUpperCase() + ")!")
                .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
        SupremeWitchSavedData.completeWonder(player, SevenWonder.DIVINATION);
        return 1;
    }

    public static int togglePocket(ServerPlayer player) {
        return MagicDataProvider.get(player).map(data -> {
            if (data.getFamiliarType().isEmpty()) {
                player.displayClientMessage(Component.literal("No tienes un Familiar vinculado (/pet bind).")
                        .withStyle(ChatFormatting.RED), true);
                return 0;
            }
            ServerLevel sl = player.serverLevel();

            // If currently stored in pocket -> summon it!
            if (!data.getPocketedFamiliarTag().isEmpty()) {
                CompoundTag saved = data.getPocketedFamiliarTag();
                Entity summoned = EntityType.loadEntityRecursive(saved, sl, e -> {
                    e.moveTo(player.getX() + 0.8, player.getY(), player.getZ() + 0.8, player.getYRot(), 0f);
                    return e;
                });
                if (summoned != null) {
                    sl.addFreshEntity(summoned);
                    data.setPocketedFamiliarTag(new CompoundTag());
                    ModNetwork.syncToClient(player);
                    sl.sendParticles(ParticleTypes.PORTAL, summoned.getX(), summoned.getY() + 0.5, summoned.getZ(),
                            20, 0.3, 0.4, 0.3, 0.1);
                    player.displayClientMessage(Component.literal("✦ Familiar invocado desde el Bolsillo Espiritual.")
                            .withStyle(ChatFormatting.LIGHT_PURPLE), true);
                    return 1;
                }
            }

            // Otherwise locate active bound familiar nearby and store it
            List<LivingEntity> active = sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(48.0),
                    e -> player.getStringUUID().equals(e.getPersistentData().getString(FAMILIAR_TAG)));
            if (active.isEmpty()) {
                player.displayClientMessage(Component.literal("Tu Familiar no está cerca para guardarlo en el Bolsillo Espiritual.")
                        .withStyle(ChatFormatting.YELLOW), true);
                return 0;
            }
            LivingEntity fam = active.get(0);
            CompoundTag tag = new CompoundTag();
            if (fam.saveAsPassenger(tag)) {
                data.setPocketedFamiliarTag(tag);
                fam.discard();
                ModNetwork.syncToClient(player);
                sl.playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.8f, 1.3f);
                player.displayClientMessage(Component.literal("✦ Familiar resguardado en tu Bolsillo Espiritual.")
                        .withStyle(ChatFormatting.AQUA), true);
                return 1;
            }
            return 0;
        }).orElse(0);
    }

    private static List<Mob> getOwnedPets(ServerPlayer player, double radius) {
        return player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(radius), e -> {
            if (player.getStringUUID().equals(e.getPersistentData().getString(FAMILIAR_TAG))) return true;
            return e instanceof TamableAnimal t && t.isTame() && player.getUUID().equals(t.getOwnerUUID());
        });
    }

    private static int setSittingAll(ServerPlayer player, boolean sit) {
        List<Mob> pets = getOwnedPets(player, 32.0);
        for (Mob m : pets) {
            if (m instanceof TamableAnimal t) {
                t.setOrderedToSit(sit);
            }
            if (sit) m.getNavigation().stop();
        }
        player.displayClientMessage(Component.literal((sit ? "🐾 Mascotas en espera (" : "🐾 Mascotas siguiéndote (") + pets.size() + ").")
                .withStyle(ChatFormatting.YELLOW), true);
        return 1;
    }

    private static int orderAttack(ServerPlayer player) {
        LivingEntity target = PathCommands.findLookedTarget(player, 28.0);
        if (target == null) {
            player.displayClientMessage(Component.literal("Mira a un enemigo para ordenar el ataque.").withStyle(ChatFormatting.RED), true);
            return 0;
        }
        List<Mob> pets = getOwnedPets(player, 32.0);
        for (Mob m : pets) {
            if (m == target) continue;
            if (m instanceof TamableAnimal t) t.setOrderedToSit(false);
            m.setTarget(target);
        }
        player.displayClientMessage(Component.literal("⚔ ¡" + pets.size() + " compañero(s) atacando a " + target.getDisplayName().getString() + "!")
                .withStyle(ChatFormatting.RED), true);
        return 1;
    }

    private static int orderGoto(ServerPlayer player) {
        Vec3 eye = player.getEyePosition();
        BlockHitResult hit = player.level().clip(new ClipContext(eye, eye.add(player.getLookAngle().scale(28.0)),
                ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        if (hit.getType() != HitResult.Type.BLOCK) return 0;
        BlockPos dest = hit.getBlockPos().above();
        List<Mob> pets = getOwnedPets(player, 32.0);
        for (Mob m : pets) {
            if (m instanceof TamableAnimal t) t.setOrderedToSit(false);
            m.getNavigation().moveTo(dest.getX() + 0.5, dest.getY(), dest.getZ() + 0.5, 1.2D);
        }
        player.displayClientMessage(Component.literal("🐾 Desplazando " + pets.size() + " compañero(s) hacia ("
                        + dest.getX() + ", " + dest.getY() + ", " + dest.getZ() + ").")
                .withStyle(ChatFormatting.GREEN), true);
        return 1;
    }

    private static int summonNearbyPets(ServerPlayer player) {
        List<Mob> pets = getOwnedPets(player, 64.0);
        for (Mob m : pets) {
            if (m instanceof TamableAnimal t) t.setOrderedToSit(false);
            m.teleportTo(player.getX() + 0.5, player.getY(), player.getZ() + 0.5);
        }
        player.displayClientMessage(Component.literal("✦ " + pets.size() + " mascota(s) convocadas a tu lado.")
                .withStyle(ChatFormatting.AQUA), true);
        return 1;
    }

    private static int showStatus(ServerPlayer player) {
        MagicDataProvider.get(player).ifPresent(d -> {
            if (d.getFamiliarType().isEmpty()) {
                player.sendSystemMessage(Component.literal("Familiar: Ninguno (/pet bind).").withStyle(ChatFormatting.GRAY));
            } else {
                boolean pocketed = !d.getPocketedFamiliarTag().isEmpty();
                player.sendSystemMessage(Component.literal("🐾 Familiar: " + d.getFamiliarName()
                                + " [" + d.getFamiliarType().toUpperCase() + "] — Estado: "
                                + (pocketed ? "En Bolsillo Espiritual" : "En el Mundo"))
                        .withStyle(ChatFormatting.LIGHT_PURPLE));
            }
        });
        return 1;
    }
}
