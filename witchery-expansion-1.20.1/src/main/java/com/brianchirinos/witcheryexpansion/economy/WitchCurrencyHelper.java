package com.brianchirinos.witcheryexpansion.economy;

import com.brianchirinos.witcheryexpansion.item.ModItems;
import com.brianchirinos.witcheryexpansion.tailoring.GarmentStitchHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Manages the dual Witch Economy currency:
 * - Lunar Copper Obol = 1 Obol
 * - Silver Witch Obol = 8 Obols
 * - Golden Blood Crown = 64 Obols
 */
public final class WitchCurrencyHelper {
    public static final int COPPER_VALUE = 1;
    public static final int SILVER_VALUE = 8;
    public static final int GOLD_VALUE = 64;

    private WitchCurrencyHelper() {
    }

    public static int getCoinValue(ItemStack stack) {
        if (stack.isEmpty()) return 0;
        if (stack.is(ModItems.LUNAR_OBOL.get())) return COPPER_VALUE;
        if (stack.is(ModItems.SILVER_WITCH_COIN.get())) return SILVER_VALUE;
        if (stack.is(ModItems.BLOOD_CROWN_COIN.get())) return GOLD_VALUE;
        return 0;
    }

    public static int countTotalObols(Player player) {
        int total = 0;
        Inventory inv = player.getInventory();
        for (ItemStack stack : inv.items) {
            total += getCoinValue(stack) * stack.getCount();
        }
        for (ItemStack stack : inv.offhand) {
            total += getCoinValue(stack) * stack.getCount();
        }
        return total;
    }

    public static int applyCharismaDiscount(Player player, int baseObolCost) {
        if (baseObolCost <= 1) return baseObolCost;
        if (GarmentStitchHelper.hasEquippedStitch(player, GarmentStitchHelper.STITCH_CHARISMA)) {
            return Math.max(1, Math.round(baseObolCost * 0.90f));
        }
        return baseObolCost;
    }

    public static boolean trySpendObols(Player player, int rawCost) {
        if (player.getAbilities().instabuild) return true;
        int cost = applyCharismaDiscount(player, rawCost);
        int current = countTotalObols(player);
        if (current < cost) return false;

        // Clear all witch coins and return exact change in highest denominations
        Inventory inv = player.getInventory();
        for (int i = 0; i < inv.items.size(); i++) {
            if (getCoinValue(inv.items.get(i)) > 0) {
                inv.items.set(i, ItemStack.EMPTY);
            }
        }
        for (int i = 0; i < inv.offhand.size(); i++) {
            if (getCoinValue(inv.offhand.get(i)) > 0) {
                inv.offhand.set(i, ItemStack.EMPTY);
            }
        }

        giveObols(player, current - cost);
        return true;
    }

    public static void giveObols(Player player, int totalObols) {
        if (totalObols <= 0) return;
        int crowns = totalObols / GOLD_VALUE;
        int rem = totalObols % GOLD_VALUE;
        int silvers = rem / SILVER_VALUE;
        int coppers = rem % SILVER_VALUE;

        giveStack(player, new ItemStack(ModItems.BLOOD_CROWN_COIN.get(), crowns));
        giveStack(player, new ItemStack(ModItems.SILVER_WITCH_COIN.get(), silvers));
        giveStack(player, new ItemStack(ModItems.LUNAR_OBOL.get(), coppers));
    }

    public static void giveStack(Player player, ItemStack stack) {
        if (stack.isEmpty() || stack.getCount() <= 0) return;
        while (stack.getCount() > 0) {
            int batch = Math.min(stack.getMaxStackSize(), stack.getCount());
            ItemStack split = stack.copyWithCount(batch);
            stack.shrink(batch);
            if (!player.getInventory().add(split)) {
                player.level().addFreshEntity(new ItemEntity(
                        player.level(), player.getX(), player.getY() + 0.5, player.getZ(), split));
            }
        }
    }
}
