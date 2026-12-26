package com.brianchirinos.witcheryexpansion.progression;

/**
 * Elemental and arcane affinities (Ars Magica 2 style).
 * Casting spells shifts affinity weights; high affinity discounts matching spells
 * while slightly penalizing the opposing affinity.
 */
public enum Affinity {
    NATURE("nature", 0x55AA44, "shadow"),
    FLAME("flame", 0xFF6B35, "frost"),
    FROST("frost", 0x70D6FF, "flame"),
    STORM("storm", 0xFFE66D, "spirit"),
    SHADOW("shadow", 0x5E4B8B, "nature"),
    SPIRIT("spirit", 0xA8E0FF, "storm");

    private final String id;
    private final int color;
    private final String oppositeId;

    Affinity(String id, int color, String oppositeId) {
        this.id = id;
        this.color = color;
        this.oppositeId = oppositeId;
    }

    public String getId() {
        return id;
    }

    public int getColor() {
        return color;
    }

    public Affinity getOpposite() {
        return byId(oppositeId);
    }

    public String getTranslationKey() {
        return "affinity.witchery_expansion." + id;
    }

    public static Affinity byId(String id) {
        for (Affinity affinity : values()) {
            if (affinity.id.equalsIgnoreCase(id)) {
                return affinity;
            }
        }
        return NATURE;
    }
}
