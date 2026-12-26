package com.brianchirinos.witcheryexpansion.brewing;

/**
 * Custom Cauldron Brew Dispersal modes ported from 1.7.10:
 * - CHAIN: arcs up to 5 nearby targets with magic particle lines
 * - MANTLE: wraps the witch in a 60s retaliatory shroud that curses attackers
 * - SPIRIT: summons homing spectral wisps that carry the cauldron brew to enemies
 */
public enum BrewDispersalType {
    CHAIN("chain", "dispersal_chain", 0x56CFE1),
    MANTLE("mantle", "dispersal_mantle", 0x9D4EDD),
    SPIRIT("spirit", "dispersal_spirit", 0xA8E0FF);

    private final String id;
    private final String codexId;
    private final int color;

    BrewDispersalType(String id, String codexId, int color) {
        this.id = id;
        this.codexId = codexId;
        this.color = color;
    }

    public String getId() {
        return id;
    }

    public String getCodexId() {
        return codexId;
    }

    public int getColor() {
        return color;
    }

    public static BrewDispersalType byId(String id) {
        for (BrewDispersalType t : values()) {
            if (t.id.equalsIgnoreCase(id)) return t;
        }
        return CHAIN;
    }
}
