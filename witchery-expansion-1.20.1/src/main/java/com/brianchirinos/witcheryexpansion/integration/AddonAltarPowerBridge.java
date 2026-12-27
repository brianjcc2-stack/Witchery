package com.brianchirinos.witcheryexpansion.integration;

import art.arcane.witchery.block.entity.AltarBlockEntity;
import com.brianchirinos.witcheryexpansion.block.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.Map;

/**
 * Computes and caches the exact 1.7.10 BlockAltar power bonuses contributed by the 12
 * Witchery Expansion blocks placed around a native AuramMods/Witchery Altar core,
 * using only Witchery's public AltarBlockEntity API (zero private-field reflection).
 */
public final class AddonAltarPowerBridge {
    public record AltarBonus(int extraCapacity, int powerScaleBonus, int rangeBonus, int enhancementBonus, long scannedAt) {}

    private record AltarKey(String dim, BlockPos pos) {}

    private static final Map<AltarKey, AltarBonus> BONUS_CACHE = new HashMap<>();
    private static final Map<AltarKey, Float> ADDON_RESERVE = new HashMap<>();
    private static final long CACHE_TTL_TICKS = 100L;

    private AddonAltarPowerBridge() {
    }

    public static AltarBonus getBonusForCore(ServerLevel level, BlockPos corePos) {
        AltarKey key = new AltarKey(level.dimension().location().toString(), corePos.immutable());
        long now = level.getGameTime();
        AltarBonus cached = BONUS_CACHE.get(key);
        if (cached != null && (now - cached.scannedAt()) < CACHE_TTL_TICKS) {
            return cached;
        }

        // Exact 1.7.10 BlockAltar power table (factor, cap)
        int moonCount = 0, sunCount = 0, graveCount = 0, bansheeCount = 0, hecateCount = 0;
        int candleCount = 0, skullCandleCount = 0, jarCount = 0, lecternCount = 0;
        int shelfCount = 0, deskCount = 0, chimesCount = 0;
        boolean hasSkullCandle = false;
        boolean hasLectern = false;

        for (BlockPos bp : BlockPos.betweenClosed(corePos.offset(-16, -6, -16), corePos.offset(16, 6, 16))) {
            BlockState st = level.getBlockState(bp);
            Block b = st.getBlock();
            if (b == ModBlocks.MOON_ROSE.get()) { if (moonCount < 20) moonCount++; }
            else if (b == ModBlocks.SUN_ROSE.get()) { if (sunCount < 20) sunCount++; }
            else if (b == ModBlocks.GRAVE_ROSE.get()) { if (graveCount < 20) graveCount++; }
            else if (b == ModBlocks.BANSHEE_ROSE.get()) { if (bansheeCount < 15) bansheeCount++; }
            else if (b == ModBlocks.HECATES_TEARS.get()) { if (hecateCount < 15) hecateCount++; }
            else if (b == ModBlocks.RITUAL_CANDLE.get()) { if (candleCount < 10) candleCount++; }
            else if (b == ModBlocks.SKULL_CANDLE.get()) { if (skullCandleCount < 8) skullCandleCount++; hasSkullCandle = true; }
            else if (b == ModBlocks.APOTHECARY_JAR.get()) { if (jarCount < 12) jarCount++; }
            else if (b == ModBlocks.GRIMOIRE_LECTERN.get()) { if (lecternCount < 2) lecternCount++; hasLectern = true; }
            else if (b == ModBlocks.POTION_SHELF.get()) { if (shelfCount < 4) shelfCount++; }
            else if (b == ModBlocks.HERBALIST_DESK.get()) { if (deskCount < 2) deskCount++; }
            else if (b == ModBlocks.SPIRIT_CHIMES.get()) { if (chimesCount < 4) chimesCount++; }
        }

        int rawPower = moonCount * 4 + sunCount * 4 + graveCount * 4
                + bansheeCount * 3 + hecateCount * 4
                + candleCount * 2 + skullCandleCount * 4
                + jarCount * 2 + lecternCount * 5
                + shelfCount * 3 + deskCount * 4 + chimesCount * 3;
        int scaleBonus = hasSkullCandle ? 2 : 0;
        int rangeBonus = hasLectern ? 4 : 0;
        int enhBonus = hasLectern ? 1 : 0;
        int scaledExtra = rawPower * Math.max(1, 1 + scaleBonus) * 10;

        AltarBonus result = new AltarBonus(scaledExtra, scaleBonus, rangeBonus, enhBonus, now);
        BONUS_CACHE.put(key, result);

        // Passive regeneration of the addon bonus reserve up to scaledExtra
        if (scaledExtra > 0) {
            float cur = ADDON_RESERVE.getOrDefault(key, (float) scaledExtra);
            if (cached != null) {
                float elapsedSec = Math.max(0f, (now - cached.scannedAt()) / 20.0f);
                cur = Math.min(scaledExtra, cur + elapsedSec * (10.0f + scaleBonus * 10.0f));
            }
            ADDON_RESERVE.put(key, cur);
        }
        return result;
    }

    public static float getReservePower(ServerLevel level, BlockPos corePos) {
        AltarBonus bonus = getBonusForCore(level, corePos);
        if (bonus.extraCapacity() <= 0) return 0.0f;
        AltarKey key = new AltarKey(level.dimension().location().toString(), corePos.immutable());
        return ADDON_RESERVE.getOrDefault(key, (float) bonus.extraCapacity());
    }

    public static boolean consumeCombinedPower(ServerLevel level, AltarBlockEntity core, float cost) {
        if (cost <= 0.0f) return true;
        BlockPos corePos = core.getBlockPos();
        AltarKey key = new AltarKey(level.dimension().location().toString(), corePos.immutable());
        float reserve = getReservePower(level, corePos);
        float totalAvailable = core.power() + reserve;
        if (totalAvailable < cost) return false;

        // Drain native Altar power first, then supplement from the 12 addon blocks' reserve
        if (core.consumeFromCore(cost)) {
            return true;
        }
        float nativeAvail = core.power();
        float neededFromReserve = Math.max(0.0f, cost - nativeAvail);
        if (reserve < neededFromReserve) return false;
        if (nativeAvail > 0.0f) {
            core.consumeFromCore(nativeAvail);
        }
        ADDON_RESERVE.put(key, Math.max(0.0f, reserve - neededFromReserve));
        return true;
    }
}
