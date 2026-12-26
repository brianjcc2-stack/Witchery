package com.brianchirinos.witcheryexpansion.mirror;

import com.brianchirinos.witcheryexpansion.WitcheryExpansion;
import com.brianchirinos.witcheryexpansion.block.ModBlocks;
import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.network.ModNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Manages the Mirror World Pocket Mansions ("Undetectable Extension Charm" — small mirror outside,
 * colossal 31x16x31 Gothic Hall inside, expandable via ritual up to a 47x24x47 Grand Manor with Starry Vault ceiling!).
 */
public class MirrorMansionManager extends SavedData {
    public static final ResourceKey<Level> MIRROR_DIM = ResourceKey.create(
            Registries.DIMENSION, new ResourceLocation(WitcheryExpansion.MOD_ID, "mirror_world"));

    private static final String DATA_NAME = "witchery_expansion_mirror_mansions";
    private static final int PLOT_SPACING = 256;
    private static final int BASE_Y = 64;

    private int nextPlotIndex = 1;

    public static MirrorMansionManager get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                MirrorMansionManager::load, MirrorMansionManager::new, DATA_NAME);
    }

    public static MirrorMansionManager load(CompoundTag tag) {
        MirrorMansionManager m = new MirrorMansionManager();
        m.nextPlotIndex = Math.max(1, tag.getInt("NextPlotIndex"));
        return m;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        tag.putInt("NextPlotIndex", nextPlotIndex);
        return tag;
    }

    public int allocatePlot() {
        int idx = nextPlotIndex++;
        setDirty();
        return idx;
    }

    public static BlockPos getMansionCenter(int plotIndex) {
        return new BlockPos(plotIndex * PLOT_SPACING, BASE_Y, 0);
    }

    public static void enterOrExitMirror(ServerPlayer player, BlockPos mirrorPos) {
        ServerLevel currentLevel = player.serverLevel();
        MinecraftServer server = player.server;
        ServerLevel mirrorLevel = server.getLevel(MIRROR_DIM);
        if (mirrorLevel == null) {
            player.displayClientMessage(Component.literal("El plano del Espejo aún no está sintonizado en este mundo.")
                    .withStyle(ChatFormatting.RED), true);
            return;
        }

        MagicDataProvider.get(player).ifPresent(data -> {
            if (currentLevel.dimension().equals(MIRROR_DIM)) {
                // Exit back to exterior mirror!
                returnFromMirror(player, data);
                return;
            }

            // Save exact exterior return position
            String returnCode = currentLevel.dimension().location() + "|"
                    + (mirrorPos.getX() + 0.5) + "|" + mirrorPos.getY() + "|" + (mirrorPos.getZ() + 0.5);
            data.setMirrorReturnPos(returnCode);

            if (data.getMirrorMansionIndex() <= 0) {
                int idx = get(server).allocatePlot();
                data.setMirrorMansionIndex(idx);
                buildMansionShell(mirrorLevel, getMansionCenter(idx), 0, false);
            }

            BlockPos center = getMansionCenter(data.getMirrorMansionIndex());
            // Ensure center floor & return mirror exist
            if (mirrorLevel.getBlockState(center.below()).isAir()) {
                buildMansionShell(mirrorLevel, center, data.getMirrorExpansionTier(), data.hasMirrorStarryCeiling());
            }

            player.teleportTo(mirrorLevel, center.getX() + 0.5, center.getY() + 1.0, center.getZ() + 0.5, player.getYRot(), player.getXRot());
            mirrorLevel.playSound(null, center, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0f, 1.1f);
            int span = data.getMirrorExpansionTier() > 0 ? 47 : 31;
            player.displayClientMessage(Component.literal("🪞 Has cruzado el Espejo hacia tu Mansión de Bolsillo (" + span + "×" + span + ").")
                    .withStyle(ChatFormatting.AQUA), true);
            ModNetwork.syncToClient(player);
        });
    }

    public static void returnFromMirror(ServerPlayer player, com.brianchirinos.witcheryexpansion.capability.IPlayerMagicData data) {
        String encoded = data.getMirrorReturnPos();
        ServerLevel targetLevel = player.server.overworld();
        double tx = targetLevel.getSharedSpawnPos().getX() + 0.5;
        double ty = targetLevel.getSharedSpawnPos().getY() + 1.0;
        double tz = targetLevel.getSharedSpawnPos().getZ() + 0.5;

        if (!encoded.isEmpty()) {
            String[] parts = encoded.split("\\|");
            if (parts.length == 4) {
                ResourceLocation dimRl = ResourceLocation.tryParse(parts[0]);
                if (dimRl != null) {
                    ServerLevel found = player.server.getLevel(ResourceKey.create(Registries.DIMENSION, dimRl));
                    if (found != null) targetLevel = found;
                }
                try {
                    tx = Double.parseDouble(parts[1]);
                    ty = Double.parseDouble(parts[2]);
                    tz = Double.parseDouble(parts[3]);
                } catch (NumberFormatException ignored) {
                }
            }
        }

        player.teleportTo(targetLevel, tx, ty, tz, player.getYRot(), player.getXRot());
        targetLevel.playSound(null, BlockPos.containing(tx, ty, tz), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.8f, 1.3f);
        player.displayClientMessage(Component.literal("🪞 Regresas del otro lado del cristal.")
                .withStyle(ChatFormatting.LIGHT_PURPLE), true);
    }

    /**
     * Generates or expands the Pocket Mansion Hall without destroying any furniture/blocks the player built inside!
     * Tier 0: 31x16x31 interior free space (radius 16 walls).
     * Tier 1: 47x24x47 Grand Manor interior free space (radius 24 walls) — removes old Tier 0 walls cleanly!
     */
    public static void buildMansionShell(ServerLevel level, BlockPos center, int tier, boolean starryCeiling) {
        int oldRadius = 16;
        int radius = tier > 0 ? 24 : 16;
        int height = tier > 0 ? 25 : 17;

        BlockState wall = Blocks.DEEPSLATE_TILES.defaultBlockState();
        BlockState trim = Blocks.DARK_OAK_PLANKS.defaultBlockState();
        BlockState floor = Blocks.POLISHED_DEEPSLATE.defaultBlockState();
        BlockState inlay = Blocks.AMETHYST_BLOCK.defaultBlockState();
        BlockState ceiling = starryCeiling ? Blocks.TINTED_GLASS.defaultBlockState() : Blocks.CHISELED_DEEPSLATE.defaultBlockState();

        // If upgrading from Tier 0 to Tier 1, dissolve the old inner perimeter walls & ceiling so player builds merge into the Grand Manor!
        if (tier > 0) {
            for (int dx = -oldRadius; dx <= oldRadius; dx++) {
                for (int dz = -oldRadius; dz <= oldRadius; dz++) {
                    boolean wasOldWall = Math.abs(dx) == oldRadius || Math.abs(dz) == oldRadius;
                    for (int dy = 1; dy <= 17; dy++) {
                        BlockPos bp = center.offset(dx, dy, dz);
                        BlockState cur = level.getBlockState(bp);
                        if ((wasOldWall || dy == 17) && (cur.is(Blocks.DEEPSLATE_TILES)
                                || cur.is(Blocks.DARK_OAK_PLANKS) || cur.is(Blocks.CHISELED_DEEPSLATE)
                                || cur.is(Blocks.TINTED_GLASS) || cur.is(Blocks.SEA_LANTERN))) {
                            level.setBlock(bp, Blocks.AIR.defaultBlockState(), 2);
                        }
                    }
                }
            }
        }

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                boolean isPerimeter = Math.abs(dx) == radius || Math.abs(dz) == radius;

                // Floor
                BlockPos floorPos = center.offset(dx, 0, dz);
                if (level.getBlockState(floorPos).isAir()) {
                    boolean ring = Math.round(Math.sqrt(dx * dx + dz * dz)) == 6;
                    level.setBlock(floorPos, ring ? inlay : floor, 2);
                }

                // Ceiling (with periodic Sea Lantern constellations if starry!)
                BlockPos ceilPos = center.offset(dx, height, dz);
                boolean starNode = (Math.abs(dx) % 6 == 0 && Math.abs(dz) % 6 == 0);
                level.setBlock(ceilPos, starNode ? Blocks.SEA_LANTERN.defaultBlockState() : ceiling, 2);

                if (isPerimeter) {
                    for (int dy = 1; dy < height; dy++) {
                        BlockPos wp = center.offset(dx, dy, dz);
                        if (dy <= 2) {
                            level.setBlock(wp, trim, 2);
                        } else if (dy == 6 && (dx % 8 == 0 && dz % 8 == 0)) {
                            level.setBlock(wp, Blocks.SEA_LANTERN.defaultBlockState(), 2);
                        } else {
                            level.setBlock(wp, wall, 2);
                        }
                    }
                }
            }
        }

        // Place interior Return Mirror Portal frame near entrance (north of center)
        BlockPos exitMirrorPos = center.offset(0, 1, -(radius - 1));
        level.setBlockAndUpdate(exitMirrorPos, ModBlocks.MAGIC_MIRROR.get().defaultBlockState());
    }
}
