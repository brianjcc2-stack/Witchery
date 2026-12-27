package com.brianchirinos.witcheryexpansion.alchemy;

import art.arcane.witchery.ritual.RitualCircle;
import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.coven.SevenWonder;
import com.brianchirinos.witcheryexpansion.coven.SupremeWitchSavedData;
import com.brianchirinos.witcheryexpansion.integration.WitcheryCompat;
import com.brianchirinos.witcheryexpansion.network.ModNetwork;
import com.brianchirinos.witcheryexpansion.progression.MagicBranch;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Map;

/**
 * Multi-stage Magnum Opus Cauldron Transmutation system (replaces trivial 1-click iron->gold->diamond):
 * - Nigredo (Putrefaction): 4 Raw Copper or 8 Cobblestone + Wood Ash/Coal -> 1 Iron Ingot (Altar 400, Sludge +1)
 * - Albedo  (Purification): 4 Iron Ingots + Odour of Purity/Mutandis/Quartz -> 1 Gold Ingot (Pure 0/3, Altar 1200, Sludge +2)
 * - Rubedo  (Great Work):   6 Gold Ingots + Drop of Luck/Mutandis Extremis/Tear of the Goddess -> 1 Diamond
 *                           (Requires Pure 0/3, 7x7 white RitualCircle around cauldron, Night, Altar 3500, Sludge -> 3/3)
 * - Purify  (Citrinitas):   Odour of Purity, Charcoal, Calcite, or Bone Meal clears Sludge to 0/3.
 */
public final class MagnumOpusTransmutation {
    private MagnumOpusTransmutation() {
    }

