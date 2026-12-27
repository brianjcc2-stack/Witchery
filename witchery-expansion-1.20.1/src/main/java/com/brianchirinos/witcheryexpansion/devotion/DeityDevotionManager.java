package com.brianchirinos.witcheryexpansion.devotion;

import com.brianchirinos.witcheryexpansion.WitcheryExpansion;
import com.brianchirinos.witcheryexpansion.block.RitualFocusCandleBlock;
import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.demon.DemonPatron;
import com.brianchirinos.witcheryexpansion.demon.DemonicContractSavedData;
import com.brianchirinos.witcheryexpansion.effect.ModEffects;
import com.brianchirinos.witcheryexpansion.entity.CovenSisterEntity;
import com.brianchirinos.witcheryexpansion.integration.LeonardsUrnBridge;
import com.brianchirinos.witcheryexpansion.integration.WitcheryCompat;
import com.brianchirinos.witcheryexpansion.network.ModNetwork;
import com.brianchirinos.witcheryexpansion.path.MajorPath;
import com.brianchirinos.witcheryexpansion.path.MorphManager;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/**
 * Physical prayer, devotion progression (Ranks I–IV), abandonment wrath, passive synergies,
 * and active Miracles for the 5-deity Witchery Pantheon (led by Maître Léonard).
 */
@Mod.EventBusSubscriber(modid = WitcheryExpansion.MOD_ID)
public final class DeityDevotionManager {
    private static final long PRAYER_COOLDOWN = 2400L;      // 2 min
    private static final long MIRACLE_COOLDOWN = 6000L;     // 5 min
    private static final long SWITCH_CONFIRM_WINDOW = 600L; // 30 s
    private static final long DEATH_GRACE_COOLDOWN = 36000L;// 30 min

    private DeityDevotionManager() {
    }

