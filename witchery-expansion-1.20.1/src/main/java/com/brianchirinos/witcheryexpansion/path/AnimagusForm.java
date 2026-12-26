package com.brianchirinos.witcheryexpansion.path;

import com.brianchirinos.witcheryexpansion.progression.Affinity;

/**
 * Animagus animal forms revealed by dominant Affinity (or attuned by Supreme Witch).
 */
public enum AnimagusForm {
    OWL("owl", 0.5f, 0.65f, 0.45f, 0xA8E0FF),
    CAT("cat", 0.6f, 0.7f, 0.5f, 0x7B5EA7),
    STAG("stag", 0.9f, 1.7f, 1.45f, 0x95D5B2),
    GRIM("grim", 0.75f, 0.9f, 0.7f, 0xD62828),
    SALAMANDER("salamander", 0.7f, 0.55f, 0.4f, 0xFF7B00);

    private final String id;
    private final float width;
    private final float height;
    private final float eyeHeight;
    private final int color;

    AnimagusForm(String id, float width, float height, float eyeHeight, int color) {
        this.id = id;
        this.width = width;
        this.height = height;
        this.eyeHeight = eyeHeight;
        this.color = color;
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

    public int getColor() {
        return color;
    }

    public String getTranslationKey() {
        return "animagus.witchery_expansion." + id;
    }

    public static AnimagusForm fromAffinity(Affinity dominant) {
        if (dominant == null) return OWL;
        return switch (dominant) {
            case SPIRIT, STORM -> OWL;
            case SHADOW -> CAT;
            case NATURE -> STAG;
            case FROST -> GRIM;
            case FLAME -> SALAMANDER;
        };
    }

    public static AnimagusForm byId(String id) {
        if (id == null) return OWL;
        for (AnimagusForm f : values()) {
            if (f.id.equalsIgnoreCase(id) || f.name().equalsIgnoreCase(id)) return f;
        }
        return OWL;
    }
}
