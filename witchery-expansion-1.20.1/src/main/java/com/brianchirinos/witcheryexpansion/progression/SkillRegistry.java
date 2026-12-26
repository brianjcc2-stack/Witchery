package com.brianchirinos.witcheryexpansion.progression;

import java.util.*;

/**
 * Central registry for all 32 skill nodes across the 8 Witchcraft Vocations (4 Tiers per Vocation:
 * Tier 1 Apprentice -> Tier 2 Journeyman -> Tier 3 Master [Specialty] -> Tier 4 Grand Master [Primary Specialty]).
 */
public final class SkillRegistry {
    private static final Map<String, SkillNode> NODES = new LinkedHashMap<>();

    static {
        // --- 1. ALCHEMY — Maestro de Pociones (Caldero, Custom Brews, Dispersals) ---
        register(new SkillNode("alchemy_initiate", MagicBranch.ALCHEMY, 1, 1,
                List.of(), List.of(), 0.05f, 0.10f, 0f, 0f, 0f));
        register(new SkillNode("alchemy_dispersion", MagicBranch.ALCHEMY, 2, 1,
                List.of("alchemy_initiate"), List.of("dispersal_chain", "brew_circe"), 0.05f, 0.10f, 0f, 0f, 0f));
        register(new SkillNode("alchemy_mantle", MagicBranch.ALCHEMY, 3, 2,
                List.of("alchemy_dispersion"), List.of("dispersal_mantle", "brew_blue_flame_oven"), 0.08f, 0.15f, 0f, 0f, 0f));
        register(new SkillNode("alchemy_master", MagicBranch.ALCHEMY, 4, 3,
                List.of("alchemy_mantle"), List.of("dispersal_spirit", "ritual_philosopher_stone"), 0.12f, 0.25f, 0.10f, 0f, 0f));

        // --- 2. HERBOLOGY — Herbologista (Boline Astral, Cepas Consagradas, Jardín Guardián) ---
        register(new SkillNode("herbology_initiate", MagicBranch.HERBOLOGY, 1, 1,
                List.of(), List.of(), 0.04f, 0.10f, 0f, 0f, 0f));
        register(new SkillNode("herbology_strains", MagicBranch.HERBOLOGY, 2, 1,
                List.of("herbology_initiate"), List.of(), 0.06f, 0.12f, 0.08f, 0f, 0f));
        register(new SkillNode("herbology_guardian", MagicBranch.HERBOLOGY, 3, 2,
                List.of("herbology_strains"), List.of(), 0.08f, 0.15f, 0.12f, 0f, 0.10f));
        register(new SkillNode("herbology_grandmaster", MagicBranch.HERBOLOGY, 4, 3,
                List.of("herbology_guardian"), List.of(), 0.12f, 0.25f, 0.15f, 0f, 0.15f));

        // --- 3. SORCERY — Hechicero (Simbología de 27 Conjuros, Rama Mística, Combos y Duelo) ---
        register(new SkillNode("sorcery_initiate", MagicBranch.SORCERY, 1, 1,
                List.of(), List.of(), 0.04f, 0f, 0.08f, 0.05f, 0f));
        register(new SkillNode("sorcery_weaver", MagicBranch.SORCERY, 2, 1,
                List.of("sorcery_initiate"), List.of(), 0.05f, 0.08f, 0.10f, 0.10f, 0f));
        register(new SkillNode("sorcery_duelist", MagicBranch.SORCERY, 3, 2,
                List.of("sorcery_weaver"), List.of(), 0.08f, 0.10f, 0.15f, 0.15f, 0f));
        register(new SkillNode("sorcery_grandmaster", MagicBranch.SORCERY, 4, 3,
                List.of("sorcery_duelist"), List.of(), 0.12f, 0.15f, 0.20f, 0.25f, 0f));

        // --- 4. RITUALS — Ritualista (Geometría de Círculos, Altar, Fidelio, Sellos) ---
        register(new SkillNode("ritual_initiate", MagicBranch.RITUALS, 1, 1,
                List.of(), List.of(), 0.06f, 0f, 0.10f, 0f, 0f));
        register(new SkillNode("ritual_fidelio", MagicBranch.RITUALS, 2, 1,
                List.of("ritual_initiate"), List.of("ritual_fidelio", "relic_gluttony_bait"), 0.06f, 0f, 0.15f, 0f, 0f));
        register(new SkillNode("ritual_inquisition", MagicBranch.RITUALS, 3, 2,
                List.of("ritual_fidelio"), List.of("ritual_inquisition_trial", "ritual_fate_thread"), 0.08f, 0f, 0.20f, 0.05f, 0f));
        register(new SkillNode("ritual_archmage", MagicBranch.RITUALS, 4, 3,
                List.of("ritual_inquisition"), List.of("ritual_color_of_void"), 0.15f, 0.10f, 0.30f, 0f, 0f));

        // --- 5. CURSES — Malefactor (Artes Oscuras, Silencio, Marca Tenebrosa, Dementor) ---
        register(new SkillNode("curse_initiate", MagicBranch.CURSES, 1, 1,
                List.of(), List.of("curse_silence"), 0.03f, 0f, 0f, 0.10f, 0f));
        register(new SkillNode("curse_amnesia", MagicBranch.CURSES, 2, 1,
                List.of("curse_initiate"), List.of("brew_amnesia"), 0.04f, 0.05f, 0f, 0.15f, 0f));
        register(new SkillNode("curse_dark_mark", MagicBranch.CURSES, 3, 2,
                List.of("curse_amnesia"), List.of("ritual_morsmordre", "curse_crucio", "curse_cursed_spindle"), 0.05f, 0f, 0f, 0.20f, 0f));
        register(new SkillNode("curse_dementor", MagicBranch.CURSES, 4, 3,
                List.of("curse_dark_mark"), List.of("curse_dementor_kiss"), 0.06f, 0.10f, 0f, 0.30f, 0f));

        // --- 6. SPIRIT — Médium (Infusiones, Espejos, Legeremancia, Tarot) ---
        register(new SkillNode("spirit_initiate", MagicBranch.SPIRIT, 1, 1,
                List.of(), List.of(), 0.05f, 0f, 0.10f, 0f, 0.10f));
        register(new SkillNode("spirit_legilimency", MagicBranch.SPIRIT, 2, 1,
                List.of("spirit_initiate"), List.of("ritual_legilimency"), 0.05f, 0f, 0.10f, 0.08f, 0f));
        register(new SkillNode("spirit_mirror", MagicBranch.SPIRIT, 3, 2,
                List.of("spirit_legilimency"), List.of("relic_quicksilver_mirror", "ritual_dorian_portrait"), 0.06f, 0.05f, 0.15f, 0.08f, 0f));
        register(new SkillNode("spirit_ascendant", MagicBranch.SPIRIT, 4, 3,
                List.of("spirit_mirror"), List.of("relic_tome_unseen"), 0.10f, 0.10f, 0.25f, 0.10f, 0.15f));

        // --- 7. BLOOD — Maestro del Vudú y Pactos (Taglocks, Poppets, Juramentos, Horrocrux) ---
        register(new SkillNode("blood_initiate", MagicBranch.BLOOD, 1, 1,
                List.of(), List.of("brew_blood_boil"), 0.04f, 0.05f, 0f, 0.10f, 0f));
        register(new SkillNode("blood_voodoo", MagicBranch.BLOOD, 2, 1,
                List.of("blood_initiate"), List.of("brew_voodoo_link", "brew_marionette"), 0.04f, 0.08f, 0f, 0.15f, 0f));
        register(new SkillNode("blood_vow", MagicBranch.BLOOD, 3, 2,
                List.of("blood_voodoo"), List.of("ritual_unbreakable_vow", "ritual_faustian_contract"), 0.06f, 0.10f, 0.10f, 0.15f, 0f));
        register(new SkillNode("blood_sovereign", MagicBranch.BLOOD, 4, 3,
                List.of("blood_vow"), List.of("ritual_horrocrux", "ritual_awaken_vampirism"), 0.10f, 0.15f, 0.15f, 0.25f, 0f));

        // --- 8. NATURE — Domador de Familiares (Vínculo Familiar 1-10, Bestiario, Baba Yaga) ---
        register(new SkillNode("nature_initiate", MagicBranch.NATURE, 1, 1,
                List.of(), List.of(), 0.04f, 0.05f, 0f, 0f, 0.15f));
        register(new SkillNode("nature_polymorph", MagicBranch.NATURE, 2, 1,
                List.of("nature_initiate"), List.of("brew_polymorph", "relic_pied_pipe"), 0.04f, 0.10f, 0f, 0f, 0.15f));
        register(new SkillNode("nature_baba_yaga", MagicBranch.NATURE, 3, 2,
                List.of("nature_polymorph"), List.of("relic_flying_mortar", "relic_black_phillip"), 0.06f, 0.10f, 0.10f, 0f, 0.20f));
        register(new SkillNode("nature_elder", MagicBranch.NATURE, 4, 3,
                List.of("nature_baba_yaga"), List.of(), 0.10f, 0.15f, 0.10f, 0f, 0.30f));
    }

    private SkillRegistry() {
    }

    private static void register(SkillNode node) {
        NODES.put(node.id(), node);
    }

    public static SkillNode get(String id) {
        return NODES.get(id);
    }

    public static Collection<SkillNode> all() {
        return Collections.unmodifiableCollection(NODES.values());
    }

    public static List<SkillNode> byBranch(MagicBranch branch) {
        return NODES.values().stream()
                .filter(node -> node.branch() == branch)
                .sorted(Comparator.comparingInt(SkillNode::tier))
                .toList();
    }
}
