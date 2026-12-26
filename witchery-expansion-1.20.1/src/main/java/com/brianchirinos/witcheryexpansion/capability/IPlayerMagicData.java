package com.brianchirinos.witcheryexpansion.capability;

import com.brianchirinos.witcheryexpansion.path.ActiveMorph;
import com.brianchirinos.witcheryexpansion.path.AnimagusForm;
import com.brianchirinos.witcheryexpansion.path.MajorPath;
import com.brianchirinos.witcheryexpansion.progression.Affinity;
import com.brianchirinos.witcheryexpansion.progression.MagicBranch;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraftforge.common.capabilities.AutoRegisterCapability;
import org.jetbrains.annotations.Nullable;

import java.util.Set;

@AutoRegisterCapability
public interface IPlayerMagicData {
    int getMagicLevel();
    void setMagicLevel(int level);

    float getXp();
    void setXp(float xp);
    float getXpForNextLevel();
    boolean addXp(float amount, MagicBranch branch);

    int getSkillPoints();
    void setSkillPoints(int points);

    // Witchery strategic bonuses derived from Vocation XP ranks, Specialization & Familiars
    float getAltarCostReduction();
    float getBrewPowerBonus();
    float getRitualStabilityBonus();
    float getCursePenetrationBonus();
    float getFamiliarSynergyBonus();

    // 8 Vocation Branches (Rank 1-10 by XP) & Specialist choices
    int getBranchXp(MagicBranch branch);
    void setBranchXp(MagicBranch branch, int xp);
    int getBranchRank(MagicBranch branch);
    int getBranchXpForNextRank(MagicBranch branch);
    String getBranchRankTitleKey(MagicBranch branch);

    @Nullable MagicBranch getPrimarySpecialty();
    void setPrimarySpecialty(@Nullable MagicBranch branch);
    @Nullable MagicBranch getSecondarySpecialty();
    void setSecondarySpecialty(@Nullable MagicBranch branch);
    boolean isGrandMasterSpecialist();

    // Per-player Specialist Aura (unlocked at Specialist / Path Rank 8+ or Magic Level 25+)
    boolean isAuraEnabled();
    void setAuraEnabled(boolean enabled);
    int getAuraColor();
    void setAuraColor(int color);
    int getAuraDensity();
    void setAuraDensity(int density);
    int getEffectiveAuraColor();

    float getAffinity(Affinity affinity);
    Affinity getDominantAffinity();
    void shiftAffinity(Affinity affinity, float delta);

    Set<String> getUnlockedSkills();
    boolean hasSkill(String skillId);
    boolean canUnlockSkill(String skillId);
    boolean unlockSkill(String skillId);
    void unlockAll();

    Set<String> getUnlockedCodexIds();
    boolean hasCodexEntry(String codexId);

    // Legacy bridge (delegates to Specialist Mastery — no single Supreme Witch throne)
    boolean isSupremeWitch();
    void setSupremeWitch(boolean supreme);

    // Mastery Trials (7 Arcane Milestones), Coven Tasks & Weekly Decrees
    Set<String> getCompletedWonders();
    boolean hasCompletedWonder(String wonderKey);
    void completeWonder(String wonderKey);

    String getActiveCovenTaskId();
    void setActiveCovenTaskId(String taskId);
    int getCovenTasksCompleted();
    void setCovenTasksCompleted(int count);

    int getWeeklyQuestsCompleted();
    void setWeeklyQuestsCompleted(int count);
    int getLastWeeklyClaimedWeek();
    void setLastWeeklyClaimedWeek(int week);

    int getBossMasteryScore();
    void addBossDefeat(String bossKey, int points);

    long getLastDeathGameTime();
    void setLastDeathGameTime(long time);
    long getLastMagicActivityTime();
    void recordMagicActivity(long time);
    long getLastCovenTaskTime();
    void setLastCovenTaskTime(long time);
    long getLastRaidGameTime();
    void setLastRaidGameTime(long time);

