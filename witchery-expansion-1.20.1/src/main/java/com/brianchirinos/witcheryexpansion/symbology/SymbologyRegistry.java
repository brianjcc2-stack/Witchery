package com.brianchirinos.witcheryexpansion.symbology;

import com.brianchirinos.witcheryexpansion.capability.IPlayerMagicData;
import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.coven.SevenWonder;
import com.brianchirinos.witcheryexpansion.coven.SupremeWitchSavedData;
import com.brianchirinos.witcheryexpansion.effect.ModEffects;
import com.brianchirinos.witcheryexpansion.entity.RivalWitchEntity;
import com.brianchirinos.witcheryexpansion.integration.NativeToolData;
import com.brianchirinos.witcheryexpansion.network.ModNetwork;
import com.brianchirinos.witcheryexpansion.progression.Affinity;
import com.brianchirinos.witcheryexpansion.progression.MagicBranch;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/**
 * Central Symbology catalog (81 stroke spells across 4 schools) + Spell Weaving Combos + Priori Incantatem beam clashes.
 */
public final class SymbologyRegistry {
    private static final Map<String, SymbologySpell> BY_ID = new LinkedHashMap<>();
    private static final Map<String, SymbologySpell> BY_STROKES = new LinkedHashMap<>();

    private record GlaciusTask(net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dim,
                               BlockPos pos, long expiresAt, BlockState original, net.minecraft.world.level.block.Block placed) {}
    private static final List<GlaciusTask> GLACIUS_TASKS = new ArrayList<>();

    static {
        // --- SCHOOL 1: CHARMS & UTILITY (Exact 1.7.10 StrokeSets + Expansion extras) ---
        reg("lumos", "Lumos", "DDRU", SymbologySpell.School.CHARMS, 6f, 12, "",
                "Coloca un globo de luz flotante (Glow Globe). Shift alterna uno sobre tu cabeza; Grado II/III dispersa varios.");
        reg("lumos_maxima", "Lumos Maxima", "DURU", SymbologySpell.School.CHARMS, 14f, 30, "",
                "Ilumina una caverna entera dispersando Globos de Luz (radio 10) a tu alrededor.");
        reg("nox", "Nox", "URDRU", SymbologySpell.School.CHARMS, 6f, 14, "",
                "Apaga luces brillantes y Globos de Luz de Lumos en un radio de 25 bloques.");
        reg("accio", "Accio", "DRRULU", SymbologySpell.School.CHARMS, 10f, 18, "",
                "Atrae objetos del área (radio 5/10/20); en Grado III también arrastra criaturas.");
        reg("aguamenti", "Aguamenti", "ULUD", SymbologySpell.School.CHARMS, 10f, 18, "",
                "Torrente de agua (Shift sobre ti apaga fuego). Prepara combos con Glacius o Fulmen.");
        reg("incendio", "Incendio", "ULUL", SymbologySpell.School.CHARMS, 12f, 20, "",
                "Llama bruja; Shift crea un anillo de fuego alrededor (prepara combo con Ventus).");
        reg("glacius", "Glacius", "DRUD", SymbologySpell.School.CHARMS, 14f, 22, "",
                "Hielo real: apaga llamas, ralentiza y encierra en escarcha (combo con Aguamenti).");
        reg("alohomora", "Alohomora", "URRD", SymbologySpell.School.CHARMS, 10f, 20, "",
                "Abre puertas y trampillas a distancia si no están selladas.");
        reg("colloportus", "Colloportus", "LDDR", SymbologySpell.School.CHARMS, 10f, 20, "",
                "Cierra puertas y trampillas a distancia.");
        reg("reparo", "Reparo", "DRLL", SymbologySpell.School.CHARMS, 18f, 40, "",
                "Restaura durabilidad del ítem secundario y prendas brujas.");
        reg("episkey", "Episkey", "RULR", SymbologySpell.School.CHARMS, 16f, 40, "",
                "Cura heridas y otorga Regeneración temporal.");
        reg("ennervate", "Ennervate", "URDU", SymbologySpell.School.CHARMS, 12f, 30, "",
                "Reanima: limpia lentitud/enraizamiento y otorga Prisa.");
        reg("defodio", "Defodio", "DLUUD", SymbologySpell.School.CHARMS, 14f, 25, "",
                "Excava piedra, tierra, arena, hielo y arcilla en 3×3.");
        reg("cave_inimicum", "Cave Inimicum", "RUULUU", SymbologySpell.School.CHARMS, 16f, 30, "",
                "Fortifica tierra, hierba o adoquines convirtiéndolos en piedra/ladrillo.");
        reg("flagrate", "Flagrate", "URLUR", SymbologySpell.School.CHARMS, 10f, 16, "",
                "Traza un glifo infernal real de Witchery sobre el bloque.");
        reg("flagrate_ritualis", "Flagrate Ritualis", "RDLU", SymbologySpell.School.CHARMS, 8f, 16, "",
                "Traza un glifo ritual blanco real de Witchery sobre el bloque.");
        reg("flagrate_aureus", "Flagrate Aureus", "RDLR", SymbologySpell.School.CHARMS, 10f, 16, "",
                "Traza un glifo central dorado real de Witchery sobre el bloque.");
        reg("flagrate_alibi", "Flagrate Alibi", "RDLD", SymbologySpell.School.CHARMS, 10f, 16, "",
                "Traza un glifo de Otro Lado real de Witchery sobre el bloque.");
        reg("meteolojinx", "Meteolojinx Recanto", "DDRRUDRRUUD", SymbologySpell.School.CHARMS, 30f, 120, "",
                "Detiene la lluvia y despeja tormentas del mundo.");
        reg("revelio_potionis", "Revelio Potionis", "DRD", SymbologySpell.School.CHARMS, 12f, 28, "",
                "Revela criaturas invisibles y diagnostica maldiciones en radio 10.");
        reg("geminio", "Geminio", "URUD", SymbologySpell.School.CHARMS, 24f, 90, "",
                "Duplica 1 objeto común tirado en el suelo (bloquea reliquias/diamantes/totems).");
        reg("herbivicus", "Herbivicus", "DULU", SymbologySpell.School.CHARMS, 14f, 35, "",
                "Acelera el crecimiento de cultivos y flores en área.");
        reg("impervius", "Impervius", "URLD", SymbologySpell.School.CHARMS, 14f, 45, "",
                "Impermeabiliza: respiración acuática y resistencia al fuego.");
        reg("fumos", "Fumos", "LDLU", SymbologySpell.School.CHARMS, 12f, 35, "",
                "Corta la vista con humo brujo: ciega enemigos cercanos y te oculta.");
        reg("vermillious", "Vermillious", "UULR", SymbologySpell.School.CHARMS, 8f, 20, "",
                "Lanza una señal carmesí luminosa que ilumina el cielo.");
        reg("revelio", "Revelio", "URUU", SymbologySpell.School.CHARMS, 14f, 35, "",
                "Revela criaturas ocultas y otorga Visión Espectral.");

        // --- SCHOOL 2: DUELING & CONTROL (Exact 1.7.10 StrokeSets + Expansion extras) ---
        reg("flipendo", "Flipendo", "ULDU", SymbologySpell.School.DUELING, 10f, 16, "",
                "Impacto concusivo; sobre objetivo en Leviosa desata Catapulta Telequinética.");
        reg("protego", "Protego", "DUU", SymbologySpell.School.DUELING, 14f, 30, "",
                "Levanta un muro físico de luz dura frente a ti y activa tu escudo deflector.");
        reg("protego_maxima", "Protego Maxima", "UULUDU", SymbologySpell.School.DUELING, 28f, 90, "",
                "Alza una cúpula esférica física de luz dura (radio 4) y repele enemigos.");
        reg("expelliarmus", "Expelliarmus", "UUDU", SymbologySpell.School.DUELING, 16f, 35, "",
                "Desarma al oponente o quiebra la guardia de brujas rivales.");
        reg("leviosa", "Wingardium Leviosa", "RRD", SymbologySpell.School.DUELING, 14f, 25, "",
                "Suspende criaturas en el aire (combínalo con Flipendo).");
        reg("impedimenta", "Impedimenta", "LLRU", SymbologySpell.School.DUELING, 11f, 20, "",
                "Entorpece violentamente el avance enemigo.");
        reg("silencio", "Silencio", "UURL", SymbologySpell.School.DUELING, 15f, 35, "",
                "Sella la voz e impide conjuros de brujas rivales y evocadores.");
        reg("petrificus", "Petrificus Totalus", "LDLDL", SymbologySpell.School.DUELING, 20f, 55, "",
                "Petrifica por completo al adversario (parálisis + ceguera; en área en Grado II/III).");
        reg("ictus", "Ictus", "DULD", SymbologySpell.School.DUELING, 14f, 28, "",
                "Choque arcano: corta canalizaciones/uso de ítems y drena energía espiritual.");
        reg("stupefy", "Stupefy", "RULURRU", SymbologySpell.School.DUELING, 16f, 30, "",
                "Rayo aturdidor que derriba, daña y ralentiza.");
        reg("confundus", "Confundus", "RUULLU", SymbologySpell.School.DUELING, 15f, 35, "",
                "Desorienta al blanco (Náusea + Pacificado) y borra su objetivo.");
        reg("bombarda", "Bombarda", "ULDR", SymbologySpell.School.DUELING, 22f, 45, "",
                "Detonación arcana controlada en área sin destruir terreno.");
        reg("bombarda_maxima", "Bombarda Maxima", "DULRUD", SymbologySpell.School.DUELING, 34f, 75, "",
                "Explosión mágica masiva de alto impacto y empuje.");
        reg("diffindo", "Diffindo", "RDR", SymbologySpell.School.DUELING, 16f, 26, "",
                "Corte certero que aplica Fragilidad y daño mágico directo.");
        reg("reducto", "Reducto", "UURU", SymbologySpell.School.DUELING, 20f, 40, "",
                "Onda destructora que rompe armadura (Quebradizo) y bloquea escudos.");
        reg("oppugno", "Oppugno", "LDRU", SymbologySpell.School.DUELING, 18f, 40, "",
                "Incita a los mobs cercanos a atacar a tu objetivo.");
        reg("arania_exumai", "Arania Exumai", "UURDU", SymbologySpell.School.DUELING, 14f, 24, "",
                "Purga devastadora contra arañas, artrópodos y plagas.");
        reg("expecto_patronum", "Expecto Patronum", "RURULDRU", SymbologySpell.School.DUELING, 26f, 75, "",
                "Luz plateada que purga maldiciones y repele no-muertos y sombras.");
        reg("finite", "Finite Incantatem", "DDLU", SymbologySpell.School.DUELING, 15f, 30, "",
                "Purga maleficios propios o disipa escudos/mejoras de un enemigo.");
        reg("expulso", "Expulso", "RRUD", SymbologySpell.School.DUELING, 22f, 40, "",
                "Estallido concusivo que expulsa a todos los enemigos cercanos.");
        reg("incarcerous", "Incarcerous", "LDDU", SymbologySpell.School.DUELING, 18f, 42, "",
                "Cadenas etéreas que atan e inmovilizan al objetivo.");

        // --- SCHOOL 3: TRANSFIGURATION & NATURE (Exact 1.7.10 StrokeSets + Expansion extras) ---
        reg("avis", "Avis", "LDU", SymbologySpell.School.TRANSFIGURATION, 13f, 26, "",
                "Bandada de cuervos astrales que ciegan y acosan al blanco.");
        reg("piertotum", "Piertotum Locomotor", "LLDRUD", SymbologySpell.School.TRANSFIGURATION, 36f, 180, "",
                "Convoca un Gólem de Hierro aliado que protege la zona.");
        reg("orchideous", "Spina Orchideous", "ULDDU", SymbologySpell.School.TRANSFIGURATION, 15f, 28, "",
                "Hace brotar zarzas espinosas que enraízan y laceran.");
        reg("portus_traslador", "Portus Traslador", "LLDRUU", SymbologySpell.School.TRANSFIGURATION, 28f, 100, "",
                "Convierte un Cáliz (witchery:chalice) en Traslador vinculado a tu posición.");
        reg("apparition", "Apparition", "UUDL", SymbologySpell.School.TRANSFIGURATION, 18f, 40, "",
                "Aparición instantánea hasta 24 bloques donde miras.");
        reg("toad_leap", "Salto del Sapo", "DRRL", SymbologySpell.School.TRANSFIGURATION, 12f, 22, "",
                "Gran salto acrobático hacia delante sin daño de caída.");
        reg("earth_pillar", "Pilar de Tierra", "DULL", SymbologySpell.School.TRANSFIGURATION, 14f, 30, "",
                "Eleva un pilar de tierra bajo tus pies o bajo el blanco.");
        reg("smelt_ray", "Rayo de Fundición", "URRL", SymbologySpell.School.TRANSFIGURATION, 16f, 32, "",
                "Funde objetos cercanos o el ítem en tu mano secundaria.");
        reg("excavation", "Excavación Arcana", "DDDL", SymbologySpell.School.TRANSFIGURATION, 16f, 28, "",
                "Excava un túnel lineal rápido dejando caer los bloques.");
        reg("broomsummon", "Llamado de Escoba", "URRU", SymbologySpell.School.TRANSFIGURATION, 14f, 30, "",
                "Impulso ascendente de escoba con caída lenta protectora.");
        reg("ethereal_vault", "Bóveda Etérea", "LUL", SymbologySpell.School.TRANSFIGURATION, 12f, 40, "",
                "Abre tu Cofre del Ender personal desde cualquier lugar.");
        reg("speculum_mutatio", "Speculum Mutatio", "DURD", SymbologySpell.School.TRANSFIGURATION, 22f, 70, "",
                "Reflejo del espejo: parpadea atrás dejando un Clon Espejo.");
        reg("portus_personal", "Portus Personal", "LLUD", SymbologySpell.School.TRANSFIGURATION, 26f, 100, "",
                "Shift+lanzar fija tu ancla; lanzar normal te teletransporta allí.");
        reg("engorgio", "Engorgio", "UULUU", SymbologySpell.School.TRANSFIGURATION, 18f, 50, "",
                "Aumenta vigor: Fuerza, Absorción y Salud extra temporal.");

        // --- SCHOOL 4: FORBIDDEN, LEONARD & DARK ARTS (Exact 1.7.10 StrokeSets + Expansion extras) ---
        reg("sectumsempra", "Sectumsempra", "DLDLD", SymbologySpell.School.DARK_ARTS, 26f, 50, "curse_amnesia",
                "Tajos invisibles que provocan fragilidad y hemorragia arcana.");
        reg("morsmordre", "Morsmordre", "ULURDLDR", SymbologySpell.School.DARK_ARTS, 30f, 100, "curse_dark_mark",
                "Alza la Marca Tenebrosa sembrando pavor en 24 bloques.");
        reg("crucio", "Crucio", "DLURDLU", SymbologySpell.School.DARK_ARTS, 32f, 80, "curse_dark_mark",
                "Maldición Imperdonable de agonía que encadena y tortura.");
        reg("imperio", "Imperio", "DURLDURL", SymbologySpell.School.DARK_ARTS, 34f, 90, "blood_voodoo",
                "Maldición Imperdonable que subyuga la mente del objetivo a tu servicio.");
        reg("avada_kedavra", "Avada Kedavra", "DRRUULLLLDDR", SymbologySpell.School.DARK_ARTS, 65f, 200, "curse_dementor",
                "Maldición Asesina de rayo esmeralda. Puede desatar Priori Incantatem.");
        reg("ignianima", "Ignianima", "URDL", SymbologySpell.School.DARK_ARTS, 28f, 65, "",
                "Quema el espíritu del blanco: Wither y Sifón de Energía.");
        reg("tormentum", "Tormentum", "DDRLDDRL", SymbologySpell.School.DARK_ARTS, 30f, 80, "",
                "Encadena el alma con Oscuridad, Tormento y Fragilidad.");
        reg("carnosa_diem", "Carnosa Diem", "URUL", SymbologySpell.School.DARK_ARTS, 26f, 65, "",
                "Drena la sangre del objetivo y activa Robo de Vida.");
        reg("obliviate", "Obliviate", "RDU", SymbologySpell.School.DARK_ARTS, 22f, 60, "",
                "Borra la memoria y el aggro de criaturas en 14 bloques.");
        reg("confringo", "Confringo", "RDDU", SymbologySpell.School.DARK_ARTS, 24f, 50, "",
                "Maldición explosiva ígnea que incinera y empuja en área.");
        reg("descendo", "Descendo", "DRLU", SymbologySpell.School.DARK_ARTS, 18f, 35, "",
                "Aplasta violentamente al objetivo contra el suelo.");
        reg("leonard_1", "Sello de Léonard I", "ULLDU", SymbologySpell.School.DARK_ARTS, 22f, 55, "",
                "Llama infernal de Maître Léonard que incinera y debilita en área.");
        reg("leonard_2", "Sello de Léonard II", "DRRUD", SymbologySpell.School.DARK_ARTS, 22f, 55, "",
                "Cadenas de Léonard que inmovilizan y quiebran la guardia enemiga.");
        reg("leonard_3", "Sello de Léonard III", "RUULR", SymbologySpell.School.DARK_ARTS, 22f, 55, "",
                "Égida de ceniza de Léonard: resistencia y repulsión.");
        reg("leonard_4", "Sello de Léonard IV", "ULDL", SymbologySpell.School.DARK_ARTS, 24f, 60, "",
                "Drenaje del Urna de Léonard: daño oscuro que restaura vida y energía.");
        reg("fiendfyre", "Fiendfyre", "URUR", SymbologySpell.School.DARK_ARTS, 36f, 110, "curse_dark_mark",
                "Fuego maldito infernal en área que incinera con llamas de alma.");
        reg("taglock_hex", "Maleficio Taglock", "DRLD", SymbologySpell.School.DARK_ARTS, 20f, 55, "",
                "Enlaza al objetivo con Vínculo Vudú y lo marca con brillo.");
        reg("asis", "Asis", "DUD", SymbologySpell.School.DUELING, 8f, 10, "",
                "Conjuro básico de combo (hasta 5 impactos seguidos en 3 s).");
        reg("erecto", "Erecto", "LLDUU", SymbologySpell.School.CHARMS, 20f, 60, "",
                "Levanta un refugio protector de barrera 5×5×5 (agáchate para centrarlo en ti).");
        reg("transmutation", "Transmutatio", "URLR", SymbologySpell.School.TRANSFIGURATION, 16f, 30, "",
                "Transmuta tierra↔arena, piedra↔adoquín y troncos→tablones en área.");
        // --- 4 UTILITY & NATURE CANTRIPS (MnA-inspired, non-OP) ---
        reg("felled_oak", "Poda Respetuosa", "LDURD", SymbologySpell.School.TRANSFIGURATION, 14f, 45, "",
                "Tala 1 árbol natural (requiere hacha) y replanta su retoño automáticamente.");
        reg("gentle_harvest", "Cosecha y Esquila Suave", "DURL", SymbologySpell.School.CHARMS, 10f, 25, "",
                "Cosecha y replanta cultivos maduros en 4 m y esquila ovejas sin dañarlas.");
        reg("spectral_table", "Mesa Espectral", "RDLUR", SymbologySpell.School.CHARMS, 8f, 30, "",
                "Abre una mesa de trabajo etérea temporal desde cualquier lugar.");
        reg("guiding_firefly", "Luciérnaga Guía", "UURDL", SymbologySpell.School.CHARMS, 6f, 25, "",
                "Envía un rastro luminoso hacia tu cama o Nexo de Cristal más cercano.");
    }

