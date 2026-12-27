package com.brianchirinos.witcheryexpansion.devotion;

import com.brianchirinos.witcheryexpansion.block.ModBlocks;
import com.brianchirinos.witcheryexpansion.demon.DemonPatron;
import com.brianchirinos.witcheryexpansion.item.CustomBrewFlaskItem;
import com.brianchirinos.witcheryexpansion.progression.MagicBranch;
import net.minecraft.ChatFormatting;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.registries.ForgeRegistries;
import org.jetbrains.annotations.Nullable;

/**
 * The 5 major deities / patrons of the Witchery Pantheon.
 * Players may devote themselves to 1 primary deity at a time (like a Major Identity Path).
 */
public enum Deity {
    LEONARD("leonard", ChatFormatting.DARK_PURPLE, MagicBranch.ALCHEMY, DemonPatron.LEONARD),
    LILITH("lilith", ChatFormatting.DARK_RED, MagicBranch.BLOOD, null),
    HUNTSMAN("huntsman", ChatFormatting.GREEN, MagicBranch.NATURE, null),
    DEATH("death", ChatFormatting.AQUA, MagicBranch.SPIRIT, null),
    TORMENT("torment", ChatFormatting.RED, MagicBranch.CURSES, DemonPatron.LORD_OF_TORMENT);

    public record OfferingMatch(Deity deity, int devotionXp, boolean consume) {}

    private final String id;
    private final ChatFormatting color;
    private final MagicBranch branch;
    @Nullable
    private final DemonPatron linkedDemonPatron;

    Deity(String id, ChatFormatting color, MagicBranch branch, @Nullable DemonPatron linkedDemonPatron) {
        this.id = id;
        this.color = color;
        this.branch = branch;
        this.linkedDemonPatron = linkedDemonPatron;
    }

    public String getId() {
        return id;
    }

    public ChatFormatting getColor() {
        return color;
    }

    public MagicBranch getBranch() {
        return branch;
    }

    @Nullable
    public DemonPatron getLinkedDemonPatron() {
        return linkedDemonPatron;
    }

    public String getNameKey() {
        return "deity.witchery_expansion." + id;
    }

    public String getTitleKey() {
        return "deity.witchery_expansion." + id + ".title";
    }

    public String getOfferingsKey() {
        return "deity.witchery_expansion." + id + ".offerings";
    }

    public String getMiracleKey() {
        return "deity.witchery_expansion." + id + ".miracle";
    }

    public String getRankKey(int rank) {
        return "deity.witchery_expansion." + id + ".rank." + Math.max(1, Math.min(4, rank));
    }

    @Nullable
    public static Deity byId(String id) {
        if (id == null || id.isBlank()) return null;
        for (Deity d : values()) {
            if (d.id.equalsIgnoreCase(id)) return d;
        }
        return null;
    }

