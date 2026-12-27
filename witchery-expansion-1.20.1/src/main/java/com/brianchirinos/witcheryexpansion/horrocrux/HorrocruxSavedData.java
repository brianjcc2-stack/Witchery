package com.brianchirinos.witcheryexpansion.horrocrux;

import com.brianchirinos.witcheryexpansion.block.ModBlocks;
import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.network.ModNetwork;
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
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.*;

/**
 * Tracks physical Horrocrux Reliquary blocks hidden across the world by dark witches.
 * While a witch's placed reliquary remains intact in the world with charges > 0, lethal blows
 * reform her body right next to her hidden Horrocrux!
 */
public class HorrocruxSavedData extends SavedData {
    public static final String DATA_KEY = "witchery_horrocruxes";

    public static class AnchoredHorrocrux {
        public final String ownerUUID;
        public final String ownerName;
        public final String dimensionId;
        public final BlockPos pos;
        public int charges;

        public AnchoredHorrocrux(String ownerUUID, String ownerName, String dimensionId, BlockPos pos, int charges) {
            this.ownerUUID = ownerUUID;
            this.ownerName = ownerName;
            this.dimensionId = dimensionId;
            this.pos = pos;
            this.charges = charges;
        }
    }

    private final Map<String, AnchoredHorrocrux> byOwner = new LinkedHashMap<>();

    public HorrocruxSavedData() {
    }

