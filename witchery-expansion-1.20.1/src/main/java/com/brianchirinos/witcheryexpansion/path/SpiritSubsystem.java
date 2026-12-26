package com.brianchirinos.witcheryexpansion.path;

import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.effect.ModEffects;
import com.brianchirinos.witcheryexpansion.network.ModNetwork;
import com.brianchirinos.witcheryexpansion.progression.MagicBranch;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;

/**
 * Complete 10-Level Spirit Walker Path (Axis 3: Ethereal Veil, opposite Animagus Nature Path):
 * Unlocked 1-10 through XP on MajorPath.SPIRIT_WALKER (no Supreme Witch gate!):
 * - Lvl 1: Eyes of the Veil (/spirit sight - Spectral Sight & soul detection)
 * - Lvl 2: Ectoplasmic Featherweight (passive slow-fall while sneaking & phantom truce)
 * - Lvl 3: Ethereal Smoke Flight ('V' or /spirit smoke)
 * - Lvl 4: Choir of Wisps (/spirit wisps - summons 2 Spectral Allays that heal & illuminate)
 * - Lvl 5: Guardian Spirit Pack (/spirit summon - 3 spectral guardians, scales to 5 at Lvl 9)
 * - Lvl 6: Immaterial Shroud (/spirit stealth - astral invisibility & phase resistance)
 * - Lvl 7: Ectoplasmic Siphon (/spirit siphon - drains soul energy to restore Infusion Energy)
 * - Lvl 8: Dedicated 54-slot Void Vault (/spirit vault)
 * - Lvl 9: Ethereal Phase Step (/spirit phase - walk cleanly through solid walls up to 5 blocks)
 * - Lvl 10: Avatar Beyond the Veil (/spirit possess - Creature Possession & Soul Burst)
 */
public final class SpiritSubsystem {
    private SpiritSubsystem() {
    }