    /**
     * Resolves an unambiguous deity offering from the player's held item.
     * Returns null if the item is not a recognized offering (so vanilla/Witchery actions stay untouched).
     */
    @Nullable
    public static OfferingMatch matchOffering(ItemStack stack) {
        if (stack.isEmpty()) return null;
        ResourceLocation rl = ForgeRegistries.ITEMS.getKey(stack.getItem());
        String ns = rl != null ? rl.getNamespace() : "";
        String path = rl != null ? rl.getPath() : "";

        // Never hijack core Witchery tools or addon contracts
        if ("witchery".equals(ns)) {
            if (path.equals("witchhand") || path.equals("mysticbranch") || path.equals("boline")
                    || path.contains("taglock") || path.contains("poppet") || path.startsWith("chalk")
                    || path.contains("broom") || path.equals("arthana")) {
                return null;
            }
            return switch (path) {
                // Maître Léonard — Sabbath, Cauldron & Urn
                case "infernal_blood" -> new OfferingMatch(LEONARD, 28, true);
                case "diamond_vapour" -> new OfferingMatch(LEONARD, 32, true);
                case "tear_of_the_goddess" -> new OfferingMatch(LEONARD, 36, true);
                case "whiff_of_magic" -> new OfferingMatch(LEONARD, 18, true);
                case "leonardsurn" -> new OfferingMatch(LEONARD, 12, false);
                // Lilith — Blood & Night
                case "liliths_blood" -> new OfferingMatch(LILITH, 45, true);
                case "bat_wool" -> new OfferingMatch(LILITH, 20, true);
                case "bloodrose" -> new OfferingMatch(LILITH, 24, true);
                // Horned Huntsman / Cernunnos — Wild Hunt & Forest
                case "dog_tongue" -> new OfferingMatch(HUNTSMAN, 20, true);
                case "toe_of_frog" -> new OfferingMatch(HUNTSMAN, 20, true);
                // Death & Binky — Threshold & Souls
                case "spectral_dust" -> new OfferingMatch(DEATH, 24, true);
                case "graveyard_dust" -> new OfferingMatch(DEATH, 22, true);
                case "condensed_fear" -> new OfferingMatch(DEATH, 26, true);
                // Lord of Torment — Agony & Labyrinth
                case "tormented_twine" -> new OfferingMatch(TORMENT, 26, true);
                case "refined_evil" -> new OfferingMatch(TORMENT, 38, true);
                case "demon_heart", "demonheart" -> new OfferingMatch(TORMENT, 50, true);
                default -> null;
            };
        }

        if (stack.getItem() instanceof CustomBrewFlaskItem) {
            return new OfferingMatch(LEONARD, 22, true);
        }
        if (stack.is(ModBlocks.MOON_ROSE.get().asItem())) {
            return new OfferingMatch(HUNTSMAN, 18, true);
        }
        if (stack.is(ModBlocks.GRAVE_ROSE.get().asItem())) {
            return new OfferingMatch(DEATH, 24, true);
        }

        // Accessible vanilla symbolic offerings (no overlap between deities!)
        if (stack.is(Items.NETHER_WART)) return new OfferingMatch(LEONARD, 12, true);
        if (stack.is(Items.BLAZE_POWDER)) return new OfferingMatch(LEONARD, 14, true);

        if (stack.is(Items.REDSTONE)) return new OfferingMatch(LILITH, 10, true);
        if (stack.is(Items.SPIDER_EYE)) return new OfferingMatch(LILITH, 12, true);
        if (stack.is(Items.GHAST_TEAR)) return new OfferingMatch(LILITH, 30, true);

        if (stack.is(Items.BONE)) return new OfferingMatch(HUNTSMAN, 10, true);
        if (stack.is(Items.LEATHER)) return new OfferingMatch(HUNTSMAN, 12, true);
        if (stack.is(Items.MUTTON)) return new OfferingMatch(HUNTSMAN, 12, true);
        if (stack.is(Items.SWEET_BERRIES)) return new OfferingMatch(HUNTSMAN, 8, true);

        if (stack.is(Items.SOUL_SAND)) return new OfferingMatch(DEATH, 12, true);
        if (stack.is(Items.SOUL_LANTERN)) return new OfferingMatch(DEATH, 24, true);
        if (stack.is(Items.PHANTOM_MEMBRANE)) return new OfferingMatch(DEATH, 20, true);
        if (stack.is(Items.WITHER_SKELETON_SKULL)) return new OfferingMatch(DEATH, 45, true);

        if (stack.is(Items.OBSIDIAN)) return new OfferingMatch(TORMENT, 12, true);
        if (stack.is(Items.CRYING_OBSIDIAN)) return new OfferingMatch(TORMENT, 18, true);
        if (stack.is(Items.MAGMA_CREAM)) return new OfferingMatch(TORMENT, 16, true);
        if (stack.is(Items.GUNPOWDER)) return new OfferingMatch(TORMENT, 10, true);

        return null;
    }
}
