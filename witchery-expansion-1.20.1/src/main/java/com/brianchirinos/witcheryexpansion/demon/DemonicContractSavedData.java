package com.brianchirinos.witcheryexpansion.demon;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

import java.util.*;

/**
 * Overworld-persisted ledger of all signed Faustian contracts and per-patron demonic favor.
 * Because contracts are physical transferable items, holderUuid can diverge from debtorUuid
 * when a rival witch steals, buys, or loots someone's signed pact!
 */
public class DemonicContractSavedData extends SavedData {
    private static final String DATA_NAME = "witchery_expansion_demonic_contracts";

    public static final class ContractRecord {
        public final UUID contractId;
        public final UUID debtorUuid;
        public final String debtorName;
        public UUID holderUuid;
        public String holderName;
        public final DemonPatron patron;
        public final FaustianClause clause;
        @Nullable
        public final UUID targetUuid;
        public final String targetName;
        public final long signedGameTime;
        public long nextTributeGameTime;
        public int tributeTier;
        public int strikes;
        public int tributePaidCount;
        public long lastCollectorTime;
        public long lastSalvationTime;
        public long lastVengeanceTime;
        public boolean active;
        public String endReason;

        public ContractRecord(UUID contractId, UUID debtorUuid, String debtorName,
                              UUID holderUuid, String holderName,
                              DemonPatron patron, FaustianClause clause,
                              @Nullable UUID targetUuid, String targetName,
                              long signedGameTime, long nextTributeGameTime,
                              int tributeTier, int strikes, int tributePaidCount,
                              long lastCollectorTime, long lastSalvationTime, long lastVengeanceTime,
                              boolean active, String endReason) {
            this.contractId = contractId;
            this.debtorUuid = debtorUuid;
            this.debtorName = debtorName;
            this.holderUuid = holderUuid;
            this.holderName = holderName;
            this.patron = patron;
            this.clause = clause;
            this.targetUuid = targetUuid;
            this.targetName = targetName == null ? "" : targetName;
            this.signedGameTime = signedGameTime;
            this.nextTributeGameTime = nextTributeGameTime;
            this.tributeTier = Math.max(1, tributeTier);
            this.strikes = Math.max(0, Math.min(3, strikes));
            this.tributePaidCount = Math.max(0, tributePaidCount);
            this.lastCollectorTime = lastCollectorTime;
            this.lastSalvationTime = lastSalvationTime;
            this.lastVengeanceTime = lastVengeanceTime;
            this.active = active;
            this.endReason = endReason == null ? "" : endReason;
        }
    }

    private final Map<UUID, ContractRecord> contracts = new LinkedHashMap<>();
    private final Map<String, Integer> patronFavor = new HashMap<>();

    public static DemonicContractSavedData get(ServerLevel level) {
        ServerLevel overworld = level.getServer().overworld();
        return overworld.getDataStorage().computeIfAbsent(
                DemonicContractSavedData::load,
                DemonicContractSavedData::new,
                DATA_NAME);
    }

    public void putContract(ContractRecord rec) {
        contracts.put(rec.contractId, rec);
        setDirty();
    }

    @Nullable
    public ContractRecord getContract(UUID contractId) {
        return contractId == null ? null : contracts.get(contractId);
    }

    public List<ContractRecord> getActiveByDebtor(UUID debtorUuid) {
        List<ContractRecord> out = new ArrayList<>();
        for (ContractRecord r : contracts.values()) {
            if (r.active && r.debtorUuid.equals(debtorUuid)) {
                out.add(r);
            }
        }
        return out;
    }

    public List<ContractRecord> allActive() {
        List<ContractRecord> out = new ArrayList<>();
        for (ContractRecord r : contracts.values()) {
            if (r.active) out.add(r);
        }
        return out;
    }

    public int countActiveForDebtor(UUID debtorUuid) {
        int n = 0;
        for (ContractRecord r : contracts.values()) {
            if (r.active && r.debtorUuid.equals(debtorUuid)) n++;
        }
        return n;
    }

