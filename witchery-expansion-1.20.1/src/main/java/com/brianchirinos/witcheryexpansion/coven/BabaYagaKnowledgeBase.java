package com.brianchirinos.witcheryexpansion.coven;

import com.brianchirinos.witcheryexpansion.codex.CodexEntry;
import com.brianchirinos.witcheryexpansion.codex.CodexRegistry;
import com.brianchirinos.witcheryexpansion.ritual.ExpansionRite;
import com.brianchirinos.witcheryexpansion.ritual.RiteRegistry;
import com.brianchirinos.witcheryexpansion.symbology.SymbologyRegistry;
import com.brianchirinos.witcheryexpansion.symbology.SymbologySpell;
import net.minecraft.world.item.ItemStack;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.Normalizer;
import java.util.*;
import java.util.stream.Collectors;

/**
 * In-memory encyclopedia / RAG grounding engine for Baba Yaga.
 * Dynamically indexes:
 *  - All 38 real addon crafting recipes (data/witchery_expansion/baba_recipes_index.txt)
 *  - All 69 Symbology spells (SymbologyRegistry)
 *  - All Codex entries & 38 Cauldron brews (CodexRegistry)
 *  - All Rituals (RiteRegistry)
 *  - Core Witchery base mechanics (Witches' Oven, Distillery, Altar, Chalks, Poppets, Spirit World, Bosses)
 */
public final class BabaYagaKnowledgeBase {
    private record Entry(String keywords, String fact, boolean isWitcheryBase) {
    }

    private static final List<Entry> ENTRIES = new ArrayList<>();
    private static volatile boolean initialized = false;

    private static final Set<String> STOP_WORDS = Set.of(
            "el", "la", "los", "las", "un", "una", "unos", "unas", "de", "del", "al", "en", "y", "o",
            "que", "como", "para", "por", "con", "sin", "es", "son", "se", "me", "mi", "tu", "su",
            "cual", "donde", "dame", "dime", "sobre", "hay", "mas", "muy", "este", "esta", "eso",
            "todo", "toda", "puede", "puedo", "hacer", "hace", "sirve", "funciona", "baba", "yaga"
    );

    private BabaYagaKnowledgeBase() {
    }

    public static synchronized void ensureInitialized() {
        if (initialized) return;
        initialized = true;

        loadCoreWitcheryEncyclopedia();
        loadWitcheryBaseIndex();
        loadRecipeIndex();
        loadSymbologyEntries();
        loadRitualEntries();
        loadCodexEntries();
    }

