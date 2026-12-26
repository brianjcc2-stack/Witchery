package com.brianchirinos.witcheryexpansion.coven;

import com.brianchirinos.witcheryexpansion.WitcheryExpansion;
import com.brianchirinos.witcheryexpansion.capability.IPlayerMagicData;
import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.path.MajorPath;
import com.brianchirinos.witcheryexpansion.ritual.ExpansionRite;
import com.brianchirinos.witcheryexpansion.ritual.RiteRegistry;
import com.brianchirinos.witcheryexpansion.symbology.SymbologyRegistry;
import com.brianchirinos.witcheryexpansion.symbology.SymbologySpell;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.text.Normalizer;
import java.util.Locale;
import java.util.stream.Collectors;

/**
 * Context-aware Baba Yaga Mentor AI (offline, deterministic, zero external API keys needed).
 * Reads the player's live progression, dynamically indexes all 69 Symbology spells and
 * all 17 Rituals, answers natural-language consultations, and whispers once per story chapter.
 */
@Mod.EventBusSubscriber(modid = WitcheryExpansion.MOD_ID)
public final class BabaYagaMentor {
    private static final String NBT_LAST_CHAPTER = "WITCBabaLastChapter";

    private BabaYagaMentor() {
    }

    public static int computeChapterNumber(IPlayerMagicData data) {
        if (data.getMagicLevel() < 3 && data.getPrimarySpecialty() == null) return 1;
        if (data.getMajorPath() == MajorPath.NONE) return 2;
        if (data.getRecruitedCovenCount() < 2) return 3;
        if (data.getCompletedWonders().size() < 4) return 4;
        return 5;
    }

