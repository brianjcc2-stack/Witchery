package com.brianchirinos.witcheryexpansion.integration;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;

/**
 * Runtime soft-integration helper for Witchery Unofficial Fork ("witchery").
 * Keeps Witchery Expansion compiling and running smoothly whether or not the base jar is present,
 * resolving native Witchery items first when loaded and falling back cleanly to expansion/vanilla equivalents.
 */
public final class WitcheryCompat {
    public static final String WITCHERY_MOD_ID = "witchery";

    private WitcheryCompat() {
    }

    public static boolean isWitcheryLoaded() {
        return ModList.get().isLoaded(WITCHERY_MOD_ID);
    }

    public static Item resolveItem(String... candidateIds) {
        for (String id : candidateIds) {
            ResourceLocation rl = ResourceLocation.tryParse(id);
            if (rl != null && ForgeRegistries.ITEMS.containsKey(rl)) {
                Item item = ForgeRegistries.ITEMS.getValue(rl);
                if (item != null && item != Items.AIR) {
                    return item;
                }
            }
        }
        return Items.AMETHYST_SHARD;
    }

    public static Item resolveItem(List<String> candidateIds, Item fallback) {
        for (String id : candidateIds) {
            ResourceLocation rl = ResourceLocation.tryParse(id);
            if (rl != null && ForgeRegistries.ITEMS.containsKey(rl)) {
                Item item = ForgeRegistries.ITEMS.getValue(rl);
                if (item != null && item != Items.AIR) {
                    return item;
                }
            }
        }
        return fallback;
    }

    public static ItemStack createResolvedStack(int count, Item fallback, String... candidateIds) {
        Item resolved = resolveItem(List.of(candidateIds), fallback);
        return new ItemStack(resolved, count);
    }

    public static boolean isWitchHand(ItemStack stack) {
        if (stack.isEmpty()) return false;
        if (stack.getItem() instanceof com.brianchirinos.witcheryexpansion.infusion.SoulInfusionFocusItem) {
            return true;
        }
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (id == null) return false;
        String p = id.getPath();
        return WITCHERY_MOD_ID.equals(id.getNamespace())
                && (p.equals("witch_hand") || p.equals("witches_hand") || p.contains("witch_hand"));
    }

    public static boolean isWitcheryGarment(ItemStack stack) {
        if (stack.isEmpty()) return false;
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(stack.getItem());
        if (id == null) return false;
        if ("witchery_expansion".equals(id.getNamespace())) return true;
        if (WITCHERY_MOD_ID.equals(id.getNamespace())) {
            String p = id.getPath();
            return p.contains("witch") || p.contains("robe") || p.contains("hat") || p.contains("slipper")
                    || p.contains("hunter") || p.contains("vampire") || p.contains("death") || p.contains("baba");
        }
        return false;
    }
}
