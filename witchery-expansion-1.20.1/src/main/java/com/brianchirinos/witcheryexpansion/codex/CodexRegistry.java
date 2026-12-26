package com.brianchirinos.witcheryexpansion.codex;

import com.brianchirinos.witcheryexpansion.progression.Affinity;
import com.brianchirinos.witcheryexpansion.progression.MagicBranch;

import java.util.*;

/**
 * Central catalog of Witchery-authentic knowledge unlocked through the 6 mastery branches.
 * Bridges your 1.7.10 custom features and classic folklore / cinema / occult inspirations.
 */
public final class CodexRegistry {
    private static final Map<String, CodexEntry> ENTRIES = new LinkedHashMap<>();

    static {
        // --- DISPERSALS & CUSTOM BREWS (Alquimia / Caldero) ---
        register(new CodexEntry("dispersal_chain", CodexEntry.Category.DISPERSAL,
                MagicBranch.ALCHEMY, Affinity.STORM, 2, "Alquimia Arcana", false));
        register(new CodexEntry("dispersal_mantle", CodexEntry.Category.DISPERSAL,
                MagicBranch.ALCHEMY, Affinity.NATURE, 3, "Folclore Nórdico", false));
        register(new CodexEntry("dispersal_spirit", CodexEntry.Category.DISPERSAL,
                MagicBranch.ALCHEMY, Affinity.SPIRIT, 4, "Espiritismo Clásico", false));
        register(new CodexEntry("brew_polymorph", CodexEntry.Category.BREW_EFFECT,
                MagicBranch.NATURE, Affinity.NATURE, 2, "El Mago de Oz / Cuentos", false));
        register(new CodexEntry("brew_amnesia", CodexEntry.Category.BREW_EFFECT,
                MagicBranch.CURSES, Affinity.SHADOW, 2, "Harry Potter (Obliviate)", false));
        register(new CodexEntry("brew_voodoo_link", CodexEntry.Category.BREW_EFFECT,
                MagicBranch.BLOOD, Affinity.SHADOW, 3, "Vudú y Poppets", false));
        register(new CodexEntry("brew_marionette", CodexEntry.Category.BREW_EFFECT,
                MagicBranch.BLOOD, Affinity.SHADOW, 3, "Harry Potter (Imperio)", false));
        register(new CodexEntry("brew_spectral_sight", CodexEntry.Category.BREW_EFFECT,
                MagicBranch.SPIRIT, Affinity.SPIRIT, 1, "Ocultismo Clásico", true));
        register(new CodexEntry("brew_blood_boil", CodexEntry.Category.BREW_EFFECT,
                MagicBranch.BLOOD, Affinity.FLAME, 2, "Demonología", false));
        register(new CodexEntry("brew_circe", CodexEntry.Category.BREW_EFFECT,
                MagicBranch.ALCHEMY, Affinity.NATURE, 2, "Mitología Griega (Circe)", false));
        register(new CodexEntry("brew_blue_flame_oven", CodexEntry.Category.BREW_EFFECT,
                MagicBranch.ALCHEMY, Affinity.FLAME, 3, "Hansel y Gretel (Horno)", false));

        // --- RITUALS & CIRCLE GEOMETRY (Rituales) ---
        register(new CodexEntry("ritual_fidelio", CodexEntry.Category.RITUAL,
                MagicBranch.RITUALS, Affinity.SPIRIT, 2, "Harry Potter (Fidelius)", false));
        register(new CodexEntry("ritual_unbreakable_vow", CodexEntry.Category.RITUAL,
                MagicBranch.BLOOD, Affinity.FLAME, 3, "Harry Potter (Juramento)", false));
        register(new CodexEntry("ritual_horrocrux", CodexEntry.Category.RITUAL,
                MagicBranch.BLOOD, Affinity.SHADOW, 4, "Harry Potter (Horrocrux)", false));
        register(new CodexEntry("ritual_philosopher_stone", CodexEntry.Category.RITUAL,
                MagicBranch.ALCHEMY, Affinity.FLAME, 4, "Alquimia Histórica", false));
        register(new CodexEntry("ritual_morsmordre", CodexEntry.Category.RITUAL,
                MagicBranch.CURSES, Affinity.SHADOW, 3, "Harry Potter (Marca Tenebrosa)", false));
        register(new CodexEntry("ritual_legilimency", CodexEntry.Category.RITUAL,
                MagicBranch.SPIRIT, Affinity.SPIRIT, 2, "Harry Potter (Legeremancia)", false));
        register(new CodexEntry("ritual_inquisition_trial", CodexEntry.Category.RITUAL,
                MagicBranch.RITUALS, Affinity.STORM, 3, "Historia (Inquisición)", false));
        register(new CodexEntry("ritual_awaken_vampirism", CodexEntry.Category.RITUAL,
                MagicBranch.BLOOD, Affinity.SHADOW, 4, "Folclore Vampírico", false));
        register(new CodexEntry("ritual_circle_geometry", CodexEntry.Category.RITUAL,
                MagicBranch.RITUALS, Affinity.SPIRIT, 1, "Clavícula de Salomón", true));
        register(new CodexEntry("ritual_dorian_portrait", CodexEntry.Category.RITUAL,
                MagicBranch.SPIRIT, Affinity.SHADOW, 3, "El Retrato de Dorian Gray", false));
        register(new CodexEntry("ritual_fate_thread", CodexEntry.Category.RITUAL,
                MagicBranch.RITUALS, Affinity.SPIRIT, 3, "Mitología Griega (Moiras)", false));
        register(new CodexEntry("ritual_faustian_contract", CodexEntry.Category.RITUAL,
                MagicBranch.BLOOD, Affinity.FLAME, 3, "Fausto (Pacto)", false));
        register(new CodexEntry("ritual_color_of_void", CodexEntry.Category.RITUAL,
                MagicBranch.RITUALS, Affinity.SHADOW, 4, "Horror Cósmico (Lovecraft)", false));

        // --- CURSES & FORBIDDEN ARTS (Maldiciones) ---
        register(new CodexEntry("curse_crucio", CodexEntry.Category.CURSE,
                MagicBranch.CURSES, Affinity.FLAME, 3, "Harry Potter (Crucio)", false));
        register(new CodexEntry("curse_dementor_kiss", CodexEntry.Category.CURSE,
                MagicBranch.CURSES, Affinity.FROST, 4, "Harry Potter (Dementores)", false));
        register(new CodexEntry("curse_silence", CodexEntry.Category.CURSE,
                MagicBranch.CURSES, Affinity.SHADOW, 2, "Cine Clásico de Brujas", false));
        register(new CodexEntry("curse_cursed_spindle", CodexEntry.Category.CURSE,
                MagicBranch.CURSES, Affinity.SPIRIT, 3, "La Bella Durmiente", false));

        // --- RELICS, FAMILIARS & TRAVEL (Naturaleza / Espíritu / Oz) ---
        register(new CodexEntry("relic_floo_network", CodexEntry.Category.RELIC_TRAVEL,
                MagicBranch.SPIRIT, Affinity.FLAME, 1, "Harry Potter (Red Flu)", true));
        register(new CodexEntry("relic_flying_mortar", CodexEntry.Category.RELIC_TRAVEL,
                MagicBranch.NATURE, Affinity.STORM, 2, "Folclore Eslavo (Baba Yaga)", false));
        register(new CodexEntry("relic_quicksilver_mirror", CodexEntry.Category.RELIC_TRAVEL,
                MagicBranch.SPIRIT, Affinity.FROST, 3, "Espejos y Adivinación", false));
        register(new CodexEntry("relic_witch_familiar", CodexEntry.Category.RELIC_TRAVEL,
                MagicBranch.NATURE, Affinity.NATURE, 1, "El Mago de Oz / Aquelarre", true));
        register(new CodexEntry("relic_pied_pipe", CodexEntry.Category.RELIC_TRAVEL,
                MagicBranch.NATURE, Affinity.STORM, 2, "El Flautista de Hamelín", false));
        register(new CodexEntry("relic_gluttony_bait", CodexEntry.Category.RELIC_TRAVEL,
                MagicBranch.RITUALS, Affinity.NATURE, 2, "Hansel y Gretel", false));
        register(new CodexEntry("relic_black_phillip", CodexEntry.Category.RELIC_TRAVEL,
                MagicBranch.NATURE, Affinity.SHADOW, 3, "La Bruja (Black Phillip)", false));
        register(new CodexEntry("relic_tome_unseen", CodexEntry.Category.RELIC_TRAVEL,
                MagicBranch.SPIRIT, Affinity.SHADOW, 4, "Horror Cósmico (Grimorio)", false));
    }

    private CodexRegistry() {
    }

    private static void register(CodexEntry entry) {
        ENTRIES.put(entry.id(), entry);
    }

    public static CodexEntry get(String id) {
        return ENTRIES.get(id);
    }

    public static Collection<CodexEntry> all() {
        return Collections.unmodifiableCollection(ENTRIES.values());
    }

    public static List<CodexEntry> byBranch(MagicBranch branch) {
        return ENTRIES.values().stream()
                .filter(e -> e.branch() == branch)
                .sorted(Comparator.comparingInt(CodexEntry::tier))
                .toList();
    }
}
