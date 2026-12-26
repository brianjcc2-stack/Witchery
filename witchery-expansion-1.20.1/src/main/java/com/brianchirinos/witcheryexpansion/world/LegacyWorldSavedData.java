package com.brianchirinos.witcheryexpansion.world;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.*;

/**
 * Persists ported 1.7.10 world-bound witchcraft structures seamlessly without modifying base Witchery blocks:
 * - Crystal Ball → Altar Nexus links (36m radius + remote nature siphon)
 * - Warded Braziers (owner UUID/name + 24m protective ward)
 * - Curse Bringer Fetishes (owner UUID/name + 14m curse aura)
 * - Hobgoblin follower state (owner UUID + sitting/following)
 */
public class LegacyWorldSavedData extends SavedData {
    private static final String DATA_NAME = "witchery_expansion_legacy_world";

    public record CrystalLink(BlockPos crystalPos, BlockPos altarPos, String dim, int natureBonus) {}
    public record WardedBlock(BlockPos pos, String dim, UUID ownerUuid, String ownerName) {}
    public record GoblinState(UUID entityUuid, UUID ownerUuid, String ownerName, boolean following, boolean sitting) {}

    private final Map<String, CrystalLink> crystalLinks = new HashMap<>();
    private final Map<String, WardedBlock> wardedBraziers = new HashMap<>();
    private final Map<String, WardedBlock> curseFetishes = new HashMap<>();
    private final Map<UUID, GoblinState> goblinStates = new HashMap<>();

    public static LegacyWorldSavedData get(ServerLevel level) {
        ServerLevel overworld = level.getServer().overworld();
        return overworld.getDataStorage().computeIfAbsent(LegacyWorldSavedData::load, LegacyWorldSavedData::new, DATA_NAME);
    }

    private static String key(String dim, BlockPos pos) {
        return dim + "@" + pos.getX() + "," + pos.getY() + "," + pos.getZ();
    }

    // --- Crystal Ball Nexus ---
    public void setCrystalLink(String dim, BlockPos crystalPos, BlockPos altarPos, int natureBonus) {
        crystalLinks.put(key(dim, crystalPos), new CrystalLink(crystalPos.immutable(), altarPos.immutable(), dim, natureBonus));
        setDirty();
    }

    public CrystalLink getCrystalLink(String dim, BlockPos crystalPos) {
        return crystalLinks.get(key(dim, crystalPos));
    }

    public void removeCrystalLink(String dim, BlockPos crystalPos) {
        if (crystalLinks.remove(key(dim, crystalPos)) != null) setDirty();
    }

    public Collection<CrystalLink> allCrystalLinks() {
        return Collections.unmodifiableCollection(crystalLinks.values());
    }

    // --- Warded Braziers ---
    public void setWardedBrazier(String dim, BlockPos pos, UUID ownerUuid, String ownerName) {
        wardedBraziers.put(key(dim, pos), new WardedBlock(pos.immutable(), dim, ownerUuid, ownerName));
        setDirty();
    }

    public void removeWardedBrazier(String dim, BlockPos pos) {
        if (wardedBraziers.remove(key(dim, pos)) != null) setDirty();
    }

    public WardedBlock findNearbyWardedBrazier(String dim, BlockPos pos, double radius) {
        double r2 = radius * radius;
        for (WardedBlock wb : wardedBraziers.values()) {
            if (wb.dim().equals(dim) && wb.pos().distSqr(pos) <= r2) {
                return wb;
            }
        }
        return null;
    }

    public Collection<WardedBlock> allWardedBraziers() {
        return Collections.unmodifiableCollection(wardedBraziers.values());
    }

    // --- Curse Bringer Fetishes ---
    public void setCurseFetish(String dim, BlockPos pos, UUID ownerUuid, String ownerName) {
        curseFetishes.put(key(dim, pos), new WardedBlock(pos.immutable(), dim, ownerUuid, ownerName));
        setDirty();
    }

    public void removeCurseFetish(String dim, BlockPos pos) {
        if (curseFetishes.remove(key(dim, pos)) != null) setDirty();
    }

    public Collection<WardedBlock> allCurseFetishes() {
        return Collections.unmodifiableCollection(curseFetishes.values());
    }

