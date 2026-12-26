package com.brianchirinos.witcheryexpansion.client;

import com.brianchirinos.witcheryexpansion.block.ModBlocks;
import com.brianchirinos.witcheryexpansion.item.ModItems;
import com.brianchirinos.witcheryexpansion.ritual.ExpansionRite;
import com.brianchirinos.witcheryexpansion.ritual.RiteRegistry;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Complete In-Game Encyclopedia & Illustrated Recipe Guide rendered inside the Master Grimoire ('G').
 * Documents every system, merchant ritual, guided mutation, cauldron rule, circle pattern, rite sacrifice,
 * wand wood/core, symbology combo, soul infusion control, garment stitch, mirror expansion, and faction path.
 */
public final class GrimoireWikiRegistry {

    public enum Chapter {
        ECONOMY("Comercio", 0xFFD166),
        HERB_ALCHEMY("Alquimia", 0x80ED99),
        RITUALS("Rituales", 0xC77DFF),
        WAND_COMBOS("Varita", 0x64DFDF),
        INFUSIONS_LOOM("Infusión", 0x56CFE1),
        MIRROR_VOODOO("Espejo/Vudú", 0xFFADAD),
        PATHS_COVEN("Sendas", 0xF4A261);

        public final String tabLabel;
        public final int color;

        Chapter(String tabLabel, int color) {
            this.tabLabel = tabLabel;
            publicColorCheck();
            this.color = color;
        }

        private void publicColorCheck() {
        }
    }

    public record WikiArticle(
            Chapter chapter,
            ItemStack icon,
            String title,
            String recipeOrTrigger,
            String details
    ) {
        public boolean matchesSearch(String query) {
            if (query == null || query.isBlank()) return true;
            String q = query.toLowerCase(Locale.ROOT);
            return title.toLowerCase(Locale.ROOT).contains(q)
                    || recipeOrTrigger.toLowerCase(Locale.ROOT).contains(q)
                    || details.toLowerCase(Locale.ROOT).contains(q);
        }
    }

    private static List<WikiArticle> CACHED = null;

    private GrimoireWikiRegistry() {
    }

    public static List<WikiArticle> getArticles(Chapter chapter, String search) {
        ensureBuilt();
        return CACHED.stream()
                .filter(a -> (search != null && !search.isBlank()) || a.chapter() == chapter)
                .filter(a -> a.matchesSearch(search))
                .toList();
    }

