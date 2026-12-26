package com.brianchirinos.witcheryexpansion.event;

import com.brianchirinos.witcheryexpansion.WitcheryExpansion;
import com.brianchirinos.witcheryexpansion.effect.ModEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Runtime handlers for Tanda 1 custom brew effects (Water Strider, Cool Feet, Auto-Pickup,
 * Step Up, Easy Glide, Feather Crops, Safe Feast, Insight Sip, Pocket Mend, Restful Mind,
 * Damage Echo, and Shadow Glide).
 */
@Mod.EventBusSubscriber(modid = WitcheryExpansion.MOD_ID)
public final class BrewEffectsHandler {
    private BrewEffectsHandler() {
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Player player = event.player;
        Level level = player.level();

        // Easy Glide: gentle gliding while falling when not sneaking
        if (player.hasEffect(ModEffects.EASY_GLIDE.get())
                && !player.onGround()
                && !player.isInWater()
                && !player.isShiftKeyDown()
                && player.getDeltaMovement().y < -0.12D) {
            Vec3 look = player.getLookAngle();
            Vec3 vel = player.getDeltaMovement();
            player.setDeltaMovement(
                    vel.x * 0.92D + look.x * 0.04D,
                    Math.max(-0.12D, vel.y * 0.6D),
                    vel.z * 0.92D + look.z * 0.04D
            );
            player.fallDistance = 0.0F;
        }

        if (level.isClientSide || !(player instanceof ServerPlayer sp)) return;
        ServerLevel sl = sp.serverLevel();

        // Water Strider: walk over water (sneak to dive)
        if (sp.hasEffect(ModEffects.WATER_STRIDER.get()) && !sp.isShiftKeyDown()) {
            BlockPos below = BlockPos.containing(sp.getX(), sp.getY() - 0.15D, sp.getZ());
            if (sl.getBlockState(below).is(Blocks.WATER) && sl.getBlockState(below.above()).isAir()) {
                Vec3 v = sp.getDeltaMovement();
                if (v.y < 0.0D) {
                    sp.setDeltaMovement(v.x, 0.0D, v.z);
                    sp.setOnGround(true);
                    sp.fallDistance = 0.0F;
                    sp.hurtMarked = true;
                }
                if (sp.tickCount % 3 == 0) {
                    sl.sendParticles(ParticleTypes.SPLASH, sp.getX(), sp.getY() + 0.05D, sp.getZ(), 2, 0.25D, 0.02D, 0.25D, 0.01D);
                }
            }
            if (sp.isInWater() && sp.getDeltaMovement().y >= -0.05D) {
                Vec3 v = sp.getDeltaMovement();
                sp.setDeltaMovement(v.x, 0.12D, v.z);
                sp.hurtMarked = true;
            }
        }

        // Cool Feet: turn lava beneath feet into temporary frosted-style basalt/obsidian crust
        if (sp.hasEffect(ModEffects.COOL_FEET.get()) && !sp.isShiftKeyDown()) {
            BlockPos center = BlockPos.containing(sp.getX(), sp.getY() - 0.2D, sp.getZ());
            for (BlockPos p : BlockPos.betweenClosed(center.offset(-1, 0, -1), center.offset(1, 0, 1))) {
                BlockState st = sl.getBlockState(p);
                if (st.is(Blocks.LAVA) && sl.getFluidState(p).isSource() && sl.getBlockState(p.above()).isAir()) {
                    sl.setBlockAndUpdate(p, Blocks.OBSIDIAN.defaultBlockState());
                    sl.sendParticles(ParticleTypes.SMOKE, p.getX() + 0.5D, p.getY() + 1.05D, p.getZ() + 0.5D, 3, 0.2D, 0.05D, 0.2D, 0.01D);
                }
            }
        }

        // Shadow Glide: subtle smoke trail
        if (sp.hasEffect(ModEffects.SHADOW_GLIDE.get()) && sp.tickCount % 2 == 0) {
            sl.sendParticles(ParticleTypes.SMOKE, sp.getX(), sp.getY() + 0.2D, sp.getZ(), 2, 0.2D, 0.05D, 0.2D, 0.01D);
        }

        // Pocket Mend: +1 durability every 5 seconds (100 ticks) on held item
        if (sp.hasEffect(ModEffects.POCKET_MEND.get()) && sp.tickCount % 100 == 0) {
            ItemStack main = sp.getMainHandItem();
            if (!main.isEmpty() && main.isDamaged()) {
                main.setDamageValue(Math.max(0, main.getDamageValue() - 1));
            }
        }

        // Safe Feast: neutralize poison, hunger, nausea while active
        if (sp.hasEffect(ModEffects.SAFE_FEAST.get())) {
            sp.removeEffect(MobEffects.HUNGER);
            sp.removeEffect(MobEffects.POISON);
            sp.removeEffect(MobEffects.CONFUSION);
        }

        // Restful Mind: reset insomnia periodically
        if (sp.hasEffect(ModEffects.RESTFUL_MIND.get()) && sp.tickCount % 200 == 0) {
            sp.resetStat(Stats.CUSTOM.get(Stats.TIME_SINCE_REST));
        }
    }

