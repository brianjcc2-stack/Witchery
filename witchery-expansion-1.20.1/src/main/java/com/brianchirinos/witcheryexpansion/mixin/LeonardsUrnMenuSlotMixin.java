package com.brianchirinos.witcheryexpansion.mixin;

import com.brianchirinos.witcheryexpansion.item.CustomBrewFlaskItem;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Allows placing existing legacy CustomBrewFlaskItem flasks directly inside the native
 * witchery:leonardsurn GUI slots alongside native Witchery BrewMixture bottles.
 * Targets exact SRG method m_5857_ (Slot.mayPlace) so zero refmap is required.
 */
@Mixin(targets = "art.arcane.witchery.menu.LeonardsUrnMenu$2", remap = false)
public abstract class LeonardsUrnMenuSlotMixin {

    @Inject(method = "m_5857_(Lnet/minecraft/world/item/ItemStack;)Z", at = @At("HEAD"), cancellable = true, remap = false)
    private void witcheryExpansion$allowCustomBrewFlask(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (!stack.isEmpty() && stack.getItem() instanceof CustomBrewFlaskItem) {
            cir.setReturnValue(true);
        }
    }
}
