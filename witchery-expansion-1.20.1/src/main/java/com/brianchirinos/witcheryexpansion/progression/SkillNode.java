package com.brianchirinos.witcheryexpansion.progression;

import java.util.List;

/**
 * A node inside one of the six Witchery mastery branches.
 * Every bonus targets authentic Witchery systems (Cauldron, Altar, Ritual Circles,
 * Curses, Poppets, Familiars, Infusions, Spirit/Floo, Blood Pacts).
 */
public record SkillNode(
        String id,
        MagicBranch branch,
        int tier,
        int cost,
        List<String> prerequisites,
        List<String> unlockedCodexIds,
        float altarCostReduction,
        float brewPowerBonus,
        float ritualStabilityBonus,
        float cursePenetrationBonus,
        float familiarSynergyBonus
) {
    public String getTranslationKey() {
        return "skill.witchery_expansion." + id;
    }

    public String getDescriptionKey() {
        return "skill.witchery_expansion." + id + ".desc";
    }
}
