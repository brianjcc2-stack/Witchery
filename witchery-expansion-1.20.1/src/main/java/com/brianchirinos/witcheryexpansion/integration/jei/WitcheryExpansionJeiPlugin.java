package com.brianchirinos.witcheryexpansion.integration.jei;

import art.arcane.witchery.brewing.BrewMixture;
import com.brianchirinos.witcheryexpansion.WitcheryExpansion;
import com.brianchirinos.witcheryexpansion.integration.WitcheryCompat;
import com.brianchirinos.witcheryexpansion.item.ModItems;
import com.brianchirinos.witcheryexpansion.ritual.ExpansionRite;
import com.brianchirinos.witcheryexpansion.ritual.RiteRegistry;
import com.brianchirinos.witcheryexpansion.tailoring.ArcaneThreadItem;
import com.brianchirinos.witcheryexpansion.tailoring.GarmentStitchHelper;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/**
 * Full JEI integration for Witchery & Witchery Expansion:
 * 1. Cauldron Brewing Ingredients (press U on any ingredient to see its Cauldron Brew Effect, Power & Reversed Effect!)
 * 2. Circle Magic Rituals (press R/U on reagents or chalks to see Circle Size, Chalk Type, Altar Power & Offerings!)
 * 3. Spinning Wheel Arcane Tailoring (shows all 10 Major Linings & Minor Stitches embroidered on Witch Garments!)
 */
@JeiPlugin
public class WitcheryExpansionJeiPlugin implements IModPlugin {
    public static final ResourceLocation UID = new ResourceLocation(WitcheryExpansion.MOD_ID, "jei_plugin");

    public static final RecipeType<BrewMixture.GuideIngredient> BREW_TYPE =
            RecipeType.create(WitcheryExpansion.MOD_ID, "cauldron_brewing", BrewMixture.GuideIngredient.class);
    public static final RecipeType<ExpansionRite> RITE_TYPE =
            RecipeType.create(WitcheryExpansion.MOD_ID, "circle_rituals", ExpansionRite.class);
    public static final RecipeType<TailoringEntry> TAILORING_TYPE =
            RecipeType.create(WitcheryExpansion.MOD_ID, "arcane_tailoring", TailoringEntry.class);

    public record TailoringEntry(ItemStack threadStack, ItemStack sampleGarment, ItemStack outputGarment, String description) {}

    @Override
    public ResourceLocation getPluginUid() {
        return UID;
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper gui = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(
                new CauldronBrewCategory(gui),
                new CircleRiteCategory(gui),
                new ArcaneTailoringCategory(gui)
        );
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        // 1. All unified Cauldron Brew ingredients (Native Witchery + 72 Addon effects!)
        List<BrewMixture.GuideIngredient> brews = BrewMixture.guideIngredients();
        if (!brews.isEmpty()) {
            registration.addRecipes(BREW_TYPE, brews);
        }

        // 2. All physical Circle Magic Rites
        List<ExpansionRite> rites = new ArrayList<>();
        for (ExpansionRite r : RiteRegistry.all()) {
            if (!r.sacrificeItems().isEmpty()) {
                rites.add(r);
            }
        }
        registration.addRecipes(RITE_TYPE, rites);

        // 3. All 10 Spinning Wheel Arcane Thread Linings & Stitches
        ItemStack baseHat = WitcheryCompat.createResolvedStack(1, Items.LEATHER_HELMET, "witchery:witchhat", "witchery:babashat");
        List<TailoringEntry> stitches = new ArrayList<>();
        for (int idx = 0; idx < 10; idx++) {
            ItemStack thread = new ItemStack(ModItems.ARCANE_THREAD.get());
            thread.getOrCreateTag().putInt("PatternIdx", idx);
            ArcaneThreadItem.StitchPattern pat = ArcaneThreadItem.getSelectedPattern(thread);
            ItemStack out = baseHat.copy();
            GarmentStitchHelper.applyUpgrade(out, pat.id(), pat.isMajorLining());
            stitches.add(new TailoringEntry(thread, baseHat.copy(), out, GarmentStitchHelper.prettyName(pat.id())));
        }
        registration.addRecipes(TAILORING_TYPE, stitches);
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(
                WitcheryCompat.createResolvedStack(1, Items.CAULDRON, "witchery:cauldron"), BREW_TYPE);
        registration.addRecipeCatalyst(
                WitcheryCompat.createResolvedStack(1, Items.BOOK, "witchery:cauldronbook"), BREW_TYPE);

        registration.addRecipeCatalyst(
                WitcheryCompat.createResolvedStack(1, Items.GOLD_NUGGET, "witchery:chalkheart"), RITE_TYPE);
        registration.addRecipeCatalyst(
                WitcheryCompat.createResolvedStack(1, Items.QUARTZ, "witchery:chalkritual"), RITE_TYPE);
        registration.addRecipeCatalyst(
                WitcheryCompat.createResolvedStack(1, Items.BOOK, "witchery:book_circle_magic"), RITE_TYPE);

        registration.addRecipeCatalyst(
                WitcheryCompat.createResolvedStack(1, Items.LOOM, "witchery:spinningwheel"), TAILORING_TYPE);
        registration.addRecipeCatalyst(new ItemStack(ModItems.ARCANE_THREAD.get()), TAILORING_TYPE);
    }

    private static final class CauldronBrewCategory implements IRecipeCategory<BrewMixture.GuideIngredient> {
        private final IDrawable background;
        private final IDrawable icon;

        private CauldronBrewCategory(IGuiHelper gui) {
            this.background = gui.createBlankDrawable(170, 52);
            this.icon = gui.createDrawableItemStack(
                    WitcheryCompat.createResolvedStack(1, Items.CAULDRON, "witchery:cauldron"));
        }

