package com.brianchirinos.witcheryexpansion.gametest;

import com.brianchirinos.witcheryexpansion.WitcheryExpansion;
import com.brianchirinos.witcheryexpansion.block.ApothecaryBlockEntity;
import com.brianchirinos.witcheryexpansion.block.ModBlocks;
import com.brianchirinos.witcheryexpansion.capability.PlayerMagicData;
import com.brianchirinos.witcheryexpansion.codex.CodexRegistry;
import com.brianchirinos.witcheryexpansion.coven.CovenTaskManager;
import com.brianchirinos.witcheryexpansion.coven.WeeklyQuestEngine;
import com.brianchirinos.witcheryexpansion.entity.ModEntities;
import com.brianchirinos.witcheryexpansion.entity.RivalWitchEntity;
import com.brianchirinos.witcheryexpansion.path.ActiveMorph;
import com.brianchirinos.witcheryexpansion.path.AnimagusForm;
import com.brianchirinos.witcheryexpansion.path.MajorPath;
import com.brianchirinos.witcheryexpansion.progression.Affinity;
import com.brianchirinos.witcheryexpansion.progression.MagicBranch;
import com.brianchirinos.witcheryexpansion.progression.SkillRegistry;
import com.brianchirinos.witcheryexpansion.ritual.RiteRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(WitcheryExpansion.MOD_ID)
@PrefixGameTestTemplate(false)
public class WitcheryExpansionGameTests {