    public static void awardSpiritXp(ServerPlayer player, float amount) {
        MagicDataProvider.get(player).ifPresent(data -> {
            data.addXp(amount * 0.45f, MagicBranch.SPIRIT);
            if (data.getMajorPath() == MajorPath.SPIRIT_WALKER) {
                boolean leveled = data.addPathXp(amount);
                if (leveled) {
                    int newLvl = data.getMajorPathLevel();
                    player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                            SoundSource.PLAYERS, 1.1f, 1.2f);
                    player.sendSystemMessage(Component.literal("👻 ¡Has ascendido al Nivel " + newLvl
                                    + "/10 de la Senda Espiritual! ")
                            .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD)
                            .append(Component.translatable(MajorPath.SPIRIT_WALKER.getLevelFeatureKey(newLvl))
                                    .withStyle(ChatFormatting.WHITE)));
                }
            }
            ModNetwork.syncToClient(player);
        });
    }

    public static boolean castVeilSight(ServerPlayer player) {
        return MagicDataProvider.get(player).map(data -> {
            if (data.getEffectiveSpiritLevel() < 1) {
                player.sendSystemMessage(Component.literal("Requiere Nivel Espiritual 1+ (iníciate con el Rito del Velo o estudia Médium).")
                        .withStyle(ChatFormatting.RED));
                return false;
            }
            ServerLevel sl = player.serverLevel();
            player.addEffect(new MobEffectInstance(ModEffects.SPECTRAL_SIGHT.get(), 2400, 0));
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 2400, 0));
            List<LivingEntity> souls = sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(28.0), e -> e != player);
            for (LivingEntity s : souls) {
                s.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0));
            }
            player.displayClientMessage(Component.literal("👁 [Ojos del Velo] Percibes " + souls.size() + " ánimas a través de la materia.")
                    .withStyle(ChatFormatting.AQUA), true);
            awardSpiritXp(player, 8f);
            return true;
        }).orElse(false);
    }

    public static boolean summonChoirOfWisps(ServerPlayer player) {
        return MagicDataProvider.get(player).map(data -> {
            if (data.getEffectiveSpiritLevel() < 4) {
                player.sendSystemMessage(Component.literal("Requiere Senda Espiritual Nivel 4 (Coro de Ánimas).")
                        .withStyle(ChatFormatting.RED));
                return false;
            }
            ServerLevel sl = player.serverLevel();
            int count = data.getEffectiveSpiritLevel() >= 8 ? 3 : 2;
            for (int i = 0; i < count; i++) {
                Allay wisp = EntityType.ALLAY.create(sl);
                if (wisp != null) {
                    wisp.moveTo(player.getX() + (i - 0.5) * 1.4, player.getY() + 1.1, player.getZ(), player.getYRot(), 0f);
                    wisp.setCustomName(Component.literal("Ánima del Velo").withStyle(ChatFormatting.AQUA));
                    wisp.addEffect(new MobEffectInstance(MobEffects.GLOWING, 1200, 0));
                    wisp.getPersistentData().putLong("WITCWispExpire", sl.getGameTime() + 1200L);
                    sl.addFreshEntity(wisp);
                }
            }
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 400, 1));
            sl.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.2, player.getZ(), 28, 0.8, 0.8, 0.8, 0.05);
            player.sendSystemMessage(Component.literal("✨ [Coro de Ánimas] " + count + " espíritus luminosos cruzan el velo y restauran tu aura.")
                    .withStyle(ChatFormatting.AQUA));
            awardSpiritXp(player, 12f);
            return true;
        }).orElse(false);
    }

    public static boolean summonGuardianSpirits(ServerPlayer player) {
        return MagicDataProvider.get(player).map(data -> {
            int lvl = data.getEffectiveSpiritLevel();
            if (lvl < 5) {
                player.sendSystemMessage(Component.literal("Requiere Senda Espiritual Nivel 5 para invocar Espíritus Guardianes.")
                        .withStyle(ChatFormatting.RED));
                return false;
            }
            ServerLevel sl = player.serverLevel();
            int count = lvl >= 9 ? 5 : 3;
            for (int i = 0; i < count; i++) {
                double angle = (Math.PI * 2.0 * i) / count;
                Wolf spiritWolf = EntityType.WOLF.create(sl);
                if (spiritWolf != null) {
                    spiritWolf.moveTo(player.getX() + Math.cos(angle) * 1.6, player.getY(),
                            player.getZ() + Math.sin(angle) * 1.6, player.getYRot(), 0f);
                    spiritWolf.tame(player);
                    spiritWolf.setCustomName(Component.literal("Espectro Guardián").withStyle(ChatFormatting.AQUA));
                    spiritWolf.addEffect(new MobEffectInstance(MobEffects.GLOWING, 1600, 0));
                    spiritWolf.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 1600, 0));
                    spiritWolf.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 1600, 1));
                    spiritWolf.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 1600, lvl >= 9 ? 1 : 0));
                    spiritWolf.getPersistentData().putUUID(AnimagusSubsystem.TAG_PACK_OWNER, player.getUUID());
                    spiritWolf.getPersistentData().putLong(AnimagusSubsystem.TAG_PACK_EXPIRE, sl.getGameTime() + 1600L);
                    sl.addFreshEntity(spiritWolf);
                }
            }
            sl.sendParticles(ParticleTypes.SOUL, player.getX(), player.getY() + 1.0, player.getZ(), 34, 0.9, 0.7, 0.9, 0.05);
            player.sendSystemMessage(Component.literal("👻 ¡" + count + " Espectros Guardianes han cruzado el velo para escoltarte!")
                    .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
            awardSpiritXp(player, 15f);
            return true;
        }).orElse(false);
    }

    public static boolean siphonEctoplasm(ServerPlayer player) {
        return MagicDataProvider.get(player).map(data -> {
            if (data.getEffectiveSpiritLevel() < 7) {
                player.sendSystemMessage(Component.literal("Requiere Senda Espiritual Nivel 7 (Sifón Ectoplásmico).")
                        .withStyle(ChatFormatting.RED));
                return false;
            }
            ServerLevel sl = player.serverLevel();
            List<LivingEntity> foes = sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(10.0),
                    e -> e != player && !AnimagusSubsystem.isAlliedPack(e, player));
            if (foes.isEmpty()) {
                player.displayClientMessage(Component.literal("No hay almas cercanas para drenar ectoplasma.")
                        .withStyle(ChatFormatting.GRAY), true);
                return false;
            }
            float drained = 0f;
            for (LivingEntity foe : foes) {
                foe.hurt(sl.damageSources().indirectMagic(player, player), 6.0f);
                foe.addEffect(new MobEffectInstance(ModEffects.MANA_SIPHON.get(), 140, 0));
                sl.sendParticles(ParticleTypes.SCULK_SOUL, foe.getX(), foe.getY() + 1.0, foe.getZ(), 10, 0.3, 0.5, 0.3, 0.04);
                drained += 22f;
            }
            data.addInfusionEnergy(drained);
            player.heal(Math.min(8.0f, foes.size() * 2.0f));
            player.displayClientMessage(Component.literal("👻 [Sifón Ectoplásmico] +" + Math.round(drained) + "⚡ Energía Espiritual absorbida.")
                    .withStyle(ChatFormatting.AQUA), true);
            awardSpiritXp(player, 14f);
            return true;
        }).orElse(false);
    }

    public static void openDedicatedVoidVault(ServerPlayer player) {
        MagicDataProvider.get(player).ifPresent(data -> {
            SimpleContainer container = new SimpleContainer(54);
            ListTag saved = data.getVoidVaultItems();
            for (int i = 0; i < saved.size(); i++) {
                CompoundTag itemTag = saved.getCompound(i);
                int slot = itemTag.getInt("Slot");
                if (slot >= 0 && slot < 54) {
                    container.setItem(slot, ItemStack.of(itemTag));
                }
            }

            container.addListener(c -> {
                ListTag out = new ListTag();
                for (int i = 0; i < c.getContainerSize(); i++) {
                    ItemStack s = c.getItem(i);
                    if (!s.isEmpty()) {
                        CompoundTag t = new CompoundTag();
                        t.putInt("Slot", i);
                        s.save(t);
                        out.add(t);
                    }
                }
                data.setVoidVaultItems(out);
            });

            player.openMenu(new SimpleMenuProvider(
                    (id, inv, p) -> new ChestMenu(MenuType.GENERIC_9x6, id, inv, container, 6),
                    Component.translatable("item.witchery_expansion.void_locket")
            ));
            player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.ENDERMAN_TELEPORT,
                    SoundSource.PLAYERS, 0.8f, 1.35f);
            player.serverLevel().sendParticles(ParticleTypes.PORTAL,
                    player.getX(), player.getY() + 1.0, player.getZ(), 20, 0.4, 0.7, 0.4, 0.15);
        });
    }

    public static boolean phaseStepThroughWall(ServerPlayer player) {
        return MagicDataProvider.get(player).map(data -> {
            if (data.getEffectiveSpiritLevel() < 9) {
                player.sendSystemMessage(Component.literal("Requiere Senda Espiritual Nivel 9 para el Paso Etéreo a través de muros.")
                        .withStyle(ChatFormatting.RED));
                return false;
            }
            ServerLevel sl = player.serverLevel();
            Vec3 look = player.getLookAngle().normalize();
            for (int step = 2; step <= 6; step++) {
                Vec3 dest = player.position().add(look.scale(step));
                BlockPos feet = BlockPos.containing(dest);
                if (sl.getBlockState(feet).isAir() && sl.getBlockState(feet.above()).isAir()) {
                    player.teleportTo(dest.x, dest.y, dest.z);
                    sl.playSound(null, feet, SoundEvents.CHORUS_FRUIT_TELEPORT, SoundSource.PLAYERS, 0.9f, 1.3f);
                    sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, dest.x, dest.y + 0.9, dest.z, 20, 0.3, 0.6, 0.3, 0.03);
                    awardSpiritXp(player, 10f);
                    return true;
                }
            }
            player.displayClientMessage(Component.literal("El muro es demasiado grueso para atravesarlo en Paso Etéreo.")
                    .withStyle(ChatFormatting.RED), true);
            return false;
        }).orElse(false);
    }

    public static boolean possessLookedTarget(ServerPlayer player) {
        return MagicDataProvider.get(player).map(data -> {
            if (data.getEffectiveSpiritLevel() < 10) {
                player.sendSystemMessage(Component.literal("Requiere Senda Espiritual Nivel 10 (Avatar del Más Allá) para poseer criaturas.")
                        .withStyle(ChatFormatting.RED));
                return false;
            }
            ServerLevel sl = player.serverLevel();
            Vec3 eye = player.getEyePosition();
            Vec3 look = player.getLookAngle();
            AABB box = player.getBoundingBox().expandTowards(look.scale(18.0)).inflate(1.2);
            LivingEntity target = sl.getEntitiesOfClass(LivingEntity.class, box, e -> e != player && e.isAlive())
                    .stream()
                    .filter(e -> e.getBoundingBox().inflate(0.4).clip(eye, eye.add(look.scale(18.0))).isPresent())
                    .min(Comparator.comparingDouble(e -> e.distanceToSqr(player)))
                    .orElse(null);

            if (target == null) {
                player.displayClientMessage(Component.literal("Mira a una criatura dentro de 18 bloques para poseerla.")
                        .withStyle(ChatFormatting.RED), true);
                return false;
            }

            target.addEffect(new MobEffectInstance(ModEffects.MARIONETTE.get(), 400, 1));
            target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 400, 0));
            player.addEffect(new MobEffectInstance(ModEffects.ASTRAL_PROJECTION.get(), 400, 0));
            player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 400, 0));
            player.teleportTo(target.getX(), target.getY(), target.getZ());
            sl.sendParticles(ParticleTypes.SOUL, target.getX(), target.getY() + 1.0, target.getZ(), 35, 0.5, 0.8, 0.5, 0.08);
            sl.playSound(null, target.blockPosition(), SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.PLAYERS, 0.9f, 1.3f);
            player.sendSystemMessage(Component.literal("👁 ¡Has proyectado tu espíritu y poseído a "
                            + target.getDisplayName().getString() + "!")
                    .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
            awardSpiritXp(player, 20f);
            return true;
        }).orElse(false);
    }
}
