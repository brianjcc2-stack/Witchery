package com.brianchirinos.witcheryexpansion.mixin;

import art.arcane.witchery.brewing.BrewMixture;
import com.brianchirinos.witcheryexpansion.integration.NativeBrewBridge;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;

/**
 * Minimal runtime interop hook into AuramMods/Witchery BrewMixture:
 * 1. Appends 30 unique, non-duplicate addon Custom Brews into BrewMixture.ingredients()
 *    (which automatically makes them brewable in the Witch's Cauldron, combinable with all native
 *     modifiers, usable in Leonard's Urn, and listed inside witchery:cauldronbook!).
 * 2. Fires instant world/utility splash handlers once per entity or block impact.
 */
@Mixin(value = BrewMixture.class, remap = false)
public abstract class BrewMixtureMixin {

    @Inject(method = "ingredients()Ljava/util/Map;", at = @At("RETURN"), remap = false)
    private static void witcheryExpansion$addCustomBrewIngredients(CallbackInfoReturnable<Map<ResourceLocation, ?>> cir) {
        NativeBrewBridge.injectAddonBrews(cir.getReturnValue());
    }

    @Inject(
            method = "apply(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/entity/LivingEntity;DDZZIZLnet/minecraft/world/phys/Vec3;Lart/arcane/witchery/brewing/BrewTransposition$Site;)V",
            at = @At("TAIL"),
            remap = false
    )
    private void witcheryExpansion$afterEntityApply(
            LivingEntity target, Entity source, LivingEntity caster,
            double distance, double strength, boolean ritual, boolean taglock,
            int bonus, boolean ambient, Vec3 origin, @Coerce Object site,
            CallbackInfo ci
    ) {
        if (target != null && target.level() instanceof ServerLevel sl) {
            NativeBrewBridge.dispatchInstantEffects((BrewMixture) (Object) this, sl, target.blockPosition(), caster);
        }
    }

    @Inject(
            method = "applyToBlock(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;IZLnet/minecraft/world/entity/player/Player;ILnet/minecraft/world/phys/Vec3;ZZILart/arcane/witchery/brewing/BrewTransposition$Site;)Z",
            at = @At("TAIL"),
            remap = false
    )
    private void witcheryExpansion$afterBlockApply(
            ServerLevel level, BlockPos pos, Direction face, int strength, boolean ritual, Player caster,
            int bonus, Vec3 origin, boolean ambient, boolean noEntity, int depth, @Coerce Object site,
            CallbackInfoReturnable<Boolean> cir
    ) {
        if (level != null && pos != null) {
            BlockPos impact = face != null ? pos.relative(face) : pos;
            NativeBrewBridge.dispatchInstantEffects((BrewMixture) (Object) this, level, impact, caster);
        }
    }
}
