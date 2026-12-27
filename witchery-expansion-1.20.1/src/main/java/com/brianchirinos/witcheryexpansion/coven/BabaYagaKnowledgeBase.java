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
 *  - All 81 Symbology spells (SymbologyRegistry)
 *  - All Codex entries & 38 Cauldron brews (CodexRegistry)
 *  - All Rituals (RiteRegistry)
 *  - Core Witchery base mechanics (Witches' Oven, Distillery, Altar, Chalks, Poppets, Spirit World, Bosses)
 */
public final class BabaYagaKnowledgeBase {
    private record Entry(Set<String> tokens, String keywordsNorm, String fact, int priority) {
    }

    private static final List<Entry> ENTRIES = new ArrayList<>();
    private static volatile boolean initialized = false;

    private static final Set<String> STOP_WORDS = Set.of(
            "el", "la", "los", "las", "un", "una", "unos", "unas", "de", "del", "al", "en", "y", "o",
            "que", "como", "para", "por", "con", "sin", "es", "son", "se", "me", "mi", "tu", "su",
            "cual", "donde", "dame", "dime", "sobre", "hay", "mas", "muy", "este", "esta", "eso",
            "todo", "toda", "puede", "puedo", "hacer", "hace", "sirve", "funciona", "baba", "yaga",
            "mis", "tus", "sus", "ese", "esa", "algo", "aqui", "cuales"
    );

    private static final Map<String, List<String>> SYNONYMS = Map.ofEntries(
            Map.entry("varita", List.of("mystic", "branch", "rama", "mistica")),
            Map.entry("baston", List.of("mystic", "branch", "rama", "mistica")),
            Map.entry("wand", List.of("mystic", "branch", "rama", "mistica")),
            Map.entry("marmita", List.of("caldero", "kettle")),
            Map.entry("pocion", List.of("brebaje", "brew")),
            Map.entry("pociones", List.of("brebaje", "brew")),
            Map.entry("vudu", List.of("poppet", "taglock", "muneco")),
            Map.entry("muneco", List.of("poppet", "vudu")),
            Map.entry("horno", List.of("witches", "oven", "humos")),
            Map.entry("sueno", List.of("spirit", "world", "sleeping")),
            Map.entry("daga", List.of("arthana")),
            Map.entry("cuchillo", List.of("boline")),
            Map.entry("empezar", List.of("primeros", "pasos", "guia")),
            Map.entry("iniciar", List.of("primeros", "pasos", "guia")),
            Map.entry("crear", List.of("receta", "craftear", "hacer")),
            Map.entry("fabricar", List.of("receta", "craftear", "hacer")),
            Map.entry("crafteo", List.of("receta", "craftear"))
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
                        int prio = "BASE_GUIDE".equals(parts[0]) ? 2 : 1;
                        addWithPriority(parts[0] + " " + parts[1] + " " + parts[2] + " " + parts[3], parts[3], prio);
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
                "El hechizo más poderoso y letal de Simbología es Avada Kedavra (Artes Prohibidas, trazo ↓ → → ↑ ↑ ← ← ← ← ↓ ↓ →, coste 65⚡, nodo curse_dementor): rayo esmeralda que mata a objetivos <=80 HP y puede desatar Priori Incantatem. En área destacan Bombarda Maxima (↓ ↑ ← → ↑ ↓) y Fiendfyre (↑ → ↑ →).");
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
        add("pocion brebaje mas poderosa fuerte mejor combate utilidad",
                "No existe una única poción más poderosa en Witchery: depende del uso. En combate destacan Reflejar Daño, Reflejar Proyectiles, Absorber Magia y Armas Envenenadas; en control Inhibición Ender y Polimorfismo; en utilidad Caminar sobre el Agua, Tregua de Criaturas y Sueño.");
        add("senda path auror tenebroso vampiro licantropo animago espiritual",
                "Las 6 Sendas Mayores (Niv. 1-10) van en 3 ejes exclusivos: Auror vs Brujo Tenebroso | Vampiro vs Licántropo | Animago vs Caminante Espiritual. Solo puedes tener una activa a la vez, pero puedes mezclar libremente las 8 Vocaciones en el Grimorio (G).");
        add("familiar inmortal gato sapo buho cuervo cabra pet",
                "El Familiar Inmortal se vincula con el Talismán de Familiar Inmortal (familiar_charm) haciendo Clic der. sobre Gato, Sapo/Rana, Loro/Cuervo, Allay o Cabra. Sube de Nivel 1 a 10 contigo y da sinergias y Bolsillo Espiritual (/pet).");
        add("mercader buhonero boticaria hobgoblin contrabandista comercio obolos",
                "Mercaderes ocultos: Clic der. en Vela Ritual encendida con Libro invoca a la Boticaria; con Lingote de Oro invoca al Hobgoblin (cambia oro/esmeraldas por Óbolos). De noche, Vela de Calavera con Óbolo/Esmeralda invoca al Buhonero (Shift: Contrabandista).");
        add("floo red flu chimenea polvos polvo",
                "La Red Flu permite viajar entre chimeneas cerradas con cartel usando Polvos Flu (floo_powder) dentro de la chimenea.");
        add("bruja suprema maestria aura especialista",
                "En Witchery Expansion no hay trono único de Bruja Suprema: cada bruja gana su propio rango de Gran Maestro Especialista al alcanzar 1000 puntos de Maestría (pestaña Aquelarre), desbloqueando su Aura personal. Baba Yaga es la Bruja Suprema eterna y mentora.");
    }

    private static void add(String keywords, String fact) {
        addWithPriority(keywords, fact, 0);
    }

    private static void addWithPriority(String keywords, String fact, int priority) {
        String norm = normalize(keywords);
        Set<String> tokens = tokenize(norm);
        ENTRIES.add(new Entry(tokens, norm, fact, priority));
    }

    public static String retrieveContext(String rawQuestion, int maxFacts) {
        return retrieveContext(rawQuestion, maxFacts, 850);
    }

    public static String retrieveContext(String rawQuestion, int maxFacts, int maxChars) {
        ensureInitialized();
        if (rawQuestion == null || rawQuestion.isBlank()) return "";

        String normQ = normalize(rawQuestion);
        Set<String> rawTokens = tokenize(normQ);
        if (rawTokens.isEmpty()) return "";

        Set<String> queryTokens = new LinkedHashSet<>(rawTokens);
        for (String t : rawTokens) {
            List<String> syns = SYNONYMS.get(t);
            if (syns != null) {
                queryTokens.addAll(syns);
            }
        }

        List<Map.Entry<Integer, String>> scored = new ArrayList<>();
        for (Entry e : ENTRIES) {
            int score = 0;
            int exactMatches = 0;
            for (String tok : queryTokens) {
                boolean isOriginal = rawTokens.contains(tok);
                int weight = (tok.length() >= 6 ? 5 : 3) * (isOriginal ? 2 : 1);
                if (e.tokens.contains(tok)) {
                    score += weight;
                    if (isOriginal) exactMatches++;
                } else if (tok.length() >= 5 && e.keywordsNorm.contains(tok)) {
                    score += Math.max(1, weight / 2);
                }
            }
            if (score > 0) {
                if (exactMatches >= 2) score += 6;
                if (e.priority == 2) {
                    score += 12; // Base Witchery step-by-step guides take top priority
                } else if (e.priority == 1) {
                    score += 4;  // Other base Witchery facts above addon stubs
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
            String fact = item.getValue();
            if (!used.add(fact)) continue;
            if (added > 0 && sb.length() + 3 + fact.length() > maxChars) break;
            if (added > 0) sb.append(" | ");
            sb.append(fact);
            added++;
        }
        return sb.toString();
    }

    private static Set<String> tokenize(String norm) {
        Set<String> out = new LinkedHashSet<>();
        for (String tok : norm.split("[^a-z0-9]+")) {
            if (tok.length() >= 3 && !STOP_WORDS.contains(tok)) {
                out.add(tok);
            }
        }
        return out;
    }

    private static String normalize(String s) {
        String n = Normalizer.normalize(s, Normalizer.Form.NFD);
        return n.replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT);
    }
}
