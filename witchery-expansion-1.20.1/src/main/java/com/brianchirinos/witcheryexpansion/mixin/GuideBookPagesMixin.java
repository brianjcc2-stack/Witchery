package com.brianchirinos.witcheryexpansion.mixin;

import art.arcane.witchery.item.GuideBookItem;
import art.arcane.witchery.item.GuideBookPages;
import art.arcane.witchery.ritual.ItemRiteRecipe;
import com.brianchirinos.witcheryexpansion.integration.WitcheryCompat;
import com.brianchirinos.witcheryexpansion.item.ModItems;
import com.brianchirinos.witcheryexpansion.network.CastSymbolSpellPacket;
import com.brianchirinos.witcheryexpansion.ritual.ExpansionRite;
import com.brianchirinos.witcheryexpansion.ritual.RiteRegistry;
import com.brianchirinos.witcheryexpansion.symbology.SymbologyRegistry;
import com.brianchirinos.witcheryexpansion.symbology.SymbologySpell;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

/**
 * Unifies Witchery Expansion knowledge directly inside native AuramMods/Witchery guidebooks:
 * - book_circle_magic (CIRCLES): appends all Expansion rituals with live native chalk circle diagrams!
 * - book_symbology (SYMBOLOGY): appends all Expansion stroke spells with arrows, school & cost!
 * - book_herbology (HERBOLOGY): appends Dowsing Compass, Pocket Talisman, Ley Nodes & Hobgoblin farming!
 * (witchery:cauldronbook / CAULDRON automatically lists all 72 addon brews via BrewMixtureMixin.)
 */
@Mixin(value = GuideBookPages.class, remap = false)
public abstract class GuideBookPagesMixin {

    @Inject(
            method = "entries(Lart/arcane/witchery/item/GuideBookItem$Volume;Lnet/minecraft/world/level/Level;I)Ljava/util/List;",
            at = @At("RETURN"),
            cancellable = true,
            remap = false
    )
    private static void witcheryExpansion$appendUnifiedPages(
            GuideBookItem.Volume volume, Level level, int pageHint,
            CallbackInfoReturnable<List<GuideBookPages.Page>> cir
    ) {
        if (volume == null || cir.getReturnValue() == null) return;
        List<GuideBookPages.Page> pages = new ArrayList<>(cir.getReturnValue());
        boolean changed = false;

        if (volume == GuideBookItem.Volume.CIRCLES) {
            for (ExpansionRite rite : RiteRegistry.all()) {
                Block glyph = WitcheryCompat.resolveBlock(rite.nativeGlyphId());
                if (glyph == null) glyph = Blocks.WHITE_CANDLE;
                List<ItemRiteRecipe.Ring> rings = List.of(new ItemRiteRecipe.Ring(rite.nativeCircle(), glyph));
                List<ItemStack> icons = new ArrayList<>();
                for (Item item : rite.sacrificeItems()) {
                    icons.add(new ItemStack(item));
                }
                List<Component> lines = new ArrayList<>();
                lines.add(Component.literal("Altar: " + Math.round(rite.altarPowerCost())
                        + (rite.requiresNight() ? " • Solo noche" : "")));
                lines.add(Component.literal("Círculo: " + rite.describeCircleRequirement()));
                StringBuilder req = new StringBuilder("Ofrendas: ");
                for (int i = 0; i < rite.sacrificeItems().size(); i++) {
                    if (i > 0) req.append(", ");
                    req.append(new ItemStack(rite.sacrificeItems().get(i)).getHoverName().getString());
                }
                lines.add(Component.literal(req.toString()));
                pages.add(new GuideBookPages.Page(
                        Component.literal(rite.displayName()), lines, icons, rings, null));
            }
            changed = true;
        } else if (volume == GuideBookItem.Volume.SYMBOLOGY) {
            for (SymbologySpell sp : SymbologyRegistry.all()) {
                List<Component> lines = List.of(
                        Component.literal("Trazo: " + CastSymbolSpellPacket.toWitcheryArrows(sp.strokes())),
                        Component.literal("Escuela: " + sp.school().label + " • Coste: " + Math.round(sp.energyCost())),
                        Component.literal(sp.summary())
                );
                pages.add(new GuideBookPages.Page(
                        Component.literal(sp.displayName()), lines, List.of(), List.of(), null));
            }
            changed = true;
        } else if (volume == GuideBookItem.Volume.HERBOLOGY) {
            pages.add(new GuideBookPages.Page(
                    Component.translatable("codex.witchery_expansion.relic_dowsing_compass"),
                    List.of(Component.translatable("codex.witchery_expansion.relic_dowsing_compass.desc")),
                    List.of(new ItemStack(ModItems.DOWSING_COMPASS.get())),
                    List.of(), null));
            pages.add(new GuideBookPages.Page(
                    Component.translatable("codex.witchery_expansion.relic_pocket_talisman"),
                    List.of(Component.translatable("codex.witchery_expansion.relic_pocket_talisman.desc")),
                    List.of(new ItemStack(ModItems.POCKET_TALISMAN.get())),
                    List.of(), null));
            pages.add(new GuideBookPages.Page(
                    Component.translatable("codex.witchery_expansion.relic_ley_nodes"),
                    List.of(Component.translatable("codex.witchery_expansion.relic_ley_nodes.desc")),
                    List.of(new ItemStack(Items.AMETHYST_CLUSTER)),
                    List.of(), null));
            pages.add(new GuideBookPages.Page(
                    Component.translatable("codex.witchery_expansion.relic_hobgoblin_farming"),
                    List.of(Component.translatable("codex.witchery_expansion.relic_hobgoblin_farming.desc")),
                    List.of(new ItemStack(Items.WHEAT)),
                    List.of(), null));
            changed = true;
        }

        if (changed) {
            cir.setReturnValue(pages);
        }
    }
}
