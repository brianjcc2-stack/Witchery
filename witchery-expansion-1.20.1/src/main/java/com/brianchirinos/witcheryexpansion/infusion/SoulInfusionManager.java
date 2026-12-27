package com.brianchirinos.witcheryexpansion.infusion;

import com.brianchirinos.witcheryexpansion.WitcheryExpansion;
import com.brianchirinos.witcheryexpansion.block.LightBridgeBlock;
import com.brianchirinos.witcheryexpansion.block.ModBlocks;
import com.brianchirinos.witcheryexpansion.capability.IPlayerMagicData;
import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.effect.ModEffects;
import com.brianchirinos.witcheryexpansion.entity.RivalWitchEntity;
import com.brianchirinos.witcheryexpansion.integration.WitcheryCompat;
import com.brianchirinos.witcheryexpansion.item.ModItems;
import com.brianchirinos.witcheryexpansion.network.ModNetwork;
import com.brianchirinos.witcheryexpansion.tailoring.GarmentStitchHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Witch;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.Tags;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.*;

/**
 * Full implementation of the 4 Witchery Soul Infusions in 1.20.1:
 * - "light" (Ghost of the Light): Fast photonic glide (x1.65), automatic hard-light bridges underfoot + 20-block aimed bridges,
 *   Personal Prismatic Force Shield (absorbs hits with energy + blinding flash), Hemispherical Force Dome, & Stasis Prison.
 * - "overworld" (Soul of the World): 100% Druidic & Telluric (ZERO mineral pulling!) — Forest stride speed & soft regen,
 *   zero fall damage + seismic shockwave on natural ground, Biome-matched Leaf & Root Prison on melee hit,
 *   Touch of Life (16-block ranged bonemeal), 24-block instant Vine Ladder, Briar Bark Wall, and Sylvan Guardian summoning.
 * - "otherwhere" (Spirit of Otherwhere): 24-block Blink, Entity Spatial Swap, & Void Recall.
 * - "infernal" (Infernal Animus): Fire immunity while charged, Demonic Beast Subjugation, & Hellfire Nova.
 */
@Mod.EventBusSubscriber(modid = WitcheryExpansion.MOD_ID)
public final class SoulInfusionManager {
    private static final List<TemporaryBlockBatch> TEMP_BATCHES = new ArrayList<>();

    private record TemporaryBlockBatch(ServerLevel level, List<BlockPos> positions, long expireTick) {}

    private SoulInfusionManager() {
    }

    public static void scheduleTemporaryBlocks(ServerLevel level, List<BlockPos> positions, int durationTicks) {
        if (!positions.isEmpty()) {
            TEMP_BATCHES.add(new TemporaryBlockBatch(level, List.copyOf(positions), level.getGameTime() + durationTicks));
        }
    }

