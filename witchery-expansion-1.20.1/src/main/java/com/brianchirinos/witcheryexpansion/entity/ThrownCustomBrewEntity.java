package com.brianchirinos.witcheryexpansion.entity;

import com.brianchirinos.witcheryexpansion.brewing.BrewDispersalType;
import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.effect.ModEffects;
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
        MobEffect effect = resolveEffect(CustomBrewFlaskItem.getEffectId(stack));
        float powerMult = 1.0f;
        if (getOwner() instanceof Player p) {
            powerMult += MagicDataProvider.get(p).map(d -> d.getBrewPowerBonus()).orElse(0f);
        }

        int duration = Math.round(240 * powerMult);
        int amp = powerMult >= 1.35f ? 1 : 0;

        switch (dispersal) {
            case CHAIN -> {
                List<LivingEntity> targets = sl.getEntitiesOfClass(LivingEntity.class,
                        new AABB(blockPosition()).inflate(8.0), e -> e != getOwner() && e.isAlive());
                targets.sort(Comparator.comparingDouble(e -> e.distanceToSqr(this)));
                double px = getX(), py = getY(), pz = getZ();
                int count = 0;
                for (LivingEntity t : targets) {
                    if (count++ >= 5) break;
                    t.addEffect(new MobEffectInstance(effect, duration, amp));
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
            }
            case MANTLE -> {
                LivingEntity recipient = getOwner() instanceof LivingEntity l ? l : null;
                if (recipient != null) {
                    recipient.getPersistentData().putString("WITCMantleEffect", CustomBrewFlaskItem.getEffectId(stack));
                    recipient.getPersistentData().putLong("WITCMantleExpire", sl.getGameTime() + 1200L);
                    sl.sendParticles(ParticleTypes.WITCH, recipient.getX(), recipient.getY() + 1.0, recipient.getZ(),
                            28, 0.6, 0.8, 0.6, 0.05);
                    if (recipient instanceof Player p) {
                        p.displayClientMessage(Component.literal("¡Un Manto Alquímico de represalia envuelve tu cuerpo (60s)!")
                                .withStyle(ChatFormatting.DARK_PURPLE), true);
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
                    victim.addEffect(new MobEffectInstance(effect, Math.round(duration * 1.25f), amp));
                }
            }
        }

        sl.playSound(null, blockPosition(), SoundEvents.SPLASH_POTION_BREAK, SoundSource.PLAYERS, 1.0f, 1.0f);
        discard();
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
