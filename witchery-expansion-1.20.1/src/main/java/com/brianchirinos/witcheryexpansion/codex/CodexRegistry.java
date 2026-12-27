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

        // --- 22 BREBAJES REFINADOS DEL CALDERO (priorizando hierbas/humos nativos de witchery:*) ---
        register(new CodexEntry("brew_creature_truce", CodexEntry.Category.BREW_EFFECT, MagicBranch.NATURE, Affinity.NATURE, 1, "Caldero: Acónito / Manzana Dorada", true));
        register(new CodexEntry("brew_water_strider", CodexEntry.Category.BREW_EFFECT, MagicBranch.ALCHEMY, Affinity.FROST, 1, "Caldero: Alcachofa Acuática / Nenúfar", true));
        register(new CodexEntry("brew_cool_feet", CodexEntry.Category.BREW_EFFECT, MagicBranch.ALCHEMY, Affinity.FLAME, 1, "Caldero: Musgo de Brasas / Magma", true));
        register(new CodexEntry("brew_feather_crops", CodexEntry.Category.BREW_EFFECT, MagicBranch.HERBOLOGY, Affinity.NATURE, 1, "Caldero: Musgo Español / Trigo", true));
        register(new CodexEntry("brew_safe_feast", CodexEntry.Category.BREW_EFFECT, MagicBranch.ALCHEMY, Affinity.NATURE, 1, "Caldero: Olor de Pureza / Pan", true));
        register(new CodexEntry("brew_shadow_glide", CodexEntry.Category.BREW_EFFECT, MagicBranch.CURSES, Affinity.SHADOW, 1, "Caldero: Lana de Murciélago / Tinta", true));
        register(new CodexEntry("brew_cursed_wound", CodexEntry.Category.BREW_EFFECT, MagicBranch.CURSES, Affinity.SHADOW, 1, "Caldero: Belladona / Rosa del Wither", true));
        register(new CodexEntry("brew_delayed_hex", CodexEntry.Category.BREW_EFFECT, MagicBranch.CURSES, Affinity.FLAME, 1, "Caldero: Hedor de Desgracia / Pólvora", true));
        register(new CodexEntry("brew_mist_escape", CodexEntry.Category.BREW_EFFECT, MagicBranch.SPIRIT, Affinity.SHADOW, 1, "Caldero: Aliento de la Diosa", true));
        register(new CodexEntry("brew_bouncy_world", CodexEntry.Category.BREW_EFFECT, MagicBranch.ALCHEMY, Affinity.NATURE, 1, "Caldero: Pata de Sapo / Slime", true));
        register(new CodexEntry("brew_shadow_blink", CodexEntry.Category.BREW_EFFECT, MagicBranch.SPIRIT, Affinity.SHADOW, 1, "Caldero: Rocío de Ender / Perla", true));
        register(new CodexEntry("brew_stone_statue", CodexEntry.Category.BREW_EFFECT, MagicBranch.CURSES, Affinity.FROST, 1, "Caldero: Adoquín (Petrificación Frágil)", true));
        register(new CodexEntry("brew_recall_sip", CodexEntry.Category.BREW_EFFECT, MagicBranch.SPIRIT, Affinity.SPIRIT, 1, "Caldero: Piedra de Camino / Reloj", true));
        register(new CodexEntry("brew_phantom_strike", CodexEntry.Category.BREW_EFFECT, MagicBranch.SORCERY, Affinity.SPIRIT, 1, "Caldero: Amatista", true));
        register(new CodexEntry("brew_sticky_hands", CodexEntry.Category.BREW_EFFECT, MagicBranch.CURSES, Affinity.NATURE, 1, "Caldero: Panal", true));
        register(new CodexEntry("brew_bell_curse", CodexEntry.Category.BREW_EFFECT, MagicBranch.CURSES, Affinity.STORM, 1, "Caldero: Raíz de Mandrágora / Campana", true));
        register(new CodexEntry("brew_witchs_jig", CodexEntry.Category.BREW_EFFECT, MagicBranch.CURSES, Affinity.STORM, 1, "Caldero: Bloque de Nota", true));
        register(new CodexEntry("brew_slippery_hex", CodexEntry.Category.BREW_EFFECT, MagicBranch.ALCHEMY, Affinity.FROST, 1, "Caldero: Hielo", true));
        register(new CodexEntry("brew_chrono_slow", CodexEntry.Category.BREW_EFFECT, MagicBranch.SPIRIT, Affinity.FROST, 1, "Caldero: Arena de Almas", true));
        register(new CodexEntry("brew_geyser_step", CodexEntry.Category.BREW_EFFECT, MagicBranch.ALCHEMY, Affinity.FROST, 1, "Caldero: Alga", true));
        register(new CodexEntry("brew_home_whisper", CodexEntry.Category.BREW_EFFECT, MagicBranch.SPIRIT, Affinity.FLAME, 1, "Caldero: Exhalación del Cornudo / Brújula", true));
        register(new CodexEntry("brew_instant_tame", CodexEntry.Category.BREW_EFFECT, MagicBranch.NATURE, Affinity.NATURE, 1, "Caldero: Lengua de Perro / Hueso", true));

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

        // --- NATURE, EXPLORATION & SANCTUARY EXPANSION (MnA-inspired, Witchery-native) ---
        register(new CodexEntry("ritual_verdant_regrowth", CodexEntry.Category.RITUAL,
                MagicBranch.NATURE, Affinity.NATURE, 1, "Musgo + Polvo Hueso + Retoño", true));
        register(new CodexEntry("ritual_aurora_twilight", CodexEntry.Category.RITUAL,
                MagicBranch.RITUALS, Affinity.SPIRIT, 2, "Polvo Luminoso + Reloj + Amatista", true));
        register(new CodexEntry("ritual_dew_spring", CodexEntry.Category.RITUAL,
                MagicBranch.NATURE, Affinity.FROST, 1, "Nenúfar + Cubo Agua + Prismarina", true));
        register(new CodexEntry("ritual_cold_breeze", CodexEntry.Category.RITUAL,
                MagicBranch.NATURE, Affinity.FROST, 1, "Pluma + Nieve/Hielo (o Antorcha)", true));
        register(new CodexEntry("ritual_spring_pollination", CodexEntry.Category.RITUAL,
                MagicBranch.HERBOLOGY, Affinity.NATURE, 1, "Panal + Diente León + Amapola", true));
        register(new CodexEntry("ritual_druid_soil", CodexEntry.Category.RITUAL,
                MagicBranch.HERBOLOGY, Affinity.NATURE, 1, "Tierra + Musgo / Retoño / Seta", true));
        register(new CodexEntry("ritual_earthen_steppes", CodexEntry.Category.RITUAL,
                MagicBranch.NATURE, Affinity.NATURE, 2, "Pico Hierro + Adoquín + Antorcha", true));
        register(new CodexEntry("ritual_root_bridge", CodexEntry.Category.RITUAL,
                MagicBranch.NATURE, Affinity.NATURE, 1, "Tablones + Enredadera + Alfombra Musgo", true));
        register(new CodexEntry("ritual_wayfarer_camp", CodexEntry.Category.RITUAL,
                MagicBranch.RITUALS, Affinity.FLAME, 1, "Fogata + Farol + Tronco Roble", true));
        register(new CodexEntry("ritual_dowsing_compass", CodexEntry.Category.RITUAL,
                MagicBranch.SPIRIT, Affinity.SPIRIT, 2, "Brújula + Catalizador de Bioma", true));
        register(new CodexEntry("ritual_gathered_harvest", CodexEntry.Category.RITUAL,
                MagicBranch.HERBOLOGY, Affinity.NATURE, 1, "Azada Hierro + Heno + Pan", true));
        register(new CodexEntry("ritual_clearing_serenity", CodexEntry.Category.RITUAL,
                MagicBranch.RITUALS, Affinity.SPIRIT, 2, "Vela Blanca + Farol + Pluma", true));
        register(new CodexEntry("ritual_relic_purify", CodexEntry.Category.RITUAL,
                MagicBranch.RITUALS, Affinity.SPIRIT, 3, "Amatista + Lágrima Ghast + Ítem (+Libro)", true));
        register(new CodexEntry("ritual_workshop_mend", CodexEntry.Category.RITUAL,
                MagicBranch.ALCHEMY, Affinity.FLAME, 2, "Pedernal + Ítem Dañado + Material", true));
        register(new CodexEntry("ritual_echo_memory", CodexEntry.Category.RITUAL,
                MagicBranch.SPIRIT, Affinity.SPIRIT, 2, "Frasco + Lapislázuli + Libro", true));
        register(new CodexEntry("relic_dowsing_compass", CodexEntry.Category.RELIC_TRAVEL,
                MagicBranch.SPIRIT, Affinity.SPIRIT, 2, "Rito de la Brújula de Zahorí", true));
        register(new CodexEntry("relic_pocket_talisman", CodexEntry.Category.RELIC_TRAVEL,
                MagicBranch.SORCERY, Affinity.NATURE, 2, "Atril + Cantrip Grado III", true));
        register(new CodexEntry("relic_ley_nodes", CodexEntry.Category.RITUAL,
                MagicBranch.RITUALS, Affinity.NATURE, 2, "Bola de Cristal + Arboleda Sagrada", true));
        register(new CodexEntry("relic_hobgoblin_farming", CodexEntry.Category.RELIC_TRAVEL,
                MagicBranch.HERBOLOGY, Affinity.NATURE, 1, "Hobgoblin + Palo/Boline en Cofre", true));

        // --- 30 UNIQUE NATIVE BrewMixture CUSTOM BREWS (duplicates removed; in witchery:cauldronbook & Leonard's Urn!) ---
        register(new CodexEntry("relic_leonards_urn_bridge", CodexEntry.Category.RELIC_TRAVEL,
                MagicBranch.ALCHEMY, Affinity.SPIRIT, 2, "Urna de Léonard (4 runas)", true));
        register(new CodexEntry("relic_pantheon_devotion", CodexEntry.Category.RITUAL,
                MagicBranch.RITUALS, Affinity.SPIRIT, 1, "Panteón: Léonard, Lilith, Huntsman, Muerte, Tormento", true));
        register(new CodexEntry("brew_duration_modifiers", CodexEntry.Category.DISPERSAL,
                MagicBranch.ALCHEMY, Affinity.FLAME, 1, "Redstone / Lapislázuli / Glowstone (nativo)", true));

        register(new CodexEntry("brew_sky_smite", CodexEntry.Category.BREW_EFFECT, MagicBranch.CURSES, Affinity.STORM, 2, "Caldero nativo: Pararrayos", true));
        register(new CodexEntry("brew_storm_cloud", CodexEntry.Category.BREW_EFFECT, MagicBranch.CURSES, Affinity.STORM, 1, "Caldero nativo: Lingote de Cobre", true));
        register(new CodexEntry("brew_chaotic_blink", CodexEntry.Category.BREW_EFFECT, MagicBranch.SPIRIT, Affinity.SPIRIT, 2, "Caldero nativo: Fruta Chorus Cocida", true));
        register(new CodexEntry("brew_feather_tornado", CodexEntry.Category.BREW_EFFECT, MagicBranch.ALCHEMY, Affinity.STORM, 1, "Caldero nativo: Tinte Blanco", true));
        register(new CodexEntry("brew_pumpkin_jinx", CodexEntry.Category.BREW_EFFECT, MagicBranch.CURSES, Affinity.SHADOW, 1, "Caldero nativo: Calabaza Tallada", true));
        register(new CodexEntry("brew_fowl_frenzy", CodexEntry.Category.BREW_EFFECT, MagicBranch.CURSES, Affinity.NATURE, 1, "Caldero nativo: Huevo", true));
        register(new CodexEntry("brew_swarm_beacon", CodexEntry.Category.BREW_EFFECT, MagicBranch.CURSES, Affinity.NATURE, 1, "Caldero nativo: Frasco de Miel", true));
        register(new CodexEntry("brew_spin_jinx", CodexEntry.Category.BREW_EFFECT, MagicBranch.CURSES, Affinity.SPIRIT, 1, "Caldero nativo: Bote de Roble", true));
        register(new CodexEntry("brew_pyro_prank", CodexEntry.Category.BREW_EFFECT, MagicBranch.ALCHEMY, Affinity.FLAME, 1, "Caldero nativo: Estrella Artificial", true));

        register(new CodexEntry("brew_toad_croak", CodexEntry.Category.BREW_EFFECT, MagicBranch.CURSES, Affinity.NATURE, 1, "Caldero nativo: Escama Tortuga", true));
        register(new CodexEntry("brew_mud_trail", CodexEntry.Category.BREW_EFFECT, MagicBranch.CURSES, Affinity.NATURE, 1, "Caldero nativo: Lodo", true));
        register(new CodexEntry("brew_pogo_curse", CodexEntry.Category.BREW_EFFECT, MagicBranch.CURSES, Affinity.NATURE, 1, "Caldero nativo: Bloque de Slime", true));
        register(new CodexEntry("brew_sneeze_knockback", CodexEntry.Category.BREW_EFFECT, MagicBranch.CURSES, Affinity.STORM, 1, "Caldero nativo: Pata de Conejo", true));
        register(new CodexEntry("brew_clumsy_drops", CodexEntry.Category.BREW_EFFECT, MagicBranch.CURSES, Affinity.SHADOW, 1, "Caldero nativo: Cuenco", true));
        register(new CodexEntry("brew_phantom_hiss", CodexEntry.Category.BREW_EFFECT, MagicBranch.CURSES, Affinity.SHADOW, 1, "Caldero nativo: Membrana Phantom", true));
        register(new CodexEntry("brew_squeaky_hex", CodexEntry.Category.BREW_EFFECT, MagicBranch.CURSES, Affinity.NATURE, 1, "Caldero nativo: Campana", true));
        register(new CodexEntry("brew_reverse_knockback", CodexEntry.Category.BREW_EFFECT, MagicBranch.CURSES, Affinity.FLAME, 1, "Caldero nativo: Pistón", true));
        register(new CodexEntry("brew_hiccup_hop", CodexEntry.Category.BREW_EFFECT, MagicBranch.CURSES, Affinity.NATURE, 1, "Caldero nativo: Bayas Dulces", true));
        register(new CodexEntry("brew_confetti_step", CodexEntry.Category.BREW_EFFECT, MagicBranch.ALCHEMY, Affinity.SPIRIT, 1, "Caldero nativo: Amatista", true));

        register(new CodexEntry("brew_glow_splat", CodexEntry.Category.BREW_EFFECT, MagicBranch.ALCHEMY, Affinity.FLAME, 1, "Caldero nativo: Bayas Luminosas", true));
        register(new CodexEntry("brew_flash_cook", CodexEntry.Category.BREW_EFFECT, MagicBranch.ALCHEMY, Affinity.FLAME, 1, "Caldero nativo: Carga Ígnea", true));
        register(new CodexEntry("brew_mending_splash", CodexEntry.Category.BREW_EFFECT, MagicBranch.ALCHEMY, Affinity.SPIRIT, 2, "Caldero nativo: Frasco de XP", true));
        register(new CodexEntry("brew_ice_path", CodexEntry.Category.BREW_EFFECT, MagicBranch.ALCHEMY, Affinity.FROST, 1, "Caldero nativo: Hielo Azul", true));
        register(new CodexEntry("brew_vacuum_pop", CodexEntry.Category.BREW_EFFECT, MagicBranch.SPIRIT, Affinity.SPIRIT, 1, "Caldero nativo: Tolva", true));
        register(new CodexEntry("brew_bubble_buffer", CodexEntry.Category.BREW_EFFECT, MagicBranch.NATURE, Affinity.FROST, 1, "Caldero nativo: Fragmento Prismarina", true));
        register(new CodexEntry("brew_copper_age", CodexEntry.Category.BREW_EFFECT, MagicBranch.ALCHEMY, Affinity.STORM, 1, "Caldero nativo: Cobre Oxidado", true));
        register(new CodexEntry("brew_sculk_hush", CodexEntry.Category.BREW_EFFECT, MagicBranch.SPIRIT, Affinity.SHADOW, 2, "Caldero nativo: Fragmento Eco", true));
        register(new CodexEntry("brew_ore_chime", CodexEntry.Category.BREW_EFFECT, MagicBranch.RITUALS, Affinity.SPIRIT, 1, "Caldero nativo: Catalejo", true));
        register(new CodexEntry("brew_bee_calm", CodexEntry.Category.BREW_EFFECT, MagicBranch.HERBOLOGY, Affinity.NATURE, 1, "Caldero nativo: Panal", true));
        register(new CodexEntry("brew_weather_bubble", CodexEntry.Category.BREW_EFFECT, MagicBranch.NATURE, Affinity.FROST, 1, "Caldero nativo: Caparazón Tortuga", true));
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
