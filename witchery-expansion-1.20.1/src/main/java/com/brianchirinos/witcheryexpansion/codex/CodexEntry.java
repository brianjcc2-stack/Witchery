package com.brianchirinos.witcheryexpansion.codex;

import com.brianchirinos.witcheryexpansion.progression.Affinity;
import com.brianchirinos.witcheryexpansion.progression.MagicBranch;

/**
 * An entry in the Witchery Expansion Codex representing a native Witchery mechanic,
 * custom brew effect, dispersal, ritual, curse, or folklore relic.
 */
public record CodexEntry(
        String id,
        Category category,
        MagicBranch branch,
        Affinity affinity,
        int tier,
        String loreOrigin,
        boolean unlockedByDefault
) {
    public enum Category {
        BREW_EFFECT,
        DISPERSAL,
        RITUAL,
        CURSE,
        RELIC_TRAVEL
    }

    public String getNameKey() {
        return "codex.witchery_expansion." + id;
    }

    public String getDescriptionKey() {
        return "codex.witchery_expansion." + id + ".desc";
    }
}