    @SubscribeEvent
    public static void onFarmlandTrample(BlockEvent.FarmlandTrampleEvent event) {
        if (event.getEntity() instanceof Player player && player.hasEffect(ModEffects.FEATHER_CROPS.get())) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent event) {
        Player player = event.getPlayer();
        if (!(player instanceof ServerPlayer sp)) return;
        ServerLevel sl = sp.serverLevel();

        // Insight Sip: bonus XP on mining
        if (sp.hasEffect(ModEffects.INSIGHT_SIP.get()) && event.getExpToDrop() > 0) {
            event.setExpToDrop(Math.round(event.getExpToDrop() * 1.5F));
        }

        // Auto-Pickup: send drops straight into inventory when mining
        if (sp.hasEffect(ModEffects.AUTO_PICKUP.get()) && !sp.isCreative()) {
            BlockState state = event.getState();
            BlockPos pos = event.getPos();
            var drops = net.minecraft.world.level.block.Block.getDrops(state, sl, pos,
                    sl.getBlockEntity(pos), sp, sp.getMainHandItem());
            if (!drops.isEmpty()) {
                event.setCanceled(true);
                sl.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                if (event.getExpToDrop() > 0) {
                    sl.addFreshEntity(new ExperienceOrb(sl, pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D,
                            event.getExpToDrop()));
                }
                for (ItemStack drop : drops) {
                    if (!sp.getInventory().add(drop)) {
                        net.minecraft.world.level.block.Block.popResource(sl, pos, drop);
                    }
                }
                sp.getMainHandItem().mineBlock(sl, state, pos, sp);
            }
        }
    }

    @SubscribeEvent
    public static void onXpDrop(LivingExperienceDropEvent event) {
        Player attacker = event.getAttackingPlayer();
        if (attacker != null && attacker.hasEffect(ModEffects.INSIGHT_SIP.get())) {
            event.setDroppedExperience(Math.round(event.getDroppedExperience() * 1.5F));
        }
    }

    @SubscribeEvent
    public static void onLivingChangeTarget(LivingChangeTargetEvent event) {
        if (event.getEntity() instanceof Phantom && event.getNewTarget() instanceof Player player) {
            if (player.hasEffect(ModEffects.RESTFUL_MIND.get())) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide) return;

        // Damage Echo: reflect the next incoming melee hit and consume effect
        if (victim.hasEffect(ModEffects.DAMAGE_ECHO.get())
                && event.getSource().getEntity() instanceof LivingEntity attacker
                && attacker != victim) {
            float reflected = Math.min(16.0F, event.getAmount());
            attacker.hurt(victim.level().damageSources().indirectMagic(victim, victim), reflected);
            victim.removeEffect(ModEffects.DAMAGE_ECHO.get());
            event.setAmount(event.getAmount() * 0.25F);
            victim.level().playSound(null, victim.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1.0F, 1.5F);
            if (victim.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.ENCHANTED_HIT, attacker.getX(), attacker.getY() + 1.0D, attacker.getZ(),
                        16, 0.3D, 0.4D, 0.3D, 0.1D);
            }
        }
    }
}
