package com.brianchirinos.witcheryexpansion.coven;

import java.util.*;

/**
 * Hand-crafted catalog of Coven Tasks ported from 1.7.10 with dual AuramMods/Witchery
 * + Witchery Expansion / vanilla item resolution.
 */
public final class CovenTaskManager {
    private static final Map<String, CovenTask> TASKS = new LinkedHashMap<>();
    private static final List<String> KEYS = new ArrayList<>();

    static {
        // 1. BOTANY & EXPANSION ROSES
        register(new CovenTask("botany_belladonna", CovenTask.TaskCategory.HARVEST,
                "Flores de la Bella Dama",
                "Cosecha 12 flores de Belladona (o Orquídeas Azules) bajo las estrellas.",
                List.of("witchery:belladonna_flower", "minecraft:blue_orchid"), 12, 25, "Brote Fértil"));
        register(new CovenTask("botany_mandrake", CovenTask.TaskCategory.HARVEST,
                "El Grito de la Tierra",
                "Desentierra 8 Raíces de Mandrágora (o Remolachas místicas) para nuestros elixires.",
                List.of("witchery:mandrake_root", "minecraft:beetroot"), 8, 25, "Resonancia Terrenal"));
        register(new CovenTask("botany_wolfsbane", CovenTask.TaskCategory.HARVEST,
                "Acónito contra la Bestia",
                "Reúne 6 flores de Acónito (o Allium) para repeler licántropos salvajes.",
                List.of("witchery:wolfsbane", "minecraft:allium"), 6, 30, "Manto Antilupino"));
        register(new CovenTask("botany_moon_rose", CovenTask.TaskCategory.HARVEST,
                "Rosas de la Luna Plateada",
                "Entrega 4 Rosas Lunares cultivadas bajo la noche.",
                List.of("witchery_expansion:moon_rose"), 4, 35, "Luz Nocturna"));
        register(new CovenTask("botany_sun_rose", CovenTask.TaskCategory.HARVEST,
                "Flores del Sol Radiante",
                "Prepara 4 Rosas Solares ardientes para el aquelarre.",
                List.of("witchery_expansion:sun_rose"), 4, 35, "Furia Solar"));
        register(new CovenTask("botany_grave_rose", CovenTask.TaskCategory.HARVEST,
                "Rosas de la Cripta",
                "Entrega 4 Rosas de Tumba consagradas.",
                List.of("witchery_expansion:grave_rose"), 4, 30, "Bendición de Cripta"));
        register(new CovenTask("botany_banshee_rose", CovenTask.TaskCategory.HARVEST,
                "El Lamento de la Banshee",
                "Sintetiza 2 Rosas Banshee para resguardar el círculo ritual.",
                List.of("witchery_expansion:banshee_rose"), 2, 45, "Alarido Espectral"));
        register(new CovenTask("botany_hecates_tears", CovenTask.TaskCategory.HARVEST,
                "Lágrimas de Hécate",
                "Entrega 2 Lágrimas de Hécate para fortalecer la estabilidad ritual.",
                List.of("witchery_expansion:hecates_tears"), 2, 50, "Fuente de Hécate"));

        // 2. ALCHEMY & CAULDRON BREWING
        register(new CovenTask("brew_fermented", CovenTask.TaskCategory.BREWING,
                "Base de Maleficio Destilada",
                "Prepara 6 Ojos de Araña Fermentados para pócimas de maldición.",
                List.of("witchery:brew_of_grotesque", "minecraft:fermented_spider_eye"), 6, 30, "Voz de las Sombras"));
        register(new CovenTask("brew_floo_powder", CovenTask.TaskCategory.BREWING,
                "Ceniza Esmeralda de Viaje",
                "Elabora 8 porciones de Polvos Flu para la red de chimeneas.",
                List.of("witchery_expansion:floo_powder"), 8, 35, "Llama Viajera"));
        register(new CovenTask("brew_magma_cream", CovenTask.TaskCategory.BREWING,
                "Hervor del Averno",
                "Reúne 4 Cremas de Magma para brebajes ígneos del caldero.",
                List.of("minecraft:magma_cream"), 4, 30, "Sangre Ígnea"));
        register(new CovenTask("brew_dragon_breath", CovenTask.TaskCategory.BREWING,
                "Vaho Dracónico",
                "Condensa 2 frascos de Aliento de Dragón (o Lágrimas de la Diosa).",
                List.of("witchery:tear_of_the_goddess", "minecraft:dragon_breath", "minecraft:ghast_tear"), 2, 45, "Pureza de la Diosa"));

        // 3. HUNTING & SHADOWS
        register(new CovenTask("hunt_bones", CovenTask.TaskCategory.HUNTING,
                "Huesos de los Caídos",
                "Recolecta 24 Huesos de esqueletos para nutrir el altar.",
                List.of("minecraft:bone"), 24, 20, "Vigor Funerario"));
        register(new CovenTask("hunt_ghast_tear", CovenTask.TaskCategory.HUNTING,
                "Llanto del Nether",
                "Entrega 3 Lágrimas de Ghast obtenidas en el averno.",
                List.of("minecraft:ghast_tear"), 3, 40, "Lamento Ígneo"));
        register(new CovenTask("hunt_ender_pearl", CovenTask.TaskCategory.HUNTING,
                "Ojos del Vacío",
                "Derrota criaturas del vacío y entrega 4 Perlas de Ender.",
                List.of("minecraft:ender_pearl"), 4, 30, "Salto Dimensional"));
        register(new CovenTask("hunt_phantom", CovenTask.TaskCategory.HUNTING,
                "Membranas del Insomnio",
                "Caza espectros nocturnos y reúne 4 Membranas de Fantasma.",
                List.of("witchery:spectral_dust", "minecraft:phantom_membrane"), 4, 35, "Aura Etérea"));

        // 4. RITUALS, CANDLES & RELICS
        register(new CovenTask("rite_ritual_candle", CovenTask.TaskCategory.RITUAL,
                "Velas de Consagración",
                "Fabrica 4 Velas Rituales para trazar tus círculos.",
                List.of("witchery_expansion:ritual_candle"), 4, 30, "Trazo Sagrado"));
        register(new CovenTask("rite_skull_candle", CovenTask.TaskCategory.RITUAL,
                "Candelabro Funerario",
                "Consagra 2 Velas de Calavera para ritos oscuros.",
                List.of("witchery_expansion:skull_candle"), 2, 40, "Vigilia Necrótica"));
        register(new CovenTask("rite_apothecary_jar", CovenTask.TaskCategory.RITUAL,
                "El Tarro del Boticario",
                "Fabrica 2 Tarros de Boticario para la despensa del aquelarre.",
                List.of("witchery_expansion:apothecary_jar"), 2, 35, "Despensa Arcana"));
        register(new CovenTask("rite_amethyst", CovenTask.TaskCategory.RITUAL,
                "Cristales Sintonizados",
                "Entrega 12 Fragmentos de Amatista para enfocar el altar.",
                List.of("witchery:attuned_stone", "minecraft:amethyst_shard"), 12, 30, "Reserva Cristalina"));

        // 5. VILLAGE & HUMAN SOCIETY
        register(new CovenTask("village_books", CovenTask.TaskCategory.VILLAGE,
                "Conocimiento de la Biblioteca",
                "Reúne 8 Libros para transcribir grimorios del aquelarre.",
                List.of("minecraft:book"), 8, 25, "Sabiduría Popular"));
        register(new CovenTask("village_bottles", CovenTask.TaskCategory.VILLAGE,
                "Vidrio Soplado para Elixires",
                "Entrega 16 Frascos de Vidrio vacíos para nuestros brebajes.",
                List.of("minecraft:glass_bottle"), 16, 20, "Contenedor de Cristal"));
        register(new CovenTask("village_gold", CovenTask.TaskCategory.VILLAGE,
                "Tributo Áureo",
                "Entrega 10 Lingotes de Oro para engarzar cálices y pentáculos.",
                List.of("witchery:koboldite_ingot", "minecraft:gold_ingot"), 10, 35, "Prosperidad Oculta"));
        register(new CovenTask("village_honey", CovenTask.TaskCategory.VILLAGE,
                "Dulzura de Colmena",
                "Consigue 4 Frascos de Miel pura para ofrendas a los espíritus del bosque.",
                List.of("minecraft:honey_bottle"), 4, 25, "Comunión Silvestre"));

        // 6. CLASSIC BASE WITCHERY PROGRESSION & FARMER'S DELIGHT FEASTS (Prioritizing AuramMods/Witchery!)
        register(new CovenTask("base_whiff_of_magic", CovenTask.TaskCategory.BREWING,
                "Primeros Humos del Horno",
                "Destila 4 Vahos de Magia (Whiff of Magic) de retoños de Serbal en el Horno de Bruja.",
                List.of("witchery:whiff_of_magic", "witchery:whiffofmagic", "minecraft:glass_bottle"), 4, 40, "Aliento de Serbal"));
        register(new CovenTask("base_breath_of_goddess", CovenTask.TaskCategory.BREWING,
                "Aliento de la Diosa",
                "Destila 3 Alientos de la Diosa (Breath of the Goddess) de Abedul o Aliso.",
                List.of("witchery:breath_of_the_goddess", "witchery:breathofthegoddess", "minecraft:birch_sapling"), 3, 45, "Soplo Divino"));
        register(new CovenTask("base_exhale_horned", CovenTask.TaskCategory.BREWING,
                "Exhalación del Cornudo",
                "Destila 3 Exhalaciones del Cornudo (Exhale of the Horned One) de Roble o Espino.",
                List.of("witchery:exhale_of_the_horned_one", "witchery:exhaleofthehornedone", "minecraft:oak_sapling"), 3, 45, "Vigor de Cernunnos"));
        register(new CovenTask("base_mutandis", CovenTask.TaskCategory.HARVEST,
                "El Catalizador Mutandis",
                "Elabora 8 porciones de Mutandis en el Caldero para mutar flora mágica de Witchery.",
                List.of("witchery:mutandis", "minecraft:bone_meal"), 8, 45, "Mutación Silvestre"));
        register(new CovenTask("base_wood_ash", CovenTask.TaskCategory.HARVEST,
                "Ceniza de Leña Bruja",
                "Reúne 12 montones de Ceniza de Madera (Wood Ash) del Horno de Humos.",
                List.of("witchery:wood_ash", "witchery:woodash", "minecraft:charcoal"), 12, 30, " rescoldo Sagrado"));
        register(new CovenTask("base_artichoke", CovenTask.TaskCategory.HARVEST,
                "Alcachofas de Agua",
                "Cultiva 6 Alcachofas de Agua (Water Artichoke Globe) sobre estanques tranquilos.",
                List.of("witchery:water_artichoke", "witchery:artichoke", "minecraft:lily_pad"), 6, 35, "Rocío Lacustre"));
        register(new CovenTask("base_macbeth_trio", CovenTask.TaskCategory.HUNTING,
                "Tributo de Macbeth",
                "Reúne 4 Lanas de Murciélago (Wool of Bat) o Lenguas de Perro para el Caldero.",
                List.of("witchery:bat_wool", "witchery:wool_of_bat", "witchery:dog_tongue", "minecraft:rabbit_foot"), 4, 40, "Caldero de las Tres Hermanas"));
        register(new CovenTask("base_gypsum_chalk", CovenTask.TaskCategory.RITUAL,
                "Yeso para Tizas",
                "Reúne 6 porciones de Yeso (Gypsum) o Arcilla para consagrar tizas rituales.",
                List.of("witchery:gypsum", "minecraft:clay_ball"), 6, 35, "Geometría Blanca"));
        register(new CovenTask("village_sabbat_feast", CovenTask.TaskCategory.VILLAGE,
                "Banquete del Sabbat",
                "Prepara 4 Estofados reconfortantes (Farmer's Delight o Estofado de Champiñones) para el Aquelarre.",
                List.of("farmersdelight:beef_stew", "farmersdelight:vegetable_soup", "minecraft:mushroom_stew"), 4, 35, "Mesa del Sabbat"));
    }

    private CovenTaskManager() {
    }

    private static void register(CovenTask task) {
        TASKS.put(task.getId(), task);
        KEYS.add(task.getId());
    }

    public static CovenTask get(String id) {
        return (id == null || id.isBlank()) ? null : TASKS.get(id);
    }

    public static Collection<CovenTask> all() {
        return Collections.unmodifiableCollection(TASKS.values());
    }

    public static CovenTask assignRandomTask(Random random, String currentId) {
        if (KEYS.isEmpty()) return null;
        for (int tries = 0; tries < 6; tries++) {
            String pick = KEYS.get(random.nextInt(KEYS.size()));
            if (!pick.equals(currentId)) {
                return TASKS.get(pick);
            }
        }
        return TASKS.get(KEYS.get(0));
    }
}