    // 6 Major Identity Paths (Levels 1-10 with Path XP) & Morphing
    MajorPath getMajorPath();
    void setMajorPath(MajorPath path);
    int getMajorPathLevel();
    void setMajorPathLevel(int level);
    float getPathXp();
    void setPathXp(float xp);
    float getPathXpForNextLevel();
    boolean addPathXp(float amount);

    AnimagusForm getAnimagusForm();
    void setAnimagusForm(AnimagusForm form);
    ActiveMorph getActiveMorph();
    void setActiveMorph(ActiveMorph morph);

    // Unified Faction Rank bridges
    int getInquisitorRank();
    void setInquisitorRank(int rank);
    int getInquisitorContracts();
    void setInquisitorContracts(int contracts);
    int getVampireRank();
    void setVampireRank(int rank);
    int getWerewolfRank();
    void setWerewolfRank(int rank);

    // Vampire Blood Pool (0-500)
    int getBloodPool();
    void setBloodPool(int blood);

    // Spirit Path / Subsystem (0-10) & Custom 54-Slot Void Vault
    int getSpiritLevel();
    void setSpiritLevel(int level);
    int getEffectiveSpiritLevel();
    boolean isAurorSmokeStyle();
    void setAurorSmokeStyle(boolean auror);
    ListTag getVoidVaultItems();
    void setVoidVaultItems(ListTag items);

    // Soul Infusions & Mystic Branch Symbology Mastery
    String getInfusionType();
    void setInfusionType(String type);
    float getInfusionEnergy();
    void setInfusionEnergy(float energy);
    float getMaxInfusionEnergy();
    void addInfusionEnergy(float amount);
    boolean consumeInfusionEnergy(float amount);
    boolean isLightShieldActive();
    void setLightShieldActive(boolean active);
    int getSpellCasts(String spellId);
    int getSpellMasteryGrade(String spellId);
    boolean incrementSpellCast(String spellId);

    // Coven Sisters & Occult Merchant Economy
    int getRecruitedCovenCount();
    void setRecruitedCovenCount(int count);
    int getDailyGoblinExchanges();
    void setDailyGoblinExchanges(int count);
    long getLastGoblinExchangeDay();
    void setLastGoblinExchangeDay(long day);

    // Pocket Mirror Mansion
    int getMirrorMansionIndex();
    void setMirrorMansionIndex(int index);
    int getMirrorExpansionTier();
    void setMirrorExpansionTier(int tier);
    boolean hasMirrorStarryCeiling();
    void setMirrorStarryCeiling(boolean starry);
    String getMirrorReturnPos();
    void setMirrorReturnPos(String pos);

    // Notoriety (0-100) & Faction Hunts
    int getNotoriety();
    void setNotoriety(int notoriety);
    void addNotoriety(int delta);

    // Physical Horrocrux & Pacts
    boolean hasHorrocrux();
    void setHorrocrux(boolean active);
    String getUnbreakableVowId();
    void setUnbreakableVowId(String vowId);
    boolean isVampireAwakened();
    void setVampireAwakened(boolean awakened);

    // Familiar Subsystem (Levels 1-10 with XP) & Spiritual Pocket
    String getFamiliarType();
    void setFamiliarType(String type);
    String getBoundFamiliarType();
    void setBoundFamiliarType(String type);
    String getFamiliarName();
    void setFamiliarName(String name);
    int getFamiliarLevel();
    void setFamiliarLevel(int level);
    float getFamiliarXp();
    void setFamiliarXp(float xp);
    float getFamiliarXpForNextLevel();
    boolean addFamiliarXp(float amount);
    CompoundTag getPocketedFamiliarTag();
    void setPocketedFamiliarTag(CompoundTag tag);

    void reset();
    void copyFrom(IPlayerMagicData other);
    CompoundTag serializeNBT();
    void deserializeNBT(CompoundTag tag);
}