    @GameTest(template = "empty3x3x3")
    public static void verifyAllSubsystemsBlocksAndEntities(GameTestHelper helper) {
        // 1. Verify 8 Vocations (32 nodes), Specialist XP ranks, Codex, and all 17 Rites
        PlayerMagicData data = new PlayerMagicData();
        data.setPrimarySpecialty(MagicBranch.HERBOLOGY);
        data.setSecondarySpecialty(MagicBranch.SORCERY);
        data.addXp(900f, MagicBranch.HERBOLOGY);
        if (data.getMagicLevel() <= 1 || data.getBranchRank(MagicBranch.HERBOLOGY) < 4
                || !data.unlockSkill("herbology_initiate")) {
            helper.fail("Failed Vocation XP rank progression or Herbology skill unlock");
            return;
        }
        if (SkillRegistry.all().size() != 32 || CodexRegistry.all().size() < 20) {
            helper.fail("Expected 32 SkillNodes across 8 Vocations (got " + SkillRegistry.all().size() + ")");
            return;
        }
        if (CovenTaskManager.all().isEmpty() || RiteRegistry.all().size() < 17) {
            helper.fail("Expected Coven tasks and >=17 rites to be registered (got " + RiteRegistry.all().size() + ")");
            return;
        }
        if (WeeklyQuestEngine.getWeeklyDecree().title().isBlank()) {
            helper.fail("WeeklyQuestEngine returned blank title");
            return;
        }

        // 2. Verify 3 Symmetrical Major Path Axes (6 Paths), Path XP leveling, Spirit Walker 1-10, and Familiar XP
        if (MajorPath.WHITE_WITCH.getOpposite() != MajorPath.DARK_WITCH
                || MajorPath.VAMPIRE.getOpposite() != MajorPath.WEREWOLF
                || MajorPath.ANIMAGUS.getOpposite() != MajorPath.SPIRIT_WALKER) {
            helper.fail("MajorPath 3-axis opposites mismatch");
            return;
        }

        data.shiftAffinity(Affinity.SHADOW, 50f);
        if (AnimagusForm.fromAffinity(data.getDominantAffinity()) != AnimagusForm.CAT) {
            helper.fail("Expected Shadow affinity to reveal Cat Animagus form");
            return;
        }

        // Spirit Walker levels freely from 1 to 10 by Path XP without any Supreme Witch gate!
        data.setMajorPath(MajorPath.SPIRIT_WALKER);
        data.addPathXp(3500f);
        if (data.getMajorPathLevel() < 9 || data.getEffectiveSpiritLevel() != data.getMajorPathLevel()) {
            helper.fail("Expected Spirit Walker to level to 9+ purely by Path XP (got " + data.getMajorPathLevel() + ")");
            return;
        }

        // Switch to Animagus and verify Familiar 1-10 XP leveling
        data.setMajorPath(MajorPath.ANIMAGUS);
        data.setMajorPathLevel(8);
        data.setAnimagusForm(AnimagusForm.CAT);
        data.setActiveMorph(ActiveMorph.fromAnimagus(AnimagusForm.CAT));
        data.setFamiliarType("owl");
        data.setFamiliarName("Hedwig");
        data.addFamiliarXp(300f);
        if (data.getFamiliarLevel() <= 1) {
            helper.fail("Expected Familiar to level up from XP");
            return;
        }

        data.addNotoriety(150);
        if (data.getNotoriety() != 100) {
            helper.fail("Expected Notoriety to clamp at 100");
            return;
        }

        // Verify full NBT roundtrip preserves Specialties, Path XP, Familiar XP, and Notoriety
        PlayerMagicData roundtrip = new PlayerMagicData();
        roundtrip.deserializeNBT(data.serializeNBT());
        if (roundtrip.getMajorPath() != MajorPath.ANIMAGUS || roundtrip.getMajorPathLevel() != 8
                || roundtrip.getPrimarySpecialty() != MagicBranch.HERBOLOGY
                || roundtrip.getFamiliarLevel() != data.getFamiliarLevel()
                || roundtrip.getNotoriety() != 100) {
            helper.fail("PlayerMagicData NBT roundtrip lost Specialty, Path, or Familiar fields");
            return;
        }

        // 3. Verify blocks (Apothecary Jar, Physical Horrocrux Reliquary, Owlery Perch, Spinning Wheel, Magic Mirror)
        BlockPos jarPos = new BlockPos(1, 1, 1);
        helper.setBlock(jarPos, ModBlocks.APOTHECARY_JAR.get());
        if (!(helper.getBlockEntity(jarPos) instanceof ApothecaryBlockEntity)) {
            helper.fail("ApothecaryJar did not create ApothecaryBlockEntity");
            return;
        }
        helper.setBlock(new BlockPos(2, 1, 1), ModBlocks.HORROCRUX_RELIQUARY.get());
        helper.setBlock(new BlockPos(0, 1, 0), ModBlocks.OWLERY_PERCH.get());
        // Verify core AuramMods/Witchery items & blocks resolve cleanly (no missing/AIR IDs)
        for (String reqItem : new String[]{
                "witchery:mysticbranch", "witchery:witchhand", "witchery:boline",
                "witchery:taglockkit", "witchery:voodoo_poppet", "witchery:enchanted_broom",
                "witchery:bat_wool", "witchery:dog_tongue", "witchery:seedsbelladonna",
                "witchery:seedsartichoke", "witchery:spectralstone", "witchery:brew_of_grotesque",
                "witchery:witchwood", "witchery:witchwoodslab", "witchery:embermoss", "witchery:spanishmoss"
        }) {
            var it = net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(
                    new net.minecraft.resources.ResourceLocation(reqItem));
            if (it == null || it == net.minecraft.world.item.Items.AIR) {
                helper.fail("Missing required AuramMods/Witchery item: " + reqItem);
                return;
            }
        }
        net.minecraft.world.level.block.Block wheel = net.minecraftforge.registries.ForgeRegistries.BLOCKS.getValue(
                new net.minecraft.resources.ResourceLocation("witchery", "spinningwheel"));
        if (wheel == null || wheel == net.minecraft.world.level.block.Blocks.AIR) {
            helper.fail("Missing required AuramMods/Witchery block: witchery:spinningwheel");
            return;
        }
        helper.setBlock(new BlockPos(0, 1, 2), wheel);
        helper.setBlock(new BlockPos(2, 1, 0), ModBlocks.MAGIC_MIRROR.get());

        // 4. Verify entities & Symbology
        RivalWitchEntity matriarch = helper.spawn(ModEntities.RIVAL_WITCH.get(), new BlockPos(1, 2, 1));
        matriarch.setArchetype(RivalWitchEntity.ARCHETYPE_MATRIARCH);
        if (!matriarch.isMatriarch() || matriarch.getMaxHealth() < 200.0f) {
            helper.fail("Matriarch archetype health/flag did not apply");
            return;
        }
        matriarch.discard();

        var auror = helper.spawn(ModEntities.WHITE_AUROR.get(), new BlockPos(0, 2, 1));
        auror.discard();

        if (com.brianchirinos.witcheryexpansion.symbology.SymbologyRegistry.all().size() < 70
                || com.brianchirinos.witcheryexpansion.symbology.SymbologyRegistry.matchStrokes("DRRUULLLLDDR") == null
                || com.brianchirinos.witcheryexpansion.symbology.SymbologyRegistry.matchStrokes("DDRU") == null
                || com.brianchirinos.witcheryexpansion.symbology.SymbologyRegistry.matchStrokes("URDRU") == null
                || com.brianchirinos.witcheryexpansion.symbology.SymbologyRegistry.matchStrokes("DUU") == null
                || com.brianchirinos.witcheryexpansion.integration.WitcheryCompat.resolveBlock("witchery:glowglobe") == null) {
            helper.fail("SymbologyRegistry missing 1.7.10 spells/strokes or witchery:glowglobe");
            return;
        }

        var merchant = helper.spawn(ModEntities.OCCULT_MERCHANT.get(), new BlockPos(1, 2, 0));
        merchant.setMerchantRole(com.brianchirinos.witcheryexpansion.entity.OccultMerchantEntity.ROLE_GOBLIN_TRADER);
        merchant.discard();

        var sister = helper.spawn(ModEntities.COVEN_SISTER.get(), new BlockPos(1, 2, 2));
        sister.setSisterArchetype(0);
        sister.discard();

        var mortar = helper.spawn(ModEntities.FLYING_MORTAR.get(), new BlockPos(2, 2, 2));
        mortar.discard();

        helper.succeed();
    }
}