    public boolean hasActiveClause(UUID debtorUuid, FaustianClause clause) {
        for (ContractRecord r : contracts.values()) {
            if (r.active && r.debtorUuid.equals(debtorUuid) && r.clause == clause) return true;
        }
        return false;
    }

    public boolean hasActivePatron(UUID debtorUuid, DemonPatron patron) {
        for (ContractRecord r : contracts.values()) {
            if (r.active && r.debtorUuid.equals(debtorUuid) && r.patron == patron) return true;
        }
        return false;
    }

    public void markDirty() {
        setDirty();
    }

    private static String favorKey(UUID playerUuid, DemonPatron patron) {
        return playerUuid + ":" + patron.getId();
    }

    public int getFavor(UUID playerUuid, DemonPatron patron) {
        return patronFavor.getOrDefault(favorKey(playerUuid, patron), 0);
    }

    public int addFavor(UUID playerUuid, DemonPatron patron, int delta) {
        String k = favorKey(playerUuid, patron);
        int next = Math.max(0, Math.min(1000, patronFavor.getOrDefault(k, 0) + delta));
        patronFavor.put(k, next);
        setDirty();
        return next;
    }

    public int getTotalFavor(UUID playerUuid) {
        int sum = 0;
        for (DemonPatron p : DemonPatron.values()) {
            sum += getFavor(playerUuid, p);
        }
        return sum;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        ListTag list = new ListTag();
        for (ContractRecord r : contracts.values()) {
            CompoundTag c = new CompoundTag();
            c.putUUID("id", r.contractId);
            c.putUUID("debtor", r.debtorUuid);
            c.putString("debtorName", r.debtorName);
            c.putUUID("holder", r.holderUuid);
            c.putString("holderName", r.holderName);
            c.putString("patron", r.patron.getId());
            c.putString("clause", r.clause.getId());
            if (r.targetUuid != null) c.putUUID("target", r.targetUuid);
            c.putString("targetName", r.targetName);
            c.putLong("signed", r.signedGameTime);
            c.putLong("nextTribute", r.nextTributeGameTime);
            c.putInt("tier", r.tributeTier);
            c.putInt("strikes", r.strikes);
            c.putInt("paid", r.tributePaidCount);
            c.putLong("lastCol", r.lastCollectorTime);
            c.putLong("lastSalv", r.lastSalvationTime);
            c.putLong("lastVeng", r.lastVengeanceTime);
            c.putBoolean("active", r.active);
            c.putString("endReason", r.endReason);
            list.add(c);
        }
        tag.put("contracts", list);

        CompoundTag fav = new CompoundTag();
        for (var e : patronFavor.entrySet()) {
            fav.putInt(e.getKey(), e.getValue());
        }
        tag.put("favor", fav);
        return tag;
    }

    public static DemonicContractSavedData load(CompoundTag tag) {
        DemonicContractSavedData data = new DemonicContractSavedData();
        ListTag list = tag.getList("contracts", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag c = list.getCompound(i);
            if (!c.hasUUID("id") || !c.hasUUID("debtor")) continue;
            UUID id = c.getUUID("id");
            UUID debtor = c.getUUID("debtor");
            UUID holder = c.hasUUID("holder") ? c.getUUID("holder") : debtor;
            UUID target = c.hasUUID("target") ? c.getUUID("target") : null;
            ContractRecord rec = new ContractRecord(
                    id, debtor, c.getString("debtorName"),
                    holder, c.getString("holderName"),
                    DemonPatron.byId(c.getString("patron")),
                    FaustianClause.byId(c.getString("clause")),
                    target, c.getString("targetName"),
                    c.getLong("signed"), c.getLong("nextTribute"),
                    c.getInt("tier"), c.getInt("strikes"), c.getInt("paid"),
                    c.getLong("lastCol"), c.getLong("lastSalv"), c.getLong("lastVeng"),
                    c.getBoolean("active"), c.getString("endReason")
            );
            data.contracts.put(id, rec);
        }

        CompoundTag fav = tag.getCompound("favor");
        for (String k : fav.getAllKeys()) {
            data.patronFavor.put(k, fav.getInt(k));
        }
        return data;
    }
}