    private static void loadWitcheryBaseIndex() {
        try (InputStream in = BabaYagaKnowledgeBase.class.getResourceAsStream(
                "/data/witchery_expansion/baba_witchery_base_index.txt")) {
            if (in == null) return;
            try (BufferedReader br = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) {
                    String[] parts = line.split("\\|", 4);
                    if (parts.length == 4) {
                        addBase(parts[0] + " " + parts[1] + " " + parts[2] + " " + parts[3], parts[3]);
                    }
                }
            }
        } catch (Exception ignored) {
        }
    }

    private static void loadRecipeIndex() {
        try (InputStream in = BabaYagaKnowledgeBase.class.getResourceAsStream(
                "/data/witchery_expansion/baba_recipes_index.txt")) {
            if (in == null) return;
            try (BufferedReader br = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) {
                    String[] parts = line.split("\\|", 4);
                    if (parts.length == 4) {
                        add(parts[1] + " " + parts[2] + " receta crafteo hacer " + parts[3], parts[3]);
                    }
                }
            }
        } catch (Exception ignored) {
        }
    }

    private static void loadSymbologyEntries() {
        for (SymbologySpell sp : SymbologyRegistry.all()) {
            String fact = "Hechizo de Simbología '" + sp.displayName() + "' (Escuela: " + sp.school().label
                    + ", trazo: " + sp.prettyStrokes() + ", coste: " + Math.round(sp.energyCost()) + " energía"
                    + (sp.requiredSkillId().isEmpty() ? "" : ", requiere nodo: " + sp.requiredSkillId())
                    + "): " + sp.summary();
            add("hechizo conjuro magia simbologia trazo " + sp.id() + " " + sp.displayName() + " " + sp.school().label + " " + sp.summary(), fact);
        }
        add("hechizo mas poderoso fuerte letal daño mejor avada kedavra",
                "El hechizo más poderoso y letal de Simbología es Avada Kedavra (Artes Prohibidas, trazo ↓ → ↓ ← ↓, coste 65⚡, nodo curse_dementor): rayo esmeralda que mata a objetivos <=80 HP y puede desatar Priori Incantatem. En área destacan Bombarda Maxima (→ ↓ → ↑) y Fiendfyre (↑ → ↑ →).");
    }

    private static void loadRitualEntries() {
        try {
            RiteRegistry.ensureInitialized();
            for (ExpansionRite rite : RiteRegistry.all()) {
                String items = rite.sacrificeItems().stream()
                        .map(i -> new ItemStack(i).getHoverName().getString())
                        .collect(Collectors.joining(" + "));
                String fact = "Ritual '" + rite.displayName() + "' ("
                        + (rite.requiresNight() ? "solo de noche" : "día o noche")
                        + ", patrón: " + rite.pattern().getId()
                        + ", ingredientes: " + items
                        + ", XP: " + Math.round(rite.xpReward()) + ").";
                add("ritual rito circulo " + rite.id() + " " + rite.displayName() + " " + items, fact);
            }
        } catch (Throwable ignored) {
        }
    }

    private static void loadCodexEntries() {
        for (CodexEntry entry : CodexRegistry.all()) {
            String fact = "Códice [" + entry.category().name() + "] '" + entry.id()
                    + "' (rama: " + entry.branch().name() + ", origen/receta: " + entry.loreOrigin() + ").";
            add("codice brebaje pocion caldero " + entry.id() + " " + entry.loreOrigin(), fact);
        }
    }

    private static void loadCoreWitcheryEncyclopedia() {
        add("horno brujas witches oven humos fume clay jar tarro arcilla",
                "El Horno de Brujas (Witches' Oven) funde comida, troncos y brotes generando Humos mágicos si colocas Tarros de Arcilla (Clay Jars) vacíos dentro: p. ej. Aliento de la Diosa (Abedul), Hedor de la Desgracia (Roble), Soplo de Magia (Pino/Spruce) u Olor de Pureza (Hierba/Flores). Sirve para empezar en destilación y brebajes.");
        add("destileria distillery destilacion tarro",
                "La Destilería (Distillery) de Witchery procesa humos y reactivos (como Ceniza de Madera, Olor de Pureza, Lágrima de Ghast o Piedra Luminosa) para crear ingredientes avanzados como Piedra de Poder, Polvo de Diamante o Escencia del Otro Lado.");
        add("altar energia poder naturaleza plantas flores arboles",
                "El Altar de Witchery absorbe energía de plantas, flores, cultivos, árboles y hierbas cercanas. Se potencia colocando encima: Candelabro/Vela, Cáliz, Cráneo/Calavera, Huevo de Dragón o Pentáculo.");
        add("caldero brebaje brew pocion custom receta frasco",
                "En el Caldero caliente (con agua sobre fuego, fogata o Vela Ritual), los brebajes custom se preparan sosteniendo un Frasco de Cristal en la mano principal y el catalizador simbólico en la secundaria (ej. Nenúfar=Caminar sobre el Agua, Manzana Dorada=Tregua de Criaturas, Crema de Magma=Aliento de Lava, Pluma=Alas de Papel, Escudo=Imán de Flechas).");
        add("pocion brebaje mas poderosa fuerte mejor combate utilidad",
                "No existe una única poción más poderosa en Witchery: depende del uso. En combate destacan Reflejar Daño, Reflejar Proyectiles, Absorber Magia y Armas Envenenadas; en control Inhibición Ender y Polimorfismo; en utilidad Caminar sobre el Agua, Tregua de Criaturas y Sueño.");
        add("infusion alma luz mundo otro lado infernal mano bruja",
                "Las Infusiones del Alma son la base de Witchery Expansion: usa la Mano de Bruja nativa (witchery:witch_hand, obtenida de brujas o con /give) y haz Shift+Clic der. en una Vela Ritual encendida, tiza o candelabro para sintonizar Luz (escudos/puentes), Alma del Mundo (cuevas 3x3/druida), Otro Lado (teletransporte) o Infernal (fuego/dominio).");
        add("rama mistica mystic branch varita trazos simbologia",
                "La Rama Mística nativa (witchery:mystic_branch) usa la receta del mod base Witchery. Mantén Clic der., traza flechas (↑ ↓ ← →) y suelta para lanzar cualquiera de los 69 hechizos; usa Shift+Clic der. en un atril, vela o tiza con reactivo en la secundaria para consagrar madera y núcleo.");
        add("tizas chalk circulo blanco dorado rojo morado ritual infinita",
                "Las Tizas de Witchery dibujan círculos rituales y son infinitas (sin desgaste al trazar): Tiza Ritual (blanca, básica), Tiza Dorada (núcleo central), Tiza Infernal (roja, Nether/demonios) y Tiza de Otro Lado (morada, teletransporte/dimensiones).");
        add("poppet muñeco vudu taglock proteccion muerte",
                "Los Muñecos Vudú (Poppets) se atan a un Taglock Kit para protegerte (contra muerte, fuego, caída, hambre) o maldecir enemigos. En Witchery Expansion, usa Shift+Clic der. en el Muñeco Vudú para vincular el Taglock secundario o cambiar modo.");
        add("spirit world mundo espiritual sueño pesadilla brew sleeping",
                "El Mundo Espiritual (Spirit World) se visita durmiendo bajo el Brebaje de Sueño (Brew of Sleeping). Allí puedes recoger Disturbed Cotton, Wispy Cotton y completar pruebas oníricas; cuidado con la Pesadilla (Nightmare).");
        add("senda path auror tenebroso vampiro licantropo animago espiritual",
                "Las 6 Sendas Mayores (Niv. 1-10) van en 3 ejes exclusivos: Auror vs Brujo Tenebroso | Vampiro vs Licántropo | Animago vs Caminante Espiritual. Solo puedes tener una activa a la vez, pero puedes mezclar libremente las 8 Vocaciones en el Grimorio (G).");
        add("familiar inmortal gato sapo buho cuervo cabra pet",
                "El Familiar Inmortal se vincula con el Talismán de Familiar Inmortal (familiar_charm) haciendo Clic der. sobre Gato, Sapo/Rana, Loro/Cuervo, Allay o Cabra. Sube de Nivel 1 a 10 contigo y da sinergias y Bolsillo Espiritual (/pet).");
        add("jefes boss lilith huntsman muerte death binky leonard torment mog gulg",
                "Jefes clásicos de Witchery: Horned Huntsman (Cacería Salvaje, da cráneo/lanza), Lilith (madre de vampiros, ritual en Nether), La Muerte y su caballo Binky (armadura/guadaña), Lord of Torment (dimensión Torment), Maître Léonard (urna/infusiones) y los hermanos hobgoblin Mog y Gulg.");
        add("escoba broom volar aliso serbal espino",
                "La Escoba Encantada nativa (witchery:broom_enchanted) ahora incluye las mejoras del addon: Clic der. para impulso aéreo/vuelo, Shift+Clic der. para alternar madera entre Serbal, Aliso y Espino, y bloqueo por dueño.");
        add("mercader buhonero boticaria hobgoblin contrabandista comercio obolos",
                "Mercaderes ocultos: Clic der. en Vela Ritual encendida con Libro invoca a la Boticaria; con Lingote de Oro invoca al Hobgoblin (cambia oro/esmeraldas por Óbolos). De noche, Vela de Calavera con Óbolo/Esmeralda invoca al Buhonero (Shift: Contrabandista).");
        add("floo red flu chimenea polvos polvo",
                "La Red Flu permite viajar entre chimeneas cerradas con cartel usando Polvos Flu (floo_powder) dentro de la chimenea.");
        add("bruja suprema maestria aura especialista",
                "En Witchery Expansion no hay trono único de Bruja Suprema: cada bruja gana su propio rango de Gran Maestro Especialista al alcanzar 1000 puntos de Maestría (pestaña Aquelarre), desbloqueando su Aura personal. Baba Yaga es la Bruja Suprema eterna y mentora.");
        add("empezar iniciar comienzo guia primeros pasos",
                "Primeros pasos: 1) Consigue una Mano de Bruja nativa (witchery:witch_hand) y sintoniza una Infusión con Shift+Clic der. en una Vela Ritual encendida. 2) Abre el Grimorio (G) y elige Especialidad en 'Vocaciones'. 3) Consigue Boline, Rama Mística (witchery:mystic_branch) y Velas Rituales. 4) Prepara brebajes en Caldero caliente y vincula un Familiar.");
    }

    private static void add(String keywords, String fact) {
        ENTRIES.add(new Entry(normalize(keywords), fact, false));
    }

    private static void addBase(String keywords, String fact) {
        ENTRIES.add(new Entry(normalize(keywords), fact, true));
    }

    public static String retrieveContext(String rawQuestion, int maxFacts) {
        ensureInitialized();
        if (rawQuestion == null || rawQuestion.isBlank()) return "";

        String normQ = normalize(rawQuestion);
        List<String> tokens = Arrays.stream(normQ.split("[^a-z0-9]+"))
                .filter(t -> t.length() >= 3 && !STOP_WORDS.contains(t))
                .distinct()
                .toList();

        if (tokens.isEmpty()) return "";

        List<Map.Entry<Integer, String>> scored = new ArrayList<>();
        for (Entry e : ENTRIES) {
            int score = 0;
            for (String tok : tokens) {
                if (e.keywords.contains(tok)) {
                    score += (tok.length() >= 6 ? 4 : 2);
                }
            }
            if (score > 0) {
                if (e.isWitcheryBase) {
                    score += 6; // Prioritize base Witchery knowledge above addon extensions
                }
                scored.add(Map.entry(score, e.fact));
            }
        }
        scored.sort((a, b) -> Integer.compare(b.getKey(), a.getKey()));

        StringBuilder sb = new StringBuilder();
        int added = 0;
        Set<String> used = new HashSet<>();
        for (var item : scored) {
            if (added >= maxFacts) break;
            if (used.add(item.getValue())) {
                if (added > 0) sb.append(" | ");
                sb.append(item.getValue());
                added++;
            }
        }
        return sb.toString();
    }

    private static String normalize(String s) {
        String n = Normalizer.normalize(s, Normalizer.Form.NFD);
        return n.replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }
}
