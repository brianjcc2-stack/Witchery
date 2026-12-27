package com.brianchirinos.witcheryexpansion.capability;

import com.brianchirinos.witcheryexpansion.codex.CodexEntry;
import com.brianchirinos.witcheryexpansion.codex.CodexRegistry;
import com.brianchirinos.witcheryexpansion.config.ModConfig;
import com.brianchirinos.witcheryexpansion.path.ActiveMorph;
import com.brianchirinos.witcheryexpansion.path.AnimagusForm;
import com.brianchirinos.witcheryexpansion.path.MajorPath;
import com.brianchirinos.witcheryexpansion.progression.Affinity;
import com.brianchirinos.witcheryexpansion.progression.MagicBranch;
import com.brianchirinos.witcheryexpansion.progression.SkillNode;
import com.brianchirinos.witcheryexpansion.progression.SkillRegistry;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public class PlayerMagicData implements IPlayerMagicData {
    private int magicLevel = 1;
    private float xp = 0f;
    private int skillPoints = 2;

    // Specialist Vocations (replaces single Supreme Witch throne)
    @Nullable
    private MagicBranch primarySpecialty = null;
    @Nullable
    private MagicBranch secondarySpecialty = null;

    // Personal Specialist Aura
    private boolean auraEnabled = true;
    private int auraColor = 0; // 0 = auto from Primary Specialty or Major Path
    private int auraDensity = 2;

    private String activeCovenTaskId = "";
    private int covenTasksCompleted = 0;
    private int weeklyQuestsCompleted = 0;
    private int lastWeeklyClaimedWeek = -1;

    private long lastDeathGameTime = 0L;
    private long lastMagicActivityTime = 0L;
    private long lastCovenTaskTime = 0L;
    private long lastRaidGameTime = 0L;

    // 6 Major Identity Paths (Levels 1-10 + Path XP)
    private MajorPath majorPath = MajorPath.NONE;
    private int majorPathLevel = 0;
    private float pathXp = 0f;
    private int inquisitorContracts = 0;
    private AnimagusForm animagusForm = AnimagusForm.OWL;
    private ActiveMorph activeMorph = ActiveMorph.HUMAN;
    private int bloodPool = 250;

    private int spiritLevel = 0;
    private boolean aurorSmokeStyle = true;
    private ListTag voidVaultItems = new ListTag();

    // Infusions & Symbology
    private String infusionType = "none";
    private float infusionEnergy = 150f;
    private boolean lightShieldActive = false;
    private final Map<String, Integer> spellCastCounts = new LinkedHashMap<>();

    // Coven Sisters & Goblin Merchant
    private int recruitedCovenCount = 0;
    private int dailyGoblinExchanges = 0;
    private long lastGoblinExchangeDay = -1L;

    // Mirror Mansion
    private int mirrorMansionIndex = 0;
    private int mirrorExpansionTier = 0;
    private boolean mirrorStarryCeiling = false;
    private String mirrorReturnPos = "";

    private int notoriety = 0;
    private boolean horrocrux = false;
    private String unbreakableVowId = "";

    // Familiar Subsystem (Levels 1-10 + XP)
    private String familiarType = "";
    private String familiarName = "";
    private int familiarLevel = 1;
    private float familiarXp = 0f;
    private CompoundTag pocketedFamiliarTag = new CompoundTag();

    private final Map<MagicBranch, Integer> branchXp = new EnumMap<>(MagicBranch.class);
    private final Map<Affinity, Float> affinities = new EnumMap<>(Affinity.class);
    private final Set<String> unlockedSkills = new LinkedHashSet<>();
    private final Set<String> completedWonders = new LinkedHashSet<>();
    private final Map<String, Integer> defeatedBosses = new LinkedHashMap<>();

    public PlayerMagicData() {
        for (MagicBranch branch : MagicBranch.values()) branchXp.put(branch, 0);
        for (Affinity affinity : Affinity.values()) affinities.put(affinity, 0f);
    }

    @Override
    public int getMagicLevel() {
        return magicLevel;
    }

    @Override
    public void setMagicLevel(int level) {
        int max = ModConfig.MAX_MAGIC_LEVEL.get();
        this.magicLevel = Math.max(1, Math.min(max, level));
    }

    @Override
    public float getXp() {
        return xp;
    }

    @Override
    public void setXp(float xp) {
        this.xp = Math.max(0f, xp);
    }

    @Override
    public float getXpForNextLevel() {
        // Smoother early initiation curve (Levels 1-12) so base Witchery onboarding feels rewarding without grinding
        if (magicLevel <= 12) {
            return Math.round(45f + (magicLevel - 1) * 32f + (float) Math.pow(magicLevel, 1.22) * 5f);
        }
        return Math.round(60f + (magicLevel - 1) * 45f + (float) Math.pow(magicLevel, 1.35) * 8f);
    }

    @Override
    public boolean addXp(float amount, MagicBranch branch) {
        if (amount <= 0f) return false;
        float scaled = amount * ModConfig.XP_MULTIPLIER.get().floatValue();
        this.xp += scaled;
        if (branch != null) {
            float specMult = branch == primarySpecialty ? 1.25f : (branch == secondarySpecialty ? 1.10f : 1.0f);
            branchXp.merge(branch, Math.max(1, Math.round(scaled * specMult)), Integer::sum);
        }

        // Companion Familiar passively earns 35% of magical XP!
        if (!familiarType.isEmpty()) {
            addFamiliarXp(scaled * 0.35f);
        }

        boolean leveledUp = false;
        int maxLevel = ModConfig.MAX_MAGIC_LEVEL.get();
        while (magicLevel < maxLevel && xp >= getXpForNextLevel()) {
            xp -= getXpForNextLevel();
            magicLevel++;
            skillPoints += ModConfig.SKILL_POINTS_PER_LEVEL.get();
            leveledUp = true;
        }
        if (magicLevel >= maxLevel) xp = 0f;
        return leveledUp;
    }

    @Override
    public int getSkillPoints() {
        return skillPoints;
    }

    @Override
    public void setSkillPoints(int points) {
        this.skillPoints = Math.max(0, points);
    }

    @Override
    public float getAltarCostReduction() {
        float total = 0f;
        for (String id : unlockedSkills) {
            SkillNode node = SkillRegistry.get(id);
            if (node != null) total += node.altarCostReduction();
        }
        if ("cat".equals(familiarType)) total += 0.08f + familiarLevel * 0.006f;
        // Distributed Ritualist Vocation bonus (replaces Supreme global discount)
        total += getBranchRank(MagicBranch.RITUALS) * 0.012f;
        if (primarySpecialty == MagicBranch.RITUALS) total += 0.10f;
        else if (secondarySpecialty == MagicBranch.RITUALS) total += 0.05f;
        float cap = ModConfig.MAX_ALTAR_DISCOUNT.get().floatValue();
        return Math.min(cap, total);
    }

    @Override
    public float getBrewPowerBonus() {
        float total = 0f;
        for (String id : unlockedSkills) {
            SkillNode node = SkillRegistry.get(id);
            if (node != null) total += node.brewPowerBonus();
        }
        if ("toad".equals(familiarType)) total += 0.10f + familiarLevel * 0.01f;
        // Distributed Potions Master & Herbologist scaling
        total += getBranchRank(MagicBranch.ALCHEMY) * 0.02f;
        total += getBranchRank(MagicBranch.HERBOLOGY) * 0.012f;
        if (primarySpecialty == MagicBranch.ALCHEMY) total += 0.15f;
        else if (secondarySpecialty == MagicBranch.ALCHEMY) total += 0.08f;
        if (primarySpecialty == MagicBranch.HERBOLOGY) total += 0.08f;
        return total;
    }

    @Override
    public float getRitualStabilityBonus() {
        float total = 0f;
        for (String id : unlockedSkills) {
            SkillNode node = SkillRegistry.get(id);
            if (node != null) total += node.ritualStabilityBonus();
        }
        total += getBranchRank(MagicBranch.RITUALS) * 0.02f;
        total += getBranchRank(MagicBranch.SPIRIT) * 0.01f;
        if (primarySpecialty == MagicBranch.RITUALS) total += 0.18f;
        else if (secondarySpecialty == MagicBranch.RITUALS) total += 0.09f;
        return total;
    }

    @Override
    public float getCursePenetrationBonus() {
        float total = 0f;
        for (String id : unlockedSkills) {
            SkillNode node = SkillRegistry.get(id);
            if (node != null) total += node.cursePenetrationBonus();
        }
        total += getBranchRank(MagicBranch.CURSES) * 0.02f;
        total += getBranchRank(MagicBranch.BLOOD) * 0.015f;
        if (primarySpecialty == MagicBranch.CURSES || primarySpecialty == MagicBranch.BLOOD) total += 0.15f;
        else if (secondarySpecialty == MagicBranch.CURSES || secondarySpecialty == MagicBranch.BLOOD) total += 0.08f;
        if (majorPath == MajorPath.DARK_WITCH) total += majorPathLevel * 0.018f;
        return total;
    }

    @Override
    public float getFamiliarSynergyBonus() {
        float total = 0f;
        for (String id : unlockedSkills) {
            SkillNode node = SkillRegistry.get(id);
            if (node != null) total += node.familiarSynergyBonus();
        }
        if (!familiarType.isEmpty()) total += 0.10f + familiarLevel * 0.02f;
        total += getBranchRank(MagicBranch.NATURE) * 0.025f;
        if (primarySpecialty == MagicBranch.NATURE) total += 0.15f;
        if (majorPath == MajorPath.ANIMAGUS) total += majorPathLevel * 0.02f;
        return total;
    }

    @Override
    public int getBranchXp(MagicBranch branch) {
        return branchXp.getOrDefault(branch, 0);
    }

    @Override
    public void setBranchXp(MagicBranch branch, int val) {
        if (branch != null) branchXp.put(branch, Math.max(0, val));
    }

    @Override
    public int getBranchRank(MagicBranch branch) {
        int bxp = getBranchXp(branch);
        // Cumulative thresholds: Rank 1=0, 2=120, 3=300, 4=540, 5=840, 6=1200, 7=1620, 8=2100, 9=2640, 10=3240
        int rank = 1;
        int needed = 120;
        int rem = bxp;
        while (rank < 10 && rem >= needed) {
            rem -= needed;
            rank++;
            needed += 60;
        }
        return rank;
    }

    @Override
    public int getBranchXpForNextRank(MagicBranch branch) {
        int bxp = getBranchXp(branch);
        int rank = 1;
        int needed = 120;
        int cumulative = 0;
        while (rank < 10 && bxp >= cumulative + needed) {
            cumulative += needed;
            rank++;
            needed += 60;
        }
        return rank >= 10 ? cumulative : (cumulative + needed);
    }

    @Override
    public String getBranchRankTitleKey(MagicBranch branch) {
        int r = getBranchRank(branch);
        if (r >= 10) return "rank.witchery_expansion.grandmaster";
        if (r >= 7) return "rank.witchery_expansion.specialist";
        if (r >= 5) return "rank.witchery_expansion.adept";
        if (r >= 3) return "rank.witchery_expansion.journeyman";
        return "rank.witchery_expansion.apprentice";
    }

    @Override
    public @Nullable MagicBranch getPrimarySpecialty() {
        return primarySpecialty;
    }

    @Override
    public void setPrimarySpecialty(@Nullable MagicBranch branch) {
        this.primarySpecialty = branch;
        if (branch != null && branch == secondarySpecialty) {
            this.secondarySpecialty = null;
        }
    }

    @Override
    public @Nullable MagicBranch getSecondarySpecialty() {
        return secondarySpecialty;
    }

    @Override
    public void setSecondarySpecialty(@Nullable MagicBranch branch) {
        if (branch != null && branch == primarySpecialty) return;
        this.secondarySpecialty = branch;
    }

    @Override
    public boolean isGrandMasterSpecialist() {
        if (primarySpecialty != null && getBranchRank(primarySpecialty) >= 7) return true;
        if (majorPath != MajorPath.NONE && majorPathLevel >= 8) return true;
        return magicLevel >= 25;
    }

    @Override
    public boolean isAuraEnabled() {
        return auraEnabled;
    }

    @Override
    public void setAuraEnabled(boolean enabled) {
        this.auraEnabled = enabled;
    }

    @Override
    public int getAuraColor() {
        return auraColor;
    }

    @Override
    public void setAuraColor(int color) {
        this.auraColor = color & 0xFFFFFF;
    }

    @Override
    public int getAuraDensity() {
        return auraDensity;
    }

    @Override
    public void setAuraDensity(int density) {
        this.auraDensity = Math.max(1, Math.min(10, density));
    }

    @Override
    public int getEffectiveAuraColor() {
        if (auraColor != 0) return auraColor;
        if (primarySpecialty != null) return primarySpecialty.getColor();
        if (majorPath != MajorPath.NONE) return majorPath.getColor();
        return 0x52B788;
    }

    @Override
    public float getAffinity(Affinity affinity) {
        return affinities.getOrDefault(affinity, 0f);
    }

    @Override
    public Affinity getDominantAffinity() {
        return affinities.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .filter(e -> e.getValue() > 0f)
                .map(Map.Entry::getKey)
                .orElse(Affinity.SPIRIT);
    }

    @Override
    public void shiftAffinity(Affinity affinity, float delta) {
        if (affinity == null || delta <= 0f) return;
        float current = affinities.getOrDefault(affinity, 0f);
        affinities.put(affinity, Math.min(100f, current + delta));

        Affinity opposite = affinity.getOpposite();
        float oppCurrent = affinities.getOrDefault(opposite, 0f);
        affinities.put(opposite, Math.max(0f, oppCurrent - delta * 0.4f));
    }

    @Override
    public Set<String> getUnlockedSkills() {
        return Collections.unmodifiableSet(unlockedSkills);
    }

    @Override
    public boolean hasSkill(String skillId) {
        return unlockedSkills.contains(skillId);
    }

    @Override
    public boolean canUnlockSkill(String skillId) {
        SkillNode node = SkillRegistry.get(skillId);
        if (node == null || unlockedSkills.contains(skillId)) return false;
        if (skillPoints < node.cost()) return false;
        if (!node.prerequisites().stream().allMatch(unlockedSkills::contains)) return false;

        // Specialist Tier Gating:
        // Tier 1-2: open to all witches
        // Tier 3 (Master): requires Primary or Secondary Specialty (or open slot to auto-assign)
        // Tier 4 (Grand Master): requires Primary Specialty (or open Primary slot to auto-assign)
        if (node.tier() == 3) {
            return primarySpecialty == node.branch()
                    || secondarySpecialty == node.branch()
                    || primarySpecialty == null
                    || secondarySpecialty == null;
        }
        if (node.tier() >= 4) {
            return primarySpecialty == node.branch() || primarySpecialty == null;
        }
        return true;
    }

    @Override
    public boolean unlockSkill(String skillId) {
        if (!canUnlockSkill(skillId)) return false;
        SkillNode node = SkillRegistry.get(skillId);
        if (node.tier() >= 4 && primarySpecialty == null) {
            primarySpecialty = node.branch();
        } else if (node.tier() == 3 && primarySpecialty != node.branch() && secondarySpecialty != node.branch()) {
            if (primarySpecialty == null) primarySpecialty = node.branch();
            else if (secondarySpecialty == null) secondarySpecialty = node.branch();
        }
        skillPoints -= node.cost();
        unlockedSkills.add(skillId);
        return true;
    }

    @Override
    public void unlockAll() {
        for (SkillNode node : SkillRegistry.all()) unlockedSkills.add(node.id());
    }

    @Override
    public Set<String> getUnlockedCodexIds() {
        Set<String> ids = new LinkedHashSet<>();
        for (CodexEntry entry : CodexRegistry.all()) {
            if (entry.unlockedByDefault()) ids.add(entry.id());
        }
        for (String skillId : unlockedSkills) {
            SkillNode node = SkillRegistry.get(skillId);
            if (node != null) ids.addAll(node.unlockedCodexIds());
        }
        return ids;
    }

    @Override
    public boolean hasCodexEntry(String codexId) {
        return getUnlockedCodexIds().contains(codexId);
    }

    @Override
    public boolean isSupremeWitch() {
        return isGrandMasterSpecialist();
    }

    @Override
    public void setSupremeWitch(boolean supreme) {
        if (supreme && primarySpecialty == null) {
            primarySpecialty = MagicBranch.ALCHEMY;
            branchXp.put(MagicBranch.ALCHEMY, Math.max(getBranchXp(MagicBranch.ALCHEMY), 2200));
        }
    }

    @Override
    public Set<String> getCompletedWonders() {
        return Collections.unmodifiableSet(completedWonders);
    }

    @Override
    public boolean hasCompletedWonder(String wonderKey) {
        return completedWonders.contains(wonderKey);
    }

    @Override
    public void completeWonder(String wonderKey) {
        if (wonderKey != null && !wonderKey.isBlank()) completedWonders.add(wonderKey);
    }

    @Override
    public String getActiveCovenTaskId() {
        return activeCovenTaskId;
    }

    @Override
    public void setActiveCovenTaskId(String taskId) {
        this.activeCovenTaskId = taskId != null ? taskId : "";
    }

    @Override
    public int getCovenTasksCompleted() {
        return covenTasksCompleted;
    }

    @Override
    public void setCovenTasksCompleted(int count) {
        this.covenTasksCompleted = Math.max(0, count);
    }

    @Override
    public int getWeeklyQuestsCompleted() {
        return weeklyQuestsCompleted;
    }

    @Override
    public void setWeeklyQuestsCompleted(int count) {
        this.weeklyQuestsCompleted = Math.max(0, count);
    }

    @Override
    public int getLastWeeklyClaimedWeek() {
        return lastWeeklyClaimedWeek;
    }

    @Override
    public void setLastWeeklyClaimedWeek(int week) {
        this.lastWeeklyClaimedWeek = week;
    }

    @Override
    public int getBossMasteryScore() {
        int sum = 0;
        for (int pts : defeatedBosses.values()) sum += pts;
        return sum;
    }

    @Override
    public void addBossDefeat(String bossKey, int points) {
        if (bossKey != null && !bossKey.isBlank()) defeatedBosses.merge(bossKey, points, Math::max);
    }

    @Override
    public long getLastDeathGameTime() {
        return lastDeathGameTime;
    }

    @Override
    public void setLastDeathGameTime(long time) {
        this.lastDeathGameTime = time;
    }

    @Override
    public long getLastMagicActivityTime() {
        return lastMagicActivityTime;
    }

    @Override
    public void recordMagicActivity(long time) {
        this.lastMagicActivityTime = time;
    }

    @Override
    public long getLastCovenTaskTime() {
        return lastCovenTaskTime;
    }

    @Override
    public void setLastCovenTaskTime(long time) {
        this.lastCovenTaskTime = time;
    }

    @Override
    public long getLastRaidGameTime() {
        return lastRaidGameTime;
    }

    @Override
    public void setLastRaidGameTime(long time) {
        this.lastRaidGameTime = time;
    }

    @Override
    public MajorPath getMajorPath() {
        return majorPath;
    }

    @Override
    public void setMajorPath(MajorPath path) {
        MajorPath next = path != null ? path : MajorPath.NONE;
        if (next != this.majorPath) {
            this.pathXp = 0f;
        }
        this.majorPath = next;
        if (this.majorPath == MajorPath.NONE) {
            this.majorPathLevel = 0;
            this.activeMorph = ActiveMorph.HUMAN;
        } else if (this.majorPathLevel == 0) {
            this.majorPathLevel = 1;
        }
        if (this.majorPath == MajorPath.SPIRIT_WALKER) {
            this.spiritLevel = Math.max(this.spiritLevel, this.majorPathLevel);
        }
    }

    @Override
    public int getMajorPathLevel() {
        return majorPath == MajorPath.NONE ? 0 : majorPathLevel;
    }

    @Override
    public void setMajorPathLevel(int level) {
        this.majorPathLevel = Math.max(0, Math.min(10, level));
        if (this.majorPathLevel == 0) {
            this.majorPath = MajorPath.NONE;
            this.pathXp = 0f;
            this.activeMorph = ActiveMorph.HUMAN;
        } else if (this.majorPath == MajorPath.SPIRIT_WALKER) {
            this.spiritLevel = this.majorPathLevel;
        }
    }

    @Override
    public float getPathXp() {
        return pathXp;
    }

    @Override
    public void setPathXp(float xp) {
        this.pathXp = Math.max(0f, xp);
    }

    @Override
    public float getPathXpForNextLevel() {
        if (majorPath == MajorPath.NONE || majorPathLevel >= 10) return 0f;
        return 80f + (majorPathLevel - 1) * 65f;
    }

    @Override
    public boolean addPathXp(float amount) {
        if (amount <= 0f || majorPath == MajorPath.NONE || majorPathLevel >= 10) return false;
        this.pathXp += amount;
        boolean leveled = false;
        while (majorPathLevel < 10 && pathXp >= getPathXpForNextLevel()) {
            pathXp -= getPathXpForNextLevel();
            majorPathLevel++;
            leveled = true;
            if (majorPath == MajorPath.SPIRIT_WALKER) {
                spiritLevel = majorPathLevel;
            }
        }
        if (majorPathLevel >= 10) pathXp = 0f;
        return leveled;
    }

    @Override
    public AnimagusForm getAnimagusForm() {
        return animagusForm;
    }

    @Override
    public void setAnimagusForm(AnimagusForm form) {
        this.animagusForm = form != null ? form : AnimagusForm.OWL;
    }

    @Override
    public ActiveMorph getActiveMorph() {
        return activeMorph;
    }

    @Override
    public void setActiveMorph(ActiveMorph morph) {
        this.activeMorph = morph != null ? morph : ActiveMorph.HUMAN;
    }

    @Override
    public int getInquisitorRank() {
        return majorPath == MajorPath.WHITE_WITCH ? majorPathLevel : 0;
    }

    @Override
    public void setInquisitorRank(int rank) {
        if (rank <= 0) {
            if (majorPath == MajorPath.WHITE_WITCH) setMajorPath(MajorPath.NONE);
        } else {
            setMajorPath(MajorPath.WHITE_WITCH);
            setMajorPathLevel(rank);
        }
    }

    @Override
    public int getInquisitorContracts() {
        return inquisitorContracts;
    }

    @Override
    public void setInquisitorContracts(int contracts) {
        this.inquisitorContracts = Math.max(0, contracts);
    }

    @Override
    public int getVampireRank() {
        return majorPath == MajorPath.VAMPIRE ? majorPathLevel : 0;
    }

    @Override
    public void setVampireRank(int rank) {
        if (rank <= 0) {
            if (majorPath == MajorPath.VAMPIRE) setMajorPath(MajorPath.NONE);
        } else {
            setMajorPath(MajorPath.VAMPIRE);
            setMajorPathLevel(rank);
        }
    }

    @Override
    public int getWerewolfRank() {
        return majorPath == MajorPath.WEREWOLF ? majorPathLevel : 0;
    }

    @Override
    public void setWerewolfRank(int rank) {
        if (rank <= 0) {
            if (majorPath == MajorPath.WEREWOLF) setMajorPath(MajorPath.NONE);
        } else {
            setMajorPath(MajorPath.WEREWOLF);
            setMajorPathLevel(rank);
        }
    }

    @Override
    public int getBloodPool() {
        return bloodPool;
    }

    @Override
    public void setBloodPool(int blood) {
        this.bloodPool = Math.max(0, Math.min(500, blood));
    }

    @Override
    public int getSpiritLevel() {
        if (majorPath == MajorPath.SPIRIT_WALKER) return majorPathLevel;
        return spiritLevel;
    }

    @Override
    public void setSpiritLevel(int level) {
        this.spiritLevel = Math.max(0, Math.min(10, level));
        if (majorPath == MajorPath.SPIRIT_WALKER && level > 0) {
            this.majorPathLevel = Math.max(1, Math.min(10, level));
        }
    }

    @Override
    public int getEffectiveSpiritLevel() {
        if (majorPath == MajorPath.SPIRIT_WALKER) {
            return majorPathLevel;
        }
        // Medium vocation grants up to Level 3 minor veil attunement; Levels 4-10 belong to SPIRIT_WALKER path
        int fromVocation = getBranchRank(MagicBranch.SPIRIT) / 3;
        return Math.min(3, Math.max(spiritLevel, fromVocation));
    }

    @Override
    public boolean isAurorSmokeStyle() {
        return aurorSmokeStyle;
    }

    @Override
    public void setAurorSmokeStyle(boolean auror) {
        this.aurorSmokeStyle = auror;
    }

    @Override
    public ListTag getVoidVaultItems() {
        return voidVaultItems;
    }

    @Override
    public void setVoidVaultItems(ListTag items) {
        this.voidVaultItems = items != null ? items : new ListTag();
    }

    @Override
    public String getInfusionType() {
        return infusionType;
    }

    @Override
    public void setInfusionType(String type) {
        this.infusionType = (type == null || type.isBlank()) ? "none" : type;
    }

    @Override
    public float getInfusionEnergy() {
        return infusionEnergy;
    }

    @Override
    public void setInfusionEnergy(float energy) {
        this.infusionEnergy = Math.max(0f, Math.min(getMaxInfusionEnergy(), energy));
    }

    @Override
    public float getMaxInfusionEnergy() {
        float base = 150f + (magicLevel - 1) * 12f;
        base += getBranchRank(MagicBranch.SORCERY) * 28f;
        base += getBranchRank(MagicBranch.SPIRIT) * 22f;
        if (primarySpecialty == MagicBranch.SORCERY) base += 200f;
        else if (primarySpecialty == MagicBranch.SPIRIT) base += 160f;
        if (majorPath == MajorPath.SPIRIT_WALKER) base += majorPathLevel * 25f;
        return base;
    }

    @Override
    public void addInfusionEnergy(float amount) {
        setInfusionEnergy(this.infusionEnergy + amount);
    }

    @Override
    public boolean consumeInfusionEnergy(float amount) {
        if (this.infusionEnergy < amount) return false;
        setInfusionEnergy(this.infusionEnergy - amount);
        return true;
    }

    @Override
    public boolean isLightShieldActive() {
        return lightShieldActive;
    }

    @Override
    public void setLightShieldActive(boolean active) {
        this.lightShieldActive = active;
    }

    @Override
    public int getSpellCasts(String spellId) {
        return spellCastCounts.getOrDefault(spellId, 0);
    }

    @Override
    public int getSpellMasteryGrade(String spellId) {
        int casts = spellCastCounts.getOrDefault(spellId, 0);
        if (casts >= 150) return 5;
        if (casts >= 75) return 4;
        if (casts >= 30) return 3;
        if (casts >= 10) return 2;
        return 1;
    }

    @Override
    public boolean incrementSpellCast(String spellId) {
        if (spellId == null || spellId.isBlank()) return false;
        int before = getSpellMasteryGrade(spellId);
        spellCastCounts.merge(spellId, 1, Integer::sum);
        return getSpellMasteryGrade(spellId) > before;
    }

    @Override
    public int getRecruitedCovenCount() {
        return recruitedCovenCount;
    }

    @Override
    public void setRecruitedCovenCount(int count) {
        this.recruitedCovenCount = Math.max(0, Math.min(6, count));
    }

    @Override
    public int getDailyGoblinExchanges() {
        return dailyGoblinExchanges;
    }

    @Override
    public void setDailyGoblinExchanges(int count) {
        this.dailyGoblinExchanges = Math.max(0, count);
    }

    @Override
    public long getLastGoblinExchangeDay() {
        return lastGoblinExchangeDay;
    }

    @Override
    public void setLastGoblinExchangeDay(long day) {
        this.lastGoblinExchangeDay = day;
    }

    @Override
    public int getMirrorMansionIndex() {
        return mirrorMansionIndex;
    }

    @Override
    public void setMirrorMansionIndex(int index) {
        this.mirrorMansionIndex = Math.max(0, index);
    }

    @Override
    public int getMirrorExpansionTier() {
        return mirrorExpansionTier;
    }

    @Override
    public void setMirrorExpansionTier(int tier) {
        this.mirrorExpansionTier = Math.max(0, tier);
    }

    @Override
    public boolean hasMirrorStarryCeiling() {
        return mirrorStarryCeiling;
    }

    @Override
    public void setMirrorStarryCeiling(boolean starry) {
        this.mirrorStarryCeiling = starry;
    }

    @Override
    public String getMirrorReturnPos() {
        return mirrorReturnPos;
    }

    @Override
    public void setMirrorReturnPos(String pos) {
        this.mirrorReturnPos = pos != null ? pos : "";
    }

    @Override
    public int getNotoriety() {
        return notoriety;
    }

    @Override
    public void setNotoriety(int val) {
        this.notoriety = Math.max(0, Math.min(100, val));
    }

    @Override
    public void addNotoriety(int delta) {
        setNotoriety(this.notoriety + delta);
    }

    @Override
    public boolean hasHorrocrux() {
        return horrocrux;
    }

    @Override
    public void setHorrocrux(boolean active) {
        this.horrocrux = active;
    }

    @Override
    public String getUnbreakableVowId() {
        return unbreakableVowId;
    }

    @Override
    public void setUnbreakableVowId(String vowId) {
        this.unbreakableVowId = vowId != null ? vowId : "";
    }

    @Override
    public boolean isVampireAwakened() {
        return majorPath == MajorPath.VAMPIRE && majorPathLevel > 0;
    }

    @Override
    public void setVampireAwakened(boolean awakened) {
        if (awakened) {
            setMajorPath(MajorPath.VAMPIRE);
            if (majorPathLevel < 1) majorPathLevel = 1;
        } else if (majorPath == MajorPath.VAMPIRE) {
            setMajorPath(MajorPath.NONE);
        }
    }

    @Override
    public String getFamiliarType() {
        return familiarType;
    }

    @Override
    public void setFamiliarType(String type) {
        this.familiarType = type != null ? type : "";
    }

    @Override
    public String getBoundFamiliarType() {
        return getFamiliarType();
    }

    @Override
    public void setBoundFamiliarType(String type) {
        setFamiliarType(type);
    }

    @Override
    public String getFamiliarName() {
        return familiarName;
    }

    @Override
    public void setFamiliarName(String name) {
        this.familiarName = name != null ? name : "";
    }

    @Override
    public int getFamiliarLevel() {
        return familiarType.isEmpty() ? 0 : familiarLevel;
    }

    @Override
    public void setFamiliarLevel(int level) {
        this.familiarLevel = Math.max(1, Math.min(10, level));
    }

    @Override
    public float getFamiliarXp() {
        return familiarXp;
    }

    @Override
    public void setFamiliarXp(float xp) {
        this.familiarXp = Math.max(0f, xp);
    }

    @Override
    public float getFamiliarXpForNextLevel() {
        if (familiarLevel >= 10) return 0f;
        return 60f + (familiarLevel - 1) * 50f;
    }

    @Override
    public boolean addFamiliarXp(float amount) {
        if (amount <= 0f || familiarType.isEmpty() || familiarLevel >= 10) return false;
        this.familiarXp += amount;
        boolean leveled = false;
        while (familiarLevel < 10 && familiarXp >= getFamiliarXpForNextLevel()) {
            familiarXp -= getFamiliarXpForNextLevel();
            familiarLevel++;
            leveled = true;
        }
        if (familiarLevel >= 10) familiarXp = 0f;
        return leveled;
    }

    @Override
    public CompoundTag getPocketedFamiliarTag() {
        return pocketedFamiliarTag;
    }

    @Override
    public void setPocketedFamiliarTag(CompoundTag tag) {
        this.pocketedFamiliarTag = tag != null ? tag : new CompoundTag();
    }

    @Override
    public void reset() {
        this.magicLevel = 1;
        this.xp = 0f;
        this.skillPoints = 2;
        this.primarySpecialty = null;
        this.secondarySpecialty = null;
        this.auraEnabled = true;
        this.auraColor = 0;
        this.auraDensity = 2;

        this.activeCovenTaskId = "";
        this.covenTasksCompleted = 0;
        this.weeklyQuestsCompleted = 0;
        this.lastWeeklyClaimedWeek = -1;
        this.lastDeathGameTime = 0L;
        this.lastMagicActivityTime = 0L;
        this.lastCovenTaskTime = 0L;
        this.lastRaidGameTime = 0L;

        this.majorPath = MajorPath.NONE;
        this.majorPathLevel = 0;
        this.pathXp = 0f;
        this.inquisitorContracts = 0;
        this.animagusForm = AnimagusForm.OWL;
        this.activeMorph = ActiveMorph.HUMAN;
        this.bloodPool = 250;
        this.spiritLevel = 0;
        this.aurorSmokeStyle = true;
        this.voidVaultItems = new ListTag();

        this.infusionType = "none";
        this.infusionEnergy = 150f;
        this.lightShieldActive = false;
        this.spellCastCounts.clear();
        this.recruitedCovenCount = 0;
        this.dailyGoblinExchanges = 0;
        this.lastGoblinExchangeDay = -1L;

        this.notoriety = 0;
        this.horrocrux = false;
        this.unbreakableVowId = "";
        this.familiarType = "";
        this.familiarName = "";
        this.familiarLevel = 1;
        this.familiarXp = 0f;
        this.pocketedFamiliarTag = new CompoundTag();

        this.unlockedSkills.clear();
        this.completedWonders.clear();
        this.defeatedBosses.clear();
        for (MagicBranch branch : MagicBranch.values()) branchXp.put(branch, 0);
        for (Affinity affinity : Affinity.values()) affinities.put(affinity, 0f);
    }

    @Override
    public void copyFrom(IPlayerMagicData other) {
        deserializeNBT(other.serializeNBT());
    }

    @Override
    public CompoundTag serializeNBT() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("magicLevel", magicLevel);
        tag.putFloat("xp", xp);
        tag.putInt("skillPoints", skillPoints);
        tag.putString("primarySpecialty", primarySpecialty != null ? primarySpecialty.getId() : "");
        tag.putString("secondarySpecialty", secondarySpecialty != null ? secondarySpecialty.getId() : "");
        tag.putBoolean("auraEnabled", auraEnabled);
        tag.putInt("auraColor", auraColor);
        tag.putInt("auraDensity", auraDensity);

        tag.putString("activeCovenTaskId", activeCovenTaskId);
        tag.putInt("covenTasksCompleted", covenTasksCompleted);
        tag.putInt("weeklyQuestsCompleted", weeklyQuestsCompleted);
        tag.putInt("lastWeeklyClaimedWeek", lastWeeklyClaimedWeek);
        tag.putLong("lastDeathGameTime", lastDeathGameTime);
        tag.putLong("lastMagicActivityTime", lastMagicActivityTime);
        tag.putLong("lastCovenTaskTime", lastCovenTaskTime);
        tag.putLong("lastRaidGameTime", lastRaidGameTime);

        tag.putString("majorPath", majorPath.getId());
        tag.putInt("majorPathLevel", majorPathLevel);
        tag.putFloat("pathXp", pathXp);
        tag.putInt("inquisitorContracts", inquisitorContracts);
        tag.putString("animagusForm", animagusForm.getId());
        tag.putString("activeMorph", activeMorph.getId());
        tag.putInt("bloodPool", bloodPool);
        tag.putInt("spiritLevel", spiritLevel);
        tag.putBoolean("aurorSmokeStyle", aurorSmokeStyle);
        tag.put("voidVaultItems", voidVaultItems.copy());

        tag.putString("infusionType", infusionType);
        tag.putFloat("infusionEnergy", infusionEnergy);
        tag.putBoolean("lightShieldActive", lightShieldActive);
        CompoundTag castsTag = new CompoundTag();
        for (Map.Entry<String, Integer> e : spellCastCounts.entrySet()) castsTag.putInt(e.getKey(), e.getValue());
        tag.put("spellCastCounts", castsTag);

        tag.putInt("recruitedCovenCount", recruitedCovenCount);
        tag.putInt("dailyGoblinExchanges", dailyGoblinExchanges);
        tag.putLong("lastGoblinExchangeDay", lastGoblinExchangeDay);
        tag.putInt("mirrorMansionIndex", mirrorMansionIndex);
        tag.putInt("mirrorExpansionTier", mirrorExpansionTier);
        tag.putBoolean("mirrorStarryCeiling", mirrorStarryCeiling);
        tag.putString("mirrorReturnPos", mirrorReturnPos);

        tag.putInt("notoriety", notoriety);
        tag.putBoolean("horrocrux", horrocrux);
        tag.putString("unbreakableVowId", unbreakableVowId);
        tag.putString("familiarType", familiarType);
        tag.putString("familiarName", familiarName);
        tag.putInt("familiarLevel", familiarLevel);
        tag.putFloat("familiarXp", familiarXp);
        tag.put("pocketedFamiliarTag", pocketedFamiliarTag.copy());

        CompoundTag branchesTag = new CompoundTag();
        for (Map.Entry<MagicBranch, Integer> entry : branchXp.entrySet()) {
            branchesTag.putInt(entry.getKey().getId(), entry.getValue());
        }
        tag.put("branchXp", branchesTag);

        CompoundTag affTag = new CompoundTag();
        for (Map.Entry<Affinity, Float> entry : affinities.entrySet()) {
            affTag.putFloat(entry.getKey().getId(), entry.getValue());
        }
        tag.put("affinities", affTag);

        ListTag skillsTag = new ListTag();
        for (String skill : unlockedSkills) skillsTag.add(StringTag.valueOf(skill));
        tag.put("unlockedSkills", skillsTag);

        ListTag wondersTag = new ListTag();
        for (String w : completedWonders) wondersTag.add(StringTag.valueOf(w));
        tag.put("completedWonders", wondersTag);

        CompoundTag bossesTag = new CompoundTag();
        for (Map.Entry<String, Integer> e : defeatedBosses.entrySet()) {
            bossesTag.putInt(e.getKey(), e.getValue());
        }
        tag.put("defeatedBosses", bossesTag);
        return tag;
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        this.magicLevel = Math.max(1, tag.getInt("magicLevel"));
        this.xp = Math.max(0f, tag.getFloat("xp"));
        this.skillPoints = Math.max(0, tag.getInt("skillPoints"));
        String pSpec = tag.getString("primarySpecialty");
        this.primarySpecialty = pSpec.isEmpty() ? null : MagicBranch.byId(pSpec);
        String sSpec = tag.getString("secondarySpecialty");
        this.secondarySpecialty = sSpec.isEmpty() ? null : MagicBranch.byId(sSpec);
        if (this.secondarySpecialty == this.primarySpecialty) this.secondarySpecialty = null;

        this.auraEnabled = !tag.contains("auraEnabled") || tag.getBoolean("auraEnabled");
        this.auraColor = tag.getInt("auraColor");
        this.auraDensity = tag.contains("auraDensity") ? Math.max(1, Math.min(10, tag.getInt("auraDensity"))) : 2;

        this.activeCovenTaskId = tag.getString("activeCovenTaskId");
        this.covenTasksCompleted = tag.getInt("covenTasksCompleted");
        this.weeklyQuestsCompleted = tag.getInt("weeklyQuestsCompleted");
        this.lastWeeklyClaimedWeek = tag.contains("lastWeeklyClaimedWeek") ? tag.getInt("lastWeeklyClaimedWeek") : -1;
        this.lastDeathGameTime = tag.getLong("lastDeathGameTime");
        this.lastMagicActivityTime = tag.getLong("lastMagicActivityTime");
        this.lastCovenTaskTime = tag.getLong("lastCovenTaskTime");
        this.lastRaidGameTime = tag.getLong("lastRaidGameTime");

        this.majorPath = MajorPath.byId(tag.getString("majorPath"));
        this.majorPathLevel = tag.getInt("majorPathLevel");
        this.pathXp = tag.getFloat("pathXp");
        this.inquisitorContracts = tag.getInt("inquisitorContracts");
        this.animagusForm = AnimagusForm.byId(tag.getString("animagusForm"));
        this.activeMorph = ActiveMorph.byId(tag.getString("activeMorph"));
        this.bloodPool = tag.contains("bloodPool") ? tag.getInt("bloodPool") : 250;
        this.spiritLevel = tag.getInt("spiritLevel");
        this.aurorSmokeStyle = !tag.contains("aurorSmokeStyle") || tag.getBoolean("aurorSmokeStyle");
        this.voidVaultItems = tag.getList("voidVaultItems", Tag.TAG_COMPOUND);

        this.infusionType = tag.contains("infusionType") ? tag.getString("infusionType") : "none";
        this.infusionEnergy = tag.contains("infusionEnergy") ? tag.getFloat("infusionEnergy") : 150f;
        this.lightShieldActive = tag.getBoolean("lightShieldActive");
        spellCastCounts.clear();
        CompoundTag castsTag = tag.getCompound("spellCastCounts");
        for (String k : castsTag.getAllKeys()) spellCastCounts.put(k, castsTag.getInt(k));

        this.recruitedCovenCount = tag.getInt("recruitedCovenCount");
        this.dailyGoblinExchanges = tag.getInt("dailyGoblinExchanges");
        this.lastGoblinExchangeDay = tag.contains("lastGoblinExchangeDay") ? tag.getLong("lastGoblinExchangeDay") : -1L;
        this.mirrorMansionIndex = tag.getInt("mirrorMansionIndex");
        this.mirrorExpansionTier = tag.getInt("mirrorExpansionTier");
        this.mirrorStarryCeiling = tag.getBoolean("mirrorStarryCeiling");
        this.mirrorReturnPos = tag.getString("mirrorReturnPos");

        this.notoriety = tag.getInt("notoriety");
        this.horrocrux = tag.getBoolean("horrocrux");
        this.unbreakableVowId = tag.getString("unbreakableVowId");
        this.familiarType = tag.getString("familiarType");
        this.familiarName = tag.getString("familiarName");
        this.familiarLevel = tag.contains("familiarLevel") ? Math.max(1, tag.getInt("familiarLevel")) : 1;
        this.familiarXp = tag.getFloat("familiarXp");
        this.pocketedFamiliarTag = tag.getCompound("pocketedFamiliarTag");

        branchXp.clear();
        CompoundTag branchesTag = tag.getCompound("branchXp");
        for (MagicBranch branch : MagicBranch.values()) {
            branchXp.put(branch, branchesTag.getInt(branch.getId()));
        }

        affinities.clear();
        CompoundTag affTag = tag.getCompound("affinities");
        for (Affinity affinity : Affinity.values()) {
            affinities.put(affinity, affTag.getFloat(affinity.getId()));
        }

        unlockedSkills.clear();
        ListTag skillsTag = tag.getList("unlockedSkills", Tag.TAG_STRING);
        for (int i = 0; i < skillsTag.size(); i++) unlockedSkills.add(skillsTag.getString(i));

        completedWonders.clear();
        ListTag wondersTag = tag.getList("completedWonders", Tag.TAG_STRING);
        for (int i = 0; i < wondersTag.size(); i++) completedWonders.add(wondersTag.getString(i));

        defeatedBosses.clear();
        CompoundTag bossesTag = tag.getCompound("defeatedBosses");
        for (String key : bossesTag.getAllKeys()) {
            defeatedBosses.put(key, bossesTag.getInt(key));
        }
    }
}
