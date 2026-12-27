package com.brianchirinos.witcheryexpansion.demon;

import net.minecraft.ChatFormatting;

/**
 * Faustian contract clauses: real immediate power paired with an escalating periodic tribute.
 */
public enum FaustianClause {
    POWER("power", ChatFormatting.RED, 48000L, 3),         // 2 MC days — combat, energy & altar edge
    SALVATION("salvation", ChatFormatting.DARK_RED, 36000L, 5), // 1.5 MC days — cheats death once/cycle
    VENGEANCE("vengeance", ChatFormatting.DARK_PURPLE, 48000L, 3), // 2 MC days — hounds hunt Taglock target
    WEALTH("wealth", ChatFormatting.GOLD, 48000L, 4);      // 2 MC days — infernal/koboldite tribute payout

    private final String id;
    private final ChatFormatting color;
    private final long cycleTicks;
    private final int baseXpLevels;

    FaustianClause(String id, ChatFormatting color, long cycleTicks, int baseXpLevels) {
        this.id = id;
        this.color = color;
        this.cycleTicks = cycleTicks;
        this.baseXpLevels = baseXpLevels;
    }

    public String getId() {
        return id;
    }

    public ChatFormatting getColor() {
        return color;
    }

    public long getCycleTicks() {
        return cycleTicks;
    }

    public int getXpCost(int tributeTier) {
        return Math.min(20, baseXpLevels + Math.max(0, tributeTier - 1));
    }

    public String getTranslationKey() {
        return "faustian_clause.witchery_expansion." + id;
    }

    public String getDescriptionKey() {
        return "faustian_clause.witchery_expansion." + id + ".desc";
    }

    public String getTributeHintKey() {
        return "faustian_clause.witchery_expansion." + id + ".tribute";
    }

    public FaustianClause next() {
        FaustianClause[] vals = values();
        return vals[(ordinal() + 1) % vals.length];
    }

    public static FaustianClause byId(String id) {
        if (id == null) return POWER;
        for (FaustianClause c : values()) {
            if (c.id.equalsIgnoreCase(id)) return c;
        }
        return POWER;
    }
}
