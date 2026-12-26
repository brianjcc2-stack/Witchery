package com.brianchirinos.witcheryexpansion.capability;

import com.brianchirinos.witcheryexpansion.WitcheryExpansion;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.CapabilityToken;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.LazyOptional;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class MagicDataProvider implements ICapabilitySerializable<CompoundTag> {
    public static final ResourceLocation ID = new ResourceLocation(WitcheryExpansion.MOD_ID, "magic_data");
    public static final Capability<IPlayerMagicData> MAGIC_DATA = CapabilityManager.get(new CapabilityToken<>() {});

    private final PlayerMagicData data = new PlayerMagicData();
    private final LazyOptional<IPlayerMagicData> optional = LazyOptional.of(() -> data);

    @Override
    public @NotNull <T> LazyOptional<T> getCapability(@NotNull Capability<T> cap, @Nullable Direction side) {
        return cap == MAGIC_DATA ? optional.cast() : LazyOptional.empty();
    }

    @Override
    public CompoundTag serializeNBT() {
        return data.serializeNBT();
    }

    @Override
    public void deserializeNBT(CompoundTag nbt) {
        data.deserializeNBT(nbt);
    }

    public static LazyOptional<IPlayerMagicData> get(Player player) {
        return player.getCapability(MAGIC_DATA);
    }
}
