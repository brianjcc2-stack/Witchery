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

        // --- 38 BREBajes DEL CALDERO (Frasco de Cristal + Catalizador en Caldero caliente) ---
        register(new CodexEntry("brew_creature_truce", CodexEntry.Category.BREW_EFFECT, MagicBranch.NATURE, Affinity.NATURE, 1, "Caldero: Manzana Dorada", true));
        register(new CodexEntry("brew_water_strider", CodexEntry.Category.BREW_EFFECT, MagicBranch.ALCHEMY, Affinity.FROST, 1, "Caldero: Nenúfar", true));
        register(new CodexEntry("brew_cool_feet", CodexEntry.Category.BREW_EFFECT, MagicBranch.ALCHEMY, Affinity.FLAME, 1, "Caldero: Crema de Magma", true));
        register(new CodexEntry("brew_auto_pickup", CodexEntry.Category.BREW_EFFECT, MagicBranch.ALCHEMY, Affinity.STORM, 1, "Caldero: Tolva", true));
        register(new CodexEntry("brew_step_up", CodexEntry.Category.BREW_EFFECT, MagicBranch.NATURE, Affinity.NATURE, 1, "Caldero: Cuerno de Cabra", true));
        register(new CodexEntry("brew_easy_glide", CodexEntry.Category.BREW_EFFECT, MagicBranch.NATURE, Affinity.STORM, 1, "Caldero: Pluma", true));
        register(new CodexEntry("brew_feather_crops", CodexEntry.Category.BREW_EFFECT, MagicBranch.HERBOLOGY, Affinity.NATURE, 1, "Caldero: Trigo", true));
        register(new CodexEntry("brew_safe_feast", CodexEntry.Category.BREW_EFFECT, MagicBranch.ALCHEMY, Affinity.NATURE, 1, "Caldero: Carne Podrida", true));
        register(new CodexEntry("brew_insight_sip", CodexEntry.Category.BREW_EFFECT, MagicBranch.SPIRIT, Affinity.SPIRIT, 1, "Caldero: Lapislázuli", true));
        register(new CodexEntry("brew_pocket_mend", CodexEntry.Category.BREW_EFFECT, MagicBranch.ALCHEMY, Affinity.SPIRIT, 1, "Caldero: Frasco de XP", true));
        register(new CodexEntry("brew_damage_echo", CodexEntry.Category.BREW_EFFECT, MagicBranch.CURSES, Affinity.NATURE, 1, "Caldero: Cactus", true));
        register(new CodexEntry("brew_shadow_glide", CodexEntry.Category.BREW_EFFECT, MagicBranch.CURSES, Affinity.SHADOW, 1, "Caldero: Saco de Tinta", true));
        register(new CodexEntry("brew_fast_swim", CodexEntry.Category.BREW_EFFECT, MagicBranch.ALCHEMY, Affinity.FROST, 1, "Caldero: Prismarina", true));
        register(new CodexEntry("brew_builder_reach", CodexEntry.Category.BREW_EFFECT, MagicBranch.ALCHEMY, Affinity.SPIRIT, 1, "Caldero: Andamio", true));
        register(new CodexEntry("brew_cursed_wound", CodexEntry.Category.BREW_EFFECT, MagicBranch.CURSES, Affinity.SHADOW, 1, "Caldero: Rosa del Wither", true));
        register(new CodexEntry("brew_delayed_hex", CodexEntry.Category.BREW_EFFECT, MagicBranch.CURSES, Affinity.FLAME, 1, "Caldero: Pólvora", true));
        register(new CodexEntry("brew_mist_escape", CodexEntry.Category.BREW_EFFECT, MagicBranch.SPIRIT, Affinity.SHADOW, 1, "Caldero: Membrana Fantasma", true));
        register(new CodexEntry("brew_bouncy_world", CodexEntry.Category.BREW_EFFECT, MagicBranch.ALCHEMY, Affinity.NATURE, 1, "Caldero: Bola de Slime", true));
        register(new CodexEntry("brew_lead_weight", CodexEntry.Category.BREW_EFFECT, MagicBranch.CURSES, Affinity.SHADOW, 1, "Caldero: Lingote de Hierro", true));
        register(new CodexEntry("brew_shadow_blink", CodexEntry.Category.BREW_EFFECT, MagicBranch.SPIRIT, Affinity.SHADOW, 1, "Caldero: Perla de Ender", true));
        register(new CodexEntry("brew_glow_aura", CodexEntry.Category.BREW_EFFECT, MagicBranch.SPIRIT, Affinity.FLAME, 1, "Caldero: Polvo Luminoso", true));
        register(new CodexEntry("brew_double_jump", CodexEntry.Category.BREW_EFFECT, MagicBranch.NATURE, Affinity.STORM, 1, "Caldero: Pata de Conejo", true));
        register(new CodexEntry("brew_stone_statue", CodexEntry.Category.BREW_EFFECT, MagicBranch.CURSES, Affinity.FROST, 1, "Caldero: Adoquín", true));
        register(new CodexEntry("brew_recall_sip", CodexEntry.Category.BREW_EFFECT, MagicBranch.SPIRIT, Affinity.SPIRIT, 1, "Caldero: Reloj", true));
        register(new CodexEntry("brew_ink_splash", CodexEntry.Category.BREW_EFFECT, MagicBranch.CURSES, Affinity.SHADOW, 1, "Caldero: Tinta Brillante", true));
        register(new CodexEntry("brew_phantom_strike", CodexEntry.Category.BREW_EFFECT, MagicBranch.SORCERY, Affinity.SPIRIT, 1, "Caldero: Amatista", true));
        register(new CodexEntry("brew_sticky_hands", CodexEntry.Category.BREW_EFFECT, MagicBranch.CURSES, Affinity.NATURE, 1, "Caldero: Panal", true));
        register(new CodexEntry("brew_heat_vision", CodexEntry.Category.BREW_EFFECT, MagicBranch.SPIRIT, Affinity.FLAME, 1, "Caldero: Ojo de Araña", true));
        register(new CodexEntry("brew_bell_curse", CodexEntry.Category.BREW_EFFECT, MagicBranch.CURSES, Affinity.STORM, 1, "Caldero: Campana", true));
        register(new CodexEntry("brew_soft_dig", CodexEntry.Category.BREW_EFFECT, MagicBranch.ALCHEMY, Affinity.NATURE, 1, "Caldero: Arena", true));
        register(new CodexEntry("brew_magnetic_arrows", CodexEntry.Category.BREW_EFFECT, MagicBranch.SORCERY, Affinity.STORM, 1, "Caldero: Escudo", true));
        register(new CodexEntry("brew_witchs_jig", CodexEntry.Category.BREW_EFFECT, MagicBranch.CURSES, Affinity.STORM, 1, "Caldero: Bloque de Nota", true));
        register(new CodexEntry("brew_zero_gravity", CodexEntry.Category.BREW_EFFECT, MagicBranch.SPIRIT, Affinity.SPIRIT, 1, "Caldero: Fruta Chorus", true));
        register(new CodexEntry("brew_slippery_hex", CodexEntry.Category.BREW_EFFECT, MagicBranch.ALCHEMY, Affinity.FROST, 1, "Caldero: Hielo", true));
        register(new CodexEntry("brew_chrono_slow", CodexEntry.Category.BREW_EFFECT, MagicBranch.SPIRIT, Affinity.FROST, 1, "Caldero: Arena de Almas", true));
        register(new CodexEntry("brew_geyser_step", CodexEntry.Category.BREW_EFFECT, MagicBranch.ALCHEMY, Affinity.FROST, 1, "Caldero: Alga", true));
        register(new CodexEntry("brew_home_whisper", CodexEntry.Category.BREW_EFFECT, MagicBranch.SPIRIT, Affinity.FLAME, 1, "Caldero: Brújula", true));
        register(new CodexEntry("brew_instant_tame", CodexEntry.Category.BREW_EFFECT, MagicBranch.NATURE, Affinity.NATURE, 1, "Caldero: Hueso", true));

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

        // --- LEGACY 1.7.10 ENHANCEMENTS (Native Witchery Integration) ---
        register(new CodexEntry("relic_arthana_hilts", CodexEntry.Category.RELIC_TRAVEL,
                MagicBranch.RITUALS, Affinity.SPIRIT, 1, "Empuñaduras del Arthana", true));
        register(new CodexEntry("relic_crystal_nexus", CodexEntry.Category.RITUAL,
                MagicBranch.RITUALS, Affinity.NATURE, 2, "Nexo de Cristal de Altar", true));
        register(new CodexEntry("relic_warded_brazier", CodexEntry.Category.RITUAL,
                MagicBranch.RITUALS, Affinity.FLAME, 2, "Brasero Guardián (24m)", true));
        register(new CodexEntry("curse_bringer_fetish", CodexEntry.Category.CURSE,
                MagicBranch.CURSES, Affinity.SHADOW, 2, "Fetiche Portador de Maldiciones", true));
        register(new CodexEntry("relic_witch_styles", CodexEntry.Category.RELIC_TRAVEL,
                MagicBranch.HERBOLOGY, Affinity.NATURE, 1, "Estilos de Indumentaria", true));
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
