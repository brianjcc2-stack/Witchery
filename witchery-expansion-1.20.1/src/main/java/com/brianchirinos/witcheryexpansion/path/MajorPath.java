package com.brianchirinos.witcheryexpansion.path;

/**
 * Exclusive Major Identity Paths (Levels 1-10 with dedicated Path XP), structured in 3 symmetrical axes:
 * 1. Order vs. Darkness (Human Mastery): WHITE_WITCH (Auror) <-> DARK_WITCH (Death Eater / Dark Witch)
 * 2. Gothic Night Curses:                VAMPIRE             <-> WEREWOLF
 * 3. Living Nature vs. Ethereal Veil:    ANIMAGUS            <-> SPIRIT_WALKER
 */
public enum MajorPath {
    NONE("none", 0xCFCFCF, false, "none"),
    WHITE_WITCH("white_witch", 0xFFF3B0, false, "order_dark"),
    DARK_WITCH("dark_witch", 0x9D4EDD, false, "order_dark"),
    VAMPIRE("vampire", 0xE63946, true, "gothic"),
    WEREWOLF("werewolf", 0xE09F3E, true, "gothic"),
    ANIMAGUS("animagus", 0x52B788, false, "nature_spirit"),
    SPIRIT_WALKER("spirit_walker", 0x64DFDF, false, "nature_spirit");

    private final String id;
    private final int color;
    private final boolean cursedBeast;
    private final String axisId;

    MajorPath(String id, int color, boolean cursedBeast, String axisId) {
        this.id = id;
        this.color = color;
        this.cursedBeast = cursedBeast;
        this.axisId = axisId;
    }

    public String getId() {
        return id;
    }

    public int getColor() {
        return color;
    }

    public boolean isCursedBeast() {
        return cursedBeast;
    }

    public String getAxisId() {
        return axisId;
    }

    public MajorPath getOpposite() {
        return switch (this) {
            case WHITE_WITCH -> DARK_WITCH;
            case DARK_WITCH -> WHITE_WITCH;
            case VAMPIRE -> WEREWOLF;
            case WEREWOLF -> VAMPIRE;
            case ANIMAGUS -> SPIRIT_WALKER;
            case SPIRIT_WALKER -> ANIMAGUS;
            case NONE -> NONE;
        };
    }

    public String getTranslationKey() {
        return "path.witchery_expansion." + id;
    }

    public String getAxisTranslationKey() {
        return "axis.witchery_expansion." + axisId;
    }

    public String getSummaryKey() {
        return "path.witchery_expansion." + id + ".desc";
    }

    public String getInitiationKey() {
        return "path.witchery_expansion." + id + ".init";
    }

    public String getXpSourceKey() {
        return "path.witchery_expansion." + id + ".xp_source";
    }

    public String getLevelFeatureKey(int level) {
        int clamped = Math.max(1, Math.min(10, level));
        return "path.witchery_expansion." + id + ".lvl." + clamped;
    }

    public static MajorPath[] selectablePaths() {
        return new MajorPath[]{WHITE_WITCH, DARK_WITCH, VAMPIRE, WEREWOLF, ANIMAGUS, SPIRIT_WALKER};
    }

    public static MajorPath byId(String id) {
        if (id == null) return NONE;
        for (MajorPath p : values()) {
            if (p.id.equalsIgnoreCase(id) || p.name().equalsIgnoreCase(id)) return p;
        }
        if ("spirit".equalsIgnoreCase(id) || "espiritu".equalsIgnoreCase(id)) return SPIRIT_WALKER;
        if ("auror".equalsIgnoreCase(id)) return WHITE_WITCH;
        if ("tenebroso".equalsIgnoreCase(id) || "mortifago".equalsIgnoreCase(id)) return DARK_WITCH;
        return NONE;
    }
}
