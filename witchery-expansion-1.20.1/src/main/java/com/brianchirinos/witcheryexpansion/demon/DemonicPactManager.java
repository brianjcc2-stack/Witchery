package com.brianchirinos.witcheryexpansion.demon;

import art.arcane.witchery.world.TormentTravel;
import com.brianchirinos.witcheryexpansion.WitcheryExpansion;
import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.economy.WitchCurrencyHelper;
import com.brianchirinos.witcheryexpansion.integration.NativeToolData;
import com.brianchirinos.witcheryexpansion.integration.WitcheryCompat;
import com.brianchirinos.witcheryexpansion.item.ModItems;
import com.brianchirinos.witcheryexpansion.network.ModNetwork;
import com.brianchirinos.witcheryexpansion.progression.MagicBranch;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.WitherSkeleton;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.UUID;

/**
 * Core server manager for Phase 1 Demonic Pacts:
 * - Black Phillip theatrical goat gateway (The Witch)
 * - Signing contracts directly with native Witchery patrons (Imp, Demon, Leonard, LordOfTorment)
 *   or over an Infernal Glyph / Ritual Candle with your Taglock
 * - Debt Clock (Strikes 1 -> 2 Hellhound collectors -> 3 banished to native witchery:torment via TormentTravel!)
 * - Active Clause benefits (Power, Salvation, Vengeance, Wealth)
 * - Multiplayer contract theft / rival claims / Golden Apple absolution
 * - Purification break counterplay via Rite of the White Flame & Inquisition Trial
 */
@Mod.EventBusSubscriber(modid = WitcheryExpansion.MOD_ID)
public final class DemonicPactManager {
    public static final String TAG_BLACK_PHILLIP = "WITCBlackPhillip";
    public static final String TAG_DEBT_COLLECTOR = "WITCDebtCollector";
    public static final int MAX_ACTIVE_CONTRACTS = 3;
    private static final long RIVAL_CLAIM_COOLDOWN = 6000L; // 5 minutes
    private static final long SALVATION_COOLDOWN = 12000L;  // 10 minutes
    private static final long VENGEANCE_INTERVAL = 24000L;  // 1 MC day

    private DemonicPactManager() {
    }

    public static ItemStack createUnsignedParchment(FaustianClause clause) {
        ItemStack stack = new ItemStack(ModItems.FAUSTIAN_CONTRACT.get());
        stack.getOrCreateTag().putString(FaustianContractItem.TAG_CLAUSE, clause.getId());
        stack.getOrCreateTag().putBoolean(FaustianContractItem.TAG_SIGNED, false);
        return stack;
    }

    public static boolean summonBlackPhillip(ServerLevel sl, BlockPos pos, ServerPlayer caster) {
        Goat goat = EntityType.GOAT.create(sl);
        if (goat == null) return false;
        goat.moveTo(pos.getX() + 0.5, pos.getY() + 0.2, pos.getZ() + 0.5, caster.getYRot() + 180f, 0f);
        goat.setPersistenceRequired();
        goat.setCustomName(Component.literal("Black Phillip").withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
        goat.setCustomNameVisible(true);
        goat.getPersistentData().putBoolean(TAG_BLACK_PHILLIP, true);
        goat.getPersistentData().putUUID("WITCSummoner", caster.getUUID());
        goat.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 6000, 1, false, false));
        sl.addFreshEntity(goat);