    private SymbologyRegistry() {
    }

    private static void reg(String id, String name, String strokes, SymbologySpell.School school,
                            float cost, int cd, String reqSkill, String summary) {
        SymbologySpell sp = new SymbologySpell(id, name, strokes, school, cost, cd, reqSkill, summary);
        BY_ID.put(id, sp);
        BY_STROKES.put(strokes, sp);
    }

    public static Collection<SymbologySpell> all() {
        return Collections.unmodifiableCollection(BY_ID.values());
    }

    @Nullable
    public static SymbologySpell byId(String id) {
        return BY_ID.get(id);
    }

    public static Collection<SymbologySpell> allSpells() {
        return Collections.unmodifiableCollection(BY_ID.values());
    }

    /**
     * Finds up to 2 candidate spells whose stroke sequence starts with the given partial strokes,
     * giving instant live HUD feedback while tracing with the Mystic Branch.
     */
    public static String suggestPartialMatches(String partialStrokes) {
        if (partialStrokes == null || partialStrokes.isEmpty()) return "";
        List<String> hints = new ArrayList<>(2);
        for (SymbologySpell sp : BY_ID.values()) {
            if (sp.strokes().startsWith(partialStrokes) && !sp.strokes().equals(partialStrokes)) {
                String rem = com.brianchirinos.witcheryexpansion.network.CastSymbolSpellPacket.toWitcheryArrows(
                        sp.strokes().substring(partialStrokes.length()));
                hints.add(sp.displayName() + " (+" + rem + ")");
                if (hints.size() >= 2) break;
            }
        }
        return String.join("  |  ", hints);
    }

    @Nullable
    public static SymbologySpell matchStrokes(String strokes) {
        if (strokes == null || strokes.isEmpty()) return null;
        return BY_STROKES.get(strokes);
    }

    /**
     * Casts a Grade-III mastered non-combat utility cantrip from a Pocket Talisman.
     * Enforces Animagus morph lock and Silence, with a gentle 50% energy discount.
     */
    public static boolean castUtilityFromTalisman(ServerPlayer caster, String spellId) {
        SymbologySpell spell = byId(spellId);
        if (spell == null) return false;
        if (caster.hasEffect(ModEffects.SILENCE.get())) {
            caster.displayClientMessage(Component.literal("Tu magia está silenciada.").withStyle(ChatFormatting.DARK_RED), true);
            return false;
        }
        return MagicDataProvider.get(caster).map(data -> {
            if (data.getActiveMorph().isAnimagus()) {
                caster.displayClientMessage(Component.literal("En forma animal no puedes activar talismanes.")
                        .withStyle(ChatFormatting.YELLOW), true);
                return false;
            }
            float cost = spell.energyCost() * 0.5f;
            if (!caster.isCreative() && cost > 0f && !data.consumeInfusionEnergy(cost)) {
                caster.displayClientMessage(Component.literal("⚡ Energía espiritual insuficiente ("
                                + Math.round(data.getInfusionEnergy()) + "/" + Math.round(cost) + ").")
                        .withStyle(ChatFormatting.RED), true);
                return false;
            }
            performSpellEffect(caster, caster.serverLevel(), data, spell, 3, 1.0f, 0);
            ModNetwork.syncToClient(caster);
            return true;
        }).orElse(false);
    }

    public static void executeSpell(ServerPlayer caster, ItemStack wand, String strokes) {
        executeSpell(caster, wand, strokes, 0);
    }