    @SubscribeEvent
    public static void onServerLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.level.isClientSide || !(event.level instanceof ServerLevel sl)) return;
        if (!TEMP_BATCHES.isEmpty()) {
            long now = sl.getGameTime();
            Iterator<TemporaryBlockBatch> it = TEMP_BATCHES.iterator();
            while (it.hasNext()) {
                TemporaryBlockBatch batch = it.next();
                if (batch.level == sl && now >= batch.expireTick) {
                    for (BlockPos bp : batch.positions) {
                        BlockState st = sl.getBlockState(bp);
                        if (st.is(BlockTags.LEAVES) || st.is(BlockTags.LOGS)) {
                            sl.setBlockAndUpdate(bp, Blocks.AIR.defaultBlockState());
                        }
                    }
                    it.remove();
                }
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Player player = event.player;
        Level level = player.level();

        MagicDataProvider.get(player).ifPresent(data -> {
            String inf = data.getInfusionType();

            // Client-side fast photonic sprint while channeling Ghost of the Light with Witch's Hand!
            if (level.isClientSide) {
                if ("light".equals(inf) && player.isUsingItem() && WitcheryCompat.isWitchHand(player.getUseItem())) {
                    if (player.onGround() && !player.isInWater()) {
                        Vec3 v = player.getDeltaMovement();
                        double speedSq = v.x * v.x + v.z * v.z;
                        if (speedSq < 0.42D) {
                            player.setDeltaMovement(v.x * 1.45D, v.y, v.z * 1.45D);
                        }
                    }
                }
                return;
            }

            if (!(player instanceof ServerPlayer sp)) return;
            ServerLevel sl = sp.serverLevel();

            // Keep addon infusion state synchronized bidirectionally with base AuramMods/Witchery InfusionEnergy
            if (sp.tickCount % 20 == 0 && WitcheryCompat.syncInfusionFromBaseIfNeeded(sp, data)) {
                inf = data.getInfusionType();
                ModNetwork.syncToClient(sp);
            }

            // Passive energy regeneration + Garment Stitch Lunar/Solar bonuses
            if (sp.tickCount % 40 == 0) {
                float regen = 1.2f + (data.getRecruitedCovenCount() * 0.35f);
                if (!sl.isDay() && GarmentStitchHelper.hasEquippedStitch(sp, GarmentStitchHelper.STITCH_LUNAR_ROSE)) {
                    regen += 2.2f;
                }
                if (sl.isDay() && GarmentStitchHelper.hasEquippedStitch(sp, GarmentStitchHelper.STITCH_SOLAR_ROSE)) {
                    sp.heal(0.75f);
                }
                // Bark lining self-mending in sunlight or on grass
                if (sl.isDay() && sp.tickCount % 120 == 0) {
                    GarmentStitchHelper.tickBarkLiningMend(sp);
                }
                float before = data.getInfusionEnergy();
                data.addInfusionEnergy(regen);
                WitcheryCompat.pushAddonEnergyToBase(sp, data);
                if (Math.abs(data.getInfusionEnergy() - before) >= 2.0f) {
                    ModNetwork.syncToClient(sp);
                }
            }

            // Overworld Infusion passive: Forest Stride (Speed I + gentle vigor on natural earth/wood/leaves, ZERO minerals!)
            if ("overworld".equals(inf) && sp.onGround() && !sp.isInWater() && sp.tickCount % 20 == 0) {
                BlockState below = sl.getBlockState(sp.blockPosition().below());
                if (isNaturalGround(below)) {
                    sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 35, 0, true, false));
                    if (sp.tickCount % 100 == 0 && sp.getHealth() < sp.getMaxHealth()) {
                        sp.heal(0.5f);
                    }
                }
            }

            // Infernal Infusion passive: extinguishes fire while energy > 10
            if ("infernal".equals(inf) && sp.isOnFire() && data.getInfusionEnergy() >= 10f) {
                sp.clearFire();
            }

            // Active Ghost of the Light channeling with native witchery:witch_hand (while using OR with Aegis active):
            // refractive invisibility + aggro drop + AUTOMATIC HARD-LIGHT BRIDGES underfoot!
            boolean lightChannel = "light".equals(inf)
                    && ((sp.isUsingItem() && WitcheryCompat.isWitchHand(sp.getUseItem()))
                        || (data.isLightShieldActive() && WitcheryCompat.isWitchHand(sp.getMainHandItem())));
            if (lightChannel) {
                if (sp.tickCount % 10 == 0) {
                    if (data.consumeInfusionEnergy(1.5f)) {
                        sp.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 30, 0, true, false));
                        sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 25, 2, true, false));
                        for (Monster m : sl.getEntitiesOfClass(Monster.class, new AABB(sp.blockPosition()).inflate(20.0))) {
                            if (m.getTarget() == sp) m.setTarget(null);
                        }
                        ModNetwork.syncToClient(sp);
                    }
                }
                // Automatic Hard-Light Bridge condensation beneath feet while moving over air/lava/water!
                BlockPos under = BlockPos.containing(sp.getX(), sp.getY() - 0.9, sp.getZ());
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        BlockPos plate = under.offset(dx, 0, dz);
                        BlockState st = sl.getBlockState(plate);
                        if ((st.isAir() || st.is(Blocks.WATER) || st.is(Blocks.LAVA)) && !sp.isShiftKeyDown()) {
                            LightBridgeBlock.placeTemporary(sl, plate, 140);
                        }
                    }
                }
            }

            // Personal Prismatic Shield particle shimmer
            if (data.isLightShieldActive() && sp.tickCount % 15 == 0) {
                if (data.getInfusionEnergy() < 4f) {
                    data.setLightShieldActive(false);
                    ModNetwork.syncToClient(sp);
                } else {
                    sl.sendParticles(ParticleTypes.END_ROD, sp.getX(), sp.getY() + 1.0, sp.getZ(), 3, 0.45, 0.6, 0.45, 0.01);
                }
            }
        });
    }

    @SubscribeEvent
    public static void onInfusionFall(LivingFallEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer sp)) return;

        // Owl Feather Stitch minor buff: -25% fall damage on any stitched garment
        if (GarmentStitchHelper.hasEquippedStitch(sp, GarmentStitchHelper.STITCH_OWL_FEATHER)) {
            event.setDamageMultiplier(event.getDamageMultiplier() * 0.75f);
        }

        if (event.getDistance() <= 3.0f) return;
        MagicDataProvider.get(sp).ifPresent(data -> {
            if ("overworld".equals(data.getInfusionType())) {
                BlockState below = sp.serverLevel().getBlockState(sp.blockPosition().below());
                if (isNaturalGround(below) && data.consumeInfusionEnergy(4f)) {
                    float impactRadius = Math.min(6.0f, event.getDistance() * 0.4f);
                    event.setDistance(0.0f);
                    event.setCanceled(true);
                    // Telluric shockwave knocks back nearby hostiles on heavy landing!
                    if (impactRadius >= 3.0f) {
                        for (LivingEntity e : sp.serverLevel().getEntitiesOfClass(LivingEntity.class,
                                new AABB(sp.blockPosition()).inflate(impactRadius), e -> e != sp)) {
                            Vec3 push = e.position().subtract(sp.position()).normalize().scale(0.85);
                            e.setDeltaMovement(push.x, 0.4, push.z);
                            e.hurtMarked = true;
                        }
                    }
                    sp.serverLevel().sendParticles(ParticleTypes.HAPPY_VILLAGER, sp.getX(), sp.getY() + 0.2, sp.getZ(), 14, 0.6, 0.2, 0.6, 0.05);
                    sp.serverLevel().playSound(null, sp.blockPosition(), SoundEvents.GRASS_FALL, SoundSource.PLAYERS, 1.0f, 0.9f);
                    ModNetwork.syncToClient(sp);
                }
            }
        });
    }

    @SubscribeEvent
    public static void onInfusionShieldHurt(LivingHurtEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer sp) || sp.level().isClientSide) return;

        // 1. Symbology Protego active deflection
        long protegoUntil = sp.getPersistentData().getLong("WITCProtegoUntil");
        if (protegoUntil > sp.level().getGameTime()) {
            int grade = sp.getPersistentData().getInt("WITCProtegoGrade");
            event.setAmount(event.getAmount() * 0.20f);
            sp.serverLevel().playSound(null, sp.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1.0f, 1.4f);
            if (grade >= 3 && event.getSource().getEntity() instanceof LivingEntity atk && atk != sp) {
                atk.hurt(sp.level().damageSources().indirectMagic(sp, sp), Math.max(3.0f, event.getAmount() * 1.5f));
            }
        }

        // 2. Ghost of the Light: Personal Prismatic Force Shield (Aegis Ward)!
        MagicDataProvider.get(sp).ifPresent(data -> {
            if (data.isLightShieldActive()) {
                float energyNeeded = Math.max(3f, event.getAmount() * 2.2f);
                if (data.consumeInfusionEnergy(energyNeeded)) {
                    event.setCanceled(true);
                    sp.serverLevel().playSound(null, sp.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.1f, 1.6f);
                    sp.serverLevel().sendParticles(ParticleTypes.FLASH, sp.getX(), sp.getY() + 1.0, sp.getZ(), 1, 0, 0, 0, 0);
                    // Refractive blinding flash & knockback against melee attackers!
                    if (event.getSource().getEntity() instanceof LivingEntity atk && atk != sp && atk.distanceTo(sp) < 5.0f) {
                        atk.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0));
                        Vec3 push = atk.position().subtract(sp.position()).normalize().scale(0.9);
                        atk.setDeltaMovement(push.x, 0.35, push.z);
                        atk.hurtMarked = true;
                    }
                    ModNetwork.syncToClient(sp);
                } else {
                    data.setLightShieldActive(false);
                    sp.displayClientMessage(Component.literal("✧ Tu Égida Prismática se ha sobrecargado por falta de energía.")
                            .withStyle(ChatFormatting.RED), true);
                    ModNetwork.syncToClient(sp);
                }
            }
        });
    }

    public static void onLeftClickEntityWithFocus(ServerPlayer sp, LivingEntity target) {
        MagicDataProvider.get(sp).ifPresent(data -> {
            ServerLevel sl = sp.serverLevel();
            switch (data.getInfusionType()) {
                case "light" -> {
                    // Prismatic Stasis Prison around target (2-radius hollow barrier cage!)
                    if (data.consumeInfusionEnergy(16f)) {
                        encaseInLightPrison(sl, target.blockPosition(), 160);
                        target.setDeltaMovement(Vec3.ZERO);
                        sl.playSound(null, target.blockPosition(), SoundEvents.GLASS_PLACE, SoundSource.PLAYERS, 1.0f, 1.4f);
                        sp.displayClientMessage(Component.literal("❖ Prisión de Estasis Prismática desplegada.")
                                .withStyle(ChatFormatting.AQUA), true);
                        ModNetwork.syncToClient(sp);
                    }
                }
                case "overworld" -> {
                    // Biome-adapted Leaf & Root Cage (6s anti-spam cooldown per target, just like 1.7.10!)
                    long lastRoot = target.getPersistentData().getLong("WITCLastRootTime");
                    if (sl.getGameTime() - lastRoot >= 120L && data.consumeInfusionEnergy(10f)) {
                        target.getPersistentData().putLong("WITCLastRootTime", sl.getGameTime());
                        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 4));
                        target.addEffect(new MobEffectInstance(ModEffects.ROOTED.get(), 80, 1));
                        target.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 80, 1));

                        BlockState leafState = selectBiomeLeaves(sl, target.blockPosition());
                        List<BlockPos> placed = new ArrayList<>();
                        int[][] offsets = {{1, 0, 0}, {-1, 0, 0}, {0, 0, 1}, {0, 0, -1}, {0, 2, 0}};
                        BlockPos base = target.blockPosition();
                        for (int[] off : offsets) {
                            BlockPos lp = base.offset(off[0], off[1], off[2]);
                            if (sl.getBlockState(lp).isAir() || sl.getBlockState(lp).canBeReplaced()) {
                                sl.setBlockAndUpdate(lp, leafState);
                                placed.add(lp);
                            }
                        }
                        scheduleTemporaryBlocks(sl, placed, 80);
                        sl.playSound(null, base, SoundEvents.AZALEA_LEAVES_PLACE, SoundSource.PLAYERS, 1.0f, 0.9f);
                        ModNetwork.syncToClient(sp);
                    }
                }
                case "infernal" -> {
                    // Demonic Subjugation
                    if (target instanceof Mob mob && target.getMaxHealth() <= 80f && data.consumeInfusionEnergy(22f)) {
                        mob.addEffect(new MobEffectInstance(ModEffects.MARIONETTE.get(), 400, 0));
                        List<Monster> nearby = sl.getEntitiesOfClass(Monster.class, new AABB(mob.blockPosition()).inflate(16.0), m -> m != mob);
                        if (!nearby.isEmpty()) mob.setTarget(nearby.get(0));
                        sp.displayClientMessage(Component.literal("🔥 Criatura sometida por Ánima Infernal.")
                                .withStyle(ChatFormatting.RED), true);
                        ModNetwork.syncToClient(sp);
                    }
                }
                case "otherwhere" -> {
                    // Spatial Swap / Phase Banishment push
                    if (data.consumeInfusionEnergy(14f)) {
                        Vec3 myPos = sp.position();
                        Vec3 theirPos = target.position();
                        sp.teleportTo(theirPos.x, theirPos.y, theirPos.z);
                        target.teleportTo(myPos.x, myPos.y, myPos.z);
                        sl.playSound(null, sp.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0f, 1.2f);
                        ModNetwork.syncToClient(sp);
                    }
                }
            }
        });
    }

    public static void onReleaseFocus(ServerPlayer sp, int chargeTicks) {
        MagicDataProvider.get(sp).ifPresent(data -> {
            ServerLevel sl = sp.serverLevel();
            String inf = data.getInfusionType();
            BlockHitResult hit = sl.clip(new ClipContext(
                    sp.getEyePosition(),
                    sp.getEyePosition().add(sp.getViewVector(1.0F).scale(22.0)),
                    ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, sp));

            switch (inf) {
                case "light" -> {
                    if (sp.isShiftKeyDown() && hit.getType() == HitResult.Type.MISS) {
                        // Toggle Personal Prismatic Force Shield (Aegis Ward)!
                        boolean next = !data.isLightShieldActive();
                        data.setLightShieldActive(next);
                        sl.playSound(null, sp.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.8f, next ? 1.5f : 0.8f);
                        sp.displayClientMessage(Component.literal(next
                                        ? "🛡 Égida Prismática Personal ACTIVADA (absorbe ataques con energía)."
                                        : "🛡 Égida Prismática Personal desactivada.")
                                .withStyle(ChatFormatting.AQUA), true);
                        ModNetwork.syncToClient(sp);
                    } else if (sp.isShiftKeyDown() && hit.getType() == HitResult.Type.BLOCK) {
                        // Directed 20-block Hard-Light Bridge or Frontal Force Wall!
                        if (hit.getDirection() == Direction.UP && data.consumeInfusionEnergy(12f)) {
                            placeFrontalForceWall(sl, sp, hit.getBlockPos().above(), 240);
                            ModNetwork.syncToClient(sp);
                        } else if (hit.getDirection().getAxis().isHorizontal() && data.consumeInfusionEnergy(10f)) {
                            Direction dir = hit.getDirection();
                            for (int i = 1; i <= 20; i++) {
                                BlockPos bp = hit.getBlockPos().relative(dir, i);
                                if (!sl.getBlockState(bp).isAir() && !sl.getBlockState(bp).canBeReplaced()) break;
                                LightBridgeBlock.placeTemporary(sl, bp, 280);
                            }
                            sl.playSound(null, hit.getBlockPos(), SoundEvents.AMETHYST_CLUSTER_PLACE, SoundSource.PLAYERS, 1.0f, 1.3f);
                            sp.displayClientMessage(Component.literal("❖ Puente de Luz Sólida proyectado (20 bloques).")
                                    .withStyle(ChatFormatting.AQUA), true);
                            ModNetwork.syncToClient(sp);
                        }
                    } else if (chargeTicks >= 18 && data.consumeInfusionEnergy(28f)) {
                        // Hemispherical Sanctuary Force Dome (radius 5) + Repulsor Shockwave!
                        deploySanctuaryForceDome(sl, sp, sp.blockPosition(), 5, 240);
                        sp.displayClientMessage(Component.literal("🛡 ¡Cúpula de Fuerza Refractiva desplegada!")
                                .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD), true);
                        ModNetwork.syncToClient(sp);
                    }
                }
                case "overworld" -> {
                    if (hit.getType() == HitResult.Type.BLOCK) {
                        BlockPos bp = hit.getBlockPos();
                        BlockState st = sl.getBlockState(bp);

                        // 1. Sneak + Click on plant/crop -> Touch of Life (16-block ranged Bonemeal)
                        if (sp.isShiftKeyDown() && chargeTicks < 18) {
                            if (BoneMealItem.applyBonemeal(new ItemStack(Items.BONE_MEAL), sl, bp, sp)) {
                                if (data.consumeInfusionEnergy(4f)) {
                                    sl.levelEvent(1505, bp, 0);
                                    ModNetwork.syncToClient(sp);
                                }
                                return;
                            }
                        }

                        // 2. Sneak + Charge >= 18 ticks on ground -> Briar & Bark Defensive Wall (5x3)!
                        if (sp.isShiftKeyDown() && chargeTicks >= 18 && data.consumeInfusionEnergy(16f)) {
                            placeBriarBarkWall(sl, sp, bp.above(), 180);
                            sp.displayClientMessage(Component.literal("🌿 Muralla de Corteza y Espinas alzada.")
                                    .withStyle(ChatFormatting.GREEN), true);
                            ModNetwork.syncToClient(sp);
                            return;
                        }

                        // 3. Charge >= 25 ticks on Wood/Log -> Awaken Sylvan Guardian (45s ally)!
                        if (chargeTicks >= 25 && (st.is(BlockTags.LOGS) || st.is(BlockTags.PLANKS)) && data.consumeInfusionEnergy(30f)) {
                            IronGolem guardian = EntityType.IRON_GOLEM.create(sl);
                            if (guardian != null) {
                                guardian.moveTo(bp.getX() + 0.5, bp.getY() + 1.0, bp.getZ() + 0.5, sp.getYRot(), 0f);
                                guardian.setPlayerCreated(true);
                                guardian.setCustomName(Component.literal("Guardián Silvano de " + sp.getGameProfile().getName())
                                        .withStyle(ChatFormatting.GREEN));
                                guardian.getPersistentData().putLong("WITCDespawnAt", sl.getGameTime() + 900L);
                                sl.addFreshEntity(guardian);
                                sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, guardian.getX(), guardian.getY() + 1.2, guardian.getZ(), 30, 0.6, 0.8, 0.6, 0.05);
                                sl.playSound(null, bp, SoundEvents.WOOD_PLACE, SoundSource.PLAYERS, 1.2f, 0.7f);
                                sp.displayClientMessage(Component.literal("🌳 ¡Un Guardián Silvano despierta de la madera para protegerte (45s)!")
                                        .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD), true);
                                ModNetwork.syncToClient(sp);
                                return;
                            }
                        }

                        // 4. Quick Right-Click on Stone or Earth -> 3x3 Cave Excavation!
                        if (!sp.isShiftKeyDown() && chargeTicks < 18 && isExcavatableStoneOrEarth(sl, bp, st)) {
                            if (sp.position().distanceToSqr(Vec3.atCenterOf(bp)) <= 81.0D) {
                                excavate3x3Cave(sl, sp, data, bp, hit.getDirection());
                            }
                            return;
                        }

                        // 5. Horizontal wall face (Sneak+Click on stone/earth, or Click on non-excavatable wall) -> 24-block Vertical Vine Ladder!
                        if (hit.getDirection().getAxis().isHorizontal() && data.consumeInfusionEnergy(5f)) {
                            Direction face = hit.getDirection();
                            BooleanProperty vineProp = VineBlock.getPropertyForFace(face.getOpposite());
                            for (int h = 0; h < 24; h++) {
                                BlockPos wallPos = bp.above(h);
                                if (!sl.getBlockState(wallPos).isSolid()) break;
                                BlockPos vinePos = wallPos.relative(face);
                                if (sl.getBlockState(vinePos).isAir()) {
                                    sl.setBlockAndUpdate(vinePos, Blocks.VINE.defaultBlockState().setValue(vineProp, true));
                                } else {
                                    break;
                                }
                            }
                            sl.playSound(null, bp, SoundEvents.VINE_PLACE, SoundSource.PLAYERS, 1.0f, 1.0f);
                            ModNetwork.syncToClient(sp);
                        }
                    }
                }
                case "otherwhere" -> {
                    // Instant Spatial Blink up to 24 blocks!
                    if (data.consumeInfusionEnergy(12f)) {
                        Vec3 dest = hit.getType() == HitResult.Type.BLOCK
                                ? Vec3.atBottomCenterOf(hit.getBlockPos().relative(hit.getDirection()))
                                : sp.getEyePosition().add(sp.getViewVector(1.0F).scale(16.0));
                        sl.sendParticles(ParticleTypes.PORTAL, sp.getX(), sp.getY() + 1.0, sp.getZ(), 24, 0.4, 0.6, 0.4, 0.2);
                        sp.teleportTo(dest.x, dest.y, dest.z);
                        sp.resetFallDistance();
                        sl.playSound(null, sp.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0f, 1.15f);
                        ModNetwork.syncToClient(sp);
                    }
                }
                case "infernal" -> {
                    if (chargeTicks >= 15 && data.consumeInfusionEnergy(24f)) {
                        // Hellfire Shockwave Nova
                        sl.sendParticles(ParticleTypes.FLAME, sp.getX(), sp.getY() + 1.0, sp.getZ(), 60, 2.5, 0.6, 2.5, 0.08);
                        sl.playSound(null, sp.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.1f, 0.85f);
                        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(sp.blockPosition()).inflate(6.0), e -> e != sp)) {
                            e.setSecondsOnFire(8);
                            e.hurt(sl.damageSources().indirectMagic(sp, sp), 10.0f);
                            Vec3 push = e.position().subtract(sp.position()).normalize().scale(1.1);
                            e.setDeltaMovement(push.x, 0.4, push.z);
                            e.hurtMarked = true;
                        }
                        ModNetwork.syncToClient(sp);
                    }
                }
            }
        });
    }

    private static void deploySanctuaryForceDome(ServerLevel sl, ServerPlayer caster, BlockPos center, int radius, int durationTicks) {
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dy = 0; dy <= radius; dy++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
                    if (dist >= radius - 0.65 && dist <= radius + 0.45) {
                        LightBridgeBlock.placeTemporary(sl, center.offset(dx, dy, dz), durationTicks);
                    }
                }
            }
        }
        // Repel hostile monsters outside the dome perimeter!
        for (Monster m : sl.getEntitiesOfClass(Monster.class, new AABB(center).inflate(radius + 1.5))) {
            Vec3 out = m.position().subtract(Vec3.atCenterOf(center)).normalize().scale(1.6);
            m.setDeltaMovement(out.x, 0.45, out.z);
            m.hurtMarked = true;
        }
        sl.playSound(null, center, SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.2f, 1.35f);
    }

    private static void placeFrontalForceWall(ServerLevel sl, ServerPlayer sp, BlockPos origin, int durationTicks) {
        Direction right = sp.getDirection().getClockWise();
        for (int w = -2; w <= 2; w++) {
            for (int h = 0; h < 3; h++) {
                LightBridgeBlock.placeTemporary(sl, origin.relative(right, w).above(h), durationTicks);
            }
        }
        sl.playSound(null, origin, SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1.0f, 1.3f);
    }

    private static void encaseInLightPrison(ServerLevel sl, BlockPos center, int durationTicks) {
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int dy = 0; dy <= 2; dy++) {
                    if (Math.abs(dx) == 1 || Math.abs(dz) == 1 || dy == 2) {
                        LightBridgeBlock.placeTemporary(sl, center.offset(dx, dy, dz), durationTicks);
                    }
                }
            }
        }
    }

    private static void placeBriarBarkWall(ServerLevel sl, ServerPlayer sp, BlockPos origin, int durationTicks) {
        Direction right = sp.getDirection().getClockWise();
        List<BlockPos> placed = new ArrayList<>();
        BlockState leaf = selectBiomeLeaves(sl, origin);
        for (int w = -2; w <= 2; w++) {
            for (int h = 0; h < 3; h++) {
                BlockPos bp = origin.relative(right, w).above(h);
                if (sl.getBlockState(bp).isAir() || sl.getBlockState(bp).canBeReplaced()) {
                    sl.setBlockAndUpdate(bp, h == 0 ? Blocks.OAK_LOG.defaultBlockState() : leaf);
                    placed.add(bp);
                }
            }
        }
        scheduleTemporaryBlocks(sl, placed, durationTicks);
        sl.playSound(null, origin, SoundEvents.WOOD_PLACE, SoundSource.PLAYERS, 1.0f, 0.85f);
    }

    private static BlockState selectBiomeLeaves(ServerLevel sl, BlockPos pos) {
        Holder<Biome> biome = sl.getBiome(pos);
        String key = biome.unwrapKey().map(k -> k.location().getPath()).orElse("");
        Block leaf = Blocks.OAK_LEAVES;
        if (key.contains("taiga") || key.contains("snow") || key.contains("frozen") || key.contains("grove")) {
            leaf = Blocks.SPRUCE_LEAVES;
        } else if (key.contains("birch")) {
            leaf = Blocks.BIRCH_LEAVES;
        } else if (key.contains("jungle")) {
            leaf = Blocks.JUNGLE_LEAVES;
        } else if (key.contains("dark_forest")) {
            leaf = Blocks.DARK_OAK_LEAVES;
        } else if (key.contains("savanna") || key.contains("badlands")) {
            leaf = Blocks.ACACIA_LEAVES;
        } else if (key.contains("swamp") || key.contains("mangrove")) {
            leaf = Blocks.MANGROVE_LEAVES;
        }
        return leaf.defaultBlockState();
    }

    @SubscribeEvent
    public static void onWitchDeathDropHand(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (victim.level().isClientSide) return;
        // Vanilla Witch & CovenWitch already drop witchery:witchhand via AuramMods/Witchery's WitcheryMobDrops
        if (!(victim instanceof RivalWitchEntity)) return;
        if (!(event.getSource().getEntity() instanceof Player killer)) return;

        boolean ritualBlade = WitcheryCompat.isBoline(killer.getMainHandItem())
                || WitcheryCompat.isArthana(killer.getMainHandItem())
                || WitcheryCompat.isWitchHand(killer.getMainHandItem());
        float chance = ritualBlade ? 0.50f : 0.33f;
        if (victim.getRandom().nextFloat() < chance) {
            ItemStack drop = WitcheryCompat.createResolvedStack(
                    1, Items.AMETHYST_SHARD, "witchery:witchhand");
            victim.level().addFreshEntity(new ItemEntity(
                    victim.level(), victim.getX(), victim.getY() + 0.4, victim.getZ(), drop));
        }
    }

    @SubscribeEvent
    public static void onLeftClickBlockExcavate(PlayerInteractEvent.LeftClickBlock event) {
        Player player = event.getEntity();
        ItemStack held = player.getMainHandItem();
        // Strictly requires holding la Mano de Bruja (Witch's Hand), NEVER empty bare hand!
        if (!WitcheryCompat.isWitchHand(held) || player.isShiftKeyDown()) return;

        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        if (!isExcavatableStoneOrEarth(level, pos, state)) return;

        MagicDataProvider.get(player).ifPresent(data -> {
            if (!"overworld".equals(data.getInfusionType())) return;
            if (!level.isClientSide && player instanceof ServerPlayer sp && level instanceof ServerLevel sl) {
                Direction face = event.getFace() != null ? event.getFace() : sp.getDirection().getOpposite();
                if (excavate3x3Cave(sl, sp, data, pos, face)) {
                    event.setCanceled(true);
                }
            }
        });
    }

    @SubscribeEvent
    public static void onRightClickBlockWitchHandExcavate(PlayerInteractEvent.RightClickBlock event) {
        if (event.getHand() != InteractionHand.MAIN_HAND) return;
        Player player = event.getEntity();
        ItemStack held = player.getMainHandItem();
        // Supports native AuramMods/Witchery witchhand right-click excavation
        if (!WitcheryCompat.isWitchHand(held) || player.isShiftKeyDown()) return;

        Level level = event.getLevel();
        BlockPos pos = event.getPos();
        BlockState state = level.getBlockState(pos);
        if (!isExcavatableStoneOrEarth(level, pos, state)) return;

        MagicDataProvider.get(player).ifPresent(data -> {
            if (!"overworld".equals(data.getInfusionType())) return;
            if (level.isClientSide) {
                player.swing(InteractionHand.MAIN_HAND);
            } else if (player instanceof ServerPlayer sp && level instanceof ServerLevel sl) {
                Direction face = event.getFace() != null ? event.getFace() : sp.getDirection().getOpposite();
                if (excavate3x3Cave(sl, sp, data, pos, face)) {
                    player.swing(InteractionHand.MAIN_HAND, true);
                    event.setCanceled(true);
                }
            }
        });
    }

    public static boolean excavate3x3Cave(ServerLevel sl, ServerPlayer sp, IPlayerMagicData data,
                                          BlockPos center, Direction face) {
        long now = sl.getGameTime();
        long lastDig = sp.getPersistentData().getLong("WITCLastOverworldDig");
        if (now - lastDig < 5L) return false; // Smooth 0.25s cadence for rapid cave carving

        if (!sp.isCreative() && !data.consumeInfusionEnergy(3.5f)) {
            sp.displayClientMessage(Component.literal("⚡ Energía insuficiente para moldear la roca (requiere 4⚡).")
                    .withStyle(ChatFormatting.RED), true);
            return false;
        }
        sp.getPersistentData().putLong("WITCLastOverworldDig", now);

        ItemStack virtualPick = new ItemStack(Items.IRON_PICKAXE);
        int brokenCount = 0;

        for (int a = -1; a <= 1; a++) {
            for (int b = -1; b <= 1; b++) {
                BlockPos targetPos = switch (face.getAxis()) {
                    case Y -> center.offset(a, 0, b);
                    case Z -> center.offset(a, b, 0);
                    case X -> center.offset(0, b, a);
                };
                BlockState st = sl.getBlockState(targetPos);
                if (isExcavatableStoneOrEarth(sl, targetPos, st)) {
                    if (!sp.isCreative()) {
                        Block.dropResources(st, sl, targetPos, null, sp, virtualPick);
                    }
                    sl.setBlock(targetPos, Blocks.AIR.defaultBlockState(), 3);
                    brokenCount++;
                }
            }
        }

        if (brokenCount > 0) {
            sl.playSound(null, center, SoundEvents.DEEPSLATE_BREAK, SoundSource.BLOCKS, 1.0f, 0.85f);
            sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                    center.getX() + 0.5, center.getY() + 0.5, center.getZ() + 0.5,
                    8, 0.6, 0.6, 0.6, 0.01);
            ModNetwork.syncToClient(sp);
            return true;
        }
        return false;
    }

    public static boolean isExcavatableStoneOrEarth(Level level, BlockPos pos, BlockState st) {
        if (st.isAir() || st.is(Tags.Blocks.ORES) || level.getBlockEntity(pos) != null) return false;
        if (st.getDestroySpeed(level, pos) < 0f) return false;
        return st.is(BlockTags.BASE_STONE_OVERWORLD)
                || st.is(BlockTags.BASE_STONE_NETHER)
                || st.is(BlockTags.DIRT)
                || st.is(BlockTags.SAND)
                || st.is(BlockTags.TERRACOTTA)
                || st.is(Blocks.COBBLESTONE)
                || st.is(Blocks.MOSSY_COBBLESTONE)
                || st.is(Blocks.COBBLED_DEEPSLATE)
                || st.is(Blocks.SANDSTONE)
                || st.is(Blocks.RED_SANDSTONE)
                || st.is(Blocks.GRAVEL)
                || st.is(Blocks.CLAY)
                || st.is(Blocks.DRIPSTONE_BLOCK)
                || st.is(Blocks.CALCITE)
                || st.is(Blocks.SMOOTH_BASALT);
    }

    private static boolean isNaturalGround(BlockState st) {
        return st.is(BlockTags.DIRT) || st.is(BlockTags.LEAVES) || st.is(BlockTags.LOGS)
                || st.is(BlockTags.PLANKS) || st.is(Blocks.MOSS_BLOCK) || st.is(Blocks.HAY_BLOCK);
    }
}
