package com.brianchirinos.witcheryexpansion.event;

import com.brianchirinos.witcheryexpansion.WitcheryExpansion;
import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.effect.ModEffects;
import com.brianchirinos.witcheryexpansion.integration.WitcheryCompat;
import com.brianchirinos.witcheryexpansion.symbology.SymbologyRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHealEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Runtime handlers for the 42 refined Witchery Expansion MobEffects (pruned of duplicates
 * with AuramMods/Witchery 1.0.7's native 46 WitcheryEffects).
 */
@Mod.EventBusSubscriber(modid = WitcheryExpansion.MOD_ID)
public final class BrewEffectsHandler {
    private static final String NBT_HEX_CASTER = "WITCDelayedHexCaster";
    private static final String NBT_SIREN_SOURCE = "WITCSirenSource";
    private static final String NBT_RECALL_ARMED = "WITCRecallArmed";
    private static final String NBT_RECALL_DIM = "WITCRecallDim";
    private static final String NBT_RECALL_X = "WITCRecallX";
    private static final String NBT_RECALL_Y = "WITCRecallY";
    private static final String NBT_RECALL_Z = "WITCRecallZ";
    private static final String NBT_WAS_SNEAKING = "WITCWasSneaking";
    private static final String NBT_LAST_SNEAK_TAP = "WITCLastSneakTap";
    private static final String NBT_BLINK_CD = "WITCShadowBlinkCd";
    private static final String NBT_GEYSER_CD = "WITCGeyserCd";
    private static final String NBT_SLIP_VX = "WITCSlipVx";
    private static final String NBT_SLIP_VZ = "WITCSlipVz";

    private record TempLavaPos(ResourceKey<Level> dimension, BlockPos pos) {}

    private static final Map<TempLavaPos, Long> TEMP_BASALT_EXPIRES = new HashMap<>();

    private BrewEffectsHandler() {
    }

    public static void tagHexCaster(LivingEntity target, Entity caster) {
        if (caster != null) {
            target.getPersistentData().putUUID(NBT_HEX_CASTER, caster.getUUID());
        }
    }

    public static void tagSirenSource(LivingEntity target, Entity source) {
        if (source != null) {
            target.getPersistentData().putUUID(NBT_SIREN_SOURCE, source.getUUID());
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || TEMP_BASALT_EXPIRES.isEmpty()) return;
        long now = event.getServer().overworld().getGameTime();
        Iterator<Map.Entry<TempLavaPos, Long>> it = TEMP_BASALT_EXPIRES.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<TempLavaPos, Long> entry = it.next();
            if (now >= entry.getValue()) {
                TempLavaPos key = entry.getKey();
                ServerLevel sl = event.getServer().getLevel(key.dimension());
                if (sl != null && sl.isLoaded(key.pos()) && sl.getBlockState(key.pos()).is(Blocks.BASALT)) {
                    sl.setBlockAndUpdate(key.pos(), Blocks.LAVA.defaultBlockState());
                }
                it.remove();
            }
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        for (TempLavaPos key : TEMP_BASALT_EXPIRES.keySet()) {
            ServerLevel sl = event.getServer().getLevel(key.dimension());
            if (sl != null && sl.isLoaded(key.pos()) && sl.getBlockState(key.pos()).is(Blocks.BASALT)) {
                sl.setBlockAndUpdate(key.pos(), Blocks.LAVA.defaultBlockState());
            }
        }
        TEMP_BASALT_EXPIRES.clear();
    }

    @SubscribeEvent
    public static void onLivingTick(LivingEvent.LivingTickEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide || !(entity.level() instanceof ServerLevel sl)) return;
        boolean isBoss = isBossEntity(entity);

        // Provoke (1.7.10): draw nearby non-boss mobs onto the provoked target
        if (entity.hasEffect(ModEffects.PROVOKE.get()) && entity.tickCount % 40 == 0) {
            for (Mob mob : sl.getEntitiesOfClass(Mob.class, new AABB(entity.blockPosition()).inflate(20.0D),
                    m -> m != entity && !isBossEntity(m))) {
                mob.setTarget(entity);
            }
            sl.sendParticles(ParticleTypes.ANGRY_VILLAGER, entity.getX(), entity.getY() + entity.getBbHeight() + 0.3D,
                    entity.getZ(), 2, 0.3D, 0.2D, 0.3D, 0.0D);
        }

        // Siren Song (1.7.10): lure affected non-boss entities gently toward their stored siren source
        if (entity.hasEffect(ModEffects.SIREN_SONG.get()) && !isBoss && entity.tickCount % 4 == 0) {
            LivingEntity lure = resolveStoredEntity(sl, entity, NBT_SIREN_SOURCE);
            if (lure == null) {
                lure = sl.getNearestPlayer(entity, 16.0D);
            }
            if (lure != null && lure != entity && lure.distanceToSqr(entity) > 4.0D) {
                Vec3 dir = lure.position().subtract(entity.position()).normalize();
                Vec3 cur = entity.getDeltaMovement();
                entity.setDeltaMovement(cur.x * 0.5D + dir.x * 0.18D, cur.y, cur.z * 0.5D + dir.z * 0.18D);
                entity.hurtMarked = true;
                if (entity.tickCount % 16 == 0) {
                    sl.sendParticles(ParticleTypes.NOTE, entity.getX(), entity.getY() + entity.getBbHeight() + 0.2D,
                            entity.getZ(), 2, 0.25D, 0.1D, 0.25D, 0.05D);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Player player = event.player;
        if (player.level().isClientSide || !(player instanceof ServerPlayer sp)) return;
        ServerLevel sl = sp.serverLevel();
        long now = sl.getServer().overworld().getGameTime();

        // Spectral Sight (1.7.10, absorbs Heat Vision): highlight nearby entities within 24m
        if (sp.hasEffect(ModEffects.SPECTRAL_SIGHT.get()) && sp.tickCount % 40 == 0) {
            for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class,
                    new AABB(sp.blockPosition()).inflate(24.0D), e -> e != sp)) {
                e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 50, 0, false, false));
            }
        }

        // Mana Siphon (1.7.10): steadily refill native + addon infusion energy
        if (sp.hasEffect(ModEffects.MANA_SIPHON.get()) && sp.tickCount % 20 == 0) {
            int amp = sp.getEffect(ModEffects.MANA_SIPHON.get()).getAmplifier();
            float gain = 3.0F + amp * 2.0F;
            MagicDataProvider.get(sp).ifPresent(d -> {
                d.addInfusionEnergy(gain);
                WitcheryCompat.pushAddonEnergyToBase(sp, d);
            });
        }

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

        // Cool Feet: temporary basalt crust over lava sources (restores back to lava after 5s)
        if (sp.hasEffect(ModEffects.COOL_FEET.get()) && !sp.isShiftKeyDown()) {
            BlockPos center = BlockPos.containing(sp.getX(), sp.getY() - 0.2D, sp.getZ());
            for (BlockPos p : BlockPos.betweenClosed(center.offset(-1, 0, -1), center.offset(1, 0, 1))) {
                BlockState st = sl.getBlockState(p);
                TempLavaPos key = new TempLavaPos(sl.dimension(), p.immutable());
                if (st.is(Blocks.LAVA) && sl.getFluidState(p).isSource() && sl.getBlockState(p.above()).isAir()) {
                    sl.setBlockAndUpdate(p, Blocks.BASALT.defaultBlockState());
                    TEMP_BASALT_EXPIRES.put(key, now + 100L);
                    sl.sendParticles(ParticleTypes.SMOKE, p.getX() + 0.5D, p.getY() + 1.05D, p.getZ() + 0.5D, 3, 0.2D, 0.05D, 0.2D, 0.01D);
                } else if (st.is(Blocks.BASALT) && TEMP_BASALT_EXPIRES.containsKey(key)) {
                    TEMP_BASALT_EXPIRES.put(key, now + 100L);
                }
            }
        }

        // Shadow Glide: subtle smoke trail
        if (sp.hasEffect(ModEffects.SHADOW_GLIDE.get()) && sp.tickCount % 2 == 0) {
            sl.sendParticles(ParticleTypes.SMOKE, sp.getX(), sp.getY() + 0.2D, sp.getZ(), 2, 0.2D, 0.05D, 0.2D, 0.01D);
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

        // Shadow Blink: requires DOUBLE-TAP sneak within 10 ticks + 6s cooldown (no accidental triggers!)
        boolean sneaking = sp.isShiftKeyDown();
        boolean wasSneaking = sp.getPersistentData().getBoolean(NBT_WAS_SNEAKING);
        sp.getPersistentData().putBoolean(NBT_WAS_SNEAKING, sneaking);
        if (sp.hasEffect(ModEffects.SHADOW_BLINK.get()) && sneaking && !wasSneaking) {
            long lastTap = sp.getPersistentData().getLong(NBT_LAST_SNEAK_TAP);
            sp.getPersistentData().putLong(NBT_LAST_SNEAK_TAP, sl.getGameTime());
            if ((sl.getGameTime() - lastTap) <= 10L
                    && sp.getPersistentData().getLong(NBT_BLINK_CD) <= sl.getGameTime()) {
                LivingEntity lookTarget = SymbologyRegistry.raycastLiving(sp, 12.0D);
                if (lookTarget != null && lookTarget != sp) {
                    Vec3 behind = lookTarget.position().subtract(lookTarget.getLookAngle().multiply(1.5D, 0.0D, 1.5D));
                    sl.sendParticles(ParticleTypes.LARGE_SMOKE, sp.getX(), sp.getY() + 1.0D, sp.getZ(), 18, 0.3D, 0.5D, 0.3D, 0.04D);
                    sp.teleportTo(behind.x, lookTarget.getY(), behind.z);
                    sl.sendParticles(ParticleTypes.LARGE_SMOKE, sp.getX(), sp.getY() + 1.0D, sp.getZ(), 18, 0.3D, 0.5D, 0.3D, 0.04D);
                    sl.playSound(null, sp.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.7F, 1.4F);
                    MagicDataProvider.get(sp).ifPresent(d -> d.consumeInfusionEnergy(10.0F));
                    sp.getPersistentData().putLong(NBT_BLINK_CD, sl.getGameTime() + 120L);
                }
            }
        }

        // Recall Sip: record origin dimension + coordinates on first tick
        if (sp.hasEffect(ModEffects.RECALL_SIP.get()) && !sp.getPersistentData().getBoolean(NBT_RECALL_ARMED)) {
            sp.getPersistentData().putBoolean(NBT_RECALL_ARMED, true);
            sp.getPersistentData().putString(NBT_RECALL_DIM, sl.dimension().location().toString());
            sp.getPersistentData().putDouble(NBT_RECALL_X, sp.getX());
            sp.getPersistentData().putDouble(NBT_RECALL_Y, sp.getY());
            sp.getPersistentData().putDouble(NBT_RECALL_Z, sp.getZ());
        }

        // Bell Curse: ring loudly every 4s drawing nearby non-boss monsters
        if (sp.hasEffect(ModEffects.BELL_CURSE.get()) && sp.tickCount % 80 == 0) {
            sl.playSound(null, sp.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 1.0F, 0.9F);
            for (Mob mob : sl.getEntitiesOfClass(Mob.class, new AABB(sp.blockPosition()).inflate(20.0D))) {
                if (mob instanceof Monster && !isBossEntity(mob)) {
                    mob.setTarget(sp);
                }
            }
        }

        // Sticky Hands: measured check every 4s (35% chance) so it disrupts without spamming
        if (sp.hasEffect(ModEffects.STICKY_HANDS.get()) && sp.tickCount % 80 == 0
                && !sp.getMainHandItem().isEmpty() && sp.getRandom().nextFloat() < 0.35F) {
            sp.getCooldowns().addCooldown(sp.getMainHandItem().getItem(), 40);
            sl.playSound(null, sp.blockPosition(), SoundEvents.SLIME_SQUISH_SMALL, SoundSource.PLAYERS, 0.6F, 0.8F);
        }

        // Witch's Jig: rhythmic uncontrollable hops + musical notes
        if (sp.hasEffect(ModEffects.WITCHS_JIG.get()) && sp.tickCount % 12 == 0) {
            if (sp.onGround()) {
                sp.setDeltaMovement(sp.getDeltaMovement().x, 0.36D, sp.getDeltaMovement().z);
                sp.hurtMarked = true;
            }
            sl.sendParticles(ParticleTypes.NOTE, sp.getX(), sp.getY() + 1.8D, sp.getZ(), 2, 0.3D, 0.2D, 0.3D, 0.1D);
        }

        // Slippery Hex: low-traction ice momentum (clamped so it never becomes a free sprint boost)
        if (sp.hasEffect(ModEffects.SLIPPERY_HEX.get()) && sp.onGround()) {
            Vec3 v = sp.getDeltaMovement();
            double prevX = sp.getPersistentData().getDouble(NBT_SLIP_VX);
            double prevZ = sp.getPersistentData().getDouble(NBT_SLIP_VZ);
            double mixX = prevX * 0.72D + v.x * 0.28D;
            double mixZ = prevZ * 0.72D + v.z * 0.28D;
            double hSpeed = Math.hypot(mixX, mixZ);
            if (hSpeed > 0.26D) {
                double scale = 0.26D / hSpeed;
                mixX *= scale;
                mixZ *= scale;
            }
            sp.getPersistentData().putDouble(NBT_SLIP_VX, mixX);
            sp.getPersistentData().putDouble(NBT_SLIP_VZ, mixZ);
            if (sp.tickCount % 2 == 0 && Math.hypot(mixX - v.x, mixZ - v.z) > 0.03D) {
                sp.setDeltaMovement(mixX, v.y, mixZ);
                sp.hurtMarked = true;
            }
        }

        // Chrono Slow: slow nearby non-boss hostile mobs and enemy projectiles inside 6 blocks
        if (sp.hasEffect(ModEffects.CHRONO_SLOW.get()) && sp.tickCount % 2 == 0) {
            AABB box = new AABB(sp.blockPosition()).inflate(6.0D);
            for (Mob mob : sl.getEntitiesOfClass(Mob.class, box, m -> m instanceof Monster && !isBossEntity(m))) {
                mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 12, 2, false, false));
            }
            for (Projectile proj : sl.getEntitiesOfClass(Projectile.class, box, p -> p.getOwner() != sp)) {
                proj.setDeltaMovement(proj.getDeltaMovement().scale(0.65D));
                proj.hurtMarked = true;
            }
        }

        // Geyser Step: crouch + neutral/upward motion in water with 5s cooldown
        if (sp.hasEffect(ModEffects.GEYSER_STEP.get())
                && sp.isInWater()
                && sp.isShiftKeyDown()
                && sp.getDeltaMovement().y >= -0.02D
                && sp.getPersistentData().getLong(NBT_GEYSER_CD) <= sl.getGameTime()) {
            sp.setDeltaMovement(sp.getDeltaMovement().x, 1.3D, sp.getDeltaMovement().z);
            sp.fallDistance = 0.0F;
            sp.hurtMarked = true;
            sp.getPersistentData().putLong(NBT_GEYSER_CD, sl.getGameTime() + 100L);
            sl.sendParticles(ParticleTypes.SPLASH, sp.getX(), sp.getY() + 0.4D, sp.getZ(), 20, 0.35D, 0.4D, 0.35D, 0.1D);
            sl.playSound(null, sp.blockPosition(), SoundEvents.BUCKET_EMPTY, SoundSource.PLAYERS, 0.9F, 1.5F);
        }

        // Home Whisper: particle trail pointing toward personal respawn bed/spawn in the same dimension
        if (sp.hasEffect(ModEffects.HOME_WHISPER.get()) && sp.tickCount % 10 == 0) {
            ResourceKey<Level> respawnDim = sp.getRespawnDimension();
            if (sl.dimension().equals(respawnDim) || (sp.getRespawnPosition() == null && sl.dimension().equals(Level.OVERWORLD))) {
                BlockPos target = sp.getRespawnPosition() != null ? sp.getRespawnPosition() : sl.getSharedSpawnPos();
                Vec3 dir = Vec3.atCenterOf(target).subtract(sp.getEyePosition()).normalize();
                Vec3 tip = sp.getEyePosition().add(dir.scale(2.2D));
                sl.sendParticles(ParticleTypes.END_ROD, tip.x, tip.y, tip.z, 2, 0.05D, 0.05D, 0.05D, 0.01D);
            }
        }

        // Instant Tame (Dolittle charm): vanilla pets only — respects native Witchery familiar progression
        if (sp.hasEffect(ModEffects.INSTANT_TAME.get()) && sp.tickCount % 15 == 0) {
            for (TamableAnimal pet : sl.getEntitiesOfClass(TamableAnimal.class,
                    new AABB(sp.blockPosition()).inflate(4.5D),
                    t -> !t.isTame()
                            && !WitcheryCompat.isOwlEntity(t)
                            && !WitcheryCompat.isWitchCatEntity(t)
                            && !WitcheryCompat.isWingedMonkeyEntity(t))) {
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
        if (event.getLevel() instanceof ServerLevel sl) {
            TempLavaPos key = new TempLavaPos(sl.dimension(), event.getPos());
            if (TEMP_BASALT_EXPIRES.remove(key) != null) {
                // Breaking temporary cooled lava reverts cleanly to lava instead of farming free basalt
                event.setCanceled(true);
                sl.setBlockAndUpdate(event.getPos(), Blocks.LAVA.defaultBlockState());
            }
        }
    }

    @SubscribeEvent
    public static void onLivingChangeTarget(LivingChangeTargetEvent event) {
        LivingEntity newTarget = event.getNewTarget();
        if (newTarget == null) return;
        LivingEntity attacker = event.getEntity();

        // Shadow Glide: halve monster detection range unless directly provoked
        if (newTarget instanceof Player player && player.hasEffect(ModEffects.SHADOW_GLIDE.get())
                && attacker.getLastHurtByMob() != player
                && attacker.distanceToSqr(player) > 64.0D) {
            event.setCanceled(true);
            return;
        }

        // Creature Truce: non-boss mobs ignore you unless you provoke them directly
        if (newTarget instanceof Player player && player.hasEffect(ModEffects.CREATURE_TRUCE.get())
                && attacker.getLastHurtByMob() != player
                && !isBossEntity(attacker)) {
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onLivingFall(LivingFallEvent event) {
        LivingEntity entity = event.getEntity();
        // Bouncy World: sneak to land intentionally without bouncing
        if (entity.hasEffect(ModEffects.BOUNCY_WORLD.get()) && !entity.isShiftKeyDown() && event.getDistance() > 1.5F) {
            float bounce = Math.min(1.05F, 0.35F + event.getDistance() * 0.085F);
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
        if (entity.level().isClientSide || event.getEffectInstance() == null || !(entity.level() instanceof ServerLevel sl)) return;

        if (event.getEffectInstance().getEffect() == ModEffects.DELAYED_HEX.get()) {
            LivingEntity caster = resolveStoredEntity(sl, entity, NBT_HEX_CASTER);
            entity.getPersistentData().remove(NBT_HEX_CASTER);
            var src = caster != null ? sl.damageSources().indirectMagic(caster, caster) : sl.damageSources().magic();
            entity.hurt(src, 9.0F);
            sl.playSound(null, entity.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 0.85F, 1.3F);
            sl.sendParticles(ParticleTypes.WITCH, entity.getX(), entity.getY() + 1.0D, entity.getZ(), 28, 0.5D, 0.6D, 0.5D, 0.1D);
        } else if (event.getEffectInstance().getEffect() == ModEffects.RECALL_SIP.get()
                && entity instanceof ServerPlayer sp && sp.getPersistentData().getBoolean(NBT_RECALL_ARMED)) {
            sp.getPersistentData().putBoolean(NBT_RECALL_ARMED, false);
            String dimStr = sp.getPersistentData().getString(NBT_RECALL_DIM);
            double x = sp.getPersistentData().getDouble(NBT_RECALL_X);
            double y = sp.getPersistentData().getDouble(NBT_RECALL_Y);
            double z = sp.getPersistentData().getDouble(NBT_RECALL_Z);
            ResourceLocation dimLoc = ResourceLocation.tryParse(dimStr);
            ServerLevel targetLevel = dimLoc != null
                    ? sp.server.getLevel(ResourceKey.create(Registries.DIMENSION, dimLoc))
                    : sl;
            if (targetLevel != null) {
                sp.teleportTo(targetLevel, x, y, z, sp.getYRot(), sp.getXRot());
                targetLevel.playSound(null, sp.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.9F, 1.3F);
            }
        }
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide) return;

        // Fragile Petrification (Stone Statue): +75% damage from pickaxes, -80% from everything else
        if (victim.hasEffect(ModEffects.STONE_STATUE.get())) {
            boolean pickaxeHit = event.getSource().getEntity() instanceof LivingEntity striker
                    && striker.getMainHandItem().getItem() instanceof PickaxeItem;
            event.setAmount(event.getAmount() * (pickaxeHit ? 1.75F : 0.20F));
        }

        // Phantom Strike: bonus 40% magic echo damage on melee hits (capped at 8)
        if (event.getSource().getEntity() instanceof LivingEntity attacker
                && attacker != victim
                && attacker.hasEffect(ModEffects.PHANTOM_STRIKE.get())
                && !event.getSource().is(DamageTypes.MAGIC)
                && !event.getSource().is(DamageTypes.INDIRECT_MAGIC)) {
            float echo = Math.min(8.0F, event.getAmount() * 0.4F);
            victim.hurt(victim.level().damageSources().indirectMagic(attacker, attacker), echo);
        }

        // Mist Escape: when dropping low on health (<= 8 HP), smoke-blink 6-8m away + invisibility 3s
        if (victim.hasEffect(ModEffects.MIST_ESCAPE.get()) && (victim.getHealth() - event.getAmount()) <= 8.0F) {
            victim.removeEffect(ModEffects.MIST_ESCAPE.get());
            victim.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 60, 0));
            victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60, 1));
            event.setAmount(event.getAmount() * 0.25F);
            if (victim.level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.LARGE_SMOKE, victim.getX(), victim.getY() + 1.0D, victim.getZ(), 35, 0.5D, 0.7D, 0.5D, 0.05D);
                tryShortSmokeBlink(sl, victim);
                sl.playSound(null, victim.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.75F, 1.35F);
            }
        }
    }

    private static void tryShortSmokeBlink(ServerLevel sl, LivingEntity victim) {
        for (int attempt = 0; attempt < 8; attempt++) {
            double angle = victim.getRandom().nextDouble() * Math.PI * 2.0D;
            double dist = 6.0D + victim.getRandom().nextDouble() * 2.0D;
            double tx = victim.getX() + Math.cos(angle) * dist;
            double tz = victim.getZ() + Math.sin(angle) * dist;
            BlockPos bp = BlockPos.containing(tx, victim.getY(), tz);
            if (sl.getBlockState(bp).isAir() && sl.getBlockState(bp.above()).isAir()) {
                victim.teleportTo(tx, victim.getY(), tz);
                sl.sendParticles(ParticleTypes.LARGE_SMOKE, tx, victim.getY() + 1.0D, tz, 22, 0.4D, 0.6D, 0.4D, 0.04D);
                return;
            }
        }
    }

    private static boolean isBossEntity(LivingEntity entity) {
        return entity.getType().is(Tags.EntityTypes.BOSSES) || entity.getMaxHealth() >= 150.0F;
    }

    private static LivingEntity resolveStoredEntity(ServerLevel sl, LivingEntity target, String nbtKey) {
        if (!target.getPersistentData().hasUUID(nbtKey)) return null;
        UUID id = target.getPersistentData().getUUID(nbtKey);
        Entity found = sl.getEntity(id);
        return found instanceof LivingEntity living ? living : null;
    }
}