    public static int getDeityRank(ServerPlayer sp, Deity expected) {
        DevotionSavedData.DevotionRecord rec = DevotionSavedData.get(sp.serverLevel()).getOrCreate(sp.getUUID());
        return rec.deity == expected ? rec.getRank() : 0;
    }

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.isCanceled() || event.getLevel().isClientSide || event.getHand() != InteractionHand.MAIN_HAND) return;
        if (!(event.getEntity() instanceof ServerPlayer sp) || !sp.isShiftKeyDown()) return;

        ServerLevel sl = sp.serverLevel();
        BlockPos pos = event.getPos();
        BlockState state = sl.getBlockState(pos);
        ItemStack held = event.getItemStack();

        boolean isLitCandle = state.getBlock() instanceof RitualFocusCandleBlock
                && state.getValue(RitualFocusCandleBlock.LIT);
        boolean isAltar = WitcheryCompat.isAltar(state);
        boolean isCauldron = WitcheryCompat.isWitchCauldron(state);
        if (!isLitCandle && !isAltar && !isCauldron) return;

        // Empty hand on a lit Ritual/Skull Candle triggers your deity's Miracle (Rank III+)
        if (held.isEmpty()) {
            if (isLitCandle) {
                DevotionSavedData.DevotionRecord rec = DevotionSavedData.get(sl).getOrCreate(sp.getUUID());
                if (rec.deity != null) {
                    invokeMiracle(sl, sp);
                    event.setCanceled(true);
                    event.setCancellationResult(InteractionResult.CONSUME);
                }
            }
            return;
        }

        // Altar with non-offering items passes through normally
        Deity.OfferingMatch match = Deity.matchOffering(held);
        if (match == null) return;

        // Cauldron prayer accepts Léonard (always) or your currently devoted deity
        if (isCauldron && match.deity() != Deity.LEONARD) {
            DevotionSavedData.DevotionRecord rec = DevotionSavedData.get(sl).getOrCreate(sp.getUUID());
            if (rec.deity != match.deity()) return;
        }

        handlePrayerOffering(sl, sp, pos, held, match, isCauldron, false);
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.CONSUME);
    }

    public static void handlePrayerOffering(ServerLevel sl, ServerPlayer sp, BlockPos shrinePos,
                                            ItemStack held, Deity.OfferingMatch match,
                                            boolean atCauldron, boolean atStatue) {
        DevotionSavedData saved = DevotionSavedData.get(sl);
        DevotionSavedData.DevotionRecord rec = saved.getOrCreate(sp.getUUID());
        long now = sl.getServer().overworld().getGameTime();
        Deity target = match.deity();

        // 1. First-time consecration!
        if (rec.deity == null) {
            if (match.consume() && !sp.getAbilities().instabuild) held.shrink(1);
            rec.deity = target;
            rec.xp = Math.max(10, match.devotionXp());
            rec.totalPrayers = 1;
            rec.lastPrayerTime = now;
            rec.pendingSwitchDeity = null;
            saved.markDirty();
            syncFavorAndBranchXp(sl, sp, target, match.devotionXp());
            playDeityEffect(sl, shrinePos, target, true);
            sp.sendSystemMessage(Component.translatable("message.witchery_expansion.devotion.consecrated",
                            Component.translatable(target.getNameKey()),
                            Component.translatable(target.getTitleKey()))
                    .withStyle(target.getColor(), ChatFormatting.BOLD));
            grantPrayerBlessing(sl, sp, target, rec.getRank(), atCauldron);
            return;
        }

        // 2. Offering to a DIFFERENT deity -> 2-step confirmation + abandonment wrath!
        if (rec.deity != target) {
            if (rec.pendingSwitchDeity == target && now - rec.pendingSwitchAt <= SWITCH_CONFIRM_WINDOW) {
                Deity abandoned = rec.deity;
                if (match.consume() && !sp.getAbilities().instabuild) held.shrink(1);
                applyAbandonmentWrath(sl, sp, abandoned);
                rec.deity = target;
                rec.xp = Math.max(10, match.devotionXp());
                rec.totalPrayers = 1;
                rec.lastPrayerTime = now;
                rec.lastMiracleTime = now; // 5-min penalty before new miracle
                rec.pendingSwitchDeity = null;
                saved.markDirty();
                syncFavorAndBranchXp(sl, sp, target, match.devotionXp());
                playDeityEffect(sl, shrinePos, target, true);
                sp.sendSystemMessage(Component.translatable("message.witchery_expansion.devotion.switched",
                                Component.translatable(abandoned.getNameKey()),
                                Component.translatable(target.getNameKey()))
                        .withStyle(target.getColor(), ChatFormatting.BOLD));
                grantPrayerBlessing(sl, sp, target, rec.getRank(), atCauldron);
            } else {
                rec.pendingSwitchDeity = target;
                rec.pendingSwitchAt = now;
                saved.markDirty();
                sp.sendSystemMessage(Component.translatable("message.witchery_expansion.devotion.switch_warn",
                                Component.translatable(rec.deity.getNameKey()),
                                Component.translatable(target.getNameKey()))
                        .withStyle(ChatFormatting.YELLOW));
            }
            return;
        }

        // 3. Prayer to your CURRENT deity (cooldown check)
        if (!sp.isCreative() && now - rec.lastPrayerTime < PRAYER_COOLDOWN) {
            long secs = (PRAYER_COOLDOWN - (now - rec.lastPrayerTime)) / 20L;
            sp.displayClientMessage(Component.translatable("message.witchery_expansion.devotion.pray_cd", secs)
                    .withStyle(ChatFormatting.YELLOW), true);
            return;
        }

        int prevRank = rec.getRank();
        if (match.consume() && !sp.getAbilities().instabuild) held.shrink(1);

        float mult = computeContextMultiplier(sl, sp, shrinePos, target, atCauldron, atStatue);
        int gain = Math.max(5, Math.round(match.devotionXp() * mult));
        rec.xp += gain;
        rec.totalPrayers++;
        rec.lastPrayerTime = now;
        rec.pendingSwitchDeity = null;
        int newRank = rec.getRank();
        saved.markDirty();

        syncFavorAndBranchXp(sl, sp, target, gain);
        playDeityEffect(sl, shrinePos, target, newRank > prevRank);
        sp.sendSystemMessage(Component.translatable("message.witchery_expansion.devotion.prayed",
                        Component.translatable(target.getNameKey()), gain,
                        mult > 1.01f ? String.format(" (×%.1f)", mult) : "",
                        newRank, rec.xp)
                .withStyle(target.getColor()));

        if (newRank > prevRank) {
            sp.sendSystemMessage(Component.translatable("message.witchery_expansion.devotion.rank_up",
                            Component.translatable(target.getNameKey()), newRank,
                            Component.translatable(target.getRankKey(newRank)))
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
            sl.playSound(null, sp.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.9f, 0.9f);
        }

        grantPrayerBlessing(sl, sp, target, newRank, atCauldron);
    }

    private static float computeContextMultiplier(ServerLevel sl, ServerPlayer sp, BlockPos shrinePos,
                                                  Deity deity, boolean atCauldron, boolean atStatue) {
        float mult = atStatue ? 1.5f : 1.0f;
        boolean night = !sl.isDay();
        boolean fullMoon = MorphManager.isFullMoonNight(sl);
        boolean outdoors = sl.canSeeSky(sp.blockPosition());

        switch (deity) {
            case LEONARD -> {
                if (night) mult += 0.5f;
                if (fullMoon) mult += 0.5f;
                if (atCauldron) mult += 0.35f;
            }
            case LILITH -> {
                if (night) mult += 0.5f;
                if (fullMoon) mult += 0.4f;
                if (MagicDataProvider.get(sp).map(d -> d.getMajorPath() == MajorPath.VAMPIRE).orElse(false)) mult += 0.4f;
            }
            case HUNTSMAN -> {
                if (outdoors) mult += 0.4f;
                if (sl.isRaining() || fullMoon) mult += 0.4f;
                if (MagicDataProvider.get(sp).map(d -> d.getMajorPath() == MajorPath.WEREWOLF || d.getMajorPath() == MajorPath.ANIMAGUS).orElse(false)) {
                    mult += 0.35f;
                }
            }
            case DEATH -> {
                if (night) mult += 0.45f;
                if (MagicDataProvider.get(sp).map(d -> d.getMajorPath() == MajorPath.SPIRIT_WALKER).orElse(false)) mult += 0.45f;
            }
            case TORMENT -> {
                if (sl.dimension().equals(Level.NETHER) || sl.dimension().location().getPath().contains("torment")) mult += 0.8f;
                else if (night) mult += 0.35f;
            }
        }

        // Sabbath Coven bonus: nearby Coven Sisters or fellow witches boost prayer!
        int covenNear = sl.getEntitiesOfClass(LivingEntity.class, new AABB(shrinePos).inflate(12.0),
                e -> e != sp && (e instanceof CovenSisterEntity || e instanceof Player)).size();
        if (covenNear > 0) mult += Math.min(0.6f, covenNear * 0.25f);
        return mult;
    }

    private static void grantPrayerBlessing(ServerLevel sl, ServerPlayer sp, Deity deity, int rank, boolean atCauldron) {
        MagicDataProvider.get(sp).ifPresent(d -> {
            d.addInfusionEnergy(35f + rank * 15f);
            ModNetwork.syncToClient(sp);
        });

        switch (deity) {
            case LEONARD -> {
                sp.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 1200 * rank, 0, true, false));
                if (rank >= 2) {
                    int cap = rank >= 4 ? 10 : LeonardsUrnBridge.CHARGES_PER_FLASK;
                    int refilled = LeonardsUrnBridge.rechargeUrnSlots(sp, rank >= 3 ? 4 : 2, cap);
                    if (refilled > 0) {
                        sp.displayClientMessage(Component.translatable("message.witchery_expansion.devotion.urn_recharged", refilled)
                                .withStyle(ChatFormatting.LIGHT_PURPLE), true);
                    }
                }
                if (atCauldron && rank >= 2) {
                    sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 1800, 0, true, false));
                }
            }
            case LILITH -> {
                sp.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 2400 * rank, 0, true, false));
                MagicDataProvider.get(sp).ifPresent(d -> {
                    if (d.getMajorPath() == MajorPath.VAMPIRE) {
                        d.setBloodPool(Math.min(500, d.getBloodPool() + 60 * rank));
                        ModNetwork.syncToClient(sp);
                    }
                });
            }
            case HUNTSMAN -> {
                sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 1800 * rank, rank >= 3 ? 1 : 0, true, false));
                if (rank >= 2) {
                    sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 1800, 0, true, false));
                }
                sp.getFoodData().eat(2, 0.4f);
            }
            case DEATH -> {
                sp.removeEffect(MobEffects.POISON);
                sp.removeEffect(MobEffects.WITHER);
                sp.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 1200 * rank, 0, true, false));
                if (rank >= 2) {
                    sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 1800, 0, true, false));
                    sp.addEffect(new MobEffectInstance(ModEffects.SPECTRAL_SIGHT.get(), 2400, 0, true, false));
                }
            }
            case TORMENT -> {
                sp.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 1800, 0, true, false));
                sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 900 * rank, 0, true, false));
            }
        }
    }

    public static boolean invokeMiracleForDeity(ServerLevel sl, ServerPlayer sp, Deity expected) {
        DevotionSavedData.DevotionRecord rec = DevotionSavedData.get(sl).getOrCreate(sp.getUUID());
        if (rec.deity != expected) {
            DeityMentor.speakAsync(sp, expected, "");
            return false;
        }
        return invokeMiracle(sl, sp);
    }

    public static boolean invokeMiracle(ServerLevel sl, ServerPlayer sp) {
        DevotionSavedData saved = DevotionSavedData.get(sl);
        DevotionSavedData.DevotionRecord rec = saved.getOrCreate(sp.getUUID());
        if (rec.deity == null) {
            sp.sendSystemMessage(Component.translatable("message.witchery_expansion.devotion.none")
                    .withStyle(ChatFormatting.GRAY));
            return false;
        }
        int rank = rec.getRank();
        if (rank < 3) {
            sp.sendSystemMessage(Component.translatable("message.witchery_expansion.devotion.need_rank3",
                            Component.translatable(rec.deity.getNameKey()), rank)
                    .withStyle(ChatFormatting.YELLOW));
            return false;
        }
        long now = sl.getServer().overworld().getGameTime();
        if (!sp.isCreative() && now - rec.lastMiracleTime < MIRACLE_COOLDOWN) {
            long secs = (MIRACLE_COOLDOWN - (now - rec.lastMiracleTime)) / 20L;
            sp.displayClientMessage(Component.translatable("message.witchery_expansion.devotion.miracle_cd", secs)
                    .withStyle(ChatFormatting.YELLOW), true);
            return false;
        }
        rec.lastMiracleTime = now;
        saved.markDirty();

        Deity d = rec.deity;
        AABB area = new AABB(sp.blockPosition()).inflate(10.0);
        List<LivingEntity> foes = sl.getEntitiesOfClass(LivingEntity.class, area,
                e -> e != sp && !(e instanceof Wolf w && w.isTame() && sp.getUUID().equals(w.getOwnerUUID()))
                        && !(e instanceof CovenSisterEntity));

        switch (d) {
            case LEONARD -> {
                for (LivingEntity foe : foes) {
                    foe.setSecondsOnFire(6);
                    foe.knockback(1.1, sp.getX() - foe.getX(), sp.getZ() - foe.getZ());
                    foe.hurt(sl.damageSources().indirectMagic(sp, sp), rank >= 4 ? 12.0f : 8.0f);
                }
                int cap = rank >= 4 ? 10 : LeonardsUrnBridge.CHARGES_PER_FLASK;
                LeonardsUrnBridge.rechargeUrnSlots(sp, cap, cap);
                sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 2400, 1));
                sp.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 3600, 0));
                if (rank >= 4) spawnAlliedWolves(sl, sp, "Sabueso de Léonard", ChatFormatting.DARK_PURPLE);
                sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, sp.getX(), sp.getY() + 1.0, sp.getZ(), 70, 3.0, 1.0, 3.0, 0.08);
                sl.playSound(null, sp.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 1.2f, 0.65f);
            }
            case LILITH -> {
                for (LivingEntity foe : foes) {
                    foe.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 160, 0));
                    foe.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 260, 1));
                    foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN,
                            WitcheryCompat.isWitchHunterEntity(foe) ? 260 : 120, 1));
                    foe.hurt(sl.damageSources().indirectMagic(sp, sp), 6.0f);
                }
                sp.heal(sp.getMaxHealth() * 0.4f);
                sp.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 600, 1));
                if (rank >= 4) {
                    sp.addEffect(new MobEffectInstance(ModEffects.LIFESTEAL.get(), 1800, 0));
                    sp.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 300, 0));
                }
                MagicDataProvider.get(sp).ifPresent(md -> {
                    if (md.getMajorPath() == MajorPath.VAMPIRE) md.setBloodPool(Math.min(500, md.getBloodPool() + 250));
                    ModNetwork.syncToClient(sp);
                });
                sl.sendParticles(ParticleTypes.CRIMSON_SPORE, sp.getX(), sp.getY() + 1.0, sp.getZ(), 60, 3.0, 1.0, 3.0, 0.05);
                sl.playSound(null, sp.blockPosition(), SoundEvents.PHANTOM_BITE, SoundSource.PLAYERS, 1.1f, 0.65f);
            }
            case HUNTSMAN -> {
                for (LivingEntity foe : sl.getEntitiesOfClass(LivingEntity.class, new AABB(sp.blockPosition()).inflate(24.0), e -> e != sp)) {
                    foe.addEffect(new MobEffectInstance(MobEffects.GLOWING, 600, 0));
                }
                sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 1800, 1));
                sp.addEffect(new MobEffectInstance(MobEffects.JUMP, 1800, 1));
                sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 1800, 1));
                for (Wolf w : sl.getEntitiesOfClass(Wolf.class, new AABB(sp.blockPosition()).inflate(20.0),
                        wolf -> wolf.isTame() && sp.getUUID().equals(wolf.getOwnerUUID()))) {
                    w.heal(w.getMaxHealth());
                    w.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 1200, 1));
                    w.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 600, 1));
                }
                if (rank >= 4) spawnAlliedWolves(sl, sp, "Lobo de la Cacería", ChatFormatting.GREEN);
                sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, sp.getX(), sp.getY() + 1.0, sp.getZ(), 45, 2.5, 1.0, 2.5, 0.08);
                sl.playSound(null, sp.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.PLAYERS, 1.2f, 1.05f);
            }
            case DEATH -> {
                for (LivingEntity foe : sl.getEntitiesOfClass(LivingEntity.class, new AABB(sp.blockPosition()).inflate(12.0), e -> e != sp)) {
                    foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 240, 1));
                    foe.addEffect(new MobEffectInstance(ModEffects.FRAILTY.get(), 300, 0));
                    float dmg = foe.getMobType() == MobType.UNDEAD ? 16.0f : 7.0f;
                    foe.hurt(sl.damageSources().indirectMagic(sp, sp), dmg);
                }
                sp.removeEffect(ModEffects.SILENCE.get());
                sp.removeEffect(ModEffects.FRAILTY.get());
                sp.removeEffect(ModEffects.BRITTLE.get());
                sp.removeEffect(ModEffects.CURSED_WOUND.get());
                sp.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 1800, 1));
                if (rank >= 4) sp.addEffect(new MobEffectInstance(ModEffects.SPECTRAL_SIGHT.get(), 3600, 0));
                sl.sendParticles(ParticleTypes.SOUL, sp.getX(), sp.getY() + 1.0, sp.getZ(), 60, 3.0, 1.2, 3.0, 0.05);
                sl.playSound(null, sp.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 1.2f, 0.6f);
            }
            case TORMENT -> {
                for (LivingEntity foe : foes) {
                    foe.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 200, 0));
                    foe.addEffect(new MobEffectInstance(MobEffects.WITHER, 180, 0));
                    foe.addEffect(new MobEffectInstance(ModEffects.ETHEREAL_CHAINS.get(), 160, 0));
                    foe.addEffect(new MobEffectInstance(ModEffects.CURSED_WOUND.get(), 240, 0));
                    foe.hurt(sl.damageSources().indirectMagic(sp, sp), rank >= 4 ? 16.0f : 9.0f);
                }
                if (rank >= 4) {
                    sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 600, 1));
                    // Synergy with Phase 1 Demonic Contracts: Lord of Torment forgives 1 strike!
                    DemonicContractSavedData cs = DemonicContractSavedData.get(sl);
                    for (DemonicContractSavedData.ContractRecord cr : cs.getActiveByDebtor(sp.getUUID())) {
                        if (cr.patron == DemonPatron.LORD_OF_TORMENT && cr.strikes > 0) {
                            cr.strikes--;
                            cs.markDirty();
                            break;
                        }
                    }
                }
                sl.sendParticles(ParticleTypes.LARGE_SMOKE, sp.getX(), sp.getY() + 1.0, sp.getZ(), 70, 3.0, 1.2, 3.0, 0.05);
                sl.playSound(null, sp.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 0.9f, 0.55f);
            }
        }

        sp.sendSystemMessage(Component.translatable("message.witchery_expansion.devotion.miracle_cast",
                        Component.translatable(d.getNameKey()),
                        Component.translatable(d.getMiracleKey()))
                .withStyle(d.getColor(), ChatFormatting.BOLD));
        return true;
    }

    private static void spawnAlliedWolves(ServerLevel sl, ServerPlayer sp, String label, ChatFormatting color) {
        for (int i = 0; i < 2; i++) {
            Wolf wolf = EntityType.WOLF.create(sl);
            if (wolf == null) continue;
            wolf.moveTo(sp.getX() + (i == 0 ? 1.5 : -1.5), sp.getY(), sp.getZ() + 1.5, sp.getYRot(), 0f);
            wolf.tame(sp);
            wolf.setCustomName(Component.literal(label).withStyle(color));
            wolf.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 2400, 1));
            wolf.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 2400, 0));
            wolf.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 2400, 0));
            sl.addFreshEntity(wolf);
        }
    }

    private static void applyAbandonmentWrath(ServerLevel sl, ServerPlayer sp, Deity abandoned) {
        sp.hurt(sl.damageSources().magic(), 4.0f);
        sp.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 160, 0));
        switch (abandoned) {
            case LEONARD -> {
                sp.setSecondsOnFire(4);
                MagicDataProvider.get(sp).ifPresent(d -> d.addNotoriety(8));
            }
            case LILITH -> sp.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 400, 1));
            case HUNTSMAN -> sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 300, 1));
            case DEATH -> sp.addEffect(new MobEffectInstance(MobEffects.WITHER, 120, 0));
            case TORMENT -> {
                sp.setSecondsOnFire(5);
                sp.addEffect(new MobEffectInstance(ModEffects.FRAILTY.get(), 400, 0));
            }
        }
        sl.playSound(null, sp.blockPosition(), SoundEvents.AMBIENT_CAVE.value(), SoundSource.HOSTILE, 1.2f, 0.5f);
        sp.sendSystemMessage(Component.translatable("message.witchery_expansion.devotion.wrath",
                        Component.translatable(abandoned.getNameKey()))
                .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
    }

    private static void syncFavorAndBranchXp(ServerLevel sl, ServerPlayer sp, Deity deity, int xp) {
        if (deity.getLinkedDemonPatron() != null) {
            DemonicContractSavedData.get(sl).addFavor(sp.getUUID(), deity.getLinkedDemonPatron(), Math.max(5, xp / 2));
        }
        MagicDataProvider.get(sp).ifPresent(d -> {
            d.addXp(Math.max(8f, xp * 0.6f), deity.getBranch());
            ModNetwork.syncToClient(sp);
        });
    }

    private static void playDeityEffect(ServerLevel sl, BlockPos pos, Deity deity, boolean grand) {
        var particle = switch (deity) {
            case LEONARD -> ParticleTypes.SOUL_FIRE_FLAME;
            case LILITH -> ParticleTypes.CRIMSON_SPORE;
            case HUNTSMAN -> ParticleTypes.HAPPY_VILLAGER;
            case DEATH -> ParticleTypes.SOUL;
            case TORMENT -> ParticleTypes.LARGE_SMOKE;
        };
        sl.sendParticles(particle, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5,
                grand ? 48 : 22, 0.5, 0.8, 0.5, 0.04);
        sl.playSound(null, pos, grand ? SoundEvents.BEACON_ACTIVATE : SoundEvents.AMETHYST_BLOCK_CHIME,
                SoundSource.BLOCKS, 1.0f, deity == Deity.LEONARD ? 0.7f : 0.9f);
    }

    // --- Passive Deity Combat Synergies ---
    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer attacker)) return;
        ServerLevel sl = attacker.serverLevel();
        DevotionSavedData.DevotionRecord rec = DevotionSavedData.get(sl).getOrCreate(attacker.getUUID());
        if (rec.deity == null) return;
        int rank = rec.getRank();
        LivingEntity victim = event.getEntity();

        switch (rec.deity) {
            case LEONARD -> {
                if (rank >= 4 && (victim.isOnFire() || victim.hasEffect(ModEffects.FRAILTY.get()))) {
                    event.setAmount(event.getAmount() * 1.12f);
                }
            }
            case LILITH -> {
                if (!sl.isDay()) {
                    if (rank >= 2) {
                        attacker.heal(rank >= 4 ? 1.0f : 0.5f);
                        MagicDataProvider.get(attacker).ifPresent(md -> {
                            if (md.getMajorPath() == MajorPath.VAMPIRE) {
                                md.setBloodPool(Math.min(500, md.getBloodPool() + 12));
                            }
                        });
                    }
                    event.setAmount(event.getAmount() * (rank >= 4 ? 1.20f : 1.12f));
                }
            }
            case HUNTSMAN -> {
                if (rank >= 2 && victim instanceof Mob && sl.canSeeSky(attacker.blockPosition())) {
                    event.setAmount(event.getAmount() * (rank >= 4 ? 1.20f : 1.15f));
                }
            }
            case DEATH -> {
                if (rank >= 2 && victim.getMobType() == MobType.UNDEAD) {
                    event.setAmount(event.getAmount() * (rank >= 4 ? 1.30f : 1.25f));
                }
            }
            case TORMENT -> {
                if (rank >= 2 && (victim.isOnFire() || victim.hasEffect(MobEffects.WITHER) || victim.hasEffect(MobEffects.WEAKNESS))) {
                    event.setAmount(event.getAmount() * (rank >= 4 ? 1.18f : 1.15f));
                }
            }
        }
    }

    // --- O(1) Placed Statue Sanctum Aura & Huntsman Rank IV outdoor Speed ---
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) return;
        if (!(event.player instanceof ServerPlayer sp) || sp.tickCount % 80 != 0) return;
        ServerLevel sl = sp.serverLevel();
        DevotionSavedData saved = DevotionSavedData.get(sl);
        DevotionSavedData.DevotionRecord rec = saved.getOrCreate(sp.getUUID());
        if (rec.deity == null) return;

        if (rec.deity == Deity.HUNTSMAN && rec.getRank() >= 4 && sl.canSeeSky(sp.blockPosition())) {
            sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 120, 0, true, false));
        }

        String dim = sl.dimension().location().toString();
        if (saved.findNearbyStatue(dim, sp.blockPosition(), rec.deity, 12.0) == null) return;

        MagicDataProvider.get(sp).ifPresent(d -> d.addInfusionEnergy(rec.deity == Deity.LEONARD || rec.deity == Deity.DEATH || rec.deity == Deity.TORMENT ? 3.5f : 2.5f));
        switch (rec.deity) {
            case LILITH -> {
                if (!sl.isDay() && sp.getHealth() < sp.getMaxHealth()) sp.heal(0.5f);
            }
            case HUNTSMAN -> sp.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 120, 0, true, false));
            case DEATH -> {
                sp.removeEffect(MobEffects.WITHER);
                sp.removeEffect(MobEffects.POISON);
            }
            case TORMENT -> sp.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 120, 0, true, false));
            case LEONARD -> { /* +3.5 energy above + soul aura */ }
        }
    }

    // --- Death Rank II+: Phantoms respect the Threshold and ignore you ---
    @SubscribeEvent
    public static void onLivingChangeTarget(LivingChangeTargetEvent event) {
        if (event.getNewTarget() instanceof ServerPlayer sp && event.getEntity() instanceof Phantom) {
            if (getDeityRank(sp, Deity.DEATH) >= 2) {
                event.setCanceled(true);
            }
        }
    }

    // --- Death Rank IV Threshold Grace (30 min) + Huntsman Rank II+ Bonus Familiar/Beast XP ---
    @SubscribeEvent(priority = EventPriority.NORMAL)
    public static void onLivingDeath(LivingDeathEvent event) {
        if (!event.getEntity().level().isClientSide
                && event.getSource().getEntity() instanceof ServerPlayer killer
                && getDeityRank(killer, Deity.HUNTSMAN) >= 2) {
            MagicDataProvider.get(killer).ifPresent(d -> {
                if (!d.getFamiliarType().isEmpty()) d.addFamiliarXp(4.0f);
                if (d.getMajorPath() == MajorPath.ANIMAGUS || d.getMajorPath() == MajorPath.WEREWOLF) {
                    d.addPathXp(4.0f);
                }
            });
        }
        if (event.isCanceled() || event.getEntity().level().isClientSide || !(event.getEntity() instanceof ServerPlayer sp)) return;
        ServerLevel sl = sp.serverLevel();
        DevotionSavedData saved = DevotionSavedData.get(sl);
        DevotionSavedData.DevotionRecord rec = saved.getOrCreate(sp.getUUID());
        if (rec.deity != Deity.DEATH || rec.getRank() < 4) return;
        long now = sl.getServer().overworld().getGameTime();
        if (now - rec.lastDeathGraceTime < DEATH_GRACE_COOLDOWN) return;

        rec.lastDeathGraceTime = now;
        saved.markDirty();
        event.setCanceled(true);
        sp.setHealth(Math.max(4.0f, sp.getMaxHealth() * 0.35f));
        sp.clearFire();
        sp.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 200, 0));
        sl.sendParticles(ParticleTypes.SOUL, sp.getX(), sp.getY() + 1.0, sp.getZ(), 50, 0.8, 1.0, 0.8, 0.06);
        sl.playSound(null, sp.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.9f, 0.7f);
        sp.sendSystemMessage(Component.translatable("message.witchery_expansion.devotion.death_grace")
                .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
    }
}