    public static HorrocruxSavedData load(CompoundTag nbt) {
        HorrocruxSavedData data = new HorrocruxSavedData();
        ListTag list = nbt.getList("Entries", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag t = list.getCompound(i);
            AnchoredHorrocrux entry = new AnchoredHorrocrux(
                    t.getString("OwnerUUID"),
                    t.getString("OwnerName"),
                    t.getString("Dim"),
                    new BlockPos(t.getInt("X"), t.getInt("Y"), t.getInt("Z")),
                    t.getInt("Charges")
            );
            if (!entry.ownerUUID.isBlank()) {
                data.byOwner.put(entry.ownerUUID, entry);
            }
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag nbt) {
        ListTag list = new ListTag();
        for (AnchoredHorrocrux e : byOwner.values()) {
            CompoundTag t = new CompoundTag();
            t.putString("OwnerUUID", e.ownerUUID);
            t.putString("OwnerName", e.ownerName);
            t.putString("Dim", e.dimensionId);
            t.putInt("X", e.pos.getX());
            t.putInt("Y", e.pos.getY());
            t.putInt("Z", e.pos.getZ());
            t.putInt("Charges", e.charges);
            list.add(t);
        }
        nbt.put("Entries", list);
        return nbt;
    }

    public static HorrocruxSavedData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                HorrocruxSavedData::load,
                HorrocruxSavedData::new,
                DATA_KEY
        );
    }

    public void registerPlaced(ServerPlayer owner, ServerLevel level, BlockPos pos, int charges) {
        byOwner.put(owner.getStringUUID(), new AnchoredHorrocrux(
                owner.getStringUUID(),
                owner.getScoreboardName(),
                level.dimension().location().toString(),
                pos.immutable(),
                charges
        ));
        MagicDataProvider.get(owner).ifPresent(d -> {
            d.setHorrocrux(true);
            ModNetwork.syncToClient(owner);
        });
        setDirty();
    }

    public AnchoredHorrocrux getForOwner(String uuid) {
        return byOwner.get(uuid);
    }

    public AnchoredHorrocrux getAt(String dimId, BlockPos pos) {
        for (AnchoredHorrocrux e : byOwner.values()) {
            if (e.dimensionId.equals(dimId) && e.pos.equals(pos)) return e;
        }
        return null;
    }

    public Collection<AnchoredHorrocrux> getAll() {
        return Collections.unmodifiableCollection(byOwner.values());
    }

    /**
     * Called when a Horrocrux Reliquary block at `pos` is destroyed in the world.
     */
    public void onReliquaryDestroyed(ServerLevel level, BlockPos pos, ServerPlayer destroyer) {
        String matchOwner = null;
        AnchoredHorrocrux destroyed = null;
        for (AnchoredHorrocrux entry : byOwner.values()) {
            if (entry.pos.equals(pos) && entry.dimensionId.equals(level.dimension().location().toString())) {
                matchOwner = entry.ownerUUID;
                destroyed = entry;
                break;
            }
        }
        if (matchOwner == null) return;

        byOwner.remove(matchOwner);
        setDirty();

        level.playSound(null, pos, SoundEvents.WITHER_DEATH, SoundSource.BLOCKS, 1.2f, 0.8f);
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5,
                50, 0.6, 0.8, 0.6, 0.12);

        if (destroyer != null) {
            destroyer.sendSystemMessage(Component.literal("⚔ ¡Has destruido el Horrocrux físico de "
                            + destroyed.ownerName + "!")
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD));
        }

        UUID ownerId = UUID.fromString(matchOwner);
        ServerPlayer onlineOwner = level.getServer().getPlayerList().getPlayer(ownerId);
        if (onlineOwner != null) {
            MagicDataProvider.get(onlineOwner).ifPresent(d -> {
                d.setHorrocrux(false);
                ModNetwork.syncToClient(onlineOwner);
            });
            onlineOwner.hurt(level.damageSources().magic(), 8.0f);
            onlineOwner.addEffect(new MobEffectInstance(MobEffects.WITHER, 200, 1));
            onlineOwner.sendSystemMessage(Component.literal("☠ ¡UN DOLOR DESGARRADOR ATRAVIESA TU ALMA! ¡Tu Relicario de Horrocrux oculto ha sido encontrado y destruido!")
                    .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
        }
    }

    /**
     * Attempts to resurrect `player` at their hidden physical Horrocrux Reliquary block.
     */
    public boolean tryResurrectViaPhysicalReliquary(ServerPlayer player) {
        AnchoredHorrocrux entry = byOwner.get(player.getStringUUID());
        if (entry == null || entry.charges <= 0) return false;

        ResourceLocation dimRl = ResourceLocation.tryParse(entry.dimensionId);
        ResourceKey<Level> key = dimRl != null ? ResourceKey.create(Registries.DIMENSION, dimRl) : Level.OVERWORLD;
        ServerLevel targetLevel = player.server.getLevel(key);
        if (targetLevel == null) return false;

        // Verify the physical block still exists in the world!
        if (!targetLevel.getBlockState(entry.pos).is(ModBlocks.HORROCRUX_RELIQUARY.get())) {
            byOwner.remove(player.getStringUUID());
            setDirty();
            return false;
        }

        entry.charges--;
        if (entry.charges <= 0) {
            targetLevel.removeBlock(entry.pos, false);
            byOwner.remove(player.getStringUUID());
            MagicDataProvider.get(player).ifPresent(d -> d.setHorrocrux(false));
        }
        setDirty();

        player.setHealth(Math.max(8.0f, player.getMaxHealth() * 0.6f));
        player.removeAllEffects();
        player.teleportTo(targetLevel, entry.pos.getX() + 0.5, entry.pos.getY() + 1.0, entry.pos.getZ() + 0.5,
                player.getYRot(), player.getXRot());
        player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 400, 1));
        player.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 400, 2));
        player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 400, 0));

        targetLevel.playSound(null, entry.pos, SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 1.0f, 0.8f);
        targetLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                entry.pos.getX() + 0.5, entry.pos.getY() + 1.0, entry.pos.getZ() + 0.5, 50, 0.6, 1.0, 0.6, 0.1);

        MagicDataProvider.get(player).ifPresent(d -> {
            d.addNotoriety(10);
            ModNetwork.syncToClient(player);
        });

        player.sendSystemMessage(Component.literal("☠ ¡Tu cuerpo mortal pereció, pero tu Horrocrux oculto te ha reconstruido! (Fragmentos restantes: "
                        + entry.charges + ")")
                .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD));
        return true;
    }
}