        @Override
        public RecipeType<BrewMixture.GuideIngredient> getRecipeType() {
            return BREW_TYPE;
        }

        @Override
        public Component getTitle() {
            return Component.translatable("jei.witchery_expansion.category.cauldron_brewing");
        }

        @Override
        public IDrawable getBackground() {
            return background;
        }

        @Override
        public IDrawable getIcon() {
            return icon;
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, BrewMixture.GuideIngredient recipe, IFocusGroup focuses) {
            builder.addSlot(RecipeIngredientRole.INPUT, 6, 16)
                    .setStandardSlotBackground()
                    .addItemStack(recipe.stack());
        }

        @Override
        public void draw(BrewMixture.GuideIngredient recipe, IRecipeSlotsView recipeSlotsView,
                         GuiGraphics graphics, double mouseX, double mouseY) {
            Font font = Minecraft.getInstance().font;
            graphics.drawString(font, recipe.effect(), 30, 6, 0xFF55FF55, true);
            if (!recipe.reversed().getString().isBlank()) {
                graphics.drawString(font, "⇄ " + recipe.reversed().getString(), 30, 19, 0xFFFF77AA, false);
            }
            String meta = "⚡ Altar: " + recipe.power() + "  |  Capacidad: " + recipe.capacityCost();
            graphics.drawString(font, meta, 30, 34, 0xFFAAAAAA, false);
        }
    }

    private static final class CircleRiteCategory implements IRecipeCategory<ExpansionRite> {
        private final IDrawable background;
        private final IDrawable icon;

        private CircleRiteCategory(IGuiHelper gui) {
            this.background = gui.createBlankDrawable(176, 62);
            this.icon = gui.createDrawableItemStack(
                    WitcheryCompat.createResolvedStack(1, Items.QUARTZ, "witchery:chalkheart"));
        }

        @Override
        public RecipeType<ExpansionRite> getRecipeType() {
            return RITE_TYPE;
        }

        @Override
        public Component getTitle() {
            return Component.translatable("jei.witchery_expansion.category.circle_rituals");
        }

        @Override
        public IDrawable getBackground() {
            return background;
        }

        @Override
        public IDrawable getIcon() {
            return icon;
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, ExpansionRite rite, IFocusGroup focuses) {
            List<Item> items = rite.sacrificeItems();
            for (int i = 0; i < items.size(); i++) {
                builder.addSlot(RecipeIngredientRole.INPUT, 6 + i * 20, 22)
                        .setStandardSlotBackground()
                        .addItemStack(new ItemStack(items.get(i)));
            }
            ItemStack chalk = switch (rite.nativeGlyphId()) {
                case "witchery:circleglyphinfernal" -> WitcheryCompat.createResolvedStack(1, Items.BLAZE_POWDER, "witchery:chalkinfernal");
                case "witchery:circleglyphotherwhere" -> WitcheryCompat.createResolvedStack(1, Items.ENDER_PEARL, "witchery:chalkotherwhere");
                default -> WitcheryCompat.createResolvedStack(1, Items.QUARTZ, "witchery:chalkritual");
            };
            builder.addSlot(RecipeIngredientRole.CATALYST, 152, 22)
                    .setStandardSlotBackground()
                    .addItemStack(chalk);
        }

        @Override
        public void draw(ExpansionRite rite, IRecipeSlotsView recipeSlotsView,
                         GuiGraphics graphics, double mouseX, double mouseY) {
            Font font = Minecraft.getInstance().font;
            String nightTag = rite.requiresNight() ? " ☾" : "";
            graphics.drawString(font, rite.displayName() + nightTag, 6, 6, 0xFFE6B8FF, true);
            graphics.drawString(font, rite.describeCircleRequirement(), 6, 46, 0xFFBBBBBB, false);
        }
    }

    private static final class ArcaneTailoringCategory implements IRecipeCategory<TailoringEntry> {
        private final IDrawable background;
        private final IDrawable icon;

        private ArcaneTailoringCategory(IGuiHelper gui) {
            this.background = gui.createBlankDrawable(176, 54);
            this.icon = gui.createDrawableItemStack(new ItemStack(ModItems.ARCANE_THREAD.get()));
        }

        @Override
        public RecipeType<TailoringEntry> getRecipeType() {
            return TAILORING_TYPE;
        }

        @Override
        public Component getTitle() {
            return Component.translatable("jei.witchery_expansion.category.arcane_tailoring");
        }

        @Override
        public IDrawable getBackground() {
            return background;
        }

        @Override
        public IDrawable getIcon() {
            return icon;
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, TailoringEntry entry, IFocusGroup focuses) {
            builder.addSlot(RecipeIngredientRole.INPUT, 8, 8)
                    .setStandardSlotBackground()
                    .addItemStack(entry.threadStack());
            builder.addSlot(RecipeIngredientRole.INPUT, 32, 8)
                    .setStandardSlotBackground()
                    .addItemStack(entry.sampleGarment());
            builder.addSlot(RecipeIngredientRole.OUTPUT, 146, 8)
                    .setOutputSlotBackground()
                    .addItemStack(entry.outputGarment());
        }

        @Override
        public void draw(TailoringEntry entry, IRecipeSlotsView recipeSlotsView,
                         GuiGraphics graphics, double mouseX, double mouseY) {
            Font font = Minecraft.getInstance().font;
            graphics.drawString(font, "→ Rueca (Spinning Wheel) →", 56, 13, 0xFFD4AF37, false);
            graphics.drawWordWrap(font, Component.literal(entry.description()), 6, 31, 166, 0xFFCCCCCC);
        }
    }
}
