package com.brianchirinos.witcheryexpansion.path;

/**
 * Current active physical/spectral morph state of a player, synced to all clients for visual rendering & hitboxes.
 */
public enum ActiveMorph {
    HUMAN("human", 0.6f, 1.8f, 1.62f),
    ANIMAGUS_OWL("animagus_owl", 0.5f, 0.65f, 0.45f),
    ANIMAGUS_CAT("animagus_cat", 0.6f, 0.7f, 0.5f),
    ANIMAGUS_STAG("animagus_stag", 0.9f, 1.7f, 1.45f),
    ANIMAGUS_GRIM("animagus_grim", 0.75f, 0.9f, 0.7f),
    ANIMAGUS_SALAMANDER("animagus_salamander", 0.7f, 0.55f, 0.4f),
    VAMPIRE_BAT("vampire_bat", 0.5f, 0.6f, 0.4f),
    VAMPIRE_MIST("vampire_mist", 0.6f, 1.3f, 1.1f),
    WEREWOLF_WOLF("werewolf_wolf", 0.65f, 0.85f, 0.68f),
    WEREWOLF_BEAST("werewolf_beast", 0.9f, 2.25f, 1.95f),
    SPIRIT_SMOKE_AUROR("spirit_smoke_auror", 0.6f, 1.2f, 1.0f),
    SPIRIT_SMOKE_DEMENTOR("spirit_smoke_dementor", 0.6f, 1.2f, 1.0f);

    private final String id;
    private final float width;
    private final float height;
    private final float eyeHeight;

    ActiveMorph(String id, float width, float height, float eyeHeight) {
        this.id = id;
        this.width = width;
        this.height = height;
        this.eyeHeight = eyeHeight;
    }

    public String getId() {
        return id;
    }

    public float getWidth() {
        return width;
    }

    public float getHeight() {
        return height;
    }

    public float getEyeHeight() {
        return eyeHeight;
    }

    public boolean isFlyingMorph() {
        return this == ANIMAGUS_OWL || this == VAMPIRE_BAT
                || this == SPIRIT_SMOKE_AUROR || this == SPIRIT_SMOKE_DEMENTOR;
    }

    public boolean isAnimagus() {
        return name().startsWith("ANIMAGUS_");
    }

    public static ActiveMorph fromAnimagus(AnimagusForm form) {
        return switch (form) {
            case OWL -> ANIMAGUS_OWL;
            case CAT -> ANIMAGUS_CAT;
            case STAG -> ANIMAGUS_STAG;
            case GRIM -> ANIMAGUS_GRIM;
            case SALAMANDER -> ANIMAGUS_SALAMANDER;
        };
    }

    public static ActiveMorph byId(String id) {
        if (id == null) return HUMAN;
        for (ActiveMorph m : values()) {
            if (m.id.equalsIgnoreCase(id) || m.name().equalsIgnoreCase(id)) return m;
        }
        return HUMAN;
    }
}
