package com.brianchirinos.witcheryexpansion.floo;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.*;

/**
 * Harry Potter-inspired Floo Network SavedData ported from 1.7.10.
 * Stores named fireplaces across dimensions and validates enclosed non-combustible hearths.
 */
public class FlooNetworkSavedData extends SavedData {
    public static final String DATA_KEY = "witchery_floo_network";

    public record FireplaceLocation(String name, String dimensionId, BlockPos pos) {
    }

    private final Map<String, FireplaceLocation> fireplaces = new LinkedHashMap<>();

    public FlooNetworkSavedData() {
    }

    public static FlooNetworkSavedData load(CompoundTag nbt) {
        FlooNetworkSavedData data = new FlooNetworkSavedData();
        ListTag list = nbt.getList("Fireplaces", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag t = list.getCompound(i);
            String name = t.getString("Name");
            String dim = t.contains("DimId") ? t.getString("DimId") : "minecraft:overworld";
            BlockPos pos = new BlockPos(t.getInt("X"), t.getInt("Y"), t.getInt("Z"));
            if (!name.isBlank()) {
                data.fireplaces.put(name.toLowerCase(Locale.ROOT), new FireplaceLocation(name, dim, pos));
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag nbt) {
        ListTag list = new ListTag();
        for (FireplaceLocation loc : fireplaces.values()) {
            CompoundTag t = new CompoundTag();
            t.putString("Name", loc.name());
            t.putString("DimId", loc.dimensionId());
            t.putInt("X", loc.pos().getX());
            t.putInt("Y", loc.pos().getY());
            t.putInt("Z", loc.pos().getZ());
            list.add(t);
        }
        nbt.put("Fireplaces", list);
        return nbt;
    }

    public static FlooNetworkSavedData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                FlooNetworkSavedData::load,
                FlooNetworkSavedData::new,
                DATA_KEY
        );
    }

    public void addFireplace(String name, ResourceKey<Level> dimension, BlockPos pos) {
        if (name == null || name.isBlank()) return;
        String trimmed = name.trim();
        fireplaces.put(trimmed.toLowerCase(Locale.ROOT),
                new FireplaceLocation(trimmed, dimension.location().toString(), pos.immutable()));
        setDirty();
    }

    public boolean removeFireplace(String name) {
        if (name == null) return false;
        boolean removed = fireplaces.remove(name.trim().toLowerCase(Locale.ROOT)) != null;
        if (removed) setDirty();
        return removed;
    }

    public FireplaceLocation find(String query) {
        if (query == null) return null;
        String key = query.trim().toLowerCase(Locale.ROOT);
        if (fireplaces.containsKey(key)) return fireplaces.get(key);
        for (Map.Entry<String, FireplaceLocation> entry : fireplaces.entrySet()) {
            if (entry.getKey().startsWith(key)) return entry.getValue();
        }
        return null;
    }

    public Collection<FireplaceLocation> getAll() {
        return Collections.unmodifiableCollection(fireplaces.values());
    }

    public static boolean isNonFlammableWall(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (state.isAir() || state.ignitedByLava()) return false;
        return state.isSolidRender(level, pos) || !state.getCollisionShape(level, pos).isEmpty();
    }

    public static boolean isValidFireplace(Level level, BlockPos pos) {
        if (!isNonFlammableWall(level, pos.below())) return false;
        int sidesY0 = 0;
        if (isNonFlammableWall(level, pos.north())) sidesY0++;
        if (isNonFlammableWall(level, pos.south())) sidesY0++;
        if (isNonFlammableWall(level, pos.east())) sidesY0++;
        if (isNonFlammableWall(level, pos.west())) sidesY0++;
        return sidesY0 >= 2;
    }

    public static String findNearbySignName(Level level, BlockPos center) {
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = 0; dy <= 3; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    BlockEntity be = level.getBlockEntity(center.offset(dx, dy, dz));
                    if (be instanceof SignBlockEntity sign) {
                        StringBuilder sb = new StringBuilder();
                        for (int i = 0; i < 4; i++) {
                            String line = sign.getFrontText().getMessage(i, false).getString().trim();
                            if (!line.isEmpty()) {
                                if (sb.length() > 0) sb.append(" ");
                                sb.append(line);
                            }
                        }
                        if (sb.length() > 0) return sb.toString();
                    }
                }
            }
        }
        return "";
    }

    public static boolean teleportPlayer(ServerPlayer player, String destinationName) {
        FlooNetworkSavedData net = get(player.server);
        FireplaceLocation dest = net.find(destinationName);
        if (dest == null) {
            player.sendSystemMessage(Component.literal("¡Las llamas verdes chisporrotean! No existe la chimenea '"
                            + destinationName + "' en la Red Flu.")
                    .withStyle(ChatFormatting.RED));
            return false;
        }

        ResourceLocation dimLoc = ResourceLocation.tryParse(dest.dimensionId());
        ResourceKey<Level> key = dimLoc != null
                ? ResourceKey.create(Registries.DIMENSION, dimLoc)
                : Level.OVERWORLD;
        ServerLevel targetLevel = player.server.getLevel(key);
        if (targetLevel == null) targetLevel = player.server.overworld();

        BlockPos p = dest.pos();
        player.teleportTo(targetLevel, p.getX() + 0.5, p.getY() + 0.1, p.getZ() + 0.5, player.getYRot(), player.getXRot());
        player.clearFire();
        targetLevel.playSound(null, p, SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.9f, 1.15f);
        targetLevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, p.getX() + 0.5, p.getY() + 1.0, p.getZ() + 0.5,
                32, 0.5, 0.8, 0.5, 0.1);
        player.sendSystemMessage(Component.literal("🔥 [Red Flu] Has emergido en '" + dest.name() + "'.")
                .withStyle(ChatFormatting.GREEN));
        return true;
    }
}
