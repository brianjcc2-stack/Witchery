package com.brianchirinos.witcheryexpansion.coven;

import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.entity.ModEntities;
import com.brianchirinos.witcheryexpansion.entity.RivalFamiliarEntity;
import com.brianchirinos.witcheryexpansion.entity.RivalWitchEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Orchestrates Rival Coven ambushes and full Matriarch sieges against high-mastery witches or the Supreme Witch.
 */
public final class CovenRaidManager {
    public static final int MIN_MASTERY_FOR_SCOUT_RAID = 450;
    public static final int MIN_MASTERY_FOR_FULL_RAID = 750;
    private static final long RAID_MIN_COOLDOWN_TICKS = 72000L; // 3 MC days

    private CovenRaidManager() {
    }

    public static void checkPeriodicRaids(ServerLevel overworld) {
        if (!overworld.dimension().equals(Level.OVERWORLD)) return;
        long timeOfDay = overworld.getDayTime() % 24000L;
        if (timeOfDay < 13000L || timeOfDay > 23000L) return;

        int moonPhase = overworld.getMoonPhase();
        boolean powerfulMoon = (moonPhase == 0 || moonPhase == 4);

        for (ServerPlayer player : overworld.players()) {
            if (player.isCreative() || player.isSpectator()) continue;
            if (!overworld.canSeeSky(player.blockPosition())) continue;

            boolean isSupreme = SupremeWitchSavedData.isPlayerSupreme(player);
            int score = SupremeWitchSavedData.calculateMasteryScore(player);
            if (!isSupreme && score < MIN_MASTERY_FOR_SCOUT_RAID) continue;

            long lastRaid = MagicDataProvider.get(player).map(d -> d.getLastRaidGameTime()).orElse(0L);
            if (overworld.getGameTime() - lastRaid < RAID_MIN_COOLDOWN_TICKS) continue;

            float chance = isSupreme ? (powerfulMoon ? 0.25f : 0.10f) : (powerfulMoon ? 0.10f : 0.04f);
            if (overworld.random.nextFloat() < chance) {
                triggerRaid(player, false);
                break;
            }
        }
    }

    public static boolean triggerRaid(ServerPlayer player, boolean forced) {
        ServerLevel level = player.serverLevel();
        boolean isSupreme = SupremeWitchSavedData.isPlayerSupreme(player);
        int score = SupremeWitchSavedData.calculateMasteryScore(player);
        boolean fullSiege = forced || isSupreme || score >= MIN_MASTERY_FOR_FULL_RAID;

        double angle = level.random.nextDouble() * Math.PI * 2.0;
        double dist = 14.0 + level.random.nextDouble() * 6.0;
        int sx = (int) Math.floor(player.getX() + Math.cos(angle) * dist);
        int sz = (int) Math.floor(player.getZ() + Math.sin(angle) * dist);
        int sy = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, sx, sz);
        if (Math.abs(sy - player.getY()) > 8) {
            sy = player.getBlockY();
        }
        BlockPos spawnPos = new BlockPos(sx, sy, sz);

        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt != null) {
            bolt.setVisualOnly(true);
            bolt.moveTo(sx + 0.5, sy, sz + 0.5);
            level.addFreshEntity(bolt);
        }
        level.sendParticles(ParticleTypes.PORTAL, sx + 0.5, sy + 1.0, sz + 0.5, 60, 2.5, 1.5, 2.5, 0.2);

        spawnWitch(level, spawnPos.offset(2, 0, -1), RivalWitchEntity.ARCHETYPE_HERBOLOGIST, player);
        spawnWitch(level, spawnPos.offset(-2, 0, 1), RivalWitchEntity.ARCHETYPE_ALCHEMIST, player);
        spawnFamiliar(level, spawnPos.offset(1, 0, 1), RivalFamiliarEntity.TYPE_TOAD, player);

        if (fullSiege) {
            RivalWitchEntity matriarch = spawnWitch(level, spawnPos, RivalWitchEntity.ARCHETYPE_MATRIARCH, player);
            spawnWitch(level, spawnPos.offset(0, 0, -2), RivalWitchEntity.ARCHETYPE_NECROMANCER, player);
            spawnFamiliar(level, spawnPos.offset(0, 2, 0), RivalFamiliarEntity.TYPE_OWL, player);
            spawnFamiliar(level, spawnPos.offset(-1, 0, -1), RivalFamiliarEntity.TYPE_CAT, player);

            String mName = matriarch != null ? matriarch.getMatriarchName() : "Matriarca Sombría";
            player.sendSystemMessage(Component.literal("[Aquelarre Sombrío] ¡La " + mName
                            + " y sus acólitas han descendido para destronarte!")
                    .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
            player.server.getPlayerList().broadcastSystemMessage(Component.literal(
                    "⚡ [Witchery] ¡Un aquelarre hostil liderado por " + mName
                            + " ha desafiado a " + player.getScoreboardName() + "!")
                    .withStyle(ChatFormatting.DARK_PURPLE), false);
        } else {
            player.sendSystemMessage(Component.literal("[Aquelarre Rival] ¡Tu creciente poder (" + score
                            + " pts) ha atraído a exploradoras rivales en la noche!")
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
        }

        MagicDataProvider.get(player).ifPresent(d -> d.setLastRaidGameTime(level.getGameTime()));
        return true;
    }

    private static RivalWitchEntity spawnWitch(ServerLevel level, BlockPos pos, int archetype, ServerPlayer target) {
        RivalWitchEntity witch = ModEntities.RIVAL_WITCH.get().create(level);
        if (witch != null) {
            witch.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.random.nextFloat() * 360f, 0f);
            witch.setArchetype(archetype);
            witch.setTarget(target);
            level.addFreshEntity(witch);
        }
        return witch;
    }

    private static void spawnFamiliar(ServerLevel level, BlockPos pos, int type, ServerPlayer target) {
        RivalFamiliarEntity fam = ModEntities.RIVAL_FAMILIAR.get().create(level);
        if (fam != null) {
            fam.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 0f, 0f);
            fam.setFamiliarType(type);
            fam.setTarget(target);
            level.addFreshEntity(fam);
        }
    }
}
