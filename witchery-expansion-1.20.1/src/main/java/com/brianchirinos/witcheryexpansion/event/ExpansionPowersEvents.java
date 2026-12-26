package com.brianchirinos.witcheryexpansion.event;

import com.brianchirinos.witcheryexpansion.WitcheryExpansion;
import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/**
 * Ported 1.7.10 powers integrated natively into Witchery Expansion 1.20.1:
 * - Baba Yaga Mobile Power Source (passive ritual/infusion energy reserve for nature_baba_yaga witches)
 * - CreaturePowerFrost (frost trail & chilling aura when using Frost/Light infusion or high Frost affinity)
 * - CreaturePowerIronGolem (heavy knockback & brief iron skin on combat with Overworld/Golem power)
 */
@Mod.EventBusSubscriber(modid = WitcheryExpansion.MOD_ID)
public final class ExpansionPowersEvents {
    private ExpansionPowersEvents() {
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) return;
        if (!(event.player instanceof ServerPlayer sp)) return;
        ServerLevel sl = sp.serverLevel();

        MagicDataProvider.get(sp).ifPresent(data -> {
            // Baba Yaga Mobile Power Source: regenerates infusion energy away from altars (4000-style portable reserve)
            if (data.hasSkill("nature_baba_yaga") && sp.tickCount % 40 == 0) {
                float cur = data.getInfusionEnergy();
                float max = data.getMaxInfusionEnergy();
                if (cur < max) {
                    data.setInfusionEnergy(Math.min(max, cur + 2.5f));
                }
            }

            // CreaturePowerFrost passive trail: if Frost affinity >= 45 (or holding frost-aligned infusion/spell)
            if (data.getAffinity(com.brianchirinos.witcheryexpansion.progression.Affinity.FROST) >= 45f
                    && sp.isShiftKeyDown()
                    && sp.onGround()
                    && sp.tickCount % 6 == 0) {
                BlockPos feet = sp.blockPosition();
                BlockState state = sl.getBlockState(feet);
                if (state.isAir() && Blocks.SNOW.defaultBlockState().canSurvive(sl, feet)) {
                    float temp = sl.getBiome(feet).value().getBaseTemperature();
                    if (temp < 1.6f) {
                        sl.setBlockAndUpdate(feet, Blocks.SNOW.defaultBlockState());
                    }
                }
            }
        });
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        if (event.getEntity().level().isClientSide) return;
        if (!(event.getSource().getEntity() instanceof ServerPlayer attacker)) return;
        LivingEntity victim = event.getEntity();
        ServerLevel sl = attacker.serverLevel();

        MagicDataProvider.get(attacker).ifPresent(data -> {
            // CreaturePowerFrost active pulse on sneak-hit (cooldown 6s)
            if (data.getAffinity(com.brianchirinos.witcheryexpansion.progression.Affinity.FROST) >= 45f
                    && attacker.isShiftKeyDown()) {
                long now = sl.getGameTime();
                if (now >= attacker.getPersistentData().getLong("WITCFrostPulseCd")) {
                    attacker.getPersistentData().putLong("WITCFrostPulseCd", now + 120L);
                    List<LivingEntity> nearby = sl.getEntitiesOfClass(LivingEntity.class,
                            new AABB(attacker.blockPosition()).inflate(4.0, 2.0, 4.0), e -> e != attacker && e.isAlive());
                    for (LivingEntity t : nearby) {
                        t.setTicksFrozen(Math.max(t.getTicksFrozen(), 160));
                        t.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120, 1));
                    }
                    sl.sendParticles(ParticleTypes.SNOWFLAKE, attacker.getX(), attacker.getY() + 0.8, attacker.getZ(),
                            24, 2.0, 0.5, 2.0, 0.03);
                    sl.playSound(null, attacker.blockPosition(), SoundEvents.POWDER_SNOW_STEP, SoundSource.PLAYERS, 1.0f, 0.7f);
                }
            }

            // CreaturePowerIronGolem heavy slam on Overworld infusion + sneak-hit (cooldown 8s)
            if ("overworld".equals(data.getInfusionType()) && attacker.isShiftKeyDown()) {
                long now = sl.getGameTime();
                if (now >= attacker.getPersistentData().getLong("WITCGolemSlamCd")) {
                    attacker.getPersistentData().putLong("WITCGolemSlamCd", now + 160L);
                    victim.setDeltaMovement(victim.getDeltaMovement().add(0.0, 0.55, 0.0));
                    victim.hurtMarked = true;
                    attacker.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 80, 0));
                    sl.sendParticles(ParticleTypes.CRIT, victim.getX(), victim.getY() + 1.0, victim.getZ(),
                            14, 0.4, 0.4, 0.4, 0.08);
                    sl.playSound(null, attacker.blockPosition(), SoundEvents.IRON_GOLEM_ATTACK, SoundSource.PLAYERS, 0.9f, 0.9f);
                }
            }
        });
    }
}
