package com.brianchirinos.witcheryexpansion.coven;

/**
 * The Rite of the Seven Wonders required along the path to Supreme Witch.
 */
public enum SevenWonder {
    TELEKINESIS("Telekinesis", "I. Telekinesis",
            "«La materia inerte se inclina ante tu mente invisible.»"),
    CONCILIUM("Concilium", "II. Concilium",
            "«Has doblegado una voluntad ajena bajo el peso de tu voz.»"),
    THERMOKINESIS("Thermokinesis", "III. Thermokinesis",
            "«El fuego primordial arde al compás de tu sangre.»"),
    DESCENSUM("Descensum", "IV. Descensum",
            "«Tu alma ha cruzado el velo del Más Allá y ha regresado intacta.»"),
    VITALUM_VITALIS("VitalumVitalis", "V. Vitalum Vitalis",
            "«Has equilibrado la balanza sagrada entre la vida y la muerte.»"),
    TRANSMUTATION("Transmutation", "VI. Transmutation",
            "«El espacio y la materia se pliegan bajo tus pasos.»"),
    DIVINATION("Divination", "VII. Divination",
            "«Ningún misterio permanece oculto ante tu segunda vista.»");

    private final String key;
    private final String displayTitle;
    private final String loreQuote;

    SevenWonder(String key, String displayTitle, String loreQuote) {
        this.key = key;
        this.displayTitle = displayTitle;
        this.loreQuote = loreQuote;
    }

    public String getKey() {
        return key;
    }

    public String getDisplayTitle() {
        return displayTitle;
    }

    public String getLoreQuote() {
        return loreQuote;
    }

    public static SevenWonder byKey(String key) {
        for (SevenWonder w : values()) {
            if (w.key.equalsIgnoreCase(key) || w.name().equalsIgnoreCase(key)) {
                return w;
            }
        }
        return null;
    }
}
