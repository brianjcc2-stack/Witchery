package com.brianchirinos.witcheryexpansion.devotion;

import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.coven.BabaYagaKnowledgeBase;
import com.brianchirinos.witcheryexpansion.coven.BabaYagaLLMClient;
import com.brianchirinos.witcheryexpansion.demon.DemonicContractSavedData;
import com.brianchirinos.witcheryexpansion.integration.LeonardsUrnBridge;
import com.brianchirinos.witcheryexpansion.path.MorphManager;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/**
 * Gives every Pantheon deity (Maître Léonard, Lilith, Horned Huntsman, Death & Binky, Lord of Torment)
 * its own living voice and concrete growth guidance — replacing a one-size-fits-all mentor.
 * Reuses BabaYagaKnowledgeBase for factual Witchery lookups and BabaYagaLLMClient when configured.
 */
public final class DeityMentor {
    private DeityMentor() {
    }

    public static void speakAsync(ServerPlayer sp, Deity deity, String rawQuestion) {
        ServerLevel sl = sp.serverLevel();
        DevotionSavedData.DevotionRecord rec = DevotionSavedData.get(sl).getOrCreate(sp.getUUID());
        boolean isOwnGod = rec.deity == deity;
        int rank = isOwnGod ? rec.getRank() : 0;
        int nextXp = isOwnGod ? rec.getNextRankXp() : DevotionSavedData.RANK_2_XP;

        String facts = buildLiveFacts(sl, sp, deity, rec, isOwnGod, rank, nextXp, rawQuestion);
        String offline = buildOfflineSpeech(sl, sp, deity, rec, isOwnGod, rank, nextXp);
        String deityName = Component.translatable(deity.getNameKey()).getString();

        BabaYagaLLMClient.consultDeityAsync(sp, deityName, personaFor(deity), facts, offline, rawQuestion, reply -> {
            sp.sendSystemMessage(Component.literal("[" + deityName + "] ")
                    .withStyle(deity.getColor(), ChatFormatting.BOLD)
                    .append(Component.literal("«" + reply + "»")
                            .withStyle(ChatFormatting.WHITE, ChatFormatting.ITALIC)));
        });
    }

    private static String personaFor(Deity deity) {
        return switch (deity) {
            case LEONARD -> "Hablas como el elegante y mordaz Gran Maestro del Sabbat. Te apasionan la alquimia del caldero, la Urna de Léonard, las brujas reunidas de noche y el fuego negro. Llamas al jugador 'aprendiz' o 'adepto'.";
            case LILITH -> "Hablas como la antigua y orgullosa Madre de la Sangre y la Noche. Valorizas la astucia nocturna, la sed carmesí, el sigilo y los rituales bajo la luna. Tu tono es sereno, noble y peligroso.";
            case HUNTSMAN -> "Hablas como Cernunnos, señor ancestral del bosque y la Cacería Salvaje. Tu voz es primitiva y firme; respetas la fuerza bajo cielo abierto, la lluvia, los lobos, los familiares y los instintos salvajes.";
            case DEATH -> "Hablas con calma seca y solemne (al estilo de la Muerte y su caballo Binky). Tratas las almas, los espejos, los no-muertos y el tiempo prestado con humor frío y claridad absoluta.";
            case TORMENT -> "Hablas como el juez frío del Laberinto de Tormento. Respetas la voluntad férrea, las maldiciones, los contratos sellados en sangre y el dominio del dolor sin vacilaciones.";
        };
    }

    private static String buildLiveFacts(ServerLevel sl, ServerPlayer sp, Deity deity,
                                         DevotionSavedData.DevotionRecord rec, boolean isOwnGod,
                                         int rank, int nextXp, String rawQuestion) {
        StringBuilder sb = new StringBuilder();
        boolean night = !sl.isDay();
        boolean fullMoon = MorphManager.isFullMoonNight(sl);
        sb.append("Jugador=").append(sp.getScoreboardName()).append(". ");
        sb.append("EsTuDevoto=").append(isOwnGod).append(", Rango=").append(rank)
                .append("/4, DevocionXP=").append(isOwnGod ? rec.xp : 0).append("/").append(nextXp).append(". ");
        sb.append("Noche=").append(night).append(", LunaLlena=").append(fullMoon).append(". ");
        sb.append("Ofrendas=").append(Component.translatable(deity.getOfferingsKey()).getString()).append(". ");
        sb.append("SiguientePaso=").append(nextGrowthStep(deity, rank, sp)).append(". ");
        MagicDataProvider.get(sp).ifPresent(d ->
                sb.append("NivelMagia=").append(d.getMagicLevel())
                        .append(", Senda=").append(d.getMajorPath().getId())
                        .append(" Nv.").append(d.getMajorPathLevel()).append(". "));
        if (deity == Deity.LEONARD) {
            sb.append("TieneUrna=").append(!LeonardsUrnBridge.findUrn(sp).isEmpty()).append(". ");
        } else if (deity == Deity.TORMENT) {
            sb.append("ContratosActivos=").append(DemonicContractSavedData.get(sl).countActiveForDebtor(sp.getUUID())).append(". ");
        }
        if (rawQuestion != null && !rawQuestion.isBlank()) {
            String kb = BabaYagaKnowledgeBase.retrieveContext(rawQuestion, 2, 500);
            if (!kb.isEmpty()) sb.append("BaseWitchery=").append(kb);
        }
        return sb.toString();
    }

