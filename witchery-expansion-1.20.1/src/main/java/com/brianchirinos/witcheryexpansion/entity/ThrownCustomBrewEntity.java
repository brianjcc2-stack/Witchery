package com.brianchirinos.witcheryexpansion.entity;

import com.brianchirinos.witcheryexpansion.brewing.BrewDispersalType;
import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.effect.ModEffects;
import com.brianchirinos.witcheryexpansion.event.BrewEffectsHandler;
import com.brianchirinos.witcheryexpansion.item.CustomBrewFlaskItem;
import com.brianchirinos.witcheryexpansion.item.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Comparator;
import java.util.List;

/**
 * Splash custom cauldron brew projectile executing DispersalChain, DispersalMantle, and DispersalSpirit!
 */
public class ThrownCustomBrewEntity extends ThrowableItemProjectile {
    public ThrownCustomBrewEntity(EntityType<? extends ThrownCustomBrewEntity> type, Level level) {
        super(type, level);
    }

    public ThrownCustomBrewEntity(Level level, LivingEntity thrower) {
        super(ModEntities.CUSTOM_BREW.get(), thrower, level);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.CUSTOM_BREW_FLASK.get();
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (level().isClientSide || !(level() instanceof ServerLevel sl)) return;

        ItemStack stack = getItem();
        BrewDispersalType dispersal = CustomBrewFlaskItem.getDispersal(stack);
        String effectId = CustomBrewFlaskItem.getEffectId(stack);
        boolean isSpecialAction = effectId.startsWith("action:");
        String actionName = isSpecialAction ? effectId.substring("action:".length()) : "";
        MobEffect effect = isSpecialAction ? null : resolveEffect(effectId);
        float powerMult = 1.0f;
        if (getOwner() instanceof Player p) {
            powerMult += MagicDataProvider.get(p).map(d -> d.getBrewPowerBonus()).orElse(0f);
        }

        int duration = Math.min(1800, Math.round(240 * powerMult * CustomBrewFlaskItem.getDurationMultiplier(stack)));
        int amp = Math.min(2, (powerMult >= 1.35f ? 1 : 0) + CustomBrewFlaskItem.getStrengthBonus(stack));

        // Always execute instant world/utility/troll splash behavior (even without entities nearby!)
        if (!isSpecialAction) {
            com.brianchirinos.witcheryexpansion.event.TrollAndUtilityBrewEvents.onInstantBrewImpact(
                    sl, blockPosition(), effectId, getOwner() instanceof LivingEntity o ? o : null, amp);
        }

        switch (dispersal) {
            case CHAIN -> {
                List<LivingEntity> targets = sl.getEntitiesOfClass(LivingEntity.class,
                        new AABB(blockPosition()).inflate(8.0), e -> e != getOwner() && e.isAlive());
                targets.sort(Comparator.comparingDouble(e -> e.distanceToSqr(this)));
                double px = getX(), py = getY(), pz = getZ();
                int count = 0;
                for (LivingEntity t : targets) {
                    if (count++ >= 5) break;
                    if (isSpecialAction) {
                        applyBrewAction(sl, actionName, t, getOwner() instanceof LivingEntity o ? o : null, duration, amp);
                    } else {
                        applyEffectWithAttribution(t, effect, duration, amp, getOwner());
                    }
                    for (int s = 0; s < 5; s++) {
                        double f = s / 5.0;
                        sl.sendParticles(ParticleTypes.ENCHANTED_HIT,
                                px + (t.getX() - px) * f, py + (t.getY() + 0.8 - py) * f, pz + (t.getZ() - pz) * f,
                                2, 0.05, 0.05, 0.05, 0.01);
                    }
                    px = t.getX();
                    py = t.getY() + 0.8;
                    pz = t.getZ();
                }
                if (isSpecialAction && targets.isEmpty() && getOwner() instanceof LivingEntity self) {
                    applyBrewAction(sl, actionName, self, self, duration, amp);
                }
            }
            case MANTLE -> {
                LivingEntity recipient = getOwner() instanceof LivingEntity l ? l : null;
                if (recipient != null) {
                    if (isSpecialAction && ("coven_call".equals(actionName) || "regrowth".equals(actionName)
                            || "shadow_fade".equals(actionName) || "doppelganger".equals(actionName))) {
                        applyBrewAction(sl, actionName, recipient, recipient, duration, amp);
                    } else {
                        recipient.getPersistentData().putString("WITCMantleEffect", effectId);
                        recipient.getPersistentData().putLong("WITCMantleExpire", sl.getGameTime() + 1200L);
                        sl.sendParticles(ParticleTypes.WITCH, recipient.getX(), recipient.getY() + 1.0, recipient.getZ(),
                                28, 0.6, 0.8, 0.6, 0.05);
                        if (recipient instanceof Player p) {
                            p.displayClientMessage(Component.literal("¡Un Manto Alquímico de represalia envuelve tu cuerpo (60s)!")
                                    .withStyle(ChatFormatting.DARK_PURPLE), true);
                        }
                    }
                }
            }
            case SPIRIT -> {
                List<LivingEntity> enemies = sl.getEntitiesOfClass(LivingEntity.class,
                        new AABB(blockPosition()).inflate(14.0), e -> e != getOwner() && e.isAlive());
                enemies.sort(Comparator.comparingDouble(e -> e.distanceToSqr(this)));
                for (int i = 0; i < Math.min(2, enemies.size()); i++) {
                    LivingEntity victim = enemies.get(i);
                    sl.sendParticles(ParticleTypes.SOUL, victim.getX(), victim.getY() + 1.0, victim.getZ(),
                            18, 0.4, 0.6, 0.4, 0.04);
                    if (isSpecialAction) {
                        applyBrewAction(sl, actionName, victim, getOwner() instanceof LivingEntity o ? o : null, Math.round(duration * 1.25f), amp);
                    } else {
                        applyEffectWithAttribution(victim, effect, Math.round(duration * 1.25f), amp, getOwner());
                    }
                }
                if (isSpecialAction && enemies.isEmpty() && getOwner() instanceof LivingEntity self) {
                    applyBrewAction(sl, actionName, self, self, duration, amp);
                }
            }
        }

        sl.playSound(null, blockPosition(), SoundEvents.SPLASH_POTION_BREAK, SoundSource.PLAYERS, 1.0f, 1.0f);
        discard();
    }

