package com.brianchirinos.witcheryexpansion.integration;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.items.IItemHandlerModifiable;
import top.theillusivec4.curios.api.CuriosApi;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;

/**
 * Optional Curios API bridge (zero hard dependency at runtime if Curios is removed).
 * Allows equipping Pocket Talisman, Dowsing Compass, Portrait of Dorian Gray, and
 * native Witchery Voodoo Poppets in Charm / Belt Curios slots without cluttering the hotbar.
 */
public final class CuriosCompat {
    private CuriosCompat() {
    }

    public static boolean isLoaded() {
        return ModList.get().isLoaded("curios");
    }

    /**
     * Returns live (mutable) ItemStack references equipped in the entity's Curios slots matching `filter`.
     */
    public static List<ItemStack> findEquippedStacks(LivingEntity entity, Predicate<ItemStack> filter) {
        if (!isLoaded()) return Collections.emptyList();
        return Internal.findStacks(entity, filter);
    }

    private static final class Internal {
        private static List<ItemStack> findStacks(LivingEntity entity, Predicate<ItemStack> filter) {
            List<ItemStack> found = new ArrayList<>();
            CuriosApi.getCuriosInventory(entity).ifPresent(handler -> {
                IItemHandlerModifiable equipped = handler.getEquippedCurios();
                for (int i = 0; i < equipped.getSlots(); i++) {
                    ItemStack stack = equipped.getStackInSlot(i);
                    if (!stack.isEmpty() && filter.test(stack)) {
                        found.add(stack);
                    }
                }
            });
            return found;
        }
    }
}