    // --- Hobgoblin states ---
    public void setGoblinState(GoblinState state) {
        goblinStates.put(state.entityUuid(), state);
        setDirty();
    }

    public GoblinState getGoblinState(UUID entityUuid) {
        return goblinStates.get(entityUuid);
    }

    public void removeGoblinState(UUID entityUuid) {
        if (goblinStates.remove(entityUuid) != null) setDirty();
    }

    public Collection<GoblinState> allGoblinStates() {
        return Collections.unmodifiableCollection(goblinStates.values());
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag clList = new ListTag();
        for (CrystalLink cl : crystalLinks.values()) {
            CompoundTag t = new CompoundTag();
            t.putString("dim", cl.dim());
            t.putLong("cpos", cl.crystalPos().asLong());
            t.putLong("apos", cl.altarPos().asLong());
            t.putInt("nat", cl.natureBonus());
            clList.add(t);
        }
        tag.put("crystalLinks", clList);

        ListTag wbList = new ListTag();
        for (WardedBlock wb : wardedBraziers.values()) {
            wbList.add(saveWarded(wb));
        }
        tag.put("wardedBraziers", wbList);

        ListTag cfList = new ListTag();
        for (WardedBlock cf : curseFetishes.values()) {
            cfList.add(saveWarded(cf));
        }
        tag.put("curseFetishes", cfList);

        ListTag gList = new ListTag();
        for (GoblinState gs : goblinStates.values()) {
            CompoundTag t = new CompoundTag();
            t.putUUID("eid", gs.entityUuid());
            t.putUUID("oid", gs.ownerUuid());
            t.putString("oname", gs.ownerName());
            t.putBoolean("follow", gs.following());
            t.putBoolean("sit", gs.sitting());
            gList.add(t);
        }
        tag.put("goblins", gList);
        return tag;
    }

    private static CompoundTag saveWarded(WardedBlock wb) {
        CompoundTag t = new CompoundTag();
        t.putString("dim", wb.dim());
        t.putLong("pos", wb.pos().asLong());
        t.putUUID("owner", wb.ownerUuid());
        t.putString("ownerName", wb.ownerName());
        return t;
    }

    public static LegacyWorldSavedData load(CompoundTag tag) {
        LegacyWorldSavedData data = new LegacyWorldSavedData();
        ListTag clList = tag.getList("crystalLinks", Tag.TAG_COMPOUND);
        for (int i = 0; i < clList.size(); i++) {
            CompoundTag t = clList.getCompound(i);
            String dim = t.getString("dim");
            BlockPos cp = BlockPos.of(t.getLong("cpos"));
            BlockPos ap = BlockPos.of(t.getLong("apos"));
            data.crystalLinks.put(key(dim, cp), new CrystalLink(cp, ap, dim, t.getInt("nat")));
        }

        ListTag wbList = tag.getList("wardedBraziers", Tag.TAG_COMPOUND);
        for (int i = 0; i < wbList.size(); i++) {
            WardedBlock wb = loadWarded(wbList.getCompound(i));
            data.wardedBraziers.put(key(wb.dim(), wb.pos()), wb);
        }

        ListTag cfList = tag.getList("curseFetishes", Tag.TAG_COMPOUND);
        for (int i = 0; i < cfList.size(); i++) {
            WardedBlock cf = loadWarded(cfList.getCompound(i));
            data.curseFetishes.put(key(cf.dim(), cf.pos()), cf);
        }

        ListTag gList = tag.getList("goblins", Tag.TAG_COMPOUND);
        for (int i = 0; i < gList.size(); i++) {
            CompoundTag t = gList.getCompound(i);
            UUID eid = t.getUUID("eid");
            data.goblinStates.put(eid, new GoblinState(
                    eid, t.getUUID("oid"), t.getString("oname"),
                    t.getBoolean("follow"), t.getBoolean("sit")));
        }
        return data;
    }

    private static WardedBlock loadWarded(CompoundTag t) {
        return new WardedBlock(BlockPos.of(t.getLong("pos")), t.getString("dim"),
                t.getUUID("owner"), t.getString("ownerName"));
    }
}
