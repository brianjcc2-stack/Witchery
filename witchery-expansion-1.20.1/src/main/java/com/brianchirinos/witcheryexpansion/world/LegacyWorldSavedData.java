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
    public record GoblinStorageMark(String dim, BlockPos pos) {}
    public record ChalicePortkey(String dim, BlockPos pos, String destDim, double destX, double destY, double destZ) {}
    public record SerenityWard(String dim, BlockPos pos, int radius, long expiresGameTime) {}
    public record LeyNode(String dim, BlockPos pos, String affinityId, boolean shrineBoosted) {}

    private final Map<String, CrystalLink> crystalLinks = new HashMap<>();
    private final Map<String, WardedBlock> wardedBraziers = new HashMap<>();
    private final Map<String, WardedBlock> curseFetishes = new HashMap<>();
    private final Map<UUID, GoblinState> goblinStates = new HashMap<>();
    private final Map<UUID, GoblinStorageMark> goblinStorageMarks = new HashMap<>();
    private final Map<String, ChalicePortkey> chalicePortkeys = new HashMap<>();
    private final Map<String, SerenityWard> serenityWards = new HashMap<>();
    private final Map<String, LeyNode> leyNodes = new HashMap<>();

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

    // --- Chalice Portkeys (1.7.10 BlockChalice) ---
    public void setChalicePortkey(String dim, BlockPos pos, String destDim, double x, double y, double z) {
        chalicePortkeys.put(key(dim, pos), new ChalicePortkey(dim, pos.immutable(), destDim, x, y, z));
        setDirty();
    }

    public ChalicePortkey getChalicePortkey(String dim, BlockPos pos) {
        return chalicePortkeys.get(key(dim, pos));
    }

    public void removeChalicePortkey(String dim, BlockPos pos) {
        if (chalicePortkeys.remove(key(dim, pos)) != null) setDirty();
    }

    // --- Hobgoblin preferred storage mark ---
    public void setGoblinStorageMark(UUID ownerUuid, String dim, BlockPos pos) {
        goblinStorageMarks.put(ownerUuid, new GoblinStorageMark(dim, pos.immutable()));
        setDirty();
    }

    public GoblinStorageMark getGoblinStorageMark(UUID ownerUuid) {
        return goblinStorageMarks.get(ownerUuid);
    }

    // --- Clearing Serenity Wards (block hostile spawns & phantom aggro) ---
    public void setSerenityWard(String dim, BlockPos pos, int radius, long expiresGameTime) {
        serenityWards.put(key(dim, pos), new SerenityWard(dim, pos.immutable(), radius, expiresGameTime));
        setDirty();
    }

    public boolean isProtectedBySerenity(String dim, BlockPos pos, long gameTime) {
        boolean dirty = false;
        boolean found = false;
        var it = serenityWards.values().iterator();
        while (it.hasNext()) {
            SerenityWard sw = it.next();
            if (gameTime > sw.expiresGameTime()) {
                it.remove();
                dirty = true;
                continue;
            }
            if (!found && sw.dim().equals(dim) && sw.pos().distSqr(pos) <= (double) sw.radius() * sw.radius()) {
                found = true;
            }
        }
        if (dirty) setDirty();
        return found;
    }

    // --- Biome Ley Nodes (Sacred Groves / Arboledas Sagradas) ---
    public void setLeyNode(String dim, BlockPos pos, String affinityId, boolean shrineBoosted) {
        leyNodes.put(key(dim, pos), new LeyNode(dim, pos.immutable(), affinityId, shrineBoosted));
        setDirty();
    }

    public void removeLeyNode(String dim, BlockPos pos) {
        if (leyNodes.remove(key(dim, pos)) != null) setDirty();
    }

    public LeyNode findNearbyLeyNode(String dim, BlockPos pos, double radius) {
        double r2 = radius * radius;
        for (LeyNode ln : leyNodes.values()) {
            if (ln.dim().equals(dim) && ln.pos().distSqr(pos) <= r2) {
                return ln;
            }
        }
        return null;
    }

    public Collection<LeyNode> allLeyNodes() {
        return Collections.unmodifiableCollection(leyNodes.values());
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

        ListTag cpList = new ListTag();
        for (ChalicePortkey cp : chalicePortkeys.values()) {
            CompoundTag t = new CompoundTag();
            t.putString("dim", cp.dim());
            t.putLong("pos", cp.pos().asLong());
            t.putString("ddim", cp.destDim());
            t.putDouble("dx", cp.destX());
            t.putDouble("dy", cp.destY());
            t.putDouble("dz", cp.destZ());
            cpList.add(t);
        }
        tag.put("chalicePortkeys", cpList);

        ListTag gsmList = new ListTag();
        for (var e : goblinStorageMarks.entrySet()) {
            CompoundTag t = new CompoundTag();
            t.putUUID("owner", e.getKey());
            t.putString("dim", e.getValue().dim());
            t.putLong("pos", e.getValue().pos().asLong());
            gsmList.add(t);
        }
        tag.put("goblinStorageMarks", gsmList);

        ListTag swList = new ListTag();
        for (SerenityWard sw : serenityWards.values()) {
            CompoundTag t = new CompoundTag();
            t.putString("dim", sw.dim());
            t.putLong("pos", sw.pos().asLong());
            t.putInt("rad", sw.radius());
            t.putLong("exp", sw.expiresGameTime());
            swList.add(t);
        }
        tag.put("serenityWards", swList);

        ListTag lnList = new ListTag();
        for (LeyNode ln : leyNodes.values()) {
            CompoundTag t = new CompoundTag();
            t.putString("dim", ln.dim());
            t.putLong("pos", ln.pos().asLong());
            t.putString("aff", ln.affinityId());
            t.putBoolean("shrine", ln.shrineBoosted());
            lnList.add(t);
        }
        tag.put("leyNodes", lnList);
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
        ListTag cpList = tag.getList("chalicePortkeys", Tag.TAG_COMPOUND);
        for (int i = 0; i < cpList.size(); i++) {
            CompoundTag t = cpList.getCompound(i);
            String dim = t.getString("dim");
            BlockPos p = BlockPos.of(t.getLong("pos"));
            data.chalicePortkeys.put(key(dim, p), new ChalicePortkey(
                    dim, p, t.getString("ddim"), t.getDouble("dx"), t.getDouble("dy"), t.getDouble("dz")));
        }

        ListTag gsmList = tag.getList("goblinStorageMarks", Tag.TAG_COMPOUND);
        for (int i = 0; i < gsmList.size(); i++) {
            CompoundTag t = gsmList.getCompound(i);
            data.goblinStorageMarks.put(t.getUUID("owner"),
                    new GoblinStorageMark(t.getString("dim"), BlockPos.of(t.getLong("pos"))));
        }

        ListTag swList = tag.getList("serenityWards", Tag.TAG_COMPOUND);
        for (int i = 0; i < swList.size(); i++) {
            CompoundTag t = swList.getCompound(i);
            String dim = t.getString("dim");
            BlockPos p = BlockPos.of(t.getLong("pos"));
            data.serenityWards.put(key(dim, p), new SerenityWard(dim, p, t.getInt("rad"), t.getLong("exp")));
        }

        ListTag lnList = tag.getList("leyNodes", Tag.TAG_COMPOUND);
        for (int i = 0; i < lnList.size(); i++) {
            CompoundTag t = lnList.getCompound(i);
            String dim = t.getString("dim");
            BlockPos p = BlockPos.of(t.getLong("pos"));
            data.leyNodes.put(key(dim, p), new LeyNode(dim, p, t.getString("aff"), t.getBoolean("shrine")));
        }
        return data;
    }

    private static WardedBlock loadWarded(CompoundTag t) {
        return new WardedBlock(BlockPos.of(t.getLong("pos")), t.getString("dim"),
                t.getUUID("owner"), t.getString("ownerName"));
    }
}
