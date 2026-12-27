package com.brianchirinos.witcheryexpansion.devotion;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/**
 * Overworld-persisted devotion ledger for the 5-deity Witchery Pantheon.
 * Each player keeps 1 primary deity at a time (Ranks I–IV by Devotion XP).
 */
public class DevotionSavedData extends SavedData {
    private static final String DATA_NAME = "witchery_expansion_devotion";

    public static final int RANK_2_XP = 100;
    public static final int RANK_3_XP = 300;
    public static final int RANK_4_XP = 700;

    public static final class DevotionRecord {
        @Nullable
        public Deity deity;
        public int xp;
        public int totalPrayers;
        public long lastPrayerTime;
        public long lastMiracleTime;
        public long lastDeathGraceTime;
        @Nullable
        public Deity pendingSwitchDeity;
        public long pendingSwitchAt;

        public DevotionRecord() {
        }

        public int getRank() {
            if (deity == null) return 0;
            if (xp >= RANK_4_XP) return 4;
            if (xp >= RANK_3_XP) return 3;
            if (xp >= RANK_2_XP) return 2;
            return 1;
        }

        public int getNextRankXp() {
            int r = getRank();
            return switch (r) {
                case 1 -> RANK_2_XP;
                case 2 -> RANK_3_XP;
                case 3 -> RANK_4_XP;
                default -> RANK_4_XP;
            };
        }
    }

    public record StatueEntry(String dim, BlockPos pos, Deity deity) {}

    private final Map<UUID, DevotionRecord> records = new HashMap<>();
    private final Map<String, StatueEntry> statues = new HashMap<>();

    private static String statueKey(String dim, BlockPos pos) {
        return dim + "@" + pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }

    public void addStatue(String dim, BlockPos pos, Deity deity) {
        statues.put(statueKey(dim, pos), new StatueEntry(dim, pos.immutable(), deity));
        setDirty();
    }

    public void removeStatue(String dim, BlockPos pos) {
        if (statues.remove(statueKey(dim, pos)) != null) setDirty();
    }

    @Nullable
    public StatueEntry findNearbyStatue(String dim, BlockPos pos, Deity deity, double radius) {
        double r2 = radius * radius;
        for (StatueEntry se : statues.values()) {
            if (se.deity() == deity && se.dim().equals(dim) && se.pos().distSqr(pos) <= r2) {
                return se;
            }
        }
        return null;
    }

    public static DevotionSavedData get(ServerLevel level) {
        ServerLevel overworld = level.getServer().overworld();
        return overworld.getDataStorage().computeIfAbsent(
                DevotionSavedData::load,
                DevotionSavedData::new,
                DATA_NAME);
    }

    public DevotionRecord getOrCreate(UUID playerUuid) {
        return records.computeIfAbsent(playerUuid, k -> new DevotionRecord());
    }

    public void markDirty() {
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (var e : records.entrySet()) {
            DevotionRecord r = e.getValue();
            CompoundTag c = new CompoundTag();
            c.putUUID("uuid", e.getKey());
            if (r.deity != null) c.putString("deity", r.deity.getId());
            c.putInt("xp", r.xp);
            c.putInt("prayers", r.totalPrayers);
            c.putLong("lastPray", r.lastPrayerTime);
            c.putLong("lastMiracle", r.lastMiracleTime);
            c.putLong("lastGrace", r.lastDeathGraceTime);
            list.add(c);
        }
        tag.put("records", list);
        ListTag sList = new ListTag();
        for (StatueEntry se : statues.values()) {
            CompoundTag s = new CompoundTag();
            s.putString("dim", se.dim());
            s.putLong("pos", se.pos().asLong());
            s.putString("deity", se.deity().getId());
            sList.add(s);
        }
        tag.put("statues", sList);
        return tag;
    }

    public static DevotionSavedData load(CompoundTag tag) {
        DevotionSavedData data = new DevotionSavedData();
        ListTag list = tag.getList("records", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag c = list.getCompound(i);
            if (!c.hasUUID("uuid")) continue;
            DevotionRecord r = new DevotionRecord();
            r.deity = Deity.byId(c.getString("deity"));
            r.xp = Math.max(0, c.getInt("xp"));
            r.totalPrayers = Math.max(0, c.getInt("prayers"));
            r.lastPrayerTime = c.getLong("lastPray");
            r.lastMiracleTime = c.getLong("lastMiracle");
            r.lastDeathGraceTime = c.getLong("lastGrace");
            data.records.put(c.getUUID("uuid"), r);
        }
        ListTag sList = tag.getList("statues", Tag.TAG_COMPOUND);
        for (int i = 0; i < sList.size(); i++) {
            CompoundTag s = sList.getCompound(i);
            Deity d = Deity.byId(s.getString("deity"));
            if (d == null) continue;
            String dim = s.getString("dim");
            BlockPos p = BlockPos.of(s.getLong("pos"));
            data.statues.put(statueKey(dim, p), new StatueEntry(dim, p, d));
        }
        return data;
    }
}
