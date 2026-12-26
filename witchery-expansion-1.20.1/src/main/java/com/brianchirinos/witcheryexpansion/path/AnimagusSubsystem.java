package com.brianchirinos.witcheryexpansion.path;

import com.brianchirinos.witcheryexpansion.capability.IPlayerMagicData;
import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.effect.ModEffects;
import com.brianchirinos.witcheryexpansion.network.ModNetwork;
import com.brianchirinos.witcheryexpansion.progression.MagicBranch;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.Parrot;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.animal.axolotl.Axolotl;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;

/**
 * Complete 10-Level Animagus Nature Subsystem (Axis 3: Living Nature, opposite Spirit Walker):
 * - Lvl 1: Wandless Quick-Morph ('V'), real animal hitbox & balanced animal Max HP
 * - Lvl 2: Beast Tongue (/animago talk - Polynesia Charm: pacifies beasts & scouts threats)
 * - Lvl 3: Species Signature Instinct (/animago ability)
 * - Lvl 4: Call of Kind (/animago pack - summons 2 allied animals of your exact Animagus species!)
 * - Lvl 5: Habitat Harmony (passive biome/element regeneration & zero flight/sprint hunger cost)
 * - Lvl 6: Growing Pack (/animago pack scales to 4 reinforced animals + /animago hunt target command)
 * - Lvl 7: Primal Claws & Antlers (animal melee attacks deal bonus totemic damage & species debuffs)
 * - Lvl 8: Totemic Roar (/animago totem - heals & empowers all pack animals, familiars, and allies)
 * - Lvl 9: Chimeric Adaptation (/animago form <species> - freely shift among all 5 Animagus forms!)
 * - Lvl 10: Sovereign Stampede (/animago stampede & pack scales to 6 Alpha beasts + primal shockwave!)
 */
public final class AnimagusSubsystem {
    public static final String TAG_PACK_OWNER = "WITCAnimagusPackOwner";
    public static final String TAG_PACK_EXPIRE = "WITCAnimagusPackExpire";

    private AnimagusSubsystem() {
    }