    public static void executeSpell(ServerPlayer caster, ItemStack wand, String strokes, int selectedLevel) {
        SymbologySpell spell = matchStrokes(strokes);
        if (spell == null) {
            caster.displayClientMessage(Component.literal("✧ El trazo [" + strokes + "] se disipa sin formar runa conocida.")
                    .withStyle(ChatFormatting.GRAY), true);
            caster.serverLevel().playSound(null, caster.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.4f, 1.6f);
            return;
        }

        MagicDataProvider.get(caster).ifPresent(data -> {
            // Balance Rule: Animagi cannot wield a wand while physically in animal paws/wings!
            if (data.getActiveMorph().isAnimagus()) {
                caster.displayClientMessage(Component.literal("🐾 En forma animal no puedes trazar runas con la Rama Mística. Pulsa 'V' para volver a forma humana.")
                        .withStyle(ChatFormatting.YELLOW), true);
                return;
            }

            if (!spell.requiredSkillId().isEmpty() && !data.hasSkill(spell.requiredSkillId()) && !caster.isCreative()) {
                caster.displayClientMessage(Component.literal("🔒 Requiere dominar el nodo '" + spell.requiredSkillId() + "' en el Grimorio.")
                        .withStyle(ChatFormatting.RED), true);
                return;
            }

            NativeToolData.WandWood wood = NativeToolData.getWandWood(wand);
            NativeToolData.WandCore core = NativeToolData.getWandCore(wand);
            int masteryGrade = data.getSpellMasteryGrade(spell.id());
            int grade = selectedLevel > 0 ? Math.min(3, Math.max(1, selectedLevel)) : masteryGrade;

            // Cost scales gently with Shift-selected level (1.0x / 1.35x / 1.75x); mastery gives discount!
            float cost = spell.energyCost() * switch (grade) {
                case 2 -> 1.35f;
                case 3 -> 1.75f;
                default -> 1.0f;
            };
            if (masteryGrade == 2) cost *= 0.85f;
            else if (masteryGrade >= 3) cost *= 0.75f;
            if (data.hasSkill("sorcery_grandmaster")) cost *= 0.75f;
            else if (data.hasSkill("sorcery_initiate")) cost *= 0.90f;
            if (core == NativeToolData.WandCore.OWL_FEATHER) cost *= 0.80f;

            // MajorPath & Vocation Trade-offs + Native Witchery Attire & Familiar Synergy
            com.brianchirinos.witcheryexpansion.path.MajorPath path = data.getMajorPath();
            if (spell.school() == SymbologySpell.School.DARK_ARTS) {
                if (path == com.brianchirinos.witcheryexpansion.path.MajorPath.WHITE_WITCH) {
                    cost *= 1.35f; // White Witch pays severe spiritual strain on Dark Arts
                } else if (path == com.brianchirinos.witcheryexpansion.path.MajorPath.DARK_WITCH) {
                    cost *= 0.85f;
                }
            } else if (spell.school() == SymbologySpell.School.CHARMS) {
                // High-impact late-game utility spells scale slightly unless specialized in Sorcery/Herbology
                if (("defodio".equals(spell.id()) || "reparo".equals(spell.id()) || "geminio".equals(spell.id()))
                        && data.getPrimarySpecialty() != MagicBranch.SORCERY) {
                    cost *= 1.20f;
                }
                if (path == com.brianchirinos.witcheryexpansion.path.MajorPath.WHITE_WITCH) {
                    cost *= 0.88f;
                }
            }

            // Native Witchery robes/hats grant up to -16% energy cost (-4% per worn witch garment)
            int garments = com.brianchirinos.witcheryexpansion.integration.SeasonalSabbatHelper.countWornWitchGarments(caster);
            if (garments > 0) {
                cost *= (1.0f - garments * 0.04f);
            }

            if (spell.id().startsWith("leonard_")
                    && com.brianchirinos.witcheryexpansion.devotion.DeityDevotionManager.getDeityRank(
                            caster, com.brianchirinos.witcheryexpansion.devotion.Deity.LEONARD) >= 4) {
                cost *= 0.85f;
            } else if (spell.school() == SymbologySpell.School.DARK_ARTS
                    && (com.brianchirinos.witcheryexpansion.devotion.DeityDevotionManager.getDeityRank(
                            caster, com.brianchirinos.witcheryexpansion.devotion.Deity.LILITH) >= 4
                        || com.brianchirinos.witcheryexpansion.devotion.DeityDevotionManager.getDeityRank(
                            caster, com.brianchirinos.witcheryexpansion.devotion.Deity.TORMENT) >= 4)) {
                cost *= 0.85f;
            } else if (spell.school() == SymbologySpell.School.TRANSFIGURATION
                    && com.brianchirinos.witcheryexpansion.devotion.DeityDevotionManager.getDeityRank(
                            caster, com.brianchirinos.witcheryexpansion.devotion.Deity.HUNTSMAN) >= 4) {
                cost *= 0.85f;
            } else if (spell.school() == SymbologySpell.School.CHARMS
                    && com.brianchirinos.witcheryexpansion.devotion.DeityDevotionManager.getDeityRank(
                            caster, com.brianchirinos.witcheryexpansion.devotion.Deity.DEATH) >= 4) {
                cost *= 0.85f;
            }
            if ("toad".equals(data.getBoundFamiliarType()) && caster.getRandom().nextFloat() < 0.25f) {
                cost = 0f;
            }

            if (!caster.isCreative() && cost > 0f && !data.consumeInfusionEnergy(cost)) {
                caster.displayClientMessage(Component.literal("⚡ Energía espiritual insuficiente ("
                                + Math.round(data.getInfusionEnergy()) + "/" + Math.round(cost) + "). Usa Sahumerio Lunar o descansa junto al Altar.")
                        .withStyle(ChatFormatting.RED), true);
                return;
            }

            // Cooldown modifiers: Alder wood (-25%), Sorcery Duelist (-15%), Owl familiar (-20%)
            int cd = spell.cooldownTicks();
            if (wood == NativeToolData.WandWood.ALDER) cd = Math.round(cd * 0.75f);
            if (data.hasSkill("sorcery_duelist")) cd = Math.round(cd * 0.85f);
            if ("owl".equals(data.getBoundFamiliarType())) cd = Math.round(cd * 0.80f);
            caster.getCooldowns().addCooldown(wand.getItem(), Math.max(4, cd));

            float powerMult = 1.0f + (grade - 1) * 0.20f + data.getBranchRank(MagicBranch.SORCERY) * 0.03f;
            if (data.hasSkill("sorcery_weaver")) powerMult += 0.15f;
            if (data.getPrimarySpecialty() == MagicBranch.SORCERY) powerMult += 0.18f;
            if (wood == NativeToolData.WandWood.ROWAN && spell.school() == SymbologySpell.School.DUELING) powerMult += 0.25f;
            if (wood == NativeToolData.WandWood.HAWTHORN && spell.school() == SymbologySpell.School.DARK_ARTS) powerMult += 0.25f;
            if (core == NativeToolData.WandCore.DEMON_HEARTSTRING) powerMult += 0.20f;
            if (core == NativeToolData.WandCore.ENT_SPLINTER && spell.school() == SymbologySpell.School.TRANSFIGURATION) {
                caster.heal(2.0f);
                powerMult += 0.20f;
            }

            int durationBonus = (core == NativeToolData.WandCore.BANSHEE_HAIR) ? 80 : 0;

            // Familiar, Attire, Notoriety & Serene Seasons bonuses
            if (!data.getFamiliarType().isEmpty()) {
                powerMult += 0.05f + data.getFamiliarLevel() * 0.01f;
            }
            if (garments >= 3) {
                powerMult += 0.10f; // Full Witch attire resonance
            }
            if (spell.school() == SymbologySpell.School.DARK_ARTS && data.getNotoriety() >= 30) {
                // High Notoriety empowers Dark Arts up to +22% in exchange for villager distrust & Auror hunts
                powerMult += Math.min(0.22f, data.getNotoriety() * 0.0022f);
            }
            var season = com.brianchirinos.witcheryexpansion.integration.SeasonalSabbatHelper.getCurrentSeason(caster.serverLevel());
            if ("herbivicus".equals(spell.id()) && season == com.brianchirinos.witcheryexpansion.integration.SeasonalSabbatHelper.Season.SPRING) {
                powerMult += 0.30f;
            } else if ("incendio".equals(spell.id()) && season == com.brianchirinos.witcheryexpansion.integration.SeasonalSabbatHelper.Season.SUMMER) {
                powerMult += 0.20f;
            } else if ("glacius".equals(spell.id()) && season == com.brianchirinos.witcheryexpansion.integration.SeasonalSabbatHelper.Season.WINTER) {
                powerMult += 0.25f;
                durationBonus += 60;
            } else if (spell.school() == SymbologySpell.School.DARK_ARTS && season == com.brianchirinos.witcheryexpansion.integration.SeasonalSabbatHelper.Season.AUTUMN) {
                powerMult += 0.15f;
            }
            if (com.brianchirinos.witcheryexpansion.integration.SeasonalSabbatHelper.isFullMoonSabbat(caster.serverLevel())) {
                powerMult += 0.12f;
            }

            performSpellEffect(caster, caster.serverLevel(), data, spell, grade, powerMult, durationBonus);

            // Advance Spell Mastery & Sorcery Vocation XP
            boolean gradeUp = data.incrementSpellCast(spell.id());
            data.addXp(5.5f + grade * 1.8f, MagicBranch.SORCERY);
            if (spell.school() == SymbologySpell.School.DARK_ARTS) {
                data.addXp(3.0f, MagicBranch.CURSES);
                data.shiftAffinity(Affinity.SHADOW, 0.5f);
                if (data.getMajorPath() == com.brianchirinos.witcheryexpansion.path.MajorPath.DARK_WITCH) {
                    data.addPathXp(8f);
                }
            }
            if (gradeUp) {
                int newGrade = data.getSpellMasteryGrade(spell.id());
                caster.sendSystemMessage(Component.literal("★ ¡Has ascendido '" + spell.displayName()
                                + "' al Grado " + toRoman(newGrade) + " de Simbología!")
                        .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
                if (newGrade >= 3) {
                    SupremeWitchSavedData.completeWonder(caster, SevenWonder.TELEKINESIS);
                }
            }
            ModNetwork.syncToClient(caster);
        });
    }

    private static void performSpellEffect(ServerPlayer caster, ServerLevel sl, IPlayerMagicData data,
                                           SymbologySpell spell, int grade, float powerMult, int durBonus) {
        double range = 24.0 + (grade * 4.0);
        LivingEntity target = raycastLiving(caster, range);
        BlockHitResult blockHit = raycastBlock(caster, range);

        // Beam particles towards target or look point
        Vec3 start = caster.getEyePosition().add(caster.getLookAngle().scale(0.6));
        Vec3 end = target != null ? target.getEyePosition() : blockHit.getLocation();
        spawnSpellBeam(sl, start, end, spell.school());

        String roman = toRoman(grade);
        caster.displayClientMessage(Component.literal("✦ " + spell.displayName() + " [" + roman + "]")
                .withStyle(spell.school().format), true);

        switch (spell.id()) {
            case "lumos" -> {
                var glowBlock = com.brianchirinos.witcheryexpansion.integration.WitcheryCompat.resolveBlock("witchery:glowglobe");
                BlockState orb = glowBlock != null ? glowBlock.defaultBlockState() : Blocks.TORCH.defaultBlockState();
                if (caster.isShiftKeyDown()) {
                    var pd = caster.getPersistentData();
                    if (pd.getBoolean("WITCLumos")) {
                        BlockPos old = new BlockPos(pd.getInt("WITCLumosX"), pd.getInt("WITCLumosY"), pd.getInt("WITCLumosZ"));
                        if (sl.isLoaded(old) && glowBlock != null && sl.getBlockState(old).is(glowBlock)) {
                            sl.removeBlock(old, false);
                        }
                        pd.remove("WITCLumos");
                        pd.remove("WITCLumosX");
                        pd.remove("WITCLumosY");
                        pd.remove("WITCLumosZ");
                        caster.displayClientMessage(Component.literal("✦ Lumos extinguido.").withStyle(ChatFormatting.GRAY), true);
                    } else {
                        BlockPos spot = caster.blockPosition().above(2);
                        pd.putBoolean("WITCLumos", true);
                        pd.putInt("WITCLumosX", spot.getX());
                        pd.putInt("WITCLumosY", spot.getY());
                        pd.putInt("WITCLumosZ", spot.getZ());
                        if (sl.getBlockState(spot).isAir()) {
                            sl.setBlockAndUpdate(spot, orb);
                        }
                        caster.displayClientMessage(Component.literal("✦ Lumos: globo de luz encendido.").withStyle(ChatFormatting.YELLOW), true);
                    }
                    sl.playSound(null, caster.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.9f, 1.3f);
                } else if (blockHit.getType() == HitResult.Type.BLOCK) {
                    BlockPos hitPos = blockHit.getBlockPos().relative(blockHit.getDirection());
                    if (grade <= 1) {
                        BlockState cur = sl.getBlockState(hitPos);
                        if (cur.isAir() || cur.is(Blocks.SNOW)) {
                            sl.setBlockAndUpdate(hitPos, orb);
                        }
                    } else {
                        int radius = grade == 2 ? 5 : 10;
                        scatterGlowGlobes(sl, hitPos, radius, orb);
                    }
                    sl.sendParticles(ParticleTypes.END_ROD, hitPos.getX() + 0.5, hitPos.getY() + 0.5, hitPos.getZ() + 0.5, 16, 0.4, 0.4, 0.4, 0.03);
                    sl.playSound(null, hitPos, SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6f, 1.4f);
                } else {
                    BlockPos spot = caster.blockPosition().above(2);
                    if (sl.getBlockState(spot).isAir()) {
                        sl.setBlockAndUpdate(spot, orb);
                    }
                    sl.playSound(null, spot, SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.5f, 1.4f);
                }
                if (grade >= 3) {
                    caster.addEffect(new MobEffectInstance(ModEffects.SPECTRAL_SIGHT.get(), 400, 0));
                }
            }
            case "lumos_maxima" -> {
                var glowBlock = com.brianchirinos.witcheryexpansion.integration.WitcheryCompat.resolveBlock("witchery:glowglobe");
                BlockState orb = glowBlock != null ? glowBlock.defaultBlockState() : Blocks.TORCH.defaultBlockState();
                int placed = scatterGlowGlobes(sl, caster.blockPosition(), 10, orb);
                sl.sendParticles(ParticleTypes.END_ROD, caster.getX(), caster.getY() + 1.2, caster.getZ(), 40, 2.5, 1.5, 2.5, 0.06);
                sl.playSound(null, caster.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8f, 1.2f);
                caster.displayClientMessage(Component.literal("✦ Lumos Maxima (" + placed + " globos de luz)").withStyle(ChatFormatting.YELLOW), true);
            }
            case "nox" -> {
                var glowBlock = com.brianchirinos.witcheryexpansion.integration.WitcheryCompat.resolveBlock("witchery:glowglobe");
                BlockPos c = caster.blockPosition();
                int r = 25;
                int snuffed = 0;
                for (BlockPos bp : BlockPos.betweenClosed(c.offset(-r, -12, -r), c.offset(r, 12, r))) {
                    BlockState st = sl.getBlockState(bp);
                    if (st.isAir()) continue;
                    boolean isGlowGlobe = glowBlock != null && st.is(glowBlock);
                    if (isGlowGlobe) {
                        sl.removeBlock(bp, false);
                        snuffed++;
                    } else if (st.getLightEmission(sl, bp) >= 12
                            && (st.is(Blocks.TORCH) || st.is(Blocks.WALL_TORCH) || st.is(Blocks.SOUL_TORCH)
                                || st.is(Blocks.SOUL_WALL_TORCH) || st.is(Blocks.LANTERN) || st.is(Blocks.SOUL_LANTERN)
                                || st.is(Blocks.REDSTONE_TORCH) || st.is(Blocks.REDSTONE_WALL_TORCH)
                                || st.is(Blocks.GLOWSTONE) || st.is(Blocks.CAMPFIRE) || st.is(Blocks.SOUL_CAMPFIRE))) {
                        sl.destroyBlock(bp, true, caster);
                        snuffed++;
                    }
                }
                for (ServerPlayer p : sl.getEntitiesOfClass(ServerPlayer.class, new AABB(c).inflate(r))) {
                    var pd = p.getPersistentData();
                    if (pd.getBoolean("WITCLumos")) {
                        BlockPos old = new BlockPos(pd.getInt("WITCLumosX"), pd.getInt("WITCLumosY"), pd.getInt("WITCLumosZ"));
                        if (sl.isLoaded(old) && glowBlock != null && sl.getBlockState(old).is(glowBlock)) {
                            sl.removeBlock(old, false);
                        }
                        pd.remove("WITCLumos");
                        pd.remove("WITCLumosX");
                        pd.remove("WITCLumosY");
                        pd.remove("WITCLumosZ");
                        p.displayClientMessage(Component.literal("✦ Tu globo Lumos fue extinguido por Nox.").withStyle(ChatFormatting.GRAY), true);
                    }
                }
                sl.playSound(null, c, SoundEvents.CANDLE_EXTINGUISH, SoundSource.PLAYERS, 1.0f, 0.7f);
                caster.displayClientMessage(Component.literal("✦ Nox extinguió " + snuffed + " fuente(s) de luz.").withStyle(ChatFormatting.DARK_PURPLE), true);
            }
            case "accio" -> {
                double r = grade <= 1 ? 5.0 : (grade == 2 ? 10.0 : 20.0);
                BlockPos center = blockHit.getType() == HitResult.Type.BLOCK ? blockHit.getBlockPos() : caster.blockPosition();
                for (ItemEntity item : sl.getEntitiesOfClass(ItemEntity.class, new AABB(center).inflate(r))) {
                    item.teleportTo(caster.getX(), caster.getY() + 1.0, caster.getZ());
                    item.setNoPickUpDelay();
                }
                double pullStrength = grade >= 3 ? 1.25 : 0.65;
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(center).inflate(r), e -> e != caster && e != caster.getVehicle())) {
                    Vec3 diff = caster.position().subtract(e.position());
                    if (diff.lengthSqr() > 0.25) {
                        Vec3 pull = diff.normalize().scale(pullStrength);
                        e.setDeltaMovement(pull.x, Math.max(0.2, pull.y + 0.15), pull.z);
                        e.hurtMarked = true;
                    }
                }
                sl.playSound(null, caster.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.6f, 1.5f);
            }
            case "aguamenti" -> {
                boolean nether = sl.dimensionType().ultraWarm();
                if (caster.isShiftKeyDown()) {
                    caster.clearFire();
                    sl.sendParticles(ParticleTypes.SPLASH, caster.getX(), caster.getY() + 1.0, caster.getZ(), 24, 0.4, 0.5, 0.4, 0.1);
                } else if (target != null) {
                    target.clearFire();
                    target.getPersistentData().putLong("WITCWetUntil", sl.getGameTime() + 200L);
                    target.hurt(sl.damageSources().indirectMagic(caster, caster), 3.0f * powerMult);
                    sl.sendParticles(ParticleTypes.SPLASH, target.getX(), target.getY() + 1.0, target.getZ(), 28, 0.4, 0.5, 0.4, 0.1);
                } else if (blockHit.getType() == HitResult.Type.BLOCK) {
                    BlockPos placePos = blockHit.getBlockPos().relative(blockHit.getDirection());
                    if (!nether || grade >= 3) {
                        BlockState waterFlow = Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 1);
                        if (sl.getBlockState(placePos).is(Blocks.FIRE) || sl.getBlockState(placePos).isAir() || sl.getBlockState(placePos).canBeReplaced()) {
                            sl.setBlockAndUpdate(placePos, sl.getBlockState(placePos).is(Blocks.FIRE) ? Blocks.AIR.defaultBlockState() : waterFlow);
                        }
                        if (grade >= 2 && !nether) {
                            for (BlockPos adj : List.of(placePos.north(), placePos.south(), placePos.east(), placePos.west(), placePos.above(), placePos.below())) {
                                BlockState st = sl.getBlockState(adj);
                                if (st.is(Blocks.FIRE)) sl.removeBlock(adj, false);
                                else if (st.isAir()) sl.setBlockAndUpdate(adj, waterFlow);
                            }
                        }
                    } else if (sl.getBlockState(placePos).is(Blocks.FIRE)) {
                        sl.removeBlock(placePos, false);
                    } else {
                        sl.sendParticles(ParticleTypes.CLOUD, placePos.getX() + 0.5, placePos.getY() + 0.5, placePos.getZ() + 0.5, 10, 0.2, 0.2, 0.2, 0.02);
                    }
                }
                sl.playSound(null, caster.blockPosition(), SoundEvents.BUCKET_EMPTY, SoundSource.PLAYERS, 0.9f, 1.2f);
            }
            case "incendio" -> {
                if (caster.isShiftKeyDown()) {
                    int radius = Math.min(3, Math.max(1, grade));
                    BlockPos cp = caster.blockPosition();
                    for (int dx = -radius; dx <= radius; dx++) {
                        for (int dz = -radius; dz <= radius; dz++) {
                            if (Math.abs(dx) != radius && Math.abs(dz) != radius) continue;
                            for (int dy = -1; dy <= 1; dy++) {
                                BlockPos fp = cp.offset(dx, dy, dz);
                                if (sl.getBlockState(fp).isAir() && sl.getBlockState(fp.below()).isSolid()) {
                                    sl.setBlockAndUpdate(fp, Blocks.FIRE.defaultBlockState());
                                    break;
                                }
                            }
                        }
                    }
                    sl.sendParticles(ParticleTypes.FLAME, caster.getX(), caster.getY() + 0.8, caster.getZ(), 32, radius * 0.5, 0.3, radius * 0.5, 0.04);
                } else if (target != null) {
                    target.setSecondsOnFire(4 + grade * 3);
                    target.hurt(sl.damageSources().indirectMagic(caster, caster), 5.5f * powerMult);
                    sl.sendParticles(grade >= 3 ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.FLAME,
                            target.getX(), target.getY() + 1.0, target.getZ(), 25, 0.4, 0.6, 0.4, 0.05);
                } else if (blockHit.getType() == HitResult.Type.BLOCK) {
                    BlockPos firePos = blockHit.getBlockPos().relative(blockHit.getDirection());
                    if (sl.getBlockState(firePos).isAir()) {
                        sl.setBlockAndUpdate(firePos, Blocks.FIRE.defaultBlockState());
                    }
                }
                sl.playSound(null, caster.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.9f, 1.1f);
            }
            case "glacius" -> {
                int baseMelt = 160 + grade * 80;
                BlockPos envCenter;
                if (target != null) {
                    target.clearFire();
                    boolean wetCombo = target.getPersistentData().getLong("WITCWetUntil") > sl.getGameTime();
                    if (wetCombo) {
                        // SPELL WEAVING COMBO: Aguamenti + Glacius -> Absolute Frost Prison AoE!
                        target.getPersistentData().remove("WITCWetUntil");
                        for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(target.blockPosition()).inflate(4.0), e -> e != caster)) {
                            e.addEffect(new MobEffectInstance(ModEffects.ROOTED.get(), 120 + durBonus, 1));
                            e.addEffect(new MobEffectInstance(ModEffects.BRITTLE.get(), 160, 1));
                            e.setTicksFrozen(300);
                            e.hurt(sl.damageSources().freeze(), 9.0f * powerMult);
                        }
                        caster.displayClientMessage(Component.literal("❄ ¡COMBO DE SIMBOLOGÍA: Prisión de Escarcha Absoluta!")
                                .withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD), true);
                    } else {
                        int debuffDur = 160 + grade * 60 + durBonus;
                        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, debuffDur, 2 + grade));
                        target.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, debuffDur, 1 + grade));
                        target.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, debuffDur, Math.min(2, grade)));
                        target.setTicksFrozen(220);
                        target.hurt(sl.damageSources().freeze(), (4.0f + (grade - 1) * 2.5f) * powerMult);
                    }
                    // Temporary 3x3 ice encasement around target (exact 1.7.10 signature)
                    BlockPos tp = target.blockPosition();
                    int height = Math.max(2, (int) Math.ceil(target.getBbHeight()));
                    for (int dx = -1; dx <= 1; dx++) {
                        for (int dz = -1; dz <= 1; dz++) {
                            for (int dy = 0; dy <= height; dy++) {
                                placeTemporaryGlacius(sl, tp.offset(dx, dy, dz), Blocks.ICE.defaultBlockState(), baseMelt + sl.random.nextInt(60));
                            }
                        }
                    }
                    envCenter = tp;
                    sl.sendParticles(ParticleTypes.SNOWFLAKE, target.getX(), target.getY() + 1.0, target.getZ(), 30, 0.8, 0.8, 0.8, 0.05);
                } else {
                    envCenter = blockHit.getType() == HitResult.Type.BLOCK ? blockHit.getBlockPos() : caster.blockPosition();
                }
                int envRadius = Math.min(6, 2 + grade);
                for (int dx = -envRadius; dx <= envRadius; dx++) {
                    for (int dy = -2; dy <= 2; dy++) {
                        for (int dz = -envRadius; dz <= envRadius; dz++) {
                            BlockPos bp = envCenter.offset(dx, dy, dz);
                            BlockState st = sl.getBlockState(bp);
                            if (st.is(Blocks.WATER)) {
                                placeTemporaryGlacius(sl, bp, Blocks.ICE.defaultBlockState(), baseMelt + sl.random.nextInt(80));
                            } else if (st.is(Blocks.LAVA)) {
                                sl.setBlockAndUpdate(bp, Blocks.COBBLESTONE.defaultBlockState());
                            } else if (st.is(Blocks.FIRE)) {
                                sl.removeBlock(bp, false);
                            } else if (dy == 0 && st.isAir() && sl.getBlockState(bp.below()).isSolid()
                                    && (dx * dx + dz * dz <= envRadius * envRadius) && sl.random.nextInt(2) == 0) {
                                placeTemporaryGlacius(sl, bp, Blocks.SNOW.defaultBlockState(), baseMelt + 40 + sl.random.nextInt(80));
                            }
                        }
                    }
                }
                sl.playSound(null, envCenter, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.9f, 1.3f);
            }
            case "alohomora" -> {
                if (blockHit.getType() == HitResult.Type.BLOCK) {
                    BlockPos bp = blockHit.getBlockPos();
                    BlockState st = sl.getBlockState(bp);
                    if (st.getBlock() instanceof DoorBlock door) {
                        door.setOpen(caster, sl, st, bp, !st.getValue(DoorBlock.OPEN));
                        sl.playSound(null, bp, SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 1.0f, 1.2f);
                    } else if (st.getBlock() instanceof TrapDoorBlock) {
                        sl.setBlockAndUpdate(bp, st.cycle(TrapDoorBlock.OPEN));
                        sl.playSound(null, bp, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 1.0f, 1.2f);
                    }
                }
            }
            case "reparo" -> {
                int mend = 12 * grade;
                repairStack(caster.getOffhandItem(), mend);
                for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                    repairStack(caster.getItemBySlot(slot), mend / 2);
                }
                sl.playSound(null, caster.blockPosition(), SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.5f, 1.6f);
            }
            case "flipendo" -> {
                if (target != null) {
                    boolean leviosaCombo = target.hasEffect(MobEffects.LEVITATION);
                    Vec3 dir = caster.getLookAngle().normalize();
                    if (leviosaCombo) {
                        // SPELL WEAVING COMBO: Leviosa + Flipendo -> Telekinetic Catapult!
                        target.removeEffect(MobEffects.LEVITATION);
                        target.setDeltaMovement(dir.x * 2.6, 0.55, dir.z * 2.6);
                        target.hurtMarked = true;
                        target.hurt(sl.damageSources().indirectMagic(caster, caster), 11.5f * powerMult);
                        caster.displayClientMessage(Component.literal("💫 ¡COMBO DE SIMBOLOGÍA: Catapulta Telequinética!")
                                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), true);
                    } else {
                        target.setDeltaMovement(dir.x * (1.2 + grade * 0.35), 0.4, dir.z * (1.2 + grade * 0.35));
                        target.hurtMarked = true;
                        target.hurt(sl.damageSources().indirectMagic(caster, caster), 4.5f * powerMult);
                    }
                    if (grade >= 3) {
                        for (LivingEntity extra : sl.getEntitiesOfClass(LivingEntity.class, new AABB(target.blockPosition()).inflate(3.0), e -> e != caster && e != target)) {
                            extra.setDeltaMovement(dir.x * 1.1, 0.35, dir.z * 1.1);
                            extra.hurtMarked = true;
                        }
                    }
                }
                sl.playSound(null, caster.blockPosition(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, SoundSource.PLAYERS, 1.0f, 1.2f);
            }
            case "protego" -> {
                int ticks = 120 + grade * 60 + durBonus;
                // Exact 1.7.10 physical barrier wall perpendicular to look direction (InfusionLight.placeBarrierShield)
                Vec3 look = caster.getLookAngle();
                BlockPos center = caster.blockPosition().offset(
                        (int) Math.round(look.x * 2.5), 0, (int) Math.round(look.z * 2.5));
                net.minecraft.core.Direction right = caster.getDirection().getClockWise();
                for (int w = -1; w <= 1; w++) {
                    for (int h = 0; h < 3; h++) {
                        com.brianchirinos.witcheryexpansion.block.LightBridgeBlock.placeTemporary(
                                sl, center.relative(right, w).above(h), ticks);
                    }
                }
                caster.getPersistentData().putLong("WITCProtegoUntil", sl.getGameTime() + ticks);
                caster.getPersistentData().putInt("WITCProtegoGrade", grade);
                caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, Math.min(ticks, 160), grade >= 3 ? 2 : 1));
                sl.sendParticles(ParticleTypes.END_ROD, center.getX() + 0.5, center.getY() + 1.5, center.getZ() + 0.5, 24, 0.8, 0.8, 0.8, 0.04);
                sl.playSound(null, center, SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1.0f, 1.35f);
            }
            case "expelliarmus" -> {
                if (target != null) {
                    if (target instanceof RivalWitchEntity rival && rival.isShieldActive()) {
                        triggerPrioriIncantatem(caster, rival, data, powerMult);
                    } else {
                        ItemStack held = target.getMainHandItem();
                        if (!held.isEmpty() && target instanceof Mob mob) {
                            sl.addFreshEntity(new ItemEntity(sl, mob.getX(), mob.getY() + 1.0, mob.getZ(), held.copy()));
                            mob.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
                        } else if (target instanceof ServerPlayer enemyPlayer && !held.isEmpty()) {
                            enemyPlayer.getCooldowns().addCooldown(held.getItem(), 80);
                        }
                        target.hurt(sl.damageSources().indirectMagic(caster, caster), 5.0f * powerMult);
                    }
                }
                sl.playSound(null, caster.blockPosition(), SoundEvents.TRIDENT_RETURN, SoundSource.PLAYERS, 1.0f, 1.3f);
            }
            case "leviosa" -> {
                if (target != null) {
                    target.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 70 + grade * 25 + durBonus, 1));
                    SupremeWitchSavedData.completeWonder(caster, SevenWonder.TELEKINESIS);
                }
                sl.playSound(null, caster.blockPosition(), SoundEvents.ALLAY_AMBIENT_WITHOUT_ITEM, SoundSource.PLAYERS, 0.9f, 1.2f);
            }
            case "impedimenta" -> {
                if (target != null) {
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100 + durBonus, 2 + grade));
                    target.setDeltaMovement(Vec3.ZERO);
                    target.hurtMarked = true;
                }
            }
            case "silencio" -> {
                if (target != null) {
                    target.addEffect(new MobEffectInstance(ModEffects.SILENCE.get(), 140 + grade * 40 + durBonus, 0));
                    target.hurt(sl.damageSources().indirectMagic(caster, caster), 3.5f * powerMult);
                }
            }
            case "petrificus" -> {
                if (target != null) {
                    int rootDur = 140 * grade + durBonus;
                    int blindDur = 100 * grade + durBonus;
                    applyPetrificus(sl, target, rootDur, blindDur);
                    if (grade >= 2) {
                        double r = (grade - 1) * 2.5;
                        for (LivingEntity nearby : sl.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(r), e -> e != caster && e != target)) {
                            applyPetrificus(sl, nearby, rootDur, blindDur);
                        }
                    }
                }
            }
            case "finite" -> {
                if (target != null && !caster.isShiftKeyDown()) {
                    // Strip positive buffs from enemy
                    List<MobEffectInstance> toStrip = target.getActiveEffects().stream()
                            .filter(e -> e.getEffect().isBeneficial()).toList();
                    for (MobEffectInstance e : toStrip) target.removeEffect(e.getEffect());
                } else {
                    // Cleanse negative effects & temporary polymorph from self
                    List<MobEffectInstance> neg = caster.getActiveEffects().stream()
                            .filter(e -> !e.getEffect().isBeneficial()).toList();
                    for (MobEffectInstance e : neg) caster.removeEffect(e.getEffect());
                    caster.removeEffect(ModEffects.POLYMORPH.get());
                }
                sl.playSound(null, caster.blockPosition(), SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.45f, 1.5f);
            }
            case "orchideous" -> {
                BlockPos center = target != null ? target.blockPosition() : blockHit.getBlockPos();
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(center).inflate(3.0), e -> e != caster)) {
                    e.addEffect(new MobEffectInstance(ModEffects.ROOTED.get(), 100 + durBonus, grade - 1));
                    e.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 0));
                    e.hurt(sl.damageSources().thorns(caster), 4.5f * powerMult);
                }
                sl.sendParticles(ParticleTypes.SPORE_BLOSSOM_AIR, center.getX() + 0.5, center.getY() + 1.0, center.getZ() + 0.5, 30, 1.5, 0.8, 1.5, 0.03);
            }
            case "avis" -> {
                if (target != null) {
                    target.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 100 + durBonus, 0));
                    target.hurt(sl.damageSources().indirectMagic(caster, caster), 5.0f * powerMult);
                    sl.sendParticles(ParticleTypes.SMOKE, target.getX(), target.getY() + 1.3, target.getZ(), 24, 0.5, 0.5, 0.5, 0.05);
                }
                sl.playSound(null, caster.blockPosition(), SoundEvents.PARROT_IMITATE_PHANTOM, SoundSource.PLAYERS, 1.0f, 0.9f);
            }
            case "portus_traslador" -> {
                String dimId = sl.dimension().location().toString();
                double tx = caster.getX(), ty = caster.getY(), tz = caster.getZ();
                BlockPos hitPos = blockHit.getBlockPos();
                if (com.brianchirinos.witcheryexpansion.integration.WitcheryCompat.isChaliceBlock(sl.getBlockState(hitPos))) {
                    com.brianchirinos.witcheryexpansion.world.LegacyWorldSavedData.get(sl)
                            .setChalicePortkey(dimId, hitPos, dimId, tx, ty, tz);
                    sl.sendParticles(ParticleTypes.PORTAL, hitPos.getX() + 0.5, hitPos.getY() + 0.6, hitPos.getZ() + 0.5, 28, 0.35, 0.45, 0.35, 0.2);
                    sl.playSound(null, hitPos, SoundEvents.PLAYER_LEVELUP, SoundSource.BLOCKS, 0.9f, 1.25f);
                    caster.displayClientMessage(Component.literal("✦ [Portus Traslador] ¡El Cáliz ha sido transformado en un Traslador vinculado a tu posición!")
                            .withStyle(ChatFormatting.GOLD), true);
                } else {
                    ItemStack pk = new ItemStack(com.brianchirinos.witcheryexpansion.item.ModItems.PORTKEY.get());
                    var t = pk.getOrCreateTag();
                    t.putString("TargetDim", dimId);
                    t.putDouble("TX", tx);
                    t.putDouble("TY", ty);
                    t.putDouble("TZ", tz);
                    sl.addFreshEntity(new ItemEntity(sl, tx, ty + 0.5, tz, pk));
                    sl.playSound(null, caster.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.8f, 1.25f);
                    caster.displayClientMessage(Component.literal("✦ [Portus Traslador] Has conjurado un Traslador ligado a este lugar.")
                            .withStyle(ChatFormatting.AQUA), true);
                }
            }
            case "sectumsempra" -> {
                if (target != null) {
                    target.hurt(sl.damageSources().indirectMagic(caster, caster), 10.5f * powerMult);
                    target.addEffect(new MobEffectInstance(ModEffects.FRAILTY.get(), 200 + durBonus, 1));
                    target.addEffect(new MobEffectInstance(MobEffects.WITHER, 120, 1));
                }
                sl.playSound(null, caster.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0f, 0.7f);
            }
            case "morsmordre" -> {
                sl.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, caster.getX(), caster.getY() + 8.0, caster.getZ(), 90, 2.5, 2.0, 2.5, 0.15);
                sl.playSound(null, caster.blockPosition(), SoundEvents.WITHER_AMBIENT, SoundSource.PLAYERS, 1.2f, 0.65f);
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(caster.blockPosition()).inflate(24.0), e -> e != caster)) {
                    e.addEffect(new MobEffectInstance(ModEffects.FRAILTY.get(), 300, 0));
                    e.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 300, 0));
                }
            }
            case "crucio" -> {
                if (target != null) {
                    target.addEffect(new MobEffectInstance(ModEffects.ETHEREAL_CHAINS.get(), 120 + durBonus, 1));
                    target.addEffect(new MobEffectInstance(ModEffects.FRAILTY.get(), 160, 1));
                    target.hurt(sl.damageSources().indirectMagic(caster, caster), 8.0f * powerMult);
                    SupremeWitchSavedData.completeWonder(caster, SevenWonder.CONCILIUM);
                }
            }
            case "imperio" -> {
                if (target != null) {
                    target.addEffect(new MobEffectInstance(ModEffects.MARIONETTE.get(), 300 + durBonus, 0));
                    if (target instanceof Mob mob) {
                        List<Mob> others = sl.getEntitiesOfClass(Mob.class, new AABB(mob.blockPosition()).inflate(16.0), m -> m != mob);
                        if (!others.isEmpty()) {
                            mob.setTarget(others.get(0));
                        }
                    }
                    SupremeWitchSavedData.completeWonder(caster, SevenWonder.CONCILIUM);
                }
            }
            case "avada_kedavra" -> {
                sl.playSound(null, caster.blockPosition(), SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 0.9f, 1.25f);
                if (target != null) {
                    // Check for Priori Incantatem clash against Rival Matriarch or Protego user!
                    if (target instanceof RivalWitchEntity rival && (rival.isMatriarch() || rival.isShieldActive())) {
                        triggerPrioriIncantatem(caster, rival, data, powerMult * 1.4f);
                    } else if (target instanceof ServerPlayer duelTarget
                            && duelTarget.getPersistentData().getLong("WITCProtegoUntil") > sl.getGameTime()) {
                        triggerPlayerBeamClash(caster, duelTarget, data);
                    } else {
                        float lethalDmg = target.getMaxHealth() <= 80.0f ? 200.0f : 38.0f * powerMult;
                        target.hurt(sl.damageSources().indirectMagic(caster, caster), lethalDmg);
                        sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, target.getX(), target.getY() + 1.0, target.getZ(), 45, 0.6, 0.8, 0.6, 0.15);
                    }
                }
            }
            // --- NEW CHARMS ---
            case "episkey" -> {
                LivingEntity healTarget = (target != null && !caster.isShiftKeyDown()) ? target : caster;
                healTarget.heal(6.0f * powerMult);
                healTarget.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 160 + grade * 60 + durBonus, grade >= 3 ? 1 : 0));
                sl.sendParticles(ParticleTypes.HEART, healTarget.getX(), healTarget.getY() + 1.2, healTarget.getZ(), 8, 0.4, 0.4, 0.4, 0.02);
                sl.playSound(null, healTarget.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8f, 1.3f);
            }
            case "ennervate" -> {
                LivingEntity rev = (target != null && !caster.isShiftKeyDown()) ? target : caster;
                rev.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
                rev.removeEffect(MobEffects.WEAKNESS);
                rev.removeEffect(ModEffects.ROOTED.get());
                rev.removeEffect(ModEffects.ETHEREAL_CHAINS.get());
                rev.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200 + durBonus, 0));
                rev.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 200 + durBonus, 0));
                sl.playSound(null, rev.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9f, 1.3f);
            }
            case "herbivicus" -> {
                BlockPos center = blockHit.getType() == HitResult.Type.BLOCK ? blockHit.getBlockPos() : caster.blockPosition();
                int r = 3 + grade;
                int grown = 0;
                for (BlockPos p : BlockPos.betweenClosed(center.offset(-r, -1, -r), center.offset(r, 1, r))) {
                    BlockState st = sl.getBlockState(p);
                    if (st.getBlock() instanceof net.minecraft.world.level.block.BonemealableBlock bm
                            && bm.isValidBonemealTarget(sl, p, st, false)) {
                        if (bm.isBonemealSuccess(sl, sl.random, p, st)) {
                            bm.performBonemeal(sl, sl.random, p, st);
                            sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX() + 0.5, p.getY() + 0.6, p.getZ() + 0.5, 4, 0.2, 0.2, 0.2, 0.02);
                            grown++;
                        }
                    }
                }
                caster.displayClientMessage(Component.literal("✿ Herbivicus hizo florecer " + grown + " planta(s).").withStyle(ChatFormatting.GREEN), true);
            }
            case "defodio" -> {
                if (blockHit.getType() == HitResult.Type.BLOCK) {
                    BlockPos c = blockHit.getBlockPos();
                    for (BlockPos p : BlockPos.betweenClosed(c.offset(-1, -1, -1), c.offset(1, 1, 1))) {
                        BlockState st = sl.getBlockState(p);
                        if (st.isAir() || !st.getFluidState().isEmpty() || sl.getBlockEntity(p) != null) continue;
                        float hardness = st.getDestroySpeed(sl, p);
                        boolean excavatable = st.is(net.minecraft.tags.BlockTags.MINEABLE_WITH_PICKAXE)
                                || st.is(net.minecraft.tags.BlockTags.MINEABLE_WITH_SHOVEL)
                                || st.is(Blocks.ICE) || st.is(Blocks.PACKED_ICE) || st.is(Blocks.BLUE_ICE) || st.is(Blocks.SNOW_BLOCK);
                        if (excavatable && hardness >= 0f && hardness <= 6.0f) {
                            sl.destroyBlock(p, true, caster);
                        }
                    }
                    sl.playSound(null, c, SoundEvents.STONE_BREAK, SoundSource.BLOCKS, 1.0f, 0.85f);
                }
            }
            case "cave_inimicum" -> {
                if (blockHit.getType() == HitResult.Type.BLOCK) {
                    BlockPos c = blockHit.getBlockPos();
                    int r = Math.min(2, grade);
                    for (BlockPos p : BlockPos.betweenClosed(c.offset(-r, -1, -r), c.offset(r, 1, r))) {
                        BlockState st = sl.getBlockState(p);
                        if (st.is(Blocks.DIRT) || st.is(Blocks.GRASS_BLOCK) || st.is(Blocks.MYCELIUM)
                                || st.is(Blocks.COBBLESTONE) || st.is(Blocks.SAND)) {
                            sl.setBlockAndUpdate(p, Blocks.STONE.defaultBlockState());
                        } else if (st.is(net.minecraft.tags.BlockTags.PLANKS)) {
                            sl.setBlockAndUpdate(p, Blocks.STONE_BRICKS.defaultBlockState());
                        }
                    }
                    sl.playSound(null, c, SoundEvents.STONE_PLACE, SoundSource.BLOCKS, 1.0f, 0.85f);
                }
            }
            case "flagrate" -> {
                if (blockHit.getType() == HitResult.Type.BLOCK
                        && com.brianchirinos.witcheryexpansion.integration.WitcheryCompat.placeWitcheryGlyph(
                                sl, blockHit.getBlockPos(), blockHit.getDirection(), "witchery:circleglyphinfernal")) {
                    sl.playSound(null, blockHit.getBlockPos(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.8f, 0.9f);
                } else {
                    sl.playSound(null, caster.blockPosition(), SoundEvents.NOTE_BLOCK_SNARE.value(), SoundSource.PLAYERS, 0.5f, 1.0f);
                }
            }
            case "flagrate_ritualis" -> {
                if (blockHit.getType() == HitResult.Type.BLOCK
                        && com.brianchirinos.witcheryexpansion.integration.WitcheryCompat.placeWitcheryGlyph(
                                sl, blockHit.getBlockPos(), blockHit.getDirection(), "witchery:circleglyphritual")) {
                    sl.playSound(null, blockHit.getBlockPos(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.8f, 1.15f);
                } else {
                    sl.playSound(null, caster.blockPosition(), SoundEvents.NOTE_BLOCK_SNARE.value(), SoundSource.PLAYERS, 0.5f, 1.0f);
                }
            }
            case "flagrate_aureus" -> {
                if (blockHit.getType() == HitResult.Type.BLOCK
                        && com.brianchirinos.witcheryexpansion.integration.WitcheryCompat.placeWitcheryGlyph(
                                sl, blockHit.getBlockPos(), blockHit.getDirection(), "witchery:circle")) {
                    sl.playSound(null, blockHit.getBlockPos(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.8f, 1.35f);
                } else {
                    sl.playSound(null, caster.blockPosition(), SoundEvents.NOTE_BLOCK_SNARE.value(), SoundSource.PLAYERS, 0.5f, 1.0f);
                }
            }
            case "flagrate_alibi" -> {
                if (blockHit.getType() == HitResult.Type.BLOCK
                        && com.brianchirinos.witcheryexpansion.integration.WitcheryCompat.placeWitcheryGlyph(
                                sl, blockHit.getBlockPos(), blockHit.getDirection(), "witchery:circleglyphotherwhere")) {
                    sl.playSound(null, blockHit.getBlockPos(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.8f, 1.05f);
                } else {
                    sl.playSound(null, caster.blockPosition(), SoundEvents.NOTE_BLOCK_SNARE.value(), SoundSource.PLAYERS, 0.5f, 1.0f);
                }
            }
            case "revelio_potionis" -> {
                int revealed = 0;
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(caster.blockPosition()).inflate(10.0), e -> e != caster)) {
                    if (e.hasEffect(MobEffects.INVISIBILITY)) {
                        e.removeEffect(MobEffects.INVISIBILITY);
                        revealed++;
                    }
                    e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 300, 0));
                }
                sl.playSound(null, caster.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 0.9f, 1.3f);
                caster.displayClientMessage(Component.literal("✦ Revelio Potionis reveló " + revealed + " sombra(s).").withStyle(ChatFormatting.AQUA), true);
            }
            case "ictus" -> {
                if (target != null) {
                    target.hurt(sl.damageSources().indirectMagic(caster, caster), (3.0f + (grade - 1) * 2.5f) * powerMult);
                    target.stopUsingItem();
                    if (target instanceof ServerPlayer tp) {
                        MagicDataProvider.get(tp).ifPresent(td -> {
                            td.consumeInfusionEnergy(25f);
                            ModNetwork.syncToClient(tp);
                        });
                    }
                    sl.playSound(null, target.blockPosition(), SoundEvents.LIGHTNING_BOLT_IMPACT, SoundSource.PLAYERS, 0.7f, 1.6f);
                }
            }
            case "geminio" -> {
                double r = 3.0 + (grade - 1);
                Vec3 center = blockHit.getType() == HitResult.Type.BLOCK ? blockHit.getLocation() : caster.position();
                boolean duplicated = false;
                for (ItemEntity item : sl.getEntitiesOfClass(ItemEntity.class, new AABB(BlockPos.containing(center)).inflate(r))) {
                    ItemStack st = item.getItem();
                    if (st.isEmpty() || !isSafeToDuplicate(st)) continue;
                    ItemStack copy = st.copyWithCount(1);
                    ItemEntity dupe = new ItemEntity(sl, item.getX(), item.getY() + 0.2, item.getZ(), copy);
                    dupe.setPickUpDelay(10);
                    sl.addFreshEntity(dupe);
                    sl.playSound(null, item.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.8f, 1.2f);
                    sl.sendParticles(ParticleTypes.ENCHANT, item.getX(), item.getY() + 0.3, item.getZ(), 14, 0.2, 0.2, 0.2, 0.1);
                    duplicated = true;
                    break;
                }
                if (!duplicated) {
                    sl.playSound(null, caster.blockPosition(), SoundEvents.NOTE_BLOCK_SNARE.value(), SoundSource.PLAYERS, 0.5f, 1.0f);
                }
            }
            case "leonard_1" -> {
                if (com.brianchirinos.witcheryexpansion.integration.LeonardsUrnBridge.tryFireUrnSlot(caster, 0)) break;
                BlockPos center = target != null ? target.blockPosition() : blockHit.getBlockPos();
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(center).inflate(4.0), e -> e != caster)) {
                    e.setSecondsOnFire(6 + grade * 2);
                    e.hurt(sl.damageSources().indirectMagic(caster, caster), 8.0f * powerMult);
                }
                sl.sendParticles(ParticleTypes.FLAME, center.getX() + 0.5, center.getY() + 1.0, center.getZ() + 0.5, 40, 1.5, 0.8, 1.5, 0.08);
            }
            case "leonard_2" -> {
                if (com.brianchirinos.witcheryexpansion.integration.LeonardsUrnBridge.tryFireUrnSlot(caster, 1)) break;
                BlockPos center = target != null ? target.blockPosition() : blockHit.getBlockPos();
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(center).inflate(4.0), e -> e != caster)) {
                    e.addEffect(new MobEffectInstance(ModEffects.ETHEREAL_CHAINS.get(), 140 + durBonus, 1));
                    e.addEffect(new MobEffectInstance(ModEffects.BRITTLE.get(), 160, 1));
                }
            }
            case "leonard_3" -> {
                if (com.brianchirinos.witcheryexpansion.integration.LeonardsUrnBridge.tryFireUrnSlot(caster, 2)) break;
                caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200 + durBonus, 1));
                caster.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 200 + durBonus, 0));
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(caster.blockPosition()).inflate(4.5), e -> e != caster)) {
                    Vec3 push = e.position().subtract(caster.position()).normalize().scale(1.35);
                    e.setDeltaMovement(push.x, 0.35, push.z);
                    e.hurtMarked = true;
                }
            }
            case "leonard_4" -> {
                if (com.brianchirinos.witcheryexpansion.integration.LeonardsUrnBridge.tryFireUrnSlot(caster, 3)) break;
                if (target != null) {
                    float dmg = 9.0f * powerMult;
                    target.hurt(sl.damageSources().indirectMagic(caster, caster), dmg);
                    caster.heal(dmg * 0.45f);
                    data.addInfusionEnergy(15f);
                }
            }
            case "colloportus" -> {
                if (blockHit.getType() == HitResult.Type.BLOCK) {
                    BlockPos bp = blockHit.getBlockPos();
                    BlockState st = sl.getBlockState(bp);
                    if (st.getBlock() instanceof DoorBlock door && st.getValue(DoorBlock.OPEN)) {
                        door.setOpen(caster, sl, st, bp, false);
                        sl.playSound(null, bp, SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 1.0f, 0.9f);
                    } else if (st.getBlock() instanceof TrapDoorBlock && st.getValue(TrapDoorBlock.OPEN)) {
                        sl.setBlockAndUpdate(bp, st.setValue(TrapDoorBlock.OPEN, false));
                        sl.playSound(null, bp, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundSource.BLOCKS, 1.0f, 0.9f);
                    }
                }
            }
            case "meteolojinx" -> {
                sl.setWeatherParameters(6000, 0, false, false);
                sl.playSound(null, caster.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.7f, 1.4f);
                caster.sendSystemMessage(Component.literal("☀ [Meteolojinx Recanto] Los cielos se despejan.").withStyle(ChatFormatting.YELLOW));
            }
            case "impervius" -> {
                caster.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 1200 + durBonus, 0));
                caster.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 600 + durBonus, 0));
                caster.clearFire();
                sl.sendParticles(ParticleTypes.SPLASH, caster.getX(), caster.getY() + 1.0, caster.getZ(), 18, 0.4, 0.6, 0.4, 0.05);
            }
            case "fumos" -> {
                sl.sendParticles(ParticleTypes.LARGE_SMOKE, caster.getX(), caster.getY() + 1.0, caster.getZ(), 65, 2.0, 1.0, 2.0, 0.04);
                caster.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 140 + durBonus, 0));
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(caster.blockPosition()).inflate(6.0), e -> e != caster)) {
                    e.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 140 + durBonus, 0));
                }
                sl.playSound(null, caster.blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.PLAYERS, 0.9f, 0.6f);
            }
            case "vermillious" -> {
                Vec3 p = caster.getEyePosition().add(caster.getLookAngle().scale(4.0));
                sl.sendParticles(ParticleTypes.FLAME, p.x, p.y, p.z, 45, 0.6, 1.6, 0.6, 0.08);
                sl.sendParticles(ParticleTypes.LAVA, p.x, p.y + 1.0, p.z, 18, 0.5, 1.0, 0.5, 0.1);
                sl.playSound(null, BlockPos.containing(p), SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.PLAYERS, 1.0f, 1.1f);
            }
            case "revelio" -> {
                caster.addEffect(new MobEffectInstance(ModEffects.SPECTRAL_SIGHT.get(), 600 + durBonus, 0));
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(caster.blockPosition()).inflate(32.0), e -> e != caster)) {
                    e.removeEffect(MobEffects.INVISIBILITY);
                    e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 400, 0));
                }
                sl.playSound(null, caster.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0f, 1.4f);
            }
            // --- NEW DUELING ---
            case "stupefy" -> {
                if (target != null) {
                    target.hurt(sl.damageSources().indirectMagic(caster, caster), 7.5f * powerMult);
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120 + durBonus, 2));
                    target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0));
                    Vec3 kb = caster.getLookAngle().normalize().scale(1.1);
                    target.setDeltaMovement(kb.x, 0.35, kb.z);
                    target.hurtMarked = true;
                }
            }
            case "confundus" -> {
                if (target != null) {
                    target.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 200 + durBonus, 1));
                    target.addEffect(new MobEffectInstance(ModEffects.PACIFIED.get(), 180 + durBonus, 0));
                    if (target instanceof Mob mob) mob.setTarget(null);
                }
            }
            case "bombarda", "bombarda_maxima" -> {
                boolean max = "bombarda_maxima".equals(spell.id());
                Vec3 center = target != null ? target.position() : blockHit.getLocation();
                float rad = max ? 5.5f : 3.5f;
                float dmg = (max ? 15.0f : 9.0f) * powerMult;
                sl.sendParticles(max ? ParticleTypes.EXPLOSION_EMITTER : ParticleTypes.EXPLOSION,
                        center.x, center.y + 0.5, center.z, max ? 3 : 6, 1.0, 0.6, 1.0, 0.05);
                sl.playSound(null, BlockPos.containing(center), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 1.0f, max ? 0.75f : 1.0f);
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(BlockPos.containing(center)).inflate(rad), e -> e != caster)) {
                    e.hurt(sl.damageSources().indirectMagic(caster, caster), dmg);
                    Vec3 push = e.position().subtract(center).normalize().scale(max ? 1.6 : 1.0);
                    e.setDeltaMovement(push.x, 0.45, push.z);
                    e.hurtMarked = true;
                }
            }
            case "diffindo" -> {
                if (target != null) {
                    target.hurt(sl.damageSources().magic(), 8.5f * powerMult);
                    target.addEffect(new MobEffectInstance(ModEffects.FRAILTY.get(), 160 + durBonus, 0));
                    sl.playSound(null, target.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0f, 1.4f);
                }
            }
            case "reducto" -> {
                if (target != null) {
                    target.addEffect(new MobEffectInstance(ModEffects.BRITTLE.get(), 200 + durBonus, 1));
                    target.hurt(sl.damageSources().indirectMagic(caster, caster), 9.0f * powerMult);
                } else if (blockHit.getType() == HitResult.Type.BLOCK) {
                    BlockPos bp = blockHit.getBlockPos();
                    BlockState st = sl.getBlockState(bp);
                    if (!st.isAir() && st.getDestroySpeed(sl, bp) >= 0f && st.getDestroySpeed(sl, bp) <= 4.0f) {
                        sl.destroyBlock(bp, true, caster);
                    }
                }
            }
            case "expulso" -> {
                Vec3 c = caster.position();
                sl.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y + 1.0, c.z, 8, 1.2, 0.5, 1.2, 0.05);
                sl.playSound(null, caster.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.9f, 1.2f);
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(caster.blockPosition()).inflate(6.0), e -> e != caster)) {
                    Vec3 dir = e.position().subtract(c).normalize().scale(1.9);
                    e.setDeltaMovement(dir.x, 0.55, dir.z);
                    e.hurtMarked = true;
                    e.hurt(sl.damageSources().indirectMagic(caster, caster), 7.5f * powerMult);
                }
            }
            case "incarcerous" -> {
                if (target != null) {
                    target.addEffect(new MobEffectInstance(ModEffects.ETHEREAL_CHAINS.get(), 160 + grade * 40 + durBonus, 1));
                    target.addEffect(new MobEffectInstance(ModEffects.ROOTED.get(), 120 + durBonus, 1));
                    sl.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY() + 1.0, target.getZ(), 20, 0.4, 0.6, 0.4, 0.05);
                }
            }
            case "oppugno" -> {
                if (target != null) {
                    target.addEffect(new MobEffectInstance(ModEffects.PROVOKE.get(), 200 + durBonus, 0));
                    for (Mob mob : sl.getEntitiesOfClass(Mob.class, new AABB(target.blockPosition()).inflate(16.0), m -> m != target)) {
                        mob.setTarget(target);
                    }
                }
            }
            case "arania_exumai" -> {
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(caster.blockPosition()).inflate(10.0),
                        e -> e != caster && e.getMobType() == net.minecraft.world.entity.MobType.ARTHROPOD)) {
                    e.hurt(sl.damageSources().indirectMagic(caster, caster), 26.0f * powerMult);
                    Vec3 push = e.position().subtract(caster.position()).normalize().scale(1.4);
                    e.setDeltaMovement(push.x, 0.4, push.z);
                    e.hurtMarked = true;
                }
            }
            case "protego_maxima" -> {
                int t = 300 + grade * 120 + durBonus;
                // Exact 1.7.10 spherical temporary light dome (radius 4 shell)
                BlockPos center = caster.blockPosition().above();
                int radius = 4;
                for (int x = -radius; x <= radius; x++) {
                    for (int y = -radius; y <= radius; y++) {
                        for (int z = -radius; z <= radius; z++) {
                            double distSq = x * x + y * y + z * z;
                            if (distSq <= 14.44 && distSq >= 7.84) {
                                com.brianchirinos.witcheryexpansion.block.LightBridgeBlock.placeTemporary(
                                        sl, center.offset(x, y, z), t);
                            }
                        }
                    }
                }
                caster.getPersistentData().putLong("WITCProtegoUntil", sl.getGameTime() + t);
                caster.getPersistentData().putInt("WITCProtegoGrade", Math.max(3, grade));
                caster.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, Math.min(t, 240), 2));
                caster.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, Math.min(t, 240), 1));
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(caster.blockPosition()).inflate(5.0), e -> e != caster)) {
                    Vec3 push = e.position().subtract(caster.position()).normalize().scale(1.3);
                    e.setDeltaMovement(push.x, 0.35, push.z);
                    e.hurtMarked = true;
                }
                sl.sendParticles(ParticleTypes.END_ROD, caster.getX(), caster.getY() + 1.0, caster.getZ(), 50, 2.0, 1.0, 2.0, 0.05);
            }
            case "expecto_patronum" -> {
                List<MobEffectInstance> neg = caster.getActiveEffects().stream().filter(e -> !e.getEffect().isBeneficial()).toList();
                for (MobEffectInstance e : neg) caster.removeEffect(e.getEffect());
                sl.sendParticles(ParticleTypes.END_ROD, caster.getX(), caster.getY() + 1.2, caster.getZ(), 70, 2.5, 1.5, 2.5, 0.12);
                sl.playSound(null, caster.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 1.1f, 1.4f);
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(caster.blockPosition()).inflate(10.0), e -> e != caster)) {
                    if (e.getMobType() == net.minecraft.world.entity.MobType.UNDEAD) {
                        e.hurt(sl.damageSources().indirectMagic(caster, caster), 14.0f * powerMult);
                        e.setSecondsOnFire(5);
                    }
                    Vec3 push = e.position().subtract(caster.position()).normalize().scale(1.5);
                    e.setDeltaMovement(push.x, 0.45, push.z);
                    e.hurtMarked = true;
                }
            }
            // --- NEW TRANSFIGURATION ---
            case "apparition" -> {
                if (blockHit.getType() == HitResult.Type.BLOCK) {
                    BlockPos dest = blockHit.getBlockPos().relative(blockHit.getDirection());
                    if (sl.getBlockState(dest).isAir() && sl.getBlockState(dest.above()).isAir()) {
                        sl.sendParticles(ParticleTypes.SMOKE, caster.getX(), caster.getY() + 1.0, caster.getZ(), 25, 0.4, 0.8, 0.4, 0.05);
                        caster.teleportTo(dest.getX() + 0.5, dest.getY(), dest.getZ() + 0.5);
                        sl.sendParticles(ParticleTypes.SMOKE, caster.getX(), caster.getY() + 1.0, caster.getZ(), 25, 0.4, 0.8, 0.4, 0.05);
                        sl.playSound(null, dest, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.9f, 1.1f);
                    }
                }
            }
            case "toad_leap" -> {
                Vec3 dir = caster.getLookAngle().normalize();
                caster.setDeltaMovement(dir.x * 1.45, 0.95, dir.z * 1.45);
                caster.hurtMarked = true;
                caster.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 80, 0));
                sl.playSound(null, caster.blockPosition(), SoundEvents.FROG_LONG_JUMP, SoundSource.PLAYERS, 1.0f, 1.0f);
            }
            case "earth_pillar" -> {
                BlockPos base = (target != null ? target.blockPosition() : caster.blockPosition()).below();
                int h = 3 + grade;
                for (int dy = 1; dy <= h; dy++) {
                    BlockPos p = base.above(dy);
                    if (sl.getBlockState(p).isAir()) {
                        sl.setBlockAndUpdate(p, Blocks.DIRT.defaultBlockState());
                    }
                }
                if (target != null) {
                    target.teleportTo(target.getX(), base.getY() + h + 1.1, target.getZ());
                } else {
                    caster.teleportTo(caster.getX(), base.getY() + h + 1.1, caster.getZ());
                }
                sl.playSound(null, base, SoundEvents.GRAVEL_PLACE, SoundSource.BLOCKS, 1.0f, 0.8f);
            }
            case "smelt_ray" -> {
                ItemStack off = caster.getOffhandItem();
                if (!off.isEmpty()) {
                    var opt = sl.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.SMELTING,
                            new net.minecraft.world.SimpleContainer(off), sl);
                    if (opt.isPresent()) {
                        ItemStack res = opt.get().getResultItem(sl.registryAccess()).copy();
                        res.setCount(off.getCount());
                        caster.setItemSlot(EquipmentSlot.OFFHAND, res);
                        sl.playSound(null, caster.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.9f, 1.2f);
                    }
                } else if (blockHit.getType() == HitResult.Type.BLOCK) {
                    BlockPos bp = blockHit.getBlockPos();
                    ItemStack drop = new ItemStack(sl.getBlockState(bp).getBlock().asItem());
                    var opt = sl.getRecipeManager().getRecipeFor(net.minecraft.world.item.crafting.RecipeType.SMELTING,
                            new net.minecraft.world.SimpleContainer(drop), sl);
                    if (opt.isPresent()) {
                        sl.destroyBlock(bp, false, caster);
                        sl.addFreshEntity(new ItemEntity(sl, bp.getX() + 0.5, bp.getY() + 0.5, bp.getZ() + 0.5,
                                opt.get().getResultItem(sl.registryAccess()).copy()));
                    }
                }
            }
            case "excavation" -> {
                Vec3 eye = caster.getEyePosition();
                Vec3 look = caster.getLookAngle().normalize();
                for (int d = 1; d <= 5 + grade; d++) {
                    BlockPos bp = BlockPos.containing(eye.add(look.scale(d)));
                    BlockState st = sl.getBlockState(bp);
                    if (!st.isAir() && st.getDestroySpeed(sl, bp) >= 0f && st.getDestroySpeed(sl, bp) <= 6.0f && st.getFluidState().isEmpty()) {
                        sl.destroyBlock(bp, true, caster);
                    }
                }
            }
            case "broomsummon" -> {
                caster.setDeltaMovement(caster.getLookAngle().x * 1.1, 1.05, caster.getLookAngle().z * 1.1);
                caster.hurtMarked = true;
                caster.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 240, 0));
                sl.sendParticles(ParticleTypes.CLOUD, caster.getX(), caster.getY(), caster.getZ(), 18, 0.4, 0.2, 0.4, 0.05);
            }
            case "ethereal_vault" -> {
                caster.openMenu(new net.minecraft.world.SimpleMenuProvider(
                        (id, inv, pl) -> net.minecraft.world.inventory.ChestMenu.threeRows(id, inv, pl.getEnderChestInventory()),
                        Component.literal("Bóveda Etérea")));
            }
            case "piertotum" -> {
                BlockPos sp = blockHit.getType() == HitResult.Type.BLOCK
                        ? blockHit.getBlockPos().relative(blockHit.getDirection())
                        : caster.blockPosition().relative(caster.getDirection(), 2);
                var golem = EntityType.IRON_GOLEM.create(sl);
                if (golem != null) {
                    golem.moveTo(sp.getX() + 0.5, sp.getY(), sp.getZ() + 0.5, caster.getYRot(), 0);
                    golem.setPlayerCreated(true);
                    golem.setCustomName(Component.literal("Guardián de " + caster.getGameProfile().getName()));
                    sl.addFreshEntity(golem);
                    sl.playSound(null, sp, SoundEvents.IRON_GOLEM_REPAIR, SoundSource.PLAYERS, 1.0f, 0.9f);
                }
            }
            case "speculum_mutatio" -> {
                var clone = com.brianchirinos.witcheryexpansion.entity.ModEntities.MIRROR_CLONE.get().create(sl);
                if (clone != null) {
                    clone.moveTo(caster.getX(), caster.getY(), caster.getZ(), caster.getYRot(), 0);
                    sl.addFreshEntity(clone);
                }
                Vec3 back = caster.getLookAngle().scale(-4.0);
                caster.setDeltaMovement(back.x, 0.25, back.z);
                caster.hurtMarked = true;
                caster.addEffect(new MobEffectInstance(ModEffects.PHASE_WALK.get(), 80, 0));
            }
            case "portus_personal" -> {
                var pd = caster.getPersistentData();
                if (caster.isShiftKeyDown() || !pd.contains("WITCPortusX")) {
                    pd.putDouble("WITCPortusX", caster.getX());
                    pd.putDouble("WITCPortusY", caster.getY());
                    pd.putDouble("WITCPortusZ", caster.getZ());
                    caster.sendSystemMessage(Component.literal("✦ [Portus Personal] Ancla fijada en tu posición actual.").withStyle(ChatFormatting.AQUA));
                } else {
                    caster.teleportTo(pd.getDouble("WITCPortusX"), pd.getDouble("WITCPortusY"), pd.getDouble("WITCPortusZ"));
                    sl.playSound(null, caster.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 1.0f, 1.2f);
                }
            }
            case "engorgio" -> {
                LivingEntity t = (target != null && !caster.isShiftKeyDown()) ? target : caster;
                t.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 240 + durBonus, grade >= 3 ? 1 : 0));
                t.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 300 + durBonus, 1));
                t.addEffect(new MobEffectInstance(MobEffects.HEALTH_BOOST, 300 + durBonus, 0));
            }
            // --- NEW DARK ARTS ---
            case "fiendfyre" -> {
                BlockPos center = target != null ? target.blockPosition() : blockHit.getBlockPos();
                sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, center.getX() + 0.5, center.getY() + 1.0, center.getZ() + 0.5, 70, 2.5, 1.2, 2.5, 0.08);
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(center).inflate(5.0), e -> e != caster)) {
                    e.setSecondsOnFire(10 + grade * 2);
                    e.hurt(sl.damageSources().indirectMagic(caster, caster), 11.5f * powerMult);
                }
                for (int i = 0; i < 6; i++) {
                    BlockPos fp = center.offset(sl.random.nextInt(5) - 2, 0, sl.random.nextInt(5) - 2);
                    if (sl.getBlockState(fp).isAir() && sl.getBlockState(fp.below()).isSolid()) {
                        sl.setBlockAndUpdate(fp, Blocks.SOUL_FIRE.defaultBlockState());
                    }
                }
            }
            case "ignianima" -> {
                if (target != null) {
                    target.setSecondsOnFire(8);
                    target.addEffect(new MobEffectInstance(MobEffects.WITHER, 160 + durBonus, 1));
                    target.hurt(sl.damageSources().indirectMagic(caster, caster), 9.0f * powerMult);
                    data.addInfusionEnergy(20f);
                    caster.addEffect(new MobEffectInstance(ModEffects.MANA_SIPHON.get(), 160, 0));
                }
            }
            case "tormentum" -> {
                if (target != null) {
                    target.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 200 + durBonus, 0));
                    target.addEffect(new MobEffectInstance(ModEffects.ETHEREAL_CHAINS.get(), 160 + durBonus, 1));
                    target.addEffect(new MobEffectInstance(ModEffects.FRAILTY.get(), 200, 1));
                    target.hurt(sl.damageSources().indirectMagic(caster, caster), 9.5f * powerMult);
                }
            }
            case "carnosa_diem" -> {
                if (target != null) {
                    float dmg = 9.0f * powerMult;
                    target.hurt(sl.damageSources().indirectMagic(caster, caster), dmg);
                    caster.heal(dmg * 0.55f);
                    caster.addEffect(new MobEffectInstance(ModEffects.LIFESTEAL.get(), 240 + durBonus, 0));
                }
            }
            case "obliviate" -> {
                for (Mob mob : sl.getEntitiesOfClass(Mob.class, new AABB(caster.blockPosition()).inflate(14.0))) {
                    mob.setTarget(null);
                    mob.addEffect(new MobEffectInstance(ModEffects.PACIFIED.get(), 200 + durBonus, 0));
                }
                sl.sendParticles(ParticleTypes.ENCHANT, caster.getX(), caster.getY() + 1.2, caster.getZ(), 40, 2.5, 0.8, 2.5, 0.1);
            }
            case "taglock_hex" -> {
                if (target != null) {
                    target.addEffect(new MobEffectInstance(ModEffects.VOODOO_LINK.get(), 400 + durBonus, 0));
                    target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 400, 0));
                    caster.displayClientMessage(Component.literal("✦ [Maleficio Taglock] " + target.getName().getString() + " quedó enlazado.").withStyle(ChatFormatting.DARK_PURPLE), true);
                }
            }
            case "confringo" -> {
                Vec3 c = target != null ? target.position() : blockHit.getLocation();
                sl.sendParticles(ParticleTypes.FLAME, c.x, c.y + 0.8, c.z, 50, 1.5, 0.8, 1.5, 0.12);
                sl.playSound(null, BlockPos.containing(c), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.9f, 1.1f);
                for (LivingEntity e : sl.getEntitiesOfClass(LivingEntity.class, new AABB(BlockPos.containing(c)).inflate(4.5), e -> e != caster)) {
                    e.setSecondsOnFire(7);
                    e.hurt(sl.damageSources().indirectMagic(caster, caster), 10.0f * powerMult);
                    Vec3 push = e.position().subtract(c).normalize().scale(1.2);
                    e.setDeltaMovement(push.x, 0.4, push.z);
                    e.hurtMarked = true;
                }
            }
            case "descendo" -> {
                if (target != null) {
                    target.setDeltaMovement(0, -1.8, 0);
                    target.hurtMarked = true;
                    target.hurt(sl.damageSources().fall(), 8.0f * powerMult);
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120 + durBonus, 2));
                }
            }
            case "asis" -> {
                if (target != null) {
                    long now = sl.getGameTime();
                    long last = caster.getPersistentData().getLong("AsisLastTime");
                    int combo = (now - last < 60L) ? Math.min(5, caster.getPersistentData().getInt("AsisCombo") + 1) : 0;
                    caster.getPersistentData().putLong("AsisLastTime", now);
                    caster.getPersistentData().putInt("AsisCombo", combo);
                    float dmg = (3.0f + combo * 1.5f) * powerMult;
                    target.hurt(sl.damageSources().indirectMagic(caster, caster), dmg);
                    sl.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY() + target.getBbHeight() * 0.5,
                            target.getZ(), 10 + combo * 2, 0.25, 0.4, 0.25, 0.1);
                    sl.playSound(null, target.blockPosition(), SoundEvents.ARROW_HIT, SoundSource.PLAYERS, 0.8f, 1.0f + combo * 0.08f);
                    caster.displayClientMessage(Component.literal("✦ [Asis] Combo " + (combo + 1) + "/6 (" + Math.round(dmg) + " daño)")
                            .withStyle(ChatFormatting.WHITE), true);
                }
            }
            case "erecto" -> {
                BlockPos center = caster.isShiftKeyDown() ? caster.blockPosition() : blockHit.getBlockPos().relative(blockHit.getDirection());
                net.minecraft.world.level.block.Block barrierBlock = com.brianchirinos.witcheryexpansion.integration.WitcheryCompat.resolveBlock("witchery:barrier");
                BlockState wallState = barrierBlock != null
                        ? barrierBlock.defaultBlockState()
                        : com.brianchirinos.witcheryexpansion.block.ModBlocks.LIGHT_FORCE_FIELD.get().defaultBlockState();
                int meltTicks = Math.max(600, 600 + durBonus * 3);
                for (int x = -2; x <= 2; x++) {
                    for (int y = 0; y <= 4; y++) {
                        for (int z = -2; z <= 2; z++) {
                            BlockPos p = center.offset(x, y, z);
                            boolean shell = Math.abs(x) == 2 || Math.abs(z) == 2 || y == 4;
                            if (shell) {
                                BlockState cur = sl.getBlockState(p);
                                if (cur.isAir() || cur.canBeReplaced()) {
                                    placeTemporaryGlacius(sl, p, wallState, meltTicks);
                                }
                            } else if (sl.getBlockState(p).is(wallState.getBlock())) {
                                sl.setBlockAndUpdate(p, Blocks.AIR.defaultBlockState());
                            }
                        }
                    }
                }
                sl.playSound(null, center, SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.8f, 1.1f);
                caster.displayClientMessage(Component.literal("✦ [Erecto] Refugio protector alzado en " + center.toShortString() + ".")
                        .withStyle(ChatFormatting.AQUA), true);
            }
            case "transmutation" -> {
                BlockPos c = blockHit.getBlockPos();
                int r = Math.max(0, Math.min(2, grade));
                int swapped = 0;
                for (int x = -r; x <= r; x++) {
                    for (int y = -r; y <= r; y++) {
                        for (int z = -r; z <= r; z++) {
                            BlockPos bp = c.offset(x, y, z);
                            BlockState st = sl.getBlockState(bp);
                            BlockState next = null;
                            if (st.is(Blocks.DIRT)) next = Blocks.SAND.defaultBlockState();
                            else if (st.is(Blocks.SAND)) next = Blocks.DIRT.defaultBlockState();
                            else if (st.is(Blocks.STONE)) next = Blocks.COBBLESTONE.defaultBlockState();
                            else if (st.is(Blocks.COBBLESTONE)) next = Blocks.STONE.defaultBlockState();
                            else if (st.is(net.minecraft.tags.BlockTags.LOGS)) next = Blocks.OAK_PLANKS.defaultBlockState();
                            if (next != null) {
                                sl.setBlockAndUpdate(bp, next);
                                sl.sendParticles(ParticleTypes.WITCH, bp.getX() + 0.5, bp.getY() + 0.5, bp.getZ() + 0.5, 6, 0.25, 0.25, 0.25, 0.02);
                                swapped++;
                            }
                        }
                    }
                }
                if (swapped > 0) {
                    sl.playSound(null, c, SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.6f, 1.35f);
                }
            }
            case "felled_oak" -> {
                if (blockHit.getType() != HitResult.Type.BLOCK) {
                    caster.displayClientMessage(Component.translatable("message.witchery_expansion.cantrip.point_tree")
                            .withStyle(ChatFormatting.YELLOW), true);
                    break;
                }
                ItemStack axe = ItemStack.EMPTY;
                if (caster.getOffhandItem().getItem() instanceof net.minecraft.world.item.AxeItem) axe = caster.getOffhandItem();
                else {
                    for (int i = 0; i < caster.getInventory().getContainerSize(); i++) {
                        ItemStack s = caster.getInventory().getItem(i);
                        if (s.getItem() instanceof net.minecraft.world.item.AxeItem) { axe = s; break; }
                    }
                }
                if (axe.isEmpty() && !caster.isCreative()) {
                    caster.displayClientMessage(Component.translatable("message.witchery_expansion.cantrip.need_axe")
                            .withStyle(ChatFormatting.RED), true);
                    break;
                }
                BlockPos hitLog = blockHit.getBlockPos();
                BlockState startState = sl.getBlockState(hitLog);
                if (!startState.is(net.minecraft.tags.BlockTags.LOGS)) {
                    caster.displayClientMessage(Component.translatable("message.witchery_expansion.cantrip.point_tree")
                            .withStyle(ChatFormatting.YELLOW), true);
                    break;
                }
                // BFS up to 48 connected logs of same type & confirm leaves exist (protects wooden cabins!)
                Set<BlockPos> logs = new LinkedHashSet<>();
                ArrayDeque<BlockPos> q = new ArrayDeque<>();
                q.add(hitLog);
                logs.add(hitLog);
                boolean hasLeaves = false;
                BlockPos lowest = hitLog;
                while (!q.isEmpty() && logs.size() < 48) {
                    BlockPos cur = q.poll();
                    if (cur.getY() < lowest.getY()) lowest = cur;
                    for (int dx = -1; dx <= 1; dx++) {
                        for (int dy = 0; dy <= 1; dy++) {
                            for (int dz = -1; dz <= 1; dz++) {
                                if (dx == 0 && dy == 0 && dz == 0) continue;
                                BlockPos nxt = cur.offset(dx, dy, dz);
                                BlockState ns = sl.getBlockState(nxt);
                                if (ns.is(net.minecraft.tags.BlockTags.LEAVES)) hasLeaves = true;
                                else if (ns.is(startState.getBlock()) && logs.add(nxt)) q.add(nxt);
                            }
                        }
                    }
                }
                if (!hasLeaves) {
                    caster.displayClientMessage(Component.translatable("message.witchery_expansion.cantrip.not_natural_tree")
                            .withStyle(ChatFormatting.YELLOW), true);
                    break;
                }
                net.minecraft.world.level.block.Block sapling = saplingForLog(startState.getBlock());
                for (BlockPos lp : logs) {
                    sl.destroyBlock(lp, true, caster);
                }
                if (sapling != null && sl.getBlockState(lowest.below()).is(net.minecraft.tags.BlockTags.DIRT)
                        && sl.isEmptyBlock(lowest)) {
                    sl.setBlockAndUpdate(lowest, sapling.defaultBlockState());
                }
                if (!axe.isEmpty() && !caster.isCreative()) {
                    axe.hurtAndBreak(Math.max(1, logs.size() / 3), caster, p -> {});
                }
                sl.playSound(null, hitLog, SoundEvents.WOOD_BREAK, SoundSource.PLAYERS, 1.0f, 0.9f);
                caster.displayClientMessage(Component.translatable("message.witchery_expansion.cantrip.felled_done", logs.size())
                        .withStyle(ChatFormatting.GREEN), true);
            }
            case "gentle_harvest" -> {
                BlockPos c = blockHit.getType() == HitResult.Type.BLOCK ? blockHit.getBlockPos() : caster.blockPosition();
                int harvested = 0;
                for (BlockPos bp : BlockPos.betweenClosed(c.offset(-4, -2, -4), c.offset(4, 2, 4))) {
                    BlockState st = sl.getBlockState(bp);
                    if (!com.brianchirinos.witcheryexpansion.event.EcologyAndSanctuaryEvents.isRipeCrop(st)) continue;
                    List<ItemStack> drops = net.minecraft.world.level.block.Block.getDrops(st, sl, bp, null, caster, ItemStack.EMPTY);
                    BlockState replant = com.brianchirinos.witcheryexpansion.event.EcologyAndSanctuaryEvents.replantStateFor(st);
                    if (replant != null) sl.setBlockAndUpdate(bp, replant);
                    else sl.removeBlock(bp, false);
                    for (ItemStack d : drops) {
                        if (!d.isEmpty()) sl.addFreshEntity(new ItemEntity(sl, bp.getX() + 0.5, bp.getY() + 0.4, bp.getZ() + 0.5, d));
                    }
                    harvested++;
                }
                int sheared = 0;
                for (var sheep : sl.getEntitiesOfClass(net.minecraft.world.entity.animal.Sheep.class,
                        new AABB(c).inflate(5.0), s -> s.readyForShearing())) {
                    sheep.shear(SoundSource.PLAYERS);
                    sheared++;
                }
                sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, c.getX() + 0.5, c.getY() + 0.8, c.getZ() + 0.5, 18, 2.0, 0.5, 2.0, 0.03);
                caster.displayClientMessage(Component.translatable("message.witchery_expansion.cantrip.harvest_done", harvested, sheared)
                        .withStyle(ChatFormatting.GREEN), true);
            }
            case "spectral_table" -> {
                sl.sendParticles(ParticleTypes.ENCHANT, caster.getX(), caster.getY() + 1.0, caster.getZ(), 18, 0.4, 0.4, 0.4, 0.15);
                sl.playSound(null, caster.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 0.65f, 1.35f);
                caster.openMenu(new net.minecraft.world.SimpleMenuProvider(
                        (syncId, inv, p) -> new net.minecraft.world.inventory.CraftingMenu(
                                syncId, inv, net.minecraft.world.inventory.ContainerLevelAccess.create(sl, caster.blockPosition())) {
                            @Override
                            public boolean stillValid(net.minecraft.world.entity.player.Player player) {
                                return player.isAlive();
                            }
                        },
                        Component.translatable("container.crafting")));
            }
            case "guiding_firefly" -> {
                String dim = sl.dimension().location().toString();
                BlockPos targetPos = null;
                String label = "";
                if (caster.getRespawnDimension().equals(sl.dimension()) && caster.getRespawnPosition() != null) {
                    targetPos = caster.getRespawnPosition();
                    label = "Cama / Hogar";
                }
                if (targetPos == null || targetPos.distSqr(caster.blockPosition()) > 40000.0) {
                    double best = 40000.0;
                    for (var cl : com.brianchirinos.witcheryexpansion.world.LegacyWorldSavedData.get(sl).allCrystalLinks()) {
                        if (!cl.dim().equals(dim)) continue;
                        double d2 = cl.crystalPos().distSqr(caster.blockPosition());
                        if (d2 < best) {
                            best = d2;
                            targetPos = cl.crystalPos();
                            label = "Nexo de Cristal";
                        }
                    }
                }
                if (targetPos == null) {
                    caster.displayClientMessage(Component.translatable("message.witchery_expansion.cantrip.no_home")
                            .withStyle(ChatFormatting.YELLOW), true);
                    break;
                }
                Vec3 dir = new Vec3(targetPos.getX() + 0.5 - caster.getX(), 0.25, targetPos.getZ() + 0.5 - caster.getZ()).normalize();
                Vec3 startPos = caster.getEyePosition().add(0.0, -0.2, 0.0);
                for (int i = 1; i <= 14; i++) {
                    double s = i * 0.7;
                    sl.sendParticles(ParticleTypes.END_ROD, startPos.x + dir.x * s, startPos.y + Math.sin(i * 0.4) * 0.2,
                            startPos.z + dir.z * s, 1, 0.03, 0.03, 0.03, 0.0);
                }
                int dist = (int) Math.round(Math.sqrt(caster.blockPosition().distSqr(targetPos)));
                caster.displayClientMessage(Component.translatable("message.witchery_expansion.cantrip.firefly", label, dist)
                        .withStyle(ChatFormatting.YELLOW), true);
                sl.playSound(null, caster.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.65f, 1.4f);
            }
        }
    }

    private static net.minecraft.world.level.block.Block saplingForLog(net.minecraft.world.level.block.Block log) {
        if (log == Blocks.SPRUCE_LOG) return Blocks.SPRUCE_SAPLING;
        if (log == Blocks.BIRCH_LOG) return Blocks.BIRCH_SAPLING;
        if (log == Blocks.JUNGLE_LOG) return Blocks.JUNGLE_SAPLING;
        if (log == Blocks.ACACIA_LOG) return Blocks.ACACIA_SAPLING;
        if (log == Blocks.DARK_OAK_LOG) return Blocks.DARK_OAK_SAPLING;
        if (log == Blocks.CHERRY_LOG) return Blocks.CHERRY_SAPLING;
        if (log == Blocks.MANGROVE_LOG) return Blocks.MANGROVE_PROPAGULE;
        return Blocks.OAK_SAPLING;
    }

    private static void triggerPrioriIncantatem(ServerPlayer caster, RivalWitchEntity rival, IPlayerMagicData data, float powerMult) {
        ServerLevel sl = caster.serverLevel();
        Vec3 mid = caster.getEyePosition().add(rival.getEyePosition()).scale(0.5);
        sl.sendParticles(ParticleTypes.FLASH, mid.x, mid.y, mid.z, 3, 0.1, 0.1, 0.1, 0.0);
        sl.sendParticles(ParticleTypes.END_ROD, mid.x, mid.y, mid.z, 55, 0.8, 0.8, 0.8, 0.2);
        sl.playSound(null, BlockPos.containing(mid), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.3f, 1.5f);

        float witchPower = data.getMagicLevel() * 2.5f + data.getBranchRank(MagicBranch.SORCERY) * 4.5f
                + data.getRecruitedCovenCount() * 5f + (data.hasSkill("sorcery_duelist") ? 18f : 0f);
        float rivalPower = rival.isMatriarch() ? 45f : 22f;

        if (witchPower * powerMult >= rivalPower) {
            rival.hurt(sl.damageSources().indirectMagic(caster, caster), 26.0f * powerMult);
            rival.addEffect(new MobEffectInstance(ModEffects.SILENCE.get(), 160, 0));
            rival.addEffect(new MobEffectInstance(ModEffects.FRAILTY.get(), 200, 1));
            caster.sendSystemMessage(Component.literal("⚡ ¡PRIORI INCANTATEM! Tu haz domina la colisión y destroza el escudo de " + rival.getName().getString() + "!")
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        } else {
            Vec3 recoil = caster.position().subtract(rival.position()).normalize().scale(1.1);
            caster.setDeltaMovement(recoil.x, 0.4, recoil.z);
            caster.hurtMarked = true;
            caster.sendSystemMessage(Component.literal("⚡ ¡PRIORI INCANTATEM! Los haces colisionan y la onda expansiva os separa!")
                    .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
        }
    }

    private static void triggerPlayerBeamClash(ServerPlayer attacker, ServerPlayer defender, IPlayerMagicData atkData) {
        ServerLevel sl = attacker.serverLevel();
        Vec3 mid = attacker.getEyePosition().add(defender.getEyePosition()).scale(0.5);
        sl.sendParticles(ParticleTypes.END_ROD, mid.x, mid.y, mid.z, 60, 0.9, 0.9, 0.9, 0.25);
        sl.playSound(null, BlockPos.containing(mid), SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.PLAYERS, 1.2f, 1.3f);

        float defScore = MagicDataProvider.get(defender).map(d ->
                d.getMagicLevel() * 2.5f + d.getBranchRank(MagicBranch.SORCERY) * 4.5f).orElse(20f);
        float atkScore = atkData.getMagicLevel() * 2.5f + atkData.getBranchRank(MagicBranch.SORCERY) * 4.5f;
        if (atkScore > defScore) {
            defender.getPersistentData().remove("WITCProtegoUntil");
            defender.hurt(sl.damageSources().indirectMagic(attacker, attacker), 18.0f);
        } else {
            attacker.hurt(sl.damageSources().indirectMagic(defender, defender), 12.0f);
        }
    }

    private static void strikeLightningDamage(ServerLevel sl, ServerPlayer caster, LivingEntity victim, float dmg) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(sl);
        if (bolt != null) {
            bolt.moveTo(victim.position());
            bolt.setVisualOnly(true);
            sl.addFreshEntity(bolt);
        }
        victim.hurt(sl.damageSources().indirectMagic(caster, caster), dmg);
    }

    private static void applyPetrificus(ServerLevel sl, LivingEntity victim, int rootDur, int blindDur) {
        victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, rootDur, 10));
        victim.addEffect(new MobEffectInstance(ModEffects.ROOTED.get(), rootDur, 2));
        victim.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, blindDur, 0));
        victim.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, rootDur, 3));
        victim.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, rootDur, 1));
        sl.sendParticles(ParticleTypes.SMOKE, victim.getX(), victim.getY() + 1.0, victim.getZ(), 14, 0.3, 0.6, 0.3, 0.02);
        sl.playSound(null, victim.blockPosition(), SoundEvents.STONE_PLACE, SoundSource.PLAYERS, 0.8f, 0.7f);
    }

    private static void placeTemporaryGlacius(ServerLevel sl, BlockPos pos, BlockState toPlace, int meltTicks) {
        if (sl.getBlockEntity(pos) != null) return;
        BlockState cur = sl.getBlockState(pos);
        if (cur.isAir() || cur.canBeReplaced() || cur.is(Blocks.FIRE) || cur.is(Blocks.SNOW) || cur.is(Blocks.WATER)) {
            BlockPos imm = pos.immutable();
            sl.setBlockAndUpdate(imm, toPlace);
            BlockState orig = cur.is(toPlace.getBlock()) ? Blocks.AIR.defaultBlockState() : cur;
            GLACIUS_TASKS.add(new GlaciusTask(sl.dimension(), imm, sl.getGameTime() + meltTicks, orig, toPlace.getBlock()));
        }
    }

    public static void tickGlaciusTasks(ServerLevel sl) {
        if (GLACIUS_TASKS.isEmpty()) return;
        long now = sl.getGameTime();
        var dim = sl.dimension();
        Iterator<GlaciusTask> it = GLACIUS_TASKS.iterator();
        while (it.hasNext()) {
            GlaciusTask t = it.next();
            if (!t.dim.equals(dim) || now < t.expiresAt) continue;
            if (sl.isLoaded(t.pos) && sl.getBlockState(t.pos).is(t.placed)) {
                sl.setBlockAndUpdate(t.pos, t.original);
            }
            it.remove();
        }
    }

    private static int scatterGlowGlobes(ServerLevel sl, BlockPos center, int radius, BlockState orb) {
        int placed = 0;
        int cap = radius >= 10 ? 28 : 12;
        for (int ox = -radius; ox <= radius && placed < cap; ox++) {
            for (int oy = -radius; oy <= radius && placed < cap; oy++) {
                for (int oz = -radius; oz <= radius && placed < cap; oz++) {
                    if (sl.random.nextInt(14) != 0) continue;
                    BlockPos p = center.offset(ox, oy, oz);
                    if (sl.getBlockState(p).isAir()) {
                        sl.setBlockAndUpdate(p, orb);
                        placed++;
                    }
                }
            }
        }
        return placed;
    }

    private static boolean isSafeToDuplicate(ItemStack st) {
        if (st.getMaxStackSize() <= 1) return false;
        if (st.hasTag() && !st.getTag().isEmpty()) return false;
        var key = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(st.getItem());
        if (key == null) return false;
        String path = key.getPath();
        return !(path.contains("diamond") || path.contains("netherite") || path.contains("emerald")
                || path.contains("nether_star") || path.contains("totem") || path.contains("ancient_debris")
                || path.contains("shulker") || path.contains("koboldite") || path.contains("beacon")
                || path.contains("elytra") || path.contains("coin") || path.contains("obol")
                || path.contains("crown") || path.contains("horrocrux") || path.contains("dragon_egg"));
    }

    private static void repairStack(ItemStack stack, int amount) {
        if (!stack.isEmpty() && stack.isDamaged()) {
            stack.setDamageValue(Math.max(0, stack.getDamageValue() - amount));
        }
    }

    private static void spawnSpellBeam(ServerLevel sl, Vec3 start, Vec3 end, SymbologySpell.School school) {
        Vec3 diff = end.subtract(start);
        double len = Math.min(28.0, diff.length());
        if (len < 0.2) return;
        Vec3 step = diff.normalize().scale(0.55);
        int steps = (int) (len / 0.55);
        var particle = switch (school) {
            case CHARMS -> ParticleTypes.END_ROD;
            case DUELING -> ParticleTypes.ENCHANTED_HIT;
            case TRANSFIGURATION -> ParticleTypes.HAPPY_VILLAGER;
            case DARK_ARTS -> ParticleTypes.WITCH;
        };
        Vec3 cur = start;
        for (int i = 0; i < steps; i++) {
            sl.sendParticles(particle, cur.x, cur.y, cur.z, 1, 0.02, 0.02, 0.02, 0.0);
            cur = cur.add(step);
        }
    }

    @Nullable
    public static LivingEntity raycastLiving(ServerPlayer player, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getViewVector(1.0F);
        Vec3 reach = eye.add(look.scale(range));
        AABB box = player.getBoundingBox().expandTowards(look.scale(range)).inflate(1.25D);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(
                player, eye, reach, box, e -> e instanceof LivingEntity && !e.isSpectator() && e.isPickable(), range * range);
        return (hit != null && hit.getEntity() instanceof LivingEntity le) ? le : null;
    }

    public static BlockHitResult raycastBlock(ServerPlayer player, double range) {
        Vec3 eye = player.getEyePosition();
        Vec3 reach = eye.add(player.getViewVector(1.0F).scale(range));
        return player.level().clip(new ClipContext(eye, reach, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
    }

    public static String toRoman(int grade) {
        return switch (grade) {
            case 2 -> "II";
            case 3 -> "III";
            default -> "I";
        };
    }
}