    public static boolean tryTransmute(ServerLevel sl, BlockPos pos, BlockState state, Player player,
                                       ItemStack held, ItemStack offhand, Map<Long, Integer> sludgeMap) {
        if (held.isEmpty() || offhand.isEmpty()) return false;
        long key = pos.asLong();
        int sludge = sludgeMap.getOrDefault(key, 0);
        String offPath = WitcheryCompat.getItemPath(offhand);
        boolean isNativeCauldron = !state.is(Blocks.WATER_CAULDRON);

        // Stage I: Nigredo (Raw Copper x4 or Cobblestone x8 + Wood Ash / Coal -> Iron Ingot)
        boolean copperBase = held.is(Items.RAW_COPPER) && held.getCount() >= 4;
        boolean stoneBase = held.is(Items.COBBLESTONE) && held.getCount() >= 8;
        boolean nigredoCatalyst = offPath.equals("wood_ash") || offhand.is(Items.COAL) || offhand.is(Items.CHARCOAL);
        if ((copperBase || stoneBase) && nigredoCatalyst) {
            if (sludge >= 3) {
                warnSludge(player);
                return true;
            }
            if (isNativeCauldron && !WitcheryCompat.consumeAltarPower(sl, pos, 400.0f)) {
                warnAltar(player, "Nigredo", 400);
                return true;
            }
            if (!player.getAbilities().instabuild) {
                held.shrink(copperBase ? 4 : 8);
                offhand.shrink(1);
            }
            int addedSludge = stoneBase && sl.random.nextFloat() < 0.25f ? 2 : 1;
            int nextSludge = Math.min(3, sludge + addedSludge);
            sludgeMap.put(key, nextSludge);
            spawnResult(sl, pos, new ItemStack(Items.IRON_INGOT, 1), 1.0f);
            rewardXp(player, 10f);
            player.displayClientMessage(Component.literal("⚫ [Nigredo] Putrefacción completada → Lingote de Hierro (Lodo " + nextSludge + "/3)")
                    .withStyle(ChatFormatting.GRAY), true);
            return true;
        }

        // Stage II: Albedo (Iron Ingot x4 + Odour of Purity / Mutandis / Quartz -> Gold Ingot)
        boolean ironBase = held.is(Items.IRON_INGOT) && held.getCount() >= 4;
        boolean albedoCatalyst = offPath.equals("odour_of_purity") || offPath.equals("mutandis") || offhand.is(Items.QUARTZ);
        if (ironBase && albedoCatalyst) {
            if (sludge > 0) {
                player.displayClientMessage(Component.literal("⚪ [Albedo] Exige un caldero puro (Lodo 0/3). Purifícalo primero con Olor de Pureza, Carbón Vegetal o Calcita.")
                        .withStyle(ChatFormatting.YELLOW), true);
                return true;
            }
            if (isNativeCauldron && !WitcheryCompat.consumeAltarPower(sl, pos, 1200.0f)) {
                warnAltar(player, "Albedo", 1200);
                return true;
            }
            if (!player.getAbilities().instabuild) {
                held.shrink(4);
                offhand.shrink(1);
            }
            int nextSludge = Math.min(3, sludge + 2);
            sludgeMap.put(key, nextSludge);
            spawnResult(sl, pos, new ItemStack(Items.GOLD_INGOT, 1), 1.2f);
            rewardXp(player, 18f);
            player.displayClientMessage(Component.literal("⚪ [Albedo] Purificación completada → Lingote de Oro (Lodo " + nextSludge + "/3)")
                    .withStyle(ChatFormatting.WHITE), true);
            return true;
        }

        // Stage III: Rubedo (Gold Ingot x6 + Drop of Luck / Mutandis Extremis / Tear of the Goddess -> Diamond)
        boolean goldBase = held.is(Items.GOLD_INGOT) && held.getCount() >= 6;
        boolean rubedoCatalyst = offPath.equals("drop_of_luck")
                || offPath.equals("mutandis_extremis")
                || offPath.equals("tear_of_the_goddess");
        if (goldBase && rubedoCatalyst) {
            if (sludge > 0) {
                player.displayClientMessage(Component.literal("🔴 [Rubedo] Exige un caldero cristalino (Lodo 0/3) antes de La Gran Obra.")
                        .withStyle(ChatFormatting.RED), true);
                return true;
            }
            boolean isNight = (sl.getDayTime() % 24000L) >= 13000L && (sl.getDayTime() % 24000L) <= 23000L;
            if (!isNight) {
                player.displayClientMessage(Component.literal("🔴 [Rubedo] La Gran Obra solo puede culminarse bajo el manto de la noche.")
                        .withStyle(ChatFormatting.RED), true);
                return true;
            }
            if (!WitcheryCompat.matchesNativeRitualCircle(sl, pos, RitualCircle.SMALL_RITE, "witchery:circleglyphritual")) {
                player.displayClientMessage(Component.literal("🔴 [Rubedo] Rodea el caldero con un círculo 7×7 de Tiza Ritual Blanca.")
                        .withStyle(ChatFormatting.YELLOW), true);
                return true;
            }
            if (!WitcheryCompat.consumeAltarPower(sl, pos, 3500.0f)) {
                warnAltar(player, "Rubedo", 3500);
                return true;
            }
            if (!player.getAbilities().instabuild) {
                held.shrink(6);
                offhand.shrink(1);
            }
            sludgeMap.put(key, 3);
            LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(sl);
            if (bolt != null) {
                bolt.moveTo(pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5);
                bolt.setVisualOnly(true);
                sl.addFreshEntity(bolt);
            }
            spawnResult(sl, pos, new ItemStack(Items.DIAMOND, 1), 1.5f);
            rewardXp(player, 35f);
            if (player instanceof ServerPlayer sp) {
                SupremeWitchSavedData.completeWonder(sp, SevenWonder.TRANSMUTATION);
            }
            player.displayClientMessage(Component.literal("🔴 [Rubedo] ¡La Gran Obra culmina en un Diamante puro! El caldero queda saturado (3/3).")
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);
            return true;
        }

        return false;
    }

    private static void warnSludge(Player player) {
        player.displayClientMessage(Component.literal("⚠ El caldero está saturado de Lodo Alquímico (3/3). Purifícalo con Olor de Pureza, Carbón Vegetal o Calcita.")
                .withStyle(ChatFormatting.RED), true);
    }

    private static void warnAltar(Player player, String stage, int cost) {
        player.displayClientMessage(Component.literal("⚡ [" + stage + "] Se requiere un Altar de Witchery en rango con al menos " + cost + " de poder (sumando tus 12 bloques).")
                .withStyle(ChatFormatting.RED), true);
    }

    private static void spawnResult(ServerLevel sl, BlockPos pos, ItemStack out, float pitch) {
        sl.addFreshEntity(new ItemEntity(sl, pos.getX() + 0.5, pos.getY() + 1.15, pos.getZ() + 0.5, out));
        sl.playSound(null, pos, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 1.0f, pitch);
        sl.sendParticles(ParticleTypes.WITCH, pos.getX() + 0.5, pos.getY() + 0.95, pos.getZ() + 0.5, 22, 0.3, 0.25, 0.3, 0.05);
    }

    private static void rewardXp(Player player, float xp) {
        MagicDataProvider.get(player).ifPresent(d -> {
            d.addXp(xp, MagicBranch.ALCHEMY);
            if (player instanceof ServerPlayer sp) ModNetwork.syncToClient(sp);
        });
    }
}