    public static void applyBrewAction(ServerLevel sl, String action, LivingEntity target,
                                       LivingEntity caster, int duration, int amp) {
        switch (action) {
            case "amnesia" -> {
                if (target instanceof net.minecraft.world.entity.Mob mob) {
                    mob.setTarget(null);
                    mob.setLastHurtByMob(null);
                }
                target.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.CONFUSION, duration, amp));
                target.addEffect(new MobEffectInstance(ModEffects.PACIFIED.get(), duration, amp));
                sl.sendParticles(ParticleTypes.END_ROD, target.getX(), target.getY() + 1.2, target.getZ(), 14, 0.3, 0.3, 0.3, 0.03);
            }
            case "blood_boil" -> {
                target.setSecondsOnFire(4 + amp * 2);
                target.hurt(sl.damageSources().indirectMagic(caster, caster), 6.0f + amp * 3.0f);
                sl.sendParticles(ParticleTypes.FLAME, target.getX(), target.getY() + 0.9, target.getZ(), 18, 0.3, 0.5, 0.3, 0.04);
            }
            case "corrosion" -> {
                target.addEffect(new MobEffectInstance(ModEffects.BRITTLE.get(), duration, amp + 1));
                target.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.WEAKNESS, duration, amp));
                target.hurt(sl.damageSources().indirectMagic(caster, caster), 4.0f + amp * 2.0f);
                sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, target.getX(), target.getY() + 1.0, target.getZ(), 16, 0.35, 0.45, 0.35, 0.02);
            }
            case "coven_call" -> {
                if (caster instanceof net.minecraft.server.level.ServerPlayer sp) {
                    int count = MagicDataProvider.get(sp).map(d -> Math.min(d.getRecruitedCovenCount(), 2 + amp)).orElse(0);
                    if (count <= 0) count = 1;
                    for (int i = 0; i < count; i++) {
                        CovenSisterEntity sister = ModEntities.COVEN_SISTER.get().create(sl);
                        if (sister != null) {
                            sister.setSisterArchetype(i % 6);
                            sister.bindToWitch(sp);
                            sister.moveTo(sp.getX() + (i - 0.5) * 1.6, sp.getY(), sp.getZ() + 1.2, sp.getYRot(), 0f);
                            sl.addFreshEntity(sister);
                        }
                    }
                    sp.displayClientMessage(Component.literal("✦ ¡El Aquelarre responde a tu llamado (" + count + ")!")
                            .withStyle(ChatFormatting.LIGHT_PURPLE), true);
                }
            }
            case "dimensional_lock" -> {
                target.addEffect(new MobEffectInstance(ModEffects.ETHEREAL_CHAINS.get(), duration, amp + 1));
                target.addEffect(new MobEffectInstance(ModEffects.ROOTED.get(), duration / 2, amp));
                target.addEffect(new MobEffectInstance(ModEffects.SILENCE.get(), duration, amp));
                sl.sendParticles(ParticleTypes.PORTAL, target.getX(), target.getY() + 1.0, target.getZ(), 24, 0.5, 0.7, 0.5, 0.05);
            }
            case "doppelganger" -> {
                LivingEntity owner = caster != null ? caster : target;
                MirrorCloneEntity clone = ModEntities.MIRROR_CLONE.get().create(sl);
                if (clone != null) {
                    clone.moveTo(owner.getX() + 1.0, owner.getY(), owner.getZ() + 1.0, owner.getYRot(), owner.getXRot());
                    clone.setCustomName(Component.literal("Reflejo de " + owner.getScoreboardName()));
                    sl.addFreshEntity(clone);
                }
                sl.sendParticles(ParticleTypes.CLOUD, owner.getX(), owner.getY() + 1.0, owner.getZ(), 20, 0.5, 0.7, 0.5, 0.04);
            }
            case "life_drain" -> {
                float dmg = 6.0f + amp * 3.0f;
                target.hurt(sl.damageSources().indirectMagic(caster, caster), dmg);
                if (caster != null) caster.heal(dmg * 0.75f);
                sl.sendParticles(ParticleTypes.HEART, target.getX(), target.getY() + 1.2, target.getZ(), 6, 0.25, 0.3, 0.25, 0.02);
            }
            case "regrowth" -> {
                target.heal(6.0f + amp * 4.0f);
                target.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.REGENERATION, duration, amp));
                target.removeEffect(net.minecraft.world.effect.MobEffects.POISON);
                target.removeEffect(net.minecraft.world.effect.MobEffects.WITHER);
                net.minecraft.core.BlockPos center = target.blockPosition();
                for (net.minecraft.core.BlockPos bp : net.minecraft.core.BlockPos.betweenClosed(center.offset(-3, -1, -3), center.offset(3, 1, 3))) {
                    net.minecraft.world.level.block.state.BlockState st = sl.getBlockState(bp);
                    if (st.getBlock() instanceof net.minecraft.world.level.block.BonemealableBlock grow
                            && grow.isValidBonemealTarget(sl, bp, st, false)) {
                        grow.performBonemeal(sl, sl.random, bp, st);
                    }
                }
                sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, target.getX(), target.getY() + 1.0, target.getZ(), 20, 1.0, 0.5, 1.0, 0.02);
            }
            case "shadow_fade" -> {
                target.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.INVISIBILITY, duration, 0));
                target.addEffect(new MobEffectInstance(ModEffects.SHADOW_GLIDE.get(), duration, amp));
                target.addEffect(new MobEffectInstance(ModEffects.PHASE_WALK.get(), duration / 2, 0));
                sl.sendParticles(ParticleTypes.LARGE_SMOKE, target.getX(), target.getY() + 1.0, target.getZ(), 22, 0.5, 0.8, 0.5, 0.02);
            }
            case "soul_link" -> {
                target.addEffect(new MobEffectInstance(ModEffects.VOODOO_LINK.get(), duration, amp));
                target.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.GLOWING, duration, 0));
                sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, target.getX(), target.getY() + 1.0, target.getZ(), 16, 0.3, 0.5, 0.3, 0.03);
            }
            case "soul_stun" -> {
                target.addEffect(new MobEffectInstance(ModEffects.ROOTED.get(), Math.max(60, duration / 2), 1));
                target.addEffect(new MobEffectInstance(ModEffects.SILENCE.get(), Math.max(60, duration / 2), 0));
                target.addEffect(new MobEffectInstance(net.minecraft.world.effect.MobEffects.BLINDNESS, 80, 0));
                sl.sendParticles(ParticleTypes.SOUL, target.getX(), target.getY() + 1.2, target.getZ(), 18, 0.4, 0.4, 0.4, 0.04);
            }
            case "soul_swap" -> {
                if (caster != null && caster != target) {
                    double cx = caster.getX(), cy = caster.getY(), cz = caster.getZ();
                    double tx = target.getX(), ty = target.getY(), tz = target.getZ();
                    caster.teleportTo(tx, ty, tz);
                    target.teleportTo(cx, cy, cz);
                    sl.sendParticles(ParticleTypes.REVERSE_PORTAL, cx, cy + 1.0, cz, 20, 0.4, 0.6, 0.4, 0.05);
                    sl.sendParticles(ParticleTypes.REVERSE_PORTAL, tx, ty + 1.0, tz, 20, 0.4, 0.6, 0.4, 0.05);
                    sl.playSound(null, target.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0f, 1.1f);
                }
            }
            case "spectral_thief" -> {
                if (caster != null && target != caster) {
                    var active = List.copyOf(target.getActiveEffects());
                    for (MobEffectInstance eff : active) {
                        if (eff.getEffect().isBeneficial()) {
                            target.removeEffect(eff.getEffect());
                            caster.addEffect(new MobEffectInstance(eff.getEffect(), Math.min(eff.getDuration(), 600), eff.getAmplifier()));
                            break;
                        }
                    }
                    sl.sendParticles(ParticleTypes.ENCHANT, target.getX(), target.getY() + 1.0, target.getZ(), 20, 0.4, 0.5, 0.4, 0.06);
                }
            }
            case "spirit_flame" -> {
                target.setSecondsOnFire(5 + amp * 2);
                target.hurt(sl.damageSources().indirectMagic(caster, caster), 7.0f + amp * 3.0f);
                sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, target.getX(), target.getY() + 1.0, target.getZ(), 24, 0.4, 0.6, 0.4, 0.05);
                sl.playSound(null, target.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.8f, 1.2f);
            }
            default -> target.addEffect(new MobEffectInstance(ModEffects.FRAILTY.get(), duration, amp));
        }
    }

    public static void applyEffectWithAttribution(LivingEntity target, MobEffect effect, int duration, int amp,
                                                  net.minecraft.world.entity.Entity caster) {
        if (effect == ModEffects.DELAYED_HEX.get()) {
            BrewEffectsHandler.tagHexCaster(target, caster);
        } else if (effect == ModEffects.SIREN_SONG.get()) {
            BrewEffectsHandler.tagSirenSource(target, caster);
        }
        target.addEffect(new MobEffectInstance(effect, duration, amp));
    }

    public static MobEffect resolveEffect(String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        if (rl != null && ForgeRegistries.MOB_EFFECTS.containsKey(rl)) {
            MobEffect found = ForgeRegistries.MOB_EFFECTS.getValue(rl);
            if (found != null) return found;
        }
        return ModEffects.FRAILTY.get();
    }
}