    /**
     * Gentle non-spammy milestone guidance: whispers once when the player enters a new chapter.
     */
    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.level().isClientSide) return;
        if (!(event.player instanceof ServerPlayer sp) || sp.tickCount % 200 != 0) return;

        MagicDataProvider.get(sp).ifPresent(data -> {
            int cur = computeChapterNumber(data);
            int last = sp.getPersistentData().getInt(NBT_LAST_CHAPTER);
            if (cur > last) {
                sp.getPersistentData().putInt(NBT_LAST_CHAPTER, cur);
                String msg = switch (cur) {
                    case 1 -> "Hueles a humo verde y tierra nueva, aprendiz. Abre tu Grimorio y elige tu Especialidad en 'Magia'.";
                    case 2 -> "Ya conoces tu arte. Ahora las tres lunas esperan: jura una Senda Mayor en un ritual o pregúntame con /baba sendas.";
                    case 3 -> "Una bruja sola es presa fácil. Reúne al menos 2 hermanas con el Faro del Sabbat o pide un contrato en 'Aquelarre'.";
                    case 4 -> "El bosque recuerda tu nombre. Busca los Santuarios de los Sueños, domina los Espejos y completa 4 Hitos Arcanos.";
                    default -> "Has cruzado el umbral, igual que yo. Ya puedes consultarme cualquier hechizo, ritual o secreto del velo.";
                };
                sp.sendSystemMessage(Component.literal("✦ [Baba Yaga · Cap. " + toRoman(cur) + "] ")
                        .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD)
                        .append(Component.literal(msg).withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC)));
                sp.level().playSound(null, sp.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.7f, 0.9f);
            }
        });
    }

    /**
     * Main consultation entrypoint used by both /babayaga (/baba) and the Grimoire Historia query box.
     */
    public static String consult(ServerPlayer player, String rawQuestion) {
        String q = normalize(rawQuestion);
        IPlayerMagicData data = MagicDataProvider.get(player).resolve().orElse(null);
        if (data == null) {
            return "El viento aún no trae tu esencia, criatura. Inténtalo en un momento.";
        }

        if (q.isEmpty() || q.matches(".*(hola|buenas|saludos|quien eres|que haces|ayuda|help|siguiente|que hago|paso|historia|progreso).*")) {
            return adviseNextStep(player, data);
        }

        // 1. Dynamic lookup: exact/partial match on any of the 69 Symbology spells
        for (SymbologySpell spell : SymbologyRegistry.all()) {
            String sName = normalize(spell.displayName());
            String sId = normalize(spell.id().replace('_', ' '));
            if (q.contains(sName) || (sId.length() >= 5 && q.contains(sId))) {
                int grade = data.getSpellMasteryGrade(spell.id());
                boolean locked = !spell.requiredSkillId().isEmpty() && !data.hasSkill(spell.requiredSkillId());
                return spell.displayName() + " [" + spell.prettyStrokes() + "] (" + spell.school().label
                        + ", " + Math.round(spell.energyCost()) + " energía, Grado " + SymbologyRegistry.toRoman(grade) + "). "
                        + spell.summary() + (locked ? " Aún te falta desbloquear '" + spell.requiredSkillId() + "' en Vocaciones." : " Ya puedes trazarlo con la Rama Mística.");
            }
        }

        // 2. Dynamic lookup: exact/partial match on any of the 17 Rituals
        for (ExpansionRite rite : RiteRegistry.all()) {
            String rName = normalize(rite.displayName());
            String rId = normalize(rite.id().replace('_', ' '));
            if (q.contains(rId) || (rName.length() >= 6 && q.contains(rName))) {
                return formatRite(rite);
            }
        }

        // 3. Domain-specific topics
        if (containsAny(q, "horrocrux", "inmortal", "alma escindida", "relicario")) {
            return "El Rito del Horrocrux (noche, círculo grande) exige Estrella del Nether + Tótem de Inmortalidad. "
                    + (data.hasHorrocrux() ? "Ya tienes uno anclado; escóndelo bien." : "Crea un relicario físico de 3 cargas. Prohibido para Brujos Blancos.");
        }
        if (containsAny(q, "vampiro", "sangre", "lilith", "murcielago")) {
            return "Senda del Vampiro: haz el Rito de la Sangre Inmortal de noche (bloque de redstone, lágrima de ghast, peto de oro). "
                    + (data.getMajorPath() == MajorPath.VAMPIRE ? "Vas en nivel " + data.getMajorPathLevel() + "/10." : "Te da sed inmortal, visión nocturna y robo de vida.");
        }
        if (containsAny(q, "licantropo", "lobo", "werewolf", "luna de sangre")) {
            return "Senda del Licántropo: Rito de la Luna de Sangre de noche (hueso, cordero, redstone). "
                    + (data.getMajorPath() == MajorPath.WEREWOLF ? "Vas en nivel " + data.getMajorPathLevel() + "/10." : "Usa /werewolf guia para tus pruebas lunares.");
        }
        if (containsAny(q, "animago", "forma animal", "ciervo", "buho", "gato")) {
            return "Senda Animaga: tus afinidades revelan tu forma (Tormenta/Espíritu→Búho, Sombra→Gato, Naturaleza→Ciervo, Escarcha→Sabueso, Llama→Salamandra). Pulsa 'V' para transformarte.";
        }
        if (containsAny(q, "blanco", "auror", "purificar", "llama blanca")) {
            return "Brujo Blanco / Auror: Rito de la Llama Blanca (manzana dorada, amatista, cubo de leche). Purifica otras sendas o te consagra en la Orden (/auror guia).";
        }
        if (containsAny(q, "tenebroso", "oscuro", "morsmordre", "imperdonable", "imperio", "crucio")) {
            return "Brujo Tenebroso: Rito del Juramento Tenebroso de noche (calavera wither, redstone, hueso). También tienes /tenebroso guia, /imperio y /crucio.";
        }
        if (containsAny(q, "espiritu", "spirit", "astral", "ectoplasma", "velo")) {
            return "Senda Espiritual: Rito de Trascendencia del Velo de noche (arena de almas, amatista, membrana fantasma). Sube hasta nivel 10 para dominar la Bóveda del Vacío.";
        }
        if (containsAny(q, "brebaje", "pocion", "caldero", "frasco", "dispersal", "chain", "mantle", "alquimia")) {
            return "Usa el Frasco de Brebaje: Shift+Clic derecho cambia el Dispersal (Chain, Mantle, Spirit) y entre 34 efectos (incluye Amnesia, Blood Boil, Coven Call, Regrowth, Shadow Fade, Soul Swap y más). Clic derecho para lanzar.";
        }
        if (containsAny(q, "infusion", "luz", "mundo", "overworld", "otro lado", "otherwhere", "infernal", "golem", "escarcha", "frost")) {
            return "Infusión actual: " + data.getInfusionType() + " (" + Math.round(data.getInfusionEnergy()) + "/" + Math.round(data.getMaxInfusionEnergy())
                    + "). Con Escarcha≥45 y agachado+golpe lanzas pulso gélido; con 'overworld' y agachado+golpe haces embate de Gólem. Si tienes 'nature_baba_yaga', te presto mi reserva portátil de energía.";
        }
        if (containsAny(q, "aquelarre", "hermana", "coven", "contrato", "tarea", "semanal")) {
            CovenTask task = CovenTaskManager.get(data.getActiveCovenTaskId());
            return "Tienes " + data.getRecruitedCovenCount() + "/6 hermanas y " + data.getCovenTasksCompleted() + " contratos. "
                    + (task != null ? "Tu contrato activo es '" + task.getTitle() + "': " + task.getDescription()
                    : "Abre 'Aquelarre' y pulsa 'Pedir Tarea'. Usa el Faro del Sabbat (miel + esmeralda) para invocar una hermana.");
        }
        if (containsAny(q, "familiar", "mascota", "pet")) {
            return data.getFamiliarType().isEmpty()
                    ? "Aún caminas sin familiar. Usa el Talismán de Familiar o /pet bind sobre un Gato, Sapo, Búho o Lobo."
                    : "Tu familiar es " + data.getFamiliarName() + " (" + data.getFamiliarType() + ", Nvl " + data.getFamiliarLevel()
                    + "/10). Órdenes: /pet follow, stay, attack, summon o pocket.";
        }
        if (containsAny(q, "santuario", "sueno", "shrine", "dream")) {
            return "El Santuario de los Sueños guarda rosas lunares, amatista y perlas astrales. Un operador puede manifestarlo con /dreamshrine para tus pruebas oníricas.";
        }
        if (containsAny(q, "hechizo", "simbologia", "rama mistica", "trazo", "varita", "spells")) {
            return "Hay " + SymbologyRegistry.all().size() + " hechizos de Simbología. Usa /spells para verlos todos o pregúntame por el nombre exacto (ej: 'expelliarmus' o 'glacius') y te diré sus trazos.";
        }
        if (containsAny(q, "ritual", "circulo", "vela")) {
            return "Coloca velas rituales en geometría sagrada (cruz, sello cardinal, octágono o círculo grande), arroja los ingredientes dentro y activa el centro. Pregúntame por cualquier ritual (ej: 'horrocrux', 'fidelio', 'piedra filosofal').";
        }
        if (containsAny(q, "escritorio", "herbolaria", "mesa", "herbalist")) {
            return "El Escritorio de Herbolaria ahora funciona como mesa de crafteo de bruja. Úsalo para preparar frascos, talismanes y mobiliario de tu santuario.";
        }
        if (containsAny(q, "espejo", "floo", "flu", "traslador", "portkey", "mortero")) {
            return "Para viajar usa Polvo Flu (encendido en chimenea), Traslador (Portkey), Espejos Mágicos o mi Mortero Volador. Pregúntame por cualquiera en detalle.";
        }
        if (containsAny(q, "senda", "path", "elegir")) {
            return "Hay 6 Sendas en 3 ejes: Animago vs Espiritual, Vampiro vs Licántropo, y Brujo Blanco vs Tenebroso. Pregúntame por la que te llame y te doy su ritual exacto.";
        }

        return adviseNextStep(player, data) + " (También puedes preguntarme por cualquier hechizo, ritual, senda, brebaje, familiar o el Santuario de los Sueños).";
    }

    private static String adviseNextStep(ServerPlayer player, IPlayerMagicData data) {
        int ch = computeChapterNumber(data);
        StringBuilder sb = new StringBuilder();
        sb.append("Cap. ").append(toRoman(ch)).append(" — Nivel ").append(data.getMagicLevel());

        if (data.getSkillPoints() > 0) {
            sb.append(". Tienes ").append(data.getSkillPoints()).append(" punto(s) de talento sin gastar en 'Magia → Vocaciones'.");
        } else if (data.getPrimarySpecialty() == null) {
            sb.append(". Elige primero tu Especialidad principal en 'Magia → Vocaciones' para ganar bonos y rango.");
        } else if (data.getMajorPath() == MajorPath.NONE) {
            sb.append(". Es hora de jurar una Senda Mayor (pregúntame por 'vampiro', 'licantropo', 'blanco', 'tenebroso' o 'espiritu').");
        } else if (data.getRecruitedCovenCount() < 2) {
            sb.append(". Reúne al menos 2 hermanas con el Faro del Sabbat (miel + esmeralda en sello cardinal).");
        } else if (data.getFamiliarType().isEmpty()) {
            sb.append(". Vincula un familiar con el Talismán de Familiar (/pet bind) para sumar sinergia.");
        } else if (data.getActiveCovenTaskId() == null || data.getActiveCovenTaskId().isEmpty()) {
            sb.append(". Pide un contrato en 'Aquelarre' para avanzar tu maestría y ganar óbolos.");
        } else {
            CovenTask t = CovenTaskManager.get(data.getActiveCovenTaskId());
            if (t != null) {
                sb.append(". Completa tu contrato activo: '").append(t.getTitle()).append("'.");
            }
        }
        return sb.toString();
    }

    private static String formatRite(ExpansionRite rite) {
        String items = rite.sacrificeItems().stream()
                .map(Item::getDescription)
                .map(Component::getString)
                .collect(Collectors.joining(" + "));
        return "Ritual '" + rite.displayName() + "' (" + (rite.requiresNight() ? "de noche" : "día o noche")
                + ", patrón: " + rite.pattern().getId() + "). Ofrendas: " + items + ".";
    }

    private static boolean containsAny(String haystack, String... needles) {
        for (String n : needles) {
            if (haystack.contains(n)) return true;
        }
        return false;
    }

    private static String normalize(String input) {
        if (input == null) return "";
        String lower = input.toLowerCase(Locale.ROOT).trim();
        String nfd = Normalizer.normalize(lower, Normalizer.Form.NFD);
        return nfd.replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
    }

    private static String toRoman(int n) {
        return switch (n) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            default -> "V";
        };
    }
}
