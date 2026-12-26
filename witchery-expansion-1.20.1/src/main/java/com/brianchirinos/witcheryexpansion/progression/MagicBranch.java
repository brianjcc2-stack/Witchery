package com.brianchirinos.witcheryexpansion.progression;

/**
 * Eight Witchcraft Vocations (Specializations) with dedicated Rank 1-10 XP progression and Specialist titles:
 * 1. ALCHEMY   - Maestro de Pociones (Caldero, Custom Brews, Dispersals, Piedra Filosofal)
 * 2. HERBOLOGY - Herbologista (Boline Astral, Cepas Consagradas, Jardín Guardián, Mutación)
 * 3. SORCERY   - Hechicero (Simbología de 27 Conjuros, Rama Mística, Combos, Priori Incantatem)
 * 4. RITUALS   - Ritualista (Geometría de Círculos, Altar, Fidelio, Red Flu, Sastrería)
 * 5. CURSES    - Malefactor (Artes Oscuras, Silencio, Amnesia, Marca Tenebrosa, Dementor)
 * 6. SPIRIT    - Médium (Infusiones del Alma, Espejos, Legeremancia, Tarot)
 * 7. BLOOD     - Maestro del Vudú y Pactos (Taglocks, Poppets, Juramentos, Faustiano, Horrocrux)
 * 8. NATURE    - Domador de Familiares (Vínculo Familiar 1-10, Bestiario, Escobas, Baba Yaga)
 */
public enum MagicBranch {
    ALCHEMY("alchemy", 0x4ECDC4),
    HERBOLOGY("herbology", 0x80ED99),
    SORCERY("sorcery", 0xFFD166),
    RITUALS("rituals", 0xB388EB),
    CURSES("curses", 0xD7263D),
    SPIRIT("spirit", 0x64B5F6),
    BLOOD("blood", 0x9E2A2B),
    NATURE("nature", 0x52B788);

    private final String id;
    private final int color;

    MagicBranch(String id, int color) {
        this.id = id;
        this.color = color;
    }

    public String getId() {
        return id;
    }

    public int getColor() {
        return color;
    }

    public String getTranslationKey() {
        return "branch.witchery_expansion." + id;
    }

    public String getDescriptionKey() {
        return "branch.witchery_expansion." + id + ".desc";
    }

    public String getPassiveBonusKey() {
        return "branch.witchery_expansion." + id + ".bonus";
    }

    public static MagicBranch byId(String id) {
        if (id == null || id.isBlank()) return null;
        for (MagicBranch branch : values()) {
            if (branch.id.equalsIgnoreCase(id) || branch.name().equalsIgnoreCase(id)) {
                return branch;
            }
        }
        return ALCHEMY;
    }
}
