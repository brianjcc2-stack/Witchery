package com.brianchirinos.witcheryexpansion.codex;

import java.util.List;

/**
 * Structured in-game Witchery base + addon reference cards shown in Grimoire -> Guía Base.
 * Keeps classic Witchery recipes, mechanics, and Witchery Expansion hooks in one place.
 */
public final class WitcheryGuideData {
    public record GuidePage(String id) {
        public String titleKey() {
            return "guide.witchery_expansion." + id + ".title";
        }

        public String bodyKey() {
            return "guide.witchery_expansion." + id + ".body";
        }
    }

    private static final List<GuidePage> PAGES = List.of(
            new GuidePage("first_steps"),
            new GuidePage("witch_hand"),
            new GuidePage("altar"),
            new GuidePage("oven_distillery"),
            new GuidePage("kettle_brews"),
            new GuidePage("chalks_circles"),
            new GuidePage("mystic_branch"),
            new GuidePage("wand_consecration"),
            new GuidePage("enchanted_broom"),
            new GuidePage("tools_poppets"),
            new GuidePage("spirit_world"),
            new GuidePage("bosses_merchants")
    );

    private WitcheryGuideData() {
    }

    public static List<GuidePage> all() {
        return PAGES;
    }
}
