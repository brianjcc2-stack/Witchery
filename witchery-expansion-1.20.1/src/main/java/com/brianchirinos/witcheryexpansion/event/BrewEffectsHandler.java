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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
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

        // Creature Truce: reset insomnia periodically so Phantoms won't spawn/target
        if (sp.hasEffect(ModEffects.CREATURE_TRUCE.get()) && sp.tickCount % 200 == 0) {
            sp.resetStat(Stats.CUSTOM.get(Stats.TIME_SINCE_REST));
        }

        // Fast Swim: bubble trail
        if (sp.hasEffect(ModEffects.FAST_SWIM.get()) && sp.isInWater() && sp.tickCount % 3 == 0) {
            sl.sendParticles(ParticleTypes.BUBBLE, sp.getX(), sp.getY() + 0.5D, sp.getZ(), 3, 0.25D, 0.2D, 0.25D, 0.02D);
        }

        // Lead Weight: yank airborne entities downward
        if (sp.hasEffect(ModEffects.LEAD_WEIGHT.get()) && !sp.onGround() && sp.getDeltaMovement().y > -0.6D) {
            Vec3 v = sp.getDeltaMovement();
            sp.setDeltaMovement(v.x * 0.85D, Math.min(v.y, -0.45D), v.z * 0.85D);
            sp.hurtMarked = true;
        }

        // Shadow Blink: crouch while looking at an entity within 12m to blink behind it
        if (sp.hasEffect(ModEffects.SHADOW_BLINK.get()) && sp.isShiftKeyDown()
                && sp.getPersistentData().getLong("WITCShadowBlinkCd") <= sl.getGameTime()) {
            LivingEntity lookTarget = com.brianchirinos.witcheryexpansion.symbology.SymbologyRegistry.raycastLiving(sp, 12.0D);
            if (lookTarget != null && lookTarget != sp) {
                Vec3 behind = lookTarget.position().subtract(lookTarget.getLookAngle().multiply(1.5, 0, 1.5));
                sl.sendParticles(ParticleTypes.LARGE_SMOKE, sp.getX(), sp.getY() + 1.0D, sp.getZ(), 18, 0.3D, 0.5D, 0.3D, 0.04D);
                sp.teleportTo(behind.x, lookTarget.getY(), behind.z);
                sl.sendParticles(ParticleTypes.LARGE_SMOKE, sp.getX(), sp.getY() + 1.0D, sp.getZ(), 18, 0.3D, 0.5D, 0.3D, 0.04D);
                sl.playSound(null, sp.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.7F, 1.4F);
                sp.getPersistentData().putLong("WITCShadowBlinkCd", sl.getGameTime() + 60L);
            }
        }

        // Glow Aura: keep Darkness cleared & emit subtle light sparkles
        if (sp.hasEffect(ModEffects.GLOW_AURA.get())) {
            sp.removeEffect(MobEffects.DARKNESS);
            if (sp.tickCount % 6 == 0) {
                sl.sendParticles(ParticleTypes.END_ROD, sp.getX(), sp.getY() + 1.4D, sp.getZ(), 1, 0.35D, 0.35D, 0.35D, 0.0D);
            }
        }

        // Double Jump: crouch tap mid-air once per landing for an agile upward boost
        if (sp.hasEffect(ModEffects.DOUBLE_JUMP.get())) {
            if (sp.onGround()) {
                sp.getPersistentData().putBoolean("WITCDoubleJumpReady", true);
            } else if (sp.isShiftKeyDown() && sp.getPersistentData().getBoolean("WITCDoubleJumpReady")) {
                sp.getPersistentData().putBoolean("WITCDoubleJumpReady", false);
                Vec3 v = sp.getDeltaMovement();
                Vec3 look = sp.getLookAngle();
                sp.setDeltaMovement(v.x + look.x * 0.35D, 0.62D, v.z + look.z * 0.35D);
                sp.fallDistance = 0.0F;
                sp.hurtMarked = true;
                sl.sendParticles(ParticleTypes.CLOUD, sp.getX(), sp.getY(), sp.getZ(), 10, 0.3D, 0.1D, 0.3D, 0.03D);
            }
        }

        // Recall Sip: record origin on first tick
        if (sp.hasEffect(ModEffects.RECALL_SIP.get()) && !sp.getPersistentData().getBoolean("WITCRecallArmed")) {
            sp.getPersistentData().putBoolean("WITCRecallArmed", true);
            sp.getPersistentData().putDouble("WITCRecallX", sp.getX());
            sp.getPersistentData().putDouble("WITCRecallY", sp.getY());
            sp.getPersistentData().putDouble("WITCRecallZ", sp.getZ());
        }

        // Ink Splash: dense squid-ink blindness
        if (sp.hasEffect(ModEffects.INK_SPLASH.get())) {
            sp.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0, false, false));
            if (sp.tickCount % 5 == 0) {
                sl.sendParticles(ParticleTypes.SQUID_INK, sp.getX(), sp.getY() + 1.4D, sp.getZ(), 6, 0.3D, 0.3D, 0.3D, 0.02D);
            }
        }

        // Heat Vision: highlight entities in 24 blocks periodically
        if (sp.hasEffect(ModEffects.HEAT_VISION.get()) && sp.tickCount % 40 == 0) {
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(sp.blockPosition()).inflate(24.0D), e -> e != sp)) {
                e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 50, 0, false, false));
            }
        }

        // Bell Curse: ring loudly every 4s drawing nearby mobs
        if (sp.hasEffect(ModEffects.BELL_CURSE.get()) && sp.tickCount % 80 == 0) {
            sl.playSound(null, sp.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1.0F, 0.9F);
            for (Mob mob : sl.getEntitiesOfClass(Mob.class, new AABB(sp.blockPosition()).inflate(20.0D))) {
                if (mob instanceof net.minecraft.world.entity.monster.Monster) {
                    mob.setTarget(sp);
                }
            }
        }

        // Soft Dig: shatter falling sand/gravel right above head safely
        if (sp.hasEffect(ModEffects.SOFT_DIG.get()) && sp.tickCount % 4 == 0) {
            BlockPos above = sp.blockPosition().above(2);
            BlockState st = sl.getBlockState(above);
            if (st.is(Blocks.SAND) || st.is(Blocks.GRAVEL) || st.is(Blocks.RED_SAND)) {
                sl.destroyBlock(above, true, sp);
            }
        }

        // Sticky Hands: lock held item briefly with cooldown for PvP
        if (sp.hasEffect(ModEffects.STICKY_HANDS.get()) && sp.tickCount % 20 == 0 && !sp.getMainHandItem().isEmpty()) {
            sp.getCooldowns().addCooldown(sp.getMainHandItem().getItem(), 25);
        }

        // Witch's Jig: rhythmic uncontrollable hops + musical notes
        if (sp.hasEffect(ModEffects.WITCHS_JIG.get()) && sp.tickCount % 12 == 0) {
            if (sp.onGround()) {
                sp.setDeltaMovement(sp.getDeltaMovement().x, 0.36D, sp.getDeltaMovement().z);
                sp.hurtMarked = true;
            }
            sl.sendParticles(ParticleTypes.NOTE, sp.getX(), sp.getY() + 1.8D, sp.getZ(), 2, 0.3D, 0.2D, 0.3D, 0.1D);
        }

        // Zero Gravity: gentle floating bubble with zero fall damage
        if (sp.hasEffect(ModEffects.ZERO_GRAVITY.get())) {
            Vec3 v = sp.getDeltaMovement();
            sp.setDeltaMovement(v.x, Math.max(-0.04D, Math.min(0.18D, v.y + 0.055D)), v.z);
            sp.fallDistance = 0.0F;
            sp.hurtMarked = true;
        }

        // Slippery Hex: lose traction and slide horizontally
        if (sp.hasEffect(ModEffects.SLIPPERY_HEX.get()) && sp.onGround() && sp.tickCount % 5 == 0) {
            Vec3 v = sp.getDeltaMovement();
            if (v.horizontalDistanceSqr() > 0.002D) {
                sp.setDeltaMovement(v.x * 1.45D, v.y, v.z * 1.45D);
                sp.hurtMarked = true;
            }
        }

        // Chrono Slow: slow nearby hostile mobs and projectiles inside 6 blocks
        if (sp.hasEffect(ModEffects.CHRONO_SLOW.get()) && sp.tickCount % 2 == 0) {
            AABB box = new AABB(sp.blockPosition()).inflate(6.0D);
            for (Mob mob : sl.getEntitiesOfClass(Mob.class, box, m -> m instanceof net.minecraft.world.entity.monster.Monster)) {
                mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 12, 2, false, false));
            }
            for (Projectile proj : sl.getEntitiesOfClass(Projectile.class, box, p -> p.getOwner() != sp)) {
                proj.setDeltaMovement(proj.getDeltaMovement().scale(0.65D));
                proj.hurtMarked = true;
            }
        }

        // Geyser Step: crouch in water to launch high skyward in a water spout
        if (sp.hasEffect(ModEffects.GEYSER_STEP.get()) && sp.isInWater() && sp.isShiftKeyDown()) {
            sp.setDeltaMovement(sp.getDeltaMovement().x, 1.35D, sp.getDeltaMovement().z);
            sp.fallDistance = 0.0F;
            sp.hurtMarked = true;
            sl.sendParticles(ParticleTypes.SPLASH, sp.getX(), sp.getY() + 0.4D, sp.getZ(), 20, 0.35D, 0.4D, 0.35D, 0.1D);
            sl.playSound(null, sp.blockPosition(), SoundEvents.BUCKET_EMPTY, SoundSource.PLAYERS, 0.9F, 1.5F);
        }

        // Home Whisper: particle trail pointing toward personal respawn bed/spawn
        if (sp.hasEffect(ModEffects.HOME_WHISPER.get()) && sp.tickCount % 10 == 0) {
            BlockPos target = sp.getRespawnPosition() != null ? sp.getRespawnPosition() : sl.getSharedSpawnPos();
            Vec3 dir = Vec3.atCenterOf(target).subtract(sp.getEyePosition()).normalize();
            Vec3 tip = sp.getEyePosition().add(dir.scale(2.2D));
            sl.sendParticles(ParticleTypes.END_ROD, tip.x, tip.y, tip.z, 2, 0.05D, 0.05D, 0.05D, 0.01D);
        }

        // Instant Tame: tame nearby untamed pets automatically with hearts
        if (sp.hasEffect(ModEffects.INSTANT_TAME.get()) && sp.tickCount % 15 == 0) {
            for (TamableAnimal pet : sl.getEntitiesOfClass(TamableAnimal.class, new AABB(sp.blockPosition()).inflate(4.5D), t -> !t.isTame())) {
                pet.tame(sp);
                sl.sendParticles(ParticleTypes.HEART, pet.getX(), pet.getY() + 0.8D, pet.getZ(), 8, 0.3D, 0.3D, 0.3D, 0.05D);
            }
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
        if (event.getNewTarget() instanceof Player player && player.hasEffect(ModEffects.CREATURE_TRUCE.get())) {
            LivingEntity attacker = event.getEntity();
            // General non-boss truce: mobs ignore you unless you provoke them directly
            if (attacker.getLastHurtByMob() != player && attacker.canChangeDimensions()) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onLivingFall(LivingFallEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.hasEffect(ModEffects.BOUNCY_WORLD.get()) && event.getDistance() > 1.5F) {
            float bounce = Math.min(1.15F, 0.35F + event.getDistance() * 0.09F);
            entity.setDeltaMovement(entity.getDeltaMovement().x, bounce, entity.getDeltaMovement().z);
            entity.hurtMarked = true;
            entity.level().playSound(null, entity.blockPosition(), SoundEvents.SLIME_JUMP, SoundSource.PLAYERS, 0.9F, 1.1F);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLivingHeal(LivingHealEvent event) {
        if (event.getEntity().hasEffect(ModEffects.CURSED_WOUND.get())) {
            event.setAmount(event.getAmount() * 0.25F);
        }
    }

    @SubscribeEvent
    public static void onEffectExpired(MobEffectEvent.Expired event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide || event.getEffectInstance() == null) return;
        if (event.getEffectInstance().getEffect() == ModEffects.DELAYED_HEX.get()) {
            entity.hurt(entity.level().damageSources().magic(), 9.0F);
            entity.level().playSound(null, entity.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 0.85F, 1.3F);
            if (entity.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.WITCH, entity.getX(), entity.getY() + 1.0D, entity.getZ(), 28, 0.5D, 0.6D, 0.5D, 0.1D);
            }
        } else if (event.getEffectInstance().getEffect() == ModEffects.RECALL_SIP.get()
                && entity instanceof ServerPlayer sp && sp.getPersistentData().getBoolean("WITCRecallArmed")) {
            sp.getPersistentData().putBoolean("WITCRecallArmed", false);
            double x = sp.getPersistentData().getDouble("WITCRecallX");
            double y = sp.getPersistentData().getDouble("WITCRecallY");
            double z = sp.getPersistentData().getDouble("WITCRecallZ");
            sp.teleportTo(x, y, z);
            sp.level().playSound(null, sp.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.9F, 1.3F);
        }
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide) return;

        // Magnetic Arrows: bounce incoming projectiles back at the shooter
        if (victim.hasEffect(ModEffects.MAGNETIC_ARROWS.get())
                && event.getSource().getDirectEntity() instanceof Projectile proj) {
            proj.setDeltaMovement(proj.getDeltaMovement().scale(-1.2D));
            proj.hurtMarked = true;
            event.setCanceled(true);
            victim.level().playSound(null, victim.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 0.9F, 1.6F);
            return;
        }

        // Stone Statue: extra damage when hit with a pickaxe
        if (victim.hasEffect(ModEffects.STONE_STATUE.get())
                && event.getSource().getEntity() instanceof LivingEntity striker
                && striker.getMainHandItem().getItem() instanceof PickaxeItem) {
            event.setAmount(event.getAmount() * 1.75F);
        }

        // Phantom Strike: bonus 40% magic echo damage on melee hits
        if (event.getSource().getEntity() instanceof LivingEntity attacker
                && attacker != victim
                && attacker.hasEffect(ModEffects.PHANTOM_STRIKE.get())
                && !event.getSource().is(net.minecraft.world.damagesource.DamageTypes.MAGIC)
                && !event.getSource().is(net.minecraft.world.damagesource.DamageTypes.INDIRECT_MAGIC)) {
            float echo = Math.min(8.0F, event.getAmount() * 0.4F);
            victim.hurt(victim.level().damageSources().indirectMagic(attacker, attacker), echo);
        }

        // Mist Escape: when dropping low on health, turn into smoke briefly and escape
        if (victim.hasEffect(ModEffects.MIST_ESCAPE.get()) && (victim.getHealth() - event.getAmount()) <= 8.0F) {
            victim.removeEffect(ModEffects.MIST_ESCAPE.get());
            victim.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 60, 0));
            victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 1));
            victim.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 60, 1));
            event.setAmount(event.getAmount() * 0.25F);
            if (victim.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.LARGE_SMOKE, victim.getX(), victim.getY() + 1.0D, victim.getZ(), 35, 0.5D, 0.7D, 0.5D, 0.05D);
            }
        }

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