    public static void awardAnimagusXp(ServerPlayer player, float amount) {
        MagicDataProvider.get(player).ifPresent(data -> {
            if (data.getMajorPath() != MajorPath.ANIMAGUS) return;
            boolean leveled = data.addPathXp(amount);
            data.addXp(amount * 0.4f, MagicBranch.NATURE);
            if (leveled) {
                int newLvl = data.getMajorPathLevel();
                player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.PLAYER_LEVELUP,
                        SoundSource.PLAYERS, 1.0f, 1.15f);
                player.sendSystemMessage(Component.literal("🐾 ¡Has ascendido al Nivel " + newLvl
                                + "/10 de la Senda del Animago! ")
                        .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD)
                        .append(Component.translatable(MajorPath.ANIMAGUS.getLevelFeatureKey(newLvl))
                                .withStyle(ChatFormatting.YELLOW)));
                applyAnimalHealthBalance(player, data);
            }
            ModNetwork.syncToClient(player);
        });
    }

    /**
     * Adjusts max health while transformed into an animal vs human form for authentic trade-offs.
     */
    public static void applyAnimalHealthBalance(ServerPlayer player, IPlayerMagicData data) {
        AttributeInstance maxHp = player.getAttribute(Attributes.MAX_HEALTH);
        if (maxHp == null) return;
        double targetBase = 20.0;
        if (data.getActiveMorph().isAnimagus() && data.getMajorPath() == MajorPath.ANIMAGUS) {
            int lvl = data.getMajorPathLevel();
            targetBase = switch (data.getAnimagusForm()) {
                case OWL -> 14.0 + lvl * 0.6;        // Agile aerial scout (14 -> 20 HP)
                case CAT -> 14.0 + lvl * 0.6;        // Stealth infiltrator (14 -> 20 HP)
                case SALAMANDER -> 18.0 + lvl * 0.8; // Fireproof amphibian (18 -> 26 HP)
                case STAG -> 22.0 + lvl * 1.0;       // Noble charger (22 -> 32 HP)
                case GRIM -> 24.0 + lvl * 1.0;       // Spectral hound (24 -> 34 HP)
            };
        }
        if (Math.abs(maxHp.getBaseValue() - targetBase) > 0.1) {
            maxHp.setBaseValue(targetBase);
            if (player.getHealth() > player.getMaxHealth()) {
                player.setHealth(player.getMaxHealth());
            }
        }
    }

    /**
     * Level 2+: Beast Tongue (Polynesia Charm) — pacifies beasts, heals nearby animals, and reveals hostiles.
     */
    public static int beastTongue(ServerPlayer player) {
        return MagicDataProvider.get(player).map(d -> {
            if (d.getMajorPath() != MajorPath.ANIMAGUS || d.getMajorPathLevel() < 2) {
                player.sendSystemMessage(Component.literal("Requiere Animago Nivel 2 (Lengua de las Bestias).")
                        .withStyle(ChatFormatting.RED));
                return 0;
            }
            ServerLevel sl = player.serverLevel();
            int beasts = 0;
            for (Mob mob : sl.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(18.0))) {
                if (mob instanceof Animal) {
                    mob.heal(8.0f);
                    if (mob.getTarget() == player) mob.setTarget(null);
                    mob.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 0));
                    beasts++;
                }
            }
            List<Monster> threats = sl.getEntitiesOfClass(Monster.class, player.getBoundingBox().inflate(26.0));
            for (Monster m : threats) {
                m.addEffect(new MobEffectInstance(MobEffects.GLOWING, 240, 0));
            }
            sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, player.getX(), player.getY() + 1.0, player.getZ(),
                    22, 1.4, 0.8, 1.4, 0.05);
            sl.playSound(null, player.blockPosition(), SoundEvents.CAT_PURREOW, SoundSource.PLAYERS, 0.9f, 1.15f);
            player.sendSystemMessage(Component.literal("🌿 [Lengua Salvaje] Comunicas con " + beasts
                            + " criaturas; las aves y bestias revelan " + threats.size() + " amenazas cercanas.")
                    .withStyle(ChatFormatting.GREEN));
            awardAnimagusXp(player, 8f);
            return 1;
        }).orElse(0);
    }

    /**
     * Level 3+: Active Species Signature Instinct.
     */
    public static int triggerSpeciesInstinct(ServerPlayer player) {
        return MagicDataProvider.get(player).map(d -> {
            if (d.getMajorPath() != MajorPath.ANIMAGUS || d.getMajorPathLevel() < 3) {
                player.sendSystemMessage(Component.literal("Requiere Animago Nivel 3 (Instinto de Especie).")
                        .withStyle(ChatFormatting.RED));
                return 0;
            }
            ServerLevel sl = player.serverLevel();
            int lvl = d.getMajorPathLevel();
            switch (d.getAnimagusForm()) {
                case STAG -> {
                    player.removeEffect(ModEffects.SILENCE.get());
                    player.removeEffect(ModEffects.FRAILTY.get());
                    Vec3 dash = player.getLookAngle().scale(1.5 + lvl * 0.06);
                    player.setDeltaMovement(dash.x, 0.45, dash.z);
                    player.hurtMarked = true;
                    for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(7.0), x -> x != player && !isAlliedPack(x, player))) {
                        float dmg = e.getMobType() == MobType.UNDEAD ? 10.0f + lvl : 6.0f + lvl * 0.6f;
                        e.hurt(sl.damageSources().indirectMagic(player, player), dmg);
                        e.knockback(1.4, player.getX() - e.getX(), player.getZ() - e.getZ());
                    }
                    sl.sendParticles(ParticleTypes.END_ROD, player.getX(), player.getY() + 1.0, player.getZ(), 32, 0.8, 0.8, 0.8, 0.12);
                    player.displayClientMessage(Component.literal("🦌 ¡Embestida de Ciervo Blanco!").withStyle(ChatFormatting.AQUA), true);
                }
                case GRIM -> {
                    List<LivingEntity> prey = sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(32.0), e -> e != player && !isAlliedPack(e, player));
                    for (LivingEntity p : prey) p.addEffect(new MobEffectInstance(MobEffects.GLOWING, 300, 0));
                    player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 300, lvl >= 7 ? 2 : 1));
                    player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 300, 1));
                    player.displayClientMessage(Component.literal("🐕 [Rastro del Grim] " + prey.size() + " presas marcadas en 32 bloques.")
                            .withStyle(ChatFormatting.RED), true);
                }
                case CAT -> {
                    player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 300 + lvl * 20, 0));
                    player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 300, 2));
                    player.addEffect(new MobEffectInstance(MobEffects.JUMP, 300, 1));
                    player.displayClientMessage(Component.literal("🐈‍⬛ [Paso de Siete Vidas] Te fundes con las sombras.").withStyle(ChatFormatting.LIGHT_PURPLE), true);
                }
                case SALAMANDER -> {
                    player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 800, 0));
                    player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 800, 0));
                    for (LivingEntity foe : sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(5.5), e -> e != player && !isAlliedPack(e, player))) {
                        foe.setSecondsOnFire(6 + lvl / 2);
                        foe.addEffect(new MobEffectInstance(MobEffects.POISON, 120, 0));
                        foe.hurt(sl.damageSources().inFire(), 5.0f + lvl * 0.7f);
                    }
                    sl.sendParticles(ParticleTypes.FLAME, player.getX(), player.getY() + 0.6, player.getZ(), 35, 1.2, 0.5, 1.2, 0.06);
                    player.displayClientMessage(Component.literal("🦎 [Aliento de Salamandra] Exhalas fuego alquímico.").withStyle(ChatFormatting.GOLD), true);
                }
                case OWL -> {
                    Vec3 boost = player.getLookAngle().scale(1.5 + lvl * 0.05);
                    player.setDeltaMovement(boost);
                    player.hurtMarked = true;
                    player.resetFallDistance();
                    player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 800, 0));
                    player.displayClientMessage(Component.literal("🦉 [Picado Nocturno] Impulso silencioso y visión aguda.").withStyle(ChatFormatting.AQUA), true);
                }
            }
            awardAnimagusXp(player, 10f);
            return 1;
        }).orElse(0);
    }

    /**
     * Level 4 / 6 / 10: Summons allied animals of the player's EXACT Animagus species!
     * Count scales by Animagus Level: Lvl 4-5 -> 2 allies | Lvl 6-9 -> 4 allies | Lvl 10 -> 6 Alpha allies!
     */
    public static int summonSpeciesPack(ServerPlayer player, boolean alphaStampede) {
        return MagicDataProvider.get(player).map(d -> {
            int req = alphaStampede ? 10 : 4;
            if (d.getMajorPath() != MajorPath.ANIMAGUS || d.getMajorPathLevel() < req) {
                player.sendSystemMessage(Component.literal("Requiere Animago Nivel " + req + "+ para convocar tu manada/bandada.")
                        .withStyle(ChatFormatting.RED));
                return 0;
            }
            ServerLevel sl = player.serverLevel();
            int lvl = d.getMajorPathLevel();
            AnimagusForm form = d.getAnimagusForm();

            // Clear expired or excess previous summons from this witch so entities don't leak infinitely
            List<Mob> existing = sl.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(48.0),
                    m -> isAlliedPack(m, player));
            for (Mob old : existing) {
                old.discard();
            }

            int count = lvl >= 10 ? 6 : (lvl >= 6 ? 4 : 2);
            int durationTicks = 1200 + lvl * 120; // 60s to 120s
            long expireAt = sl.getGameTime() + durationTicks;
            double hp = (alphaStampede ? 48.0 : 24.0) + lvl * 2.5;

            for (int i = 0; i < count; i++) {
                double angle = (Math.PI * 2.0 * i) / count;
                double sx = player.getX() + Math.cos(angle) * 1.8;
                double sz = player.getZ() + Math.sin(angle) * 1.8;
                Mob ally = createSpeciesEntity(sl, form, player);
                if (ally == null) continue;

                ally.moveTo(sx, player.getY(), sz, player.getYRot(), 0f);
                ally.getPersistentData().putUUID(TAG_PACK_OWNER, player.getUUID());
                ally.getPersistentData().putLong(TAG_PACK_EXPIRE, expireAt);

                AttributeInstance maxHp = ally.getAttribute(Attributes.MAX_HEALTH);
                if (maxHp != null) {
                    maxHp.setBaseValue(hp);
                    ally.setHealth((float) hp);
                }
                ally.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, durationTicks, alphaStampede ? 2 : 1));
                ally.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, durationTicks, alphaStampede ? 2 : (lvl >= 6 ? 1 : 0)));
                ally.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, durationTicks, alphaStampede ? 1 : 0));
                if (alphaStampede) {
                    ally.addEffect(new MobEffectInstance(MobEffects.GLOWING, durationTicks, 0));
                }
                if (form == AnimagusForm.SALAMANDER) {
                    ally.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, durationTicks, 0));
                }
                sl.addFreshEntity(ally);
            }

            if (alphaStampede) {
                // Level 10 Sovereign Stampede shockwave around the Animagus!
                for (LivingEntity foe : sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(9.0),
                        e -> e != player && !isAlliedPack(e, player))) {
                    foe.hurt(sl.damageSources().indirectMagic(player, player), 15.0f);
                    foe.knockback(1.6, player.getX() - foe.getX(), player.getZ() - foe.getZ());
                }
                sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, player.getX(), player.getY() + 1.0, player.getZ(),
                        65, 2.0, 1.2, 2.0, 0.15);
                sl.playSound(null, player.blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.PLAYERS, 1.1f, 1.1f);
                player.sendSystemMessage(Component.literal("🐾 ¡ESTAMPA TOTÉMICA SOBERANA! Has convocado 6 ejemplares Alfa de tu especie!")
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            } else {
                sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, player.getX(), player.getY() + 1.0, player.getZ(),
                        32, 1.5, 0.8, 1.5, 0.08);
                sl.playSound(null, player.blockPosition(), SoundEvents.WOLF_HOWL, SoundSource.PLAYERS, 0.9f, 1.2f);
                player.sendSystemMessage(Component.literal("🐾 [Llamado de Especie] ¡" + count + " aliados de tu linaje animal acuden a tu lado!")
                        .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
            }

            awardAnimagusXp(player, alphaStampede ? 22f : 14f);
            return 1;
        }).orElse(0);
    }

    private static Mob createSpeciesEntity(ServerLevel sl, AnimagusForm form, ServerPlayer owner) {
        return switch (form) {
            case OWL -> {
                Parrot owl = EntityType.PARROT.create(sl);
                if (owl != null) {
                    owl.tame(owner);
                    owl.setCustomName(Component.literal("Búho Guardián de " + owner.getScoreboardName()).withStyle(ChatFormatting.AQUA));
                }
                yield owl;
            }
            case CAT -> {
                Cat cat = EntityType.CAT.create(sl);
                if (cat != null) {
                    cat.tame(owner);
                    cat.setCustomName(Component.literal("Pantera Sombría de " + owner.getScoreboardName()).withStyle(ChatFormatting.LIGHT_PURPLE));
                }
                yield cat;
            }
            case STAG -> {
                Horse stag = EntityType.HORSE.create(sl);
                if (stag != null) {
                    stag.tameWithName(owner);
                    stag.setCustomName(Component.literal("Ciervo Blanco de " + owner.getScoreboardName()).withStyle(ChatFormatting.GREEN));
                }
                yield stag;
            }
            case GRIM -> {
                Wolf grim = EntityType.WOLF.create(sl);
                if (grim != null) {
                    grim.tame(owner);
                    grim.setCustomName(Component.literal("Sabueso Grim de " + owner.getScoreboardName()).withStyle(ChatFormatting.RED));
                }
                yield grim;
            }
            case SALAMANDER -> {
                Axolotl sal = EntityType.AXOLOTL.create(sl);
                if (sal != null) {
                    sal.setCustomName(Component.literal("Salamandra Ígnea de " + owner.getScoreboardName()).withStyle(ChatFormatting.GOLD));
                }
                yield sal;
            }
        };
    }

    /**
     * Level 6+: Commands all summoned species allies (and tamed animals nearby) to pounce on the looked target!
     */
    public static int commandPackHunt(ServerPlayer player) {
        return MagicDataProvider.get(player).map(d -> {
            if (d.getMajorPath() != MajorPath.ANIMAGUS || d.getMajorPathLevel() < 6) {
                player.sendSystemMessage(Component.literal("Requiere Animago Nivel 6 (Orden de Caza Alfa).")
                        .withStyle(ChatFormatting.RED));
                return 0;
            }
            ServerLevel sl = player.serverLevel();
            Vec3 eye = player.getEyePosition();
            Vec3 look = player.getLookAngle();
            LivingEntity prey = sl.getEntitiesOfClass(LivingEntity.class,
                            player.getBoundingBox().expandTowards(look.scale(24.0)).inflate(1.2),
                            e -> e != player && e.isAlive() && !isAlliedPack(e, player))
                    .stream()
                    .filter(e -> e.getBoundingBox().inflate(0.4).clip(eye, eye.add(look.scale(24.0))).isPresent())
                    .min(Comparator.comparingDouble(e -> e.distanceToSqr(player)))
                    .orElse(null);

            if (prey == null) {
                player.displayClientMessage(Component.literal("Mira a una presa dentro de 24 bloques para ordenar el ataque.")
                        .withStyle(ChatFormatting.RED), true);
                return 0;
            }

            List<Mob> pack = sl.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(32.0),
                    m -> isAlliedPack(m, player) || (m instanceof TamableAnimal t && t.isOwnedBy(player)));
            if (pack.isEmpty()) {
                player.displayClientMessage(Component.literal("No tienes manada activa cerca. Usa /animago pack primero.")
                        .withStyle(ChatFormatting.YELLOW), true);
                return 0;
            }

            for (Mob member : pack) {
                member.setTarget(prey);
                Vec3 leap = prey.position().subtract(member.position()).normalize().scale(1.1);
                member.setDeltaMovement(leap.x, 0.38, leap.z);
                member.hurtMarked = true;
            }
            // Coordinated pack strike damage for non-combat passive species (Owl/Parrot, Stag/Horse, Cat)
            float packStrike = Math.min(18.0f, pack.size() * (2.5f + d.getMajorPathLevel() * 0.25f));
            prey.hurt(sl.damageSources().indirectMagic(player, player), packStrike);
            sl.sendParticles(ParticleTypes.CRIT, prey.getX(), prey.getY() + 1.0, prey.getZ(), 25, 0.5, 0.6, 0.5, 0.15);
            player.displayClientMessage(Component.literal("🐾 ¡Tu manada (" + pack.size() + ") se abalanza sobre "
                            + prey.getDisplayName().getString() + "!")
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);
            awardAnimagusXp(player, 12f);
            return 1;
        }).orElse(0);
    }

    /**
     * Level 8+: Totemic Pulse — heals, cleanses, and empowers all pack animals, familiars, and allies in 16 blocks.
     */
    public static int totemicPulse(ServerPlayer player) {
        return MagicDataProvider.get(player).map(d -> {
            if (d.getMajorPath() != MajorPath.ANIMAGUS || d.getMajorPathLevel() < 8) {
                player.sendSystemMessage(Component.literal("Requiere Animago Nivel 8 (Vínculo Totémico).")
                        .withStyle(ChatFormatting.RED));
                return 0;
            }
            ServerLevel sl = player.serverLevel();
            int buffed = 0;
            for (LivingEntity ally : sl.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(16.0),
                    e -> e == player || isAlliedPack(e, player) || e instanceof Animal || e instanceof ServerPlayer)) {
                ally.removeEffect(MobEffects.POISON);
                ally.removeEffect(MobEffects.WITHER);
                ally.removeEffect(ModEffects.ROOTED.get());
                ally.heal(10.0f);
                ally.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 1200, 1));
                ally.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 300, 1));
                ally.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400, 1));
                buffed++;
            }
            sl.sendParticles(ParticleTypes.HEART, player.getX(), player.getY() + 1.2, player.getZ(), 18, 1.5, 0.8, 1.5, 0.05);
            sl.playSound(null, player.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.0f, 1.25f);
            player.sendSystemMessage(Component.literal("🌿 [Vínculo Totémico] Energía salvaje revitaliza a " + buffed + " aliados y criaturas.")
                    .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
            awardAnimagusXp(player, 15f);
            return 1;
        }).orElse(0);
    }

    public static boolean isAlliedPack(Entity entity, ServerPlayer owner) {
        return entity != null && entity.getPersistentData().hasUUID(TAG_PACK_OWNER)
                && entity.getPersistentData().getUUID(TAG_PACK_OWNER).equals(owner.getUUID());
    }

    /**
     * Periodic tick maintenance for summoned pack members (escort follow & clean expiration).
     */
    public static void tickSummonedPack(ServerPlayer owner) {
        ServerLevel sl = owner.serverLevel();
        long now = sl.getGameTime();
        List<Mob> pack = sl.getEntitiesOfClass(Mob.class, owner.getBoundingBox().inflate(48.0),
                m -> isAlliedPack(m, owner));
        for (Mob member : pack) {
            long exp = member.getPersistentData().getLong(TAG_PACK_EXPIRE);
            if (exp > 0 && now > exp) {
                sl.sendParticles(ParticleTypes.POOF, member.getX(), member.getY() + 0.5, member.getZ(), 8, 0.2, 0.2, 0.2, 0.02);
                member.discard();
                continue;
            }
            if (member.distanceToSqr(owner) > 16.0 * 16.0) {
                member.teleportTo(owner.getX() + (sl.random.nextDouble() - 0.5) * 2.5,
                        owner.getY(), owner.getZ() + (sl.random.nextDouble() - 0.5) * 2.5);
            } else if (member.getTarget() == null && member.distanceToSqr(owner) > 4.5 * 4.5) {
                member.getNavigation().moveTo(owner, 1.25);
            }
            if (owner.getLastHurtMob() != null && owner.getLastHurtMob().isAlive() && owner.getLastHurtMob() != member) {
                member.setTarget(owner.getLastHurtMob());
            }
        }
    }
}