    private static String buildOfflineSpeech(ServerLevel sl, ServerPlayer sp, Deity deity,
                                             DevotionSavedData.DevotionRecord rec, boolean isOwnGod,
                                             int rank, int nextXp) {
        String greeting = switch (deity) {
            case LEONARD -> isOwnGod
                    ? "Las brasas del Sabbat me hablan de ti, adepto (Rango " + rank + "/4, " + rec.xp + "/" + nextXp + " devoción)."
                    : "El humo del caldero se curva hacia ti. Haz Shift+Clic en mi estatua con Verruga del Nether, Polvo Blaze o Sangre Infernal para consagrarte.";
            case LILITH -> isOwnGod
                    ? "Tu sangre canta bajo mi velo (Rango " + rank + "/4, " + rec.xp + "/" + nextXp + " devoción)."
                    : "Te observo desde la penumbra. Ofréceme Redstone, Lana de Murciélago o Sangre de Lilith con Shift+Clic para seguirme.";
            case HUNTSMAN -> isOwnGod
                    ? "El viento trae tu rastro, cazador (Rango " + rank + "/4, " + rec.xp + "/" + nextXp + " devoción)."
                    : "El bosque aguarda tu paso. Ofréceme Hueso, Cuero, Rosa Lunar o Lengua de Perro con Shift+Clic para unirte a la Cacería.";
            case DEATH -> isOwnGod
                    ? "Binky y yo aún no tenemos tu página abierta (Rango " + rank + "/4, " + rec.xp + "/" + nextXp + " devoción)."
                    : "Toda bruja cruza mi umbral tarde o temprano. Ofréceme Arena de Almas, Rosa de Cripta o Polvo Espectral con Shift+Clic.";
            case TORMENT -> isOwnGod
                    ? "Las cadenas del Laberinto reconocen tu pulso (Rango " + rank + "/4, " + rec.xp + "/" + nextXp + " devoción)."
                    : "Si buscas poder sin piedad, ofréceme Obsidiana Llorosa, Cordel Atormentado o un Corazón Demoníaco con Shift+Clic.";
        };
        return greeting + " " + nextGrowthStep(deity, rank, sp);
    }

    private static String nextGrowthStep(Deity deity, int rank, ServerPlayer sp) {
        return switch (deity) {
            case LEONARD -> {
                if (rank <= 1) yield "Siguiente meta: reza junto a un Caldero de noche con Polvo Blaze o Brebajes para alcanzar Rango II y recargar tu Urna.";
                if (LeonardsUrnBridge.findUrn(sp).isEmpty()) yield "Consigue la Urna de Léonard venciendo al jefe witchery:leonard (caldero con 10.000 de poder + Sombrero de Bruja) para aprovechar mis cargas.";
                if (rank == 2) yield "Llega a 300 de devoción para despertar el Milagro del Sabbat (Shift+Clic mano vacía en mi estatua o vela).";
                if (rank == 3) yield "Alcanza 700 de devoción para Rango IV: Urna de hasta 10 cargas, -15% coste en los Sellos de Léonard y 2 Sabuesos aliados.";
                yield "Ya eres mi Elegido. Enciende tu caldero, carga tus 4 runas y usa el Milagro del Sabbat en tus batallas.";
            }
            case LILITH -> {
                if (rank <= 1) yield "Reza de noche con Redstone, Lana de Murciélago o Rosa de Sangre para llegar a Rango II (robo de vida y sangre vampírica al golpear de noche).";
                if (rank == 2) yield "Sube a 300 de devoción para invocar Velo de Sangre (ceguera, debilidad y +40% cura).";
                if (rank == 3) yield "Llega a 700 para +20% daño nocturno, -15% coste en Artes Oscuras e Invisibilidad en tu Milagro.";
                yield "Domina la noche, usa el Cáliz de Sangre y caza cuando el sol se oculte.";
            }
            case HUNTSMAN -> {
                if (rank <= 1) yield "Reza bajo cielo abierto (mejor con lluvia o Luna Llena) para llegar a Rango II (+15% daño exterior y +25% XP de Familiar/Animago/Licántropo).";
                if (rank == 2) yield "Alcanza 300 de devoción para hacer sonar el Cuerno de la Cacería y potenciar también a tu manada.";
                if (rank == 3) yield "Llega a 700 para velocidad exterior constante, -15% coste en Transfiguración y 2 Lobos aliados.";
                yield "Corre con tu manada y mantén la Cacería Salvaje viva en cada luna.";
            }
            case DEATH -> {
                if (rank <= 1) yield "Reza con Polvo Espectral, Rosa de Cripta o Arena de Almas para llegar a Rango II (+25% daño vs no-muertos y tregua con Phantoms).";
                if (rank == 2) yield "Llega a 300 para empuñar la Guadaña del Umbral y purgar maldiciones en combate.";
                if (rank == 3) yield "Alcanza 700 para recibir mi Prórroga del Umbral (evita 1 muerte cada 30 min sin deuda) y -15% coste en Encantamientos.";
                yield "Camina en paz entre vivos y espectros; tu tiempo está bien guardado.";
            }
            case TORMENT -> {
                if (rank <= 1) yield "Reza en el Nether o de noche con Obsidiana Llorosa o Cordel Atormentado para Rango II (+15% daño vs ardientes/debilitados y -25% XP en tributos).";
                if (rank == 2) yield "Alcanza 300 para desatar Ecos del Laberinto con cadenas etéreas y Herida Maldita.";
                if (rank == 3) yield "Llega a 700 para -15% coste en Artes Oscuras, perdones de faltas en contratos del Tormento y defensa ante el destierro.";
                yield "Tu voluntad no flaquea. Usa los contratos faustianos como arma y no como cadena.";
            }
        };
    }
}