    private static synchronized void ensureBuilt() {
        if (CACHED != null) return;
        List<WikiArticle> list = new ArrayList<>();

        // =========================================================================
        // CHAPTER 1: ECONOMY, MERCHANTS & OWL POST
        // =========================================================================
        list.add(art(Chapter.ECONOMY, ModItems.SILVER_WITCH_COIN.get(),
                "Monedas de Bruja (Óbolos) vs. Esmeraldas",
                "1 Plata = 8 Cobre Lunar | 1 Corona = 8 Plata (Shift+Clic der. para cambiar)",
                "Las Esmeraldas compran suministros mundanos de día; los Óbolos se ganan en Misiones del Aquelarre, Raids y exportaciones por Lechuza. Clic der. con Óbolo de Plata aplaca espectros (Tributo de Caronte)."));

        list.add(art(Chapter.ECONOMY, ModBlocks.SKULL_CANDLE.get().asItem(),
                "Invocar al Buhonero Nocturno y Contrabandista",
                "De noche: Clic der. en Vela de Calavera encendida con 1 Óbolo o Esmeralda",
                "Normal: Buhonero del Callejón (vende Musgos, partes de Macbeth, Rosas y Tarot). Con Shift+Clic der.: Contrabandista de Sombras (suministros del Nether por Imp, Taglocks y reliquias oscuras)."));

        list.add(art(Chapter.ECONOMY, ModBlocks.RITUAL_CANDLE.get().asItem(),
                "Invocar a la Boticaria del Aquelarre",
                "Clic der. en Vela Ritual encendida sosteniendo 1 Libro",
                "Compra tus Rosas Místicas, Frascos de Brebaje y Velas a cambio de Esmeraldas (gana esmeraldas fácilmente como bruja) y vende frascos, arcilla, libros, Boline y Grimorios."));

        list.add(art(Chapter.ECONOMY, ModItems.KOBOLDITE_INGOT.get(),
                "Cambista y Capataz Hobgoblin (Koboldita)",
                "Clic der. en Vela Ritual encendida con 1 Lingote de Oro",
                "Cambia Esmeraldas/Oro por Óbolos de Plata (cupo diario de 6) y vende Koboldita. Dale Estofado de Champiñones cerca de un Tarro del Boticario y depositará Polvo de Koboldita cada minuto."));

        list.add(art(Chapter.ECONOMY, ModBlocks.OWLERY_PERCH.get().asItem(),
                "Correo de Lechuzas (Posadero + Pergamino)",
                "Shift+Clic der. con Pergamino elige lote -> Clic der. en Posadero envía",
                "Pide a domicilio Flora de Biomas, Ingredientes de Caldero, Vidrio/Polvos Flu o Valija del Nether; o exporta 8 flores excedentes para recibir 10 Óbolos tras 20s de vuelo."));

        // =========================================================================
        // CHAPTER 2: HERBOLOGY, GUIDED MUTATION & BALANCED CAULDRON
        // =========================================================================
        list.add(art(Chapter.HERB_ALCHEMY, ModItems.BOLINE.get(),
                "Boline de Cosecha Astral",
                "Receta: 1 Lingote de Hierro + 1 Hueso en diagonal",
                "Cosechar flores/rosas de noche (o Rosa Solar de día) duplica la cosecha (+1 brote consagrado). También corta telarañas y enredaderas intactas y activa la Mesa de Herbolaria."));

        list.add(art(Chapter.HERB_ALCHEMY, ModBlocks.HERBALIST_DESK.get().asItem(),
                "Mutación Guiada I: Rosas Lunar, Solar y Musgos",
                "Planta/Brote en Mesa de Herbolaria + Catalizador (en Mesa o Tarro a 3 bloques) + Boline",
                "• + Bola de Nieve / Hielo -> Rosa Lunar | • + Polvo de Blaze / Magma -> Rosa Solar (con Enredadera -> 2 Musgo Ascua) | • + Nenúfar / Alga -> 2 Musgo Español."));

        list.add(art(Chapter.HERB_ALCHEMY, ModBlocks.HECATES_TEARS.get().asItem(),
                "Mutación Guiada II: Cripta, Banshee y Hécate",
                "Planta/Brote en Mesa de Herbolaria + Catalizador + corte con Boline",
                "• + Hueso / Carne Podrida -> Rosa de Cripta | • + Amatista / Membrana -> Rosa Banshee | • + Lágrima de Ghast / Cristales de Prismarina -> Lágrimas de Hécate."));

        list.add(art(Chapter.HERB_ALCHEMY, Items.CAULDRON,
                "Transmutación Simpática Nivelada (Caldero 3:1)",
                "Caldero con agua sobre fuego/vela + Mano principal (x3 o x4) + Mano secundaria (x1)",
                "Sin minerales ni diamantes. 3 Lianas + Blaze -> Musgo Ascua | 3 Lianas + Alga/Nenúfar -> Musgo Español | 4 Carne Podrida + Ojo Fermentado -> Anca/Pata | 3 Cuero + Amatista -> Lana de Murciélago. Se satura tras 3 usos (limpiar con Carbón Vegetal o Calcita)."));

        list.add(art(Chapter.HERB_ALCHEMY, Items.HONEY_BOTTLE,
                "Tisanas de Tetera y Sahumerios de Santuario",
                "Tisana: Frasco de Miel + Flor secundaria en Caldero caliente | Sahumerio: Rosa en Hoguera",
                "Tisana: 20 min de Regeneración, Absorción y +80 Energía. Sahumerio en Hoguera: Rosa Lunar (+65 Energía y Visión Espectral), Rosa Banshee (debilita/revela monstruos 24m), Rosa Solar (vigor e ignífugo)."));

        // =========================================================================
        // CHAPTER 3: CIRCLE GEOMETRY & ALL 16 PHYSICAL RITUALS
        // =========================================================================
        list.add(art(Chapter.RITUALS, ModBlocks.RITUAL_CANDLE.get().asItem(),
                "Geometría de los 4 Círculos Rituales",
                "Centro: Vela Ritual o Vela de Calavera encendida + focos exteriores a su alrededor",
                "• Sello Cardinal / Línea en Cruz: 4 velas a 2 bloques (N, S, E, O) | • Círculo Octogonal: al menos 6 velas en el anillo de radio 3 | • Gran Círculo: al menos 8 velas en el anillo de radio 4. Arroja los reactivos al suelo y haz Clic der. en la vela central."));

        RiteRegistry.ensureInitialized();
        for (ExpansionRite rite : RiteRegistry.all()) {
            String itemsList = rite.sacrificeItems().stream()
                    .map(i -> new ItemStack(i).getHoverName().getString())
                    .collect(Collectors.joining(" + "));
            String timeTag = rite.requiresNight() ? " [Solo de Noche]" : " [Día/Noche]";
            String patName = switch (rite.pattern().getId()) {
                case "cardinal_seal" -> "Sello Cardinal (radio 2)";
                case "cross_line" -> "Cruz Ritual (radio 2)";
                case "octagon_circle" -> "Círculo Octogonal (radio 3)";
                case "grand_circle" -> "Gran Círculo (radio 4)";
                default -> rite.pattern().getId();
            };
            Item iconItem = rite.sacrificeItems().isEmpty() ? ModBlocks.RITUAL_CANDLE.get().asItem() : rite.sacrificeItems().get(0);
            String branchEs = switch (rite.branch()) {
                case ALCHEMY -> "Maestro Pociones";
                case HERBOLOGY -> "Herbologista";
                case SORCERY -> "Hechicero";
                case RITUALS -> "Ritualista";
                case CURSES -> "Malefactor";
                case SPIRIT -> "Médium";
                case BLOOD -> "Vudú y Pactos";
                case NATURE -> "Domador";
            };
            list.add(art(Chapter.RITUALS, iconItem,
                    "Rito: " + rite.displayName(),
                    patName + timeTag + " -> Arrojar: " + itemsList,
                    "Rama: " + branchEs + " (+" + Math.round(rite.xpReward()) + " XP)"
                            + (rite.requiredCodexId() != null ? " | Requiere Códice: " + rite.requiredCodexId() : " | Disponible libremente.")));
        }

        // =========================================================================
        // CHAPTER 4: MYSTIC BRANCH WANDLORE, SYMBOLOGY & SPELL COMBOS
        // =========================================================================
        list.add(art(Chapter.WAND_COMBOS, ModItems.MYSTIC_BRANCH.get(),
                "Consagrar Madera de la Rama Mística",
                "Shift+Clic der. en Atril de Grimorio o Vela Ritual con reactivo en mano secundaria",
                "• Brote de Roble o Rosa Lunar -> Madera de Serbal (+25% Duelo y Escudos) | • Brote de Abedul o Musgo Español -> Madera de Aliso (-25% Cooldown) | • Brote de Roble Oscuro o Rosa de Cripta -> Madera de Espino (+25% Artes Prohibidas)."));

        list.add(art(Chapter.WAND_COMBOS, Items.FEATHER,
                "Consagrar Núcleo de la Rama Mística",
                "Shift+Clic der. en Atril de Grimorio o Vela Ritual con núcleo en mano secundaria",
                "• Pluma -> Búho Lunar (-20% Coste Espiritual) | • Vara de Blaze/Magma -> Corazón Demoníaco (+20% Potencia y Choque) | • Rosa Banshee/Membrana -> Cabello de Banshee (+4s Control) | • Musgo/Musgo Ascua -> Astilla Viva de Ent (+1♥ al transfigurar)."));

        list.add(art(Chapter.WAND_COMBOS, Items.PRISMARINE_SHARD,
                "Los 4 Combos de Tejido de Hechizos (Spell Weaving)",
                "Lanza el 1er trazo para preparar al blanco y encadena el 2º trazo",
                "1) Aguamenti (↓→) + Glacius (↓←) = Prisión de Escarcha en área | 2) Aguamenti (↓→) + Fulmen (↑↓→) = Tormenta Eléctrica en Cadena | 3) Leviosa (↑↑→) + Flipendo (→→) = Catapulta Telequinética | 4) Incendio (↑→) + Ventus (↑←→) = Torbellino de Fuego Brujo."));

        list.add(art(Chapter.WAND_COMBOS, Items.END_ROD,
                "Duelos Priori Incantatem y Grados de Maestría",
                "Cruza Expelliarmus o Avada Kedavra contra escudos Protego o Matriarcas Rivales",
                "Cada hechizo sube de Grado I a V conforme lo usas en combate real (-coste, +potencia y efectos evolucionados en Grado III como Protego reflector o Lumos revelador). Consulta los 27 trazos en la pestaña 'Simbología'."));

        // =========================================================================
        // CHAPTER 5: SOUL INFUSIONS (LIGHT & OVERWORLD) & SPINNING WHEEL STITCHES
        // =========================================================================
        list.add(art(Chapter.INFUSIONS_LOOM, ModItems.SOUL_INFUSION_FOCUS.get(),
                "Mano de Bruja: Sintonizar y Recargar Infusiones",
                "Botín de Brujas (33%, o 50% con Boline) o crafteable. Shift+Clic der. en Vela Ritual cambia Infusión",
                "Todas las habilidades activas de Infusión exigen sostener la Mano de Bruja (nunca la mano vacía). Clic der. normal en Vela Ritual restaura tu energía al 100%."));

        list.add(art(Chapter.INFUSIONS_LOOM, Items.AMETHYST_CLUSTER,
                "Infusión: Fantasma de la Luz (Escudos y Puentes)",
                "Mantener Clic der.: carrera rápida invisible + puentes automáticos en el aire",
                "• Shift+Clic al aire: activa/desactiva Égida Prismática Personal (absorbe daño con energía y ciega agresores) | • Shift+Clic en bloque: Puente de 20 bloques o Muro | • Cargar >=1s: Cúpula de Fuerza Refractiva | • Golpear enemigo: Prisión de Estasis."));

        list.add(art(Chapter.INFUSIONS_LOOM, Items.OAK_SAPLING,
                "Infusión: Alma del Mundo (Druídica y Cuevas 3×3)",
                "Con Mano de Bruja (Atacar o Clic der. en piedra/tierra): ¡Cava cuevas y túneles 3×3!",
                "• Pasiva: Velocidad/curación en tierra y 0 daño de caída | • Excava roca y tierra 3×3 dejando minerales expuestos intactos | • Golpear mob: Jaula de hojas | • Shift+Clic: Toque de Vida o Escalera 24 lianas | • Shift+Cargar: Muralla Corteza | • Cargar en tronco: Guardián Silvano."));

        list.add(art(Chapter.INFUSIONS_LOOM, Items.ENDER_PEARL,
                "Infusiones: Otro Lado (Otherwhere) e Infernal",
                "Otro Lado: Teletransporte | Infernal: Inmunidad al fuego y dominio de bestias",
                "• Otro Lado: Clic der. parpadea hasta 24 bloques; Golpear criatura intercambia tu posición con ella | • Infernal: Apaga llamas sobre ti pasivamente, Golpear somete monstruos (Marioneta) y Cargar libera Nova Infernal."));

        list.add(art(Chapter.INFUSIONS_LOOM, ModBlocks.SPINNING_WHEEL.get().asItem(),
                "Rueca de Sastrería: Forros Mayores y Puntadas Menores",
                "Bobina de Hilo Arcano (Shift+Clic elige mejora) + Prenda en mano secundaria -> Clic en Rueca",
                "Admite 1 Forro Mayor (Corteza Viva -18% daño y autorreparación, Azogue 20% desvío, o Bolsillo del Alma al morir) + 2 Puntadas Menores (Pluma Búho, Rosa Lunar, Rosa Solar, Serbal, Bolsillo Boticaria, Brasa o Carisma -10% Óbolos)."));

        // =========================================================================
        // CHAPTER 6: MIRROR POCKET MANSION, VOODOO, ANTI-TAGLOCK & TAROT
        // =========================================================================
        list.add(art(Chapter.MIRROR_VOODOO, ModBlocks.MAGIC_MIRROR.get().asItem(),
                "Mansión de Bolsillo del Espejo (Extensión Indetectable)",
                "Clic der. en Espejo Mágico entra a tu salón 31×16×31 | Shift+Clic consulta el Oráculo",
                "Dentro del Espejo: usa 1 Ojo de Ender en el espejo de salida para expandir tu mansión a 47×24×47 bloques (sin borrar tus muebles), o usa Amatista/Piedra Luminosa para encantar una Bóveda Estrellada tipo Hogwarts."));

        list.add(art(Chapter.MIRROR_VOODOO, ModItems.TAGLOCK_KIT.get(),
                "Taglocks, Sábanas con Señuelo y Muñecos Vudú PvE",
                "Señuelo en cama: Shift+Clic con Taglock en tu cama teniendo Cuarzo/Amatista en mano secundaria",
                "Ata un Taglock secundario al Muñeco Vudú (Shift+Clic). Modos del Muñeco: 1) Resguardo de Muerte (con Cicatriz Astral de 3 min), 2) Tirón y Rompe-Escudos contra Jefes/Matriarcas, 3) Aguja de Silencio y Fragilidad."));

        list.add(art(Chapter.MIRROR_VOODOO, ModItems.TAROT_DECK.get(),
                "Tarot Arcano, Limpia de Maldiciones y Trasladores",
                "Tarot: Clic der. tirada diaria (o 2 Óbolos) | Shift+Clic diagnostica tus maldiciones",
                "Si estás maldita, usa el Espejo de Azogue (Clic der.) para limpiar la maldición y rebotarla a los enemigos cercanos. Con el Traslador (Shift+Clic fija destino, Clic der. viaja) teletransportas en grupo a todos tus aliados a 4.5m."));

        // =========================================================================
        // CHAPTER 7: COVEN SISTERS, FAMILIARS, BROOMS & FACTION PATHS (1-10)
        // =========================================================================
        list.add(art(Chapter.PATHS_COVEN, ModItems.FAMILIAR_CHARM.get(),
                "Hermanas Físicas del Aquelarre, Familiares y Escobas",
                "Rito Faro del Sabbat (Miel + Esmeralda de noche) recluta hasta 6 Hermanas residentes",
                "Cada Hermana tiene oficio pasivo y tributo diario (Shift+Clic alterna seguirte/quedarse). El Talismán Familiar vincula Gato, Rana, Loro, Allay o Cabra con Vínculo Inmortal. La Escoba cambia entre Serbal, Aliso y Espino con Shift+Clic."));

        list.add(art(Chapter.PATHS_COVEN, ModItems.ANIMAGUS_ELIXIR.get(),
                "Sendas Mayores: Animago, Brujo Blanco y Espíritu (1-10)",
                "Animago: madura el Elixir bajo la luna de noche y bébelo en Tormenta Eléctrica (Tecla V)",
                "Brujo Blanco/Auror: Rito de la Llama Blanca (Manzana Dorada + Amatista + Leche). Espíritu (/spirit): vuelo de humo, Bóveda del Vacío de 54 slots y proyección (Niv. 4-10 exclusivos de la Bruja Suprema)."));

        list.add(art(Chapter.PATHS_COVEN, ModItems.INQUISITOR_SEAL.get(),
                "Orden del Inquisidor, Penumbra Vampírica y Cacería Salvaje",
                "3 Reliquias Góticas de Rango 1 a 10 según tu linaje",
                "• Sello del Inquisidor (solo humanos puros): sube cazando brujas/no-muertos y desata Juicio Solar | • Cáliz de Penumbra de Lilith: protege al Vampiro del sol usando energía espiritual | • Cuerno de Cernunnos: convoca sabuesos de la Cacería Salvaje."));

        CACHED = Collections.unmodifiableList(list);
    }

    private static WikiArticle art(Chapter ch, Item icon, String title, String recipe, String details) {
        return new WikiArticle(ch, new ItemStack(icon), title, recipe, details);
    }
}