        sl.sendParticles(ParticleTypes.LARGE_SMOKE, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, 45, 0.7, 0.8, 0.7, 0.04);
        sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 22, 0.5, 0.5, 0.5, 0.03);
        sl.playSound(null, pos, SoundEvents.GOAT_SCREAMING_AMBIENT, SoundSource.HOSTILE, 1.2f, 0.55f);
        sl.playSound(null, pos, SoundEvents.AMBIENT_CAVE.value(), SoundSource.HOSTILE, 1.0f, 0.65f);
        caster.sendSystemMessage(Component.translatable("message.witchery_expansion.black_phillip.summoned")
                .withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC));
        return true;
    }

    @Nullable
    public static DemonicContractSavedData.ContractRecord signContract(
            ServerLevel sl, ServerPlayer debtor, DemonPatron patron, FaustianClause clause,
            @Nullable UUID targetUuid, @Nullable String targetName, ItemStack targetStack) {
        DemonicContractSavedData saved = DemonicContractSavedData.get(sl);
        if (saved.countActiveForDebtor(debtor.getUUID()) >= MAX_ACTIVE_CONTRACTS) {
            debtor.sendSystemMessage(Component.translatable("message.witchery_expansion.contract.limit_reached", MAX_ACTIVE_CONTRACTS)
                    .withStyle(ChatFormatting.RED));
            return null;
        }
        if (clause == FaustianClause.VENGEANCE && targetUuid == null) {
            debtor.sendSystemMessage(Component.translatable("message.witchery_expansion.contract.vengeance_needs_target")
                    .withStyle(ChatFormatting.RED));
            return null;
        }

        long now = sl.getServer().overworld().getGameTime();
        DemonicContractSavedData.ContractRecord rec = new DemonicContractSavedData.ContractRecord(
                UUID.randomUUID(),
                debtor.getUUID(), debtor.getScoreboardName(),
                debtor.getUUID(), debtor.getScoreboardName(),
                patron, clause,
                targetUuid, targetName == null ? "" : targetName,
                now, now + clause.getCycleTicks(),
                1, 0, 0,
                0L, 0L, 0L,
                true, ""
        );
        saved.putContract(rec);
        saved.addFavor(debtor.getUUID(), patron, 15 * patron.getTier());
        FaustianContractItem.cacheRecordOntoStack(targetStack, rec);

        // Immediate blood/soul ritual feedback & notoriety cost
        MagicDataProvider.get(debtor).ifPresent(d -> {
            d.addNotoriety(8 + patron.getTier() * 4);
            d.addXp(35f + patron.getTier() * 15f, MagicBranch.BLOOD);
            ModNetwork.syncToClient(debtor);
        });
        debtor.hurt(sl.damageSources().magic(), 2.0f);
        sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, debtor.getX(), debtor.getY() + 1.0, debtor.getZ(), 32, 0.5, 0.7, 0.5, 0.05);
        sl.sendParticles(ParticleTypes.LARGE_SMOKE, debtor.getX(), debtor.getY() + 0.8, debtor.getZ(), 24, 0.6, 0.6, 0.6, 0.03);
        sl.playSound(null, debtor.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.PLAYERS, 0.7f, 0.7f);
        debtor.sendSystemMessage(Component.translatable("message.witchery_expansion.contract.signed",
                        Component.translatable(patron.getTranslationKey()),
                        Component.translatable(clause.getTranslationKey()),
                        Math.round(clause.getCycleTicks() / 1200f))
                .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
        return rec;
    }

    public static void tryPayTribute(ServerLevel sl, ServerPlayer payer,
                                     DemonicContractSavedData.ContractRecord rec, ItemStack stack) {
        int xpCost = rec.clause.getXpCost(rec.tributeTier);
        if (com.brianchirinos.witcheryexpansion.devotion.DeityDevotionManager.getDeityRank(
                payer, com.brianchirinos.witcheryexpansion.devotion.Deity.TORMENT) >= 2) {
            xpCost = Math.max(1, Math.round(xpCost * 0.75f));
        }
        if (!payer.isCreative() && payer.experienceLevel < xpCost) {
            payer.sendSystemMessage(Component.translatable("message.witchery_expansion.contract.need_xp", xpCost)
                    .withStyle(ChatFormatting.RED));
            return;
        }

        boolean usedWitcheryBlood = false;
        if (!payer.isCreative()) {
            Item infernalBlood = WitcheryCompat.resolveItem(List.of("witchery:infernal_blood"), null);
            switch (rec.clause) {
                case POWER -> {
                    if (infernalBlood != null && consumeItems(payer, infernalBlood, 1)) {
                        usedWitcheryBlood = true;
                    } else if (!consumePair(payer, Items.BLAZE_POWDER, 1, Items.NETHER_WART, 1)) {
                        payer.sendSystemMessage(Component.translatable(rec.clause.getTributeHintKey()).withStyle(ChatFormatting.RED));
                        return;
                    }
                }
                case WEALTH -> {
                    if (!consumePair(payer, Items.GOLD_INGOT, 2, Items.BONE, 2)) {
                        payer.sendSystemMessage(Component.translatable(rec.clause.getTributeHintKey()).withStyle(ChatFormatting.RED));
                        return;
                    }
                }
                case SALVATION -> {
                    if (!consumeItems(payer, Items.GHAST_TEAR, 1)
                            && !consumePair(payer, Items.SOUL_SAND, 2, Items.GOLDEN_APPLE, 1)) {
                        payer.sendSystemMessage(Component.translatable(rec.clause.getTributeHintKey()).withStyle(ChatFormatting.RED));
                        return;
                    }
                }
                case VENGEANCE -> {
                    if (!consumePair(payer, Items.REDSTONE, 2, Items.BLAZE_POWDER, 1)) {
                        payer.sendSystemMessage(Component.translatable(rec.clause.getTributeHintKey()).withStyle(ChatFormatting.RED));
                        return;
                    }
                }
            }
            payer.giveExperienceLevels(-xpCost);
        }

        DemonicContractSavedData saved = DemonicContractSavedData.get(sl);
        long now = sl.getServer().overworld().getGameTime();
        rec.tributePaidCount++;
        rec.tributeTier = Math.min(5, 1 + rec.tributePaidCount / 2);
        rec.strikes = Math.max(0, rec.strikes - 1);
        rec.nextTributeGameTime = now + rec.clause.getCycleTicks();
        saved.markDirty();
        int favorGain = (usedWitcheryBlood ? 25 : 15) + rec.patron.getTier() * 5;
        int totalFavor = saved.addFavor(payer.getUUID(), rec.patron, favorGain);
        FaustianContractItem.cacheRecordOntoStack(stack, rec);

        // Grant immediate clause payouts
        if (rec.clause == FaustianClause.WEALTH) {
            ItemStack kobo = WitcheryCompat.createResolvedStack(2 + rec.tributeTier, Items.GOLD_NUGGET, "witchery:koboldite_dust");
            ItemStack ib = WitcheryCompat.createResolvedStack(1, Items.BLAZE_POWDER, "witchery:infernal_blood");
            giveOrDrop(payer, kobo);
            giveOrDrop(payer, ib);
            WitchCurrencyHelper.giveObols(payer, (1 + rec.tributeTier) * WitchCurrencyHelper.SILVER_VALUE);
        } else if (rec.clause == FaustianClause.VENGEANCE && rec.targetUuid != null) {
            ServerPlayer victim = sl.getServer().getPlayerList().getPlayer(rec.targetUuid);
            if (victim != null && victim.isAlive()) {
                spawnCollectors(victim.serverLevel(), victim, 2, "vengeance");
                victim.sendSystemMessage(Component.translatable("message.witchery_expansion.contract.vengeance_incoming")
                        .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
            }
        } else if (rec.clause == FaustianClause.POWER) {
            payer.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 2400, rec.tributeTier >= 3 ? 1 : 0));
            MagicDataProvider.get(payer).ifPresent(d -> {
                d.addInfusionEnergy(80f);
                ModNetwork.syncToClient(payer);
            });
        }

        sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, payer.getX(), payer.getY() + 1.0, payer.getZ(), 28, 0.4, 0.6, 0.4, 0.04);
        sl.playSound(null, payer.blockPosition(), SoundEvents.SOUL_ESCAPE, SoundSource.PLAYERS, 1.1f, 0.75f);
        payer.sendSystemMessage(Component.translatable("message.witchery_expansion.contract.tribute_paid",
                        Component.translatable(rec.patron.getTranslationKey()), totalFavor, rec.strikes)
                .withStyle(ChatFormatting.GOLD));
    }

    public static void invokeRivalDebtClaim(ServerLevel sl, ServerPlayer holder,
                                            DemonicContractSavedData.ContractRecord rec, ItemStack stack) {
        long now = sl.getServer().overworld().getGameTime();
        if (now - rec.lastCollectorTime < RIVAL_CLAIM_COOLDOWN) {
            long secs = (RIVAL_CLAIM_COOLDOWN - (now - rec.lastCollectorTime)) / 20L;
            holder.displayClientMessage(Component.translatable("message.witchery_expansion.contract.claim_cd", secs)
                    .withStyle(ChatFormatting.YELLOW), true);
            return;
        }
        ServerPlayer debtor = sl.getServer().getPlayerList().getPlayer(rec.debtorUuid);
        if (debtor == null) {
            holder.displayClientMessage(Component.translatable("message.witchery_expansion.contract.debtor_offline", rec.debtorName)
                    .withStyle(ChatFormatting.GRAY), true);
            return;
        }
        rec.lastCollectorTime = now;
        rec.strikes = Math.min(3, rec.strikes + 1);
        DemonicContractSavedData.get(sl).markDirty();
        FaustianContractItem.cacheRecordOntoStack(stack, rec);

        spawnCollectors(debtor.serverLevel(), debtor, 2, "rival_claim");
        debtor.sendSystemMessage(Component.translatable("message.witchery_expansion.contract.rival_claimed", holder.getScoreboardName())
                .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
        holder.sendSystemMessage(Component.translatable("message.witchery_expansion.contract.rival_sent", rec.debtorName)
                .withStyle(ChatFormatting.DARK_PURPLE));
        sl.playSound(null, holder.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 1.0f, 0.55f);
    }

    public static void absolveContractByHolder(ServerLevel sl, ServerPlayer holder,
                                               DemonicContractSavedData.ContractRecord rec, ItemStack stack) {
        rec.active = false;
        rec.endReason = "Absuelto por " + holder.getScoreboardName();
        DemonicContractSavedData.get(sl).markDirty();
        FaustianContractItem.cacheRecordOntoStack(stack, rec);
        sl.playSound(null, holder.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.2f, 1.1f);
        holder.sendSystemMessage(Component.translatable("message.witchery_expansion.contract.absolved_holder", rec.debtorName)
                .withStyle(ChatFormatting.GREEN));
        ServerPlayer debtor = sl.getServer().getPlayerList().getPlayer(rec.debtorUuid);
        if (debtor != null) {
            debtor.sendSystemMessage(Component.translatable("message.witchery_expansion.contract.absolved_debtor", holder.getScoreboardName())
                    .withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD));
        }
    }

    public static void sendContractLedger(ServerLevel sl, ServerPlayer viewer, DemonicContractSavedData.ContractRecord rec) {
        long now = sl.getServer().overworld().getGameTime();
        long remTicks = rec.nextTributeGameTime - now;
        long remMin = Math.max(0L, remTicks / 1200L);
        viewer.sendSystemMessage(Component.translatable("message.witchery_expansion.contract.ledger",
                        Component.translatable(rec.patron.getTranslationKey()),
                        Component.translatable(rec.clause.getTranslationKey()),
                        rec.debtorName, rec.strikes, remMin, rec.tributeTier)
                .withStyle(ChatFormatting.DARK_RED));
        viewer.sendSystemMessage(Component.translatable(rec.clause.getTributeHintKey()).withStyle(ChatFormatting.GOLD));
    }

    /**
     * Breaks one active demonic contract when a player performs Rite of the White Flame
     * or Inquisition Trial — dramatic counterplay with a brief final backlash!
     */
    public static boolean breakOneContractByPurification(ServerLevel sl, ServerPlayer sp, String riteLabel) {
        DemonicContractSavedData saved = DemonicContractSavedData.get(sl);
        List<DemonicContractSavedData.ContractRecord> active = saved.getActiveByDebtor(sp.getUUID());
        if (active.isEmpty()) return false;
        DemonicContractSavedData.ContractRecord rec = active.get(0);
        rec.active = false;
        rec.endReason = "Roto por " + riteLabel;
        saved.markDirty();
        sp.hurt(sl.damageSources().magic(), 6.0f);
        spawnCollectors(sl, sp, 1, "broken_pact");
        sl.sendParticles(ParticleTypes.END_ROD, sp.getX(), sp.getY() + 1.0, sp.getZ(), 40, 0.8, 1.0, 0.8, 0.08);
        sl.playSound(null, sp.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.8f, 0.7f);
        sp.sendSystemMessage(Component.translatable("message.witchery_expansion.contract.broken_by_rite",
                        Component.translatable(rec.patron.getTranslationKey()), riteLabel)
                .withStyle(ChatFormatting.YELLOW, ChatFormatting.BOLD));
        return true;
    }

    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide || event.getHand() != InteractionHand.MAIN_HAND) return;
        if (!(event.getEntity() instanceof ServerPlayer sp)) return;
        Entity target = event.getTarget();
        DemonPatron patron = DemonPatron.fromEntity(target);
        if (patron == null) return;

        ItemStack held = event.getItemStack();
        ServerLevel sl = sp.serverLevel();

        // Black Phillip with empty hand or writable book hands out a starter Faustian Parchment!
        if (patron == DemonPatron.BLACK_PHILLIP && (held.isEmpty() || held.is(Items.WRITABLE_BOOK) || held.is(Items.BOOK))) {
            long lastGift = target.getPersistentData().getLong("WITCPhillipGiftTime");
            long now = sl.getGameTime();
            if (now - lastGift >= 6000L) {
                target.getPersistentData().putLong("WITCPhillipGiftTime", now);
                if (held.is(Items.WRITABLE_BOOK) && !sp.getAbilities().instabuild) held.shrink(1);
                ItemStack parchment = createUnsignedParchment(FaustianClause.POWER);
                giveOrDrop(sp, parchment);
                sl.playSound(null, target.blockPosition(), SoundEvents.GOAT_SCREAMING_AMBIENT, SoundSource.HOSTILE, 0.9f, 0.6f);
                sp.sendSystemMessage(Component.translatable("message.witchery_expansion.black_phillip.offer")
                        .withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC));
                event.setCanceled(true);
                event.setCancellationResult(InteractionResult.CONSUME);
                return;
            }
        }

        // Signing an unsigned Faustian Contract directly in front of any Demon Patron or Black Phillip!
        if (held.getItem() instanceof FaustianContractItem && !FaustianContractItem.isSigned(held)) {
            FaustianClause clause = FaustianContractItem.getClause(held);
            UUID tid = held.hasTag() && held.getTag().hasUUID(FaustianContractItem.TAG_TARGET_UUID)
                    ? held.getTag().getUUID(FaustianContractItem.TAG_TARGET_UUID) : null;
            String tname = held.hasTag() ? held.getTag().getString(FaustianContractItem.TAG_TARGET_NAME) : "";
            if (clause == FaustianClause.VENGEANCE && tid == null && WitcheryCompat.isTaglockKit(sp.getOffhandItem())) {
                tid = NativeToolData.getBoundUUID(sp.getOffhandItem());
                tname = NativeToolData.getBoundName(sp.getOffhandItem());
            }
            if (signContract(sl, sp, patron, clause, tid, tname, held) != null) {
                if (patron == DemonPatron.BLACK_PHILLIP) {
                    sl.sendParticles(ParticleTypes.LARGE_SMOKE, target.getX(), target.getY() + 0.8, target.getZ(), 30, 0.5, 0.6, 0.5, 0.04);
                }
            }
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.CONSUME);
        }
    }

    @SubscribeEvent
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if (event.getLevel().isClientSide || event.getHand() != InteractionHand.MAIN_HAND) return;
        if (!(event.getEntity() instanceof ServerPlayer sp) || !sp.isShiftKeyDown()) return;
        ItemStack held = event.getItemStack();
        if (!(held.getItem() instanceof FaustianContractItem) || FaustianContractItem.isSigned(held)) return;

        BlockState state = event.getLevel().getBlockState(event.getPos());
        ResourceLocation bid = ForgeRegistries.BLOCKS.getKey(state.getBlock());
        boolean infernalSurface = WitcheryCompat.isGoldenCircleHeart(state)
                || (bid != null && "witchery".equals(bid.getNamespace()) && bid.getPath().equals("circleglyphinfernal"))
                || state.is(com.brianchirinos.witcheryexpansion.block.ModBlocks.SKULL_CANDLE.get());
        if (!infernalSurface) return;

        ItemStack off = sp.getOffhandItem();
        if (!WitcheryCompat.isTaglockKit(off) || NativeToolData.getBoundName(off).isEmpty()) return;

        FaustianClause clause = FaustianContractItem.getClause(held);
        UUID boundId = NativeToolData.getBoundUUID(off);
        String boundName = NativeToolData.getBoundName(off);
        UUID targetId = clause == FaustianClause.VENGEANCE ? boundId : null;
        String targetName = clause == FaustianClause.VENGEANCE ? boundName : "";

        if (clause == FaustianClause.VENGEANCE && sp.getUUID().equals(boundId)) {
            sp.sendSystemMessage(Component.translatable("message.witchery_expansion.contract.vengeance_needs_target")
                    .withStyle(ChatFormatting.RED));
            event.setCanceled(true);
            return;
        }
        if (signContract(sp.serverLevel(), sp, DemonPatron.DEMON, clause, targetId, targetName, held) != null) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.CONSUME);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onLivingDeath(LivingDeathEvent event) {
        if (event.getEntity().level().isClientSide || !(event.getEntity() instanceof ServerPlayer sp)) return;
        ServerLevel sl = sp.serverLevel();
        DemonicContractSavedData saved = DemonicContractSavedData.get(sl);
        long now = sl.getServer().overworld().getGameTime();
        for (DemonicContractSavedData.ContractRecord rec : saved.getActiveByDebtor(sp.getUUID())) {
            if (rec.clause != FaustianClause.SALVATION || rec.strikes >= 3) continue;
            if (now - rec.lastSalvationTime < SALVATION_COOLDOWN) continue;

            rec.lastSalvationTime = now;
            rec.strikes = Math.min(3, rec.strikes + 1);
            rec.nextTributeGameTime = Math.min(rec.nextTributeGameTime, now + 18000L);
            saved.markDirty();

            event.setCanceled(true);
            sp.setHealth(Math.max(4.0f, sp.getMaxHealth() * 0.4f));
            sp.clearFire();
            sp.removeEffect(MobEffects.WITHER);
            sp.removeEffect(MobEffects.POISON);
            sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, sp.getX(), sp.getY() + 1.0, sp.getZ(), 50, 0.9, 1.0, 0.9, 0.08);
            sl.playSound(null, sp.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.0f, 0.55f);
            for (LivingEntity foe : sl.getEntitiesOfClass(LivingEntity.class, new AABB(sp.blockPosition()).inflate(5.0), e -> e != sp)) {
                foe.knockback(1.2, sp.getX() - foe.getX(), sp.getZ() - foe.getZ());
            }
            sp.sendSystemMessage(Component.translatable("message.witchery_expansion.contract.salvation_saved",
                            Component.translatable(rec.patron.getTranslationKey()), rec.strikes)
                    .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
            return;
        }
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        if (!(event.getSource().getEntity() instanceof ServerPlayer attacker)) return;
        DemonicContractSavedData saved = DemonicContractSavedData.get(attacker.serverLevel());
        if (saved.hasActiveClause(attacker.getUUID(), FaustianClause.POWER)) {
            event.setAmount(event.getAmount() * 1.18f);
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        MinecraftServer server = event.getServer();
        ServerLevel overworld = server.overworld();
        if (overworld.getGameTime() % 1200L != 0L) return; // Once every 60s — ultra-lightweight!

        DemonicContractSavedData saved = DemonicContractSavedData.get(overworld);
        long now = overworld.getGameTime();
        boolean dirty = false;

        for (DemonicContractSavedData.ContractRecord rec : saved.allActive()) {
            ServerPlayer debtor = server.getPlayerList().getPlayer(rec.debtorUuid);
            if (debtor == null || debtor.isCreative() || debtor.isSpectator()) continue;

            // Active Power bonus: gentle infusion energy drip while in good standing
            if (rec.clause == FaustianClause.POWER && rec.strikes == 0) {
                MagicDataProvider.get(debtor).ifPresent(d -> d.addInfusionEnergy(12f));
            }

            // Periodic Vengeance hounds while contract stays active & paid
            if (rec.clause == FaustianClause.VENGEANCE && rec.targetUuid != null
                    && rec.strikes == 0 && now - rec.lastVengeanceTime >= VENGEANCE_INTERVAL) {
                ServerPlayer victim = server.getPlayerList().getPlayer(rec.targetUuid);
                if (victim != null && victim.isAlive() && !victim.isCreative()) {
                    rec.lastVengeanceTime = now;
                    dirty = true;
                    spawnCollectors(victim.serverLevel(), victim, 1, "vengeance_pulse");
                }
            }

            // Debt Clock escalation!
            if (now >= rec.nextTributeGameTime) {
                dirty = true;
                rec.strikes = Math.min(3, rec.strikes + 1);
                if (rec.strikes == 1) {
                    rec.nextTributeGameTime = now + 12000L; // 10 min grace before Strike 2
                    debtor.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 160, 0));
                    debtor.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 300, 0));
                    debtor.serverLevel().playSound(null, debtor.blockPosition(), SoundEvents.AMBIENT_CAVE.value(), SoundSource.HOSTILE, 1.2f, 0.5f);
                    debtor.sendSystemMessage(Component.translatable("message.witchery_expansion.contract.strike1",
                                    Component.translatable(rec.patron.getTranslationKey()))
                            .withStyle(ChatFormatting.RED, ChatFormatting.ITALIC));
                } else if (rec.strikes == 2) {
                    rec.nextTributeGameTime = now + 12000L; // 10 min grace before Torment!
                    spawnCollectors(debtor.serverLevel(), debtor, 2, "debt_strike2");
                    MagicDataProvider.get(debtor).ifPresent(d -> {
                        d.addNotoriety(10);
                        d.setInfusionEnergy(d.getInfusionEnergy() * 0.5f);
                        ModNetwork.syncToClient(debtor);
                    });
                    debtor.sendSystemMessage(Component.translatable("message.witchery_expansion.contract.strike2",
                                    Component.translatable(rec.patron.getTranslationKey()))
                            .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
                } else {
                    // Strike 3: Dragged straight into native witchery:torment labyrinth!
                    rec.strikes = 2; // Reset to 2 after banishment so the debtor can escape & pay instead of infinite loop
                    rec.nextTributeGameTime = now + 24000L;
                    boolean sent = false;
                    try {
                        sent = TormentTravel.requestSpellEncounter(debtor);
                    } catch (Throwable t) {
                        WitcheryExpansion.LOGGER.warn("[WitcheryExpansion] TormentTravel failed for defaulting debtor: {}", t.getMessage());
                    }
                    if (!sent) {
                        spawnCollectors(debtor.serverLevel(), debtor, 3, "debt_strike3_fallback");
                    }
                    debtor.serverLevel().playSound(null, debtor.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1.2f, 0.45f);
                    debtor.sendSystemMessage(Component.translatable(sent
                                    ? "message.witchery_expansion.contract.strike3_torment"
                                    : "message.witchery_expansion.contract.strike3_hounds",
                            Component.translatable(rec.patron.getTranslationKey()))
                            .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
                }
            }
        }
        if (dirty) saved.markDirty();
    }

    public static void spawnCollectors(ServerLevel sl, LivingEntity victim, int count, String reason) {
        ResourceLocation hhRl = ResourceLocation.tryParse("witchery:hellhound");
        EntityType<?> hhType = (hhRl != null && ForgeRegistries.ENTITY_TYPES.containsKey(hhRl))
                ? ForgeRegistries.ENTITY_TYPES.getValue(hhRl) : null;

        for (int i = 0; i < count; i++) {
            double ang = (Math.PI * 2.0 * i) / Math.max(1, count);
            double sx = victim.getX() + Math.cos(ang) * 4.5;
            double sz = victim.getZ() + Math.sin(ang) * 4.5;
            Entity spawned = hhType != null ? hhType.create(sl) : null;
            if (spawned == null) {
                WitherSkeleton ws = EntityType.WITHER_SKELETON.create(sl);
                spawned = ws;
            }
            if (spawned == null) continue;
            spawned.moveTo(sx, victim.getY() + 0.5, sz, 0f, 0f);
            spawned.getPersistentData().putString(TAG_DEBT_COLLECTOR, reason + ":" + victim.getUUID());
            spawned.setCustomName(Component.translatable("entity.witchery_expansion.debt_collector")
                    .withStyle(ChatFormatting.DARK_RED));
            if (spawned instanceof Mob mob) {
                mob.setTarget(victim);
            }
            sl.addFreshEntity(spawned);
            sl.sendParticles(ParticleTypes.FLAME, sx, victim.getY() + 0.8, sz, 14, 0.3, 0.4, 0.3, 0.04);
        }
        sl.playSound(null, victim.blockPosition(), SoundEvents.WOLF_HOWL, SoundSource.HOSTILE, 1.1f, 0.5f);
    }

    private static boolean consumeItems(ServerPlayer sp, Item item, int count) {
        int have = 0;
        for (int i = 0; i < sp.getInventory().getContainerSize(); i++) {
            ItemStack s = sp.getInventory().getItem(i);
            if (s.is(item)) have += s.getCount();
        }
        if (have < count) return false;
        int rem = count;
        for (int i = 0; i < sp.getInventory().getContainerSize() && rem > 0; i++) {
            ItemStack s = sp.getInventory().getItem(i);
            if (s.is(item)) {
                int take = Math.min(rem, s.getCount());
                s.shrink(take);
                rem -= take;
            }
        }
        return true;
    }

    private static boolean consumePair(ServerPlayer sp, Item a, int ca, Item b, int cb) {
        int ha = 0, hb = 0;
        for (int i = 0; i < sp.getInventory().getContainerSize(); i++) {
            ItemStack s = sp.getInventory().getItem(i);
            if (s.is(a)) ha += s.getCount();
            if (s.is(b)) hb += s.getCount();
        }
        if (ha < ca || hb < cb) return false;
        consumeItems(sp, a, ca);
        consumeItems(sp, b, cb);
        return true;
    }

    private static void giveOrDrop(ServerPlayer sp, ItemStack stack) {
        if (!sp.getInventory().add(stack)) {
            sp.serverLevel().addFreshEntity(new ItemEntity(sp.serverLevel(), sp.getX(), sp.getY() + 0.4, sp.getZ(), stack));
        }
    }
}
