package com.brianchirinos.witcheryexpansion.block;

import com.brianchirinos.witcheryexpansion.economy.WitchCurrencyHelper;
import com.brianchirinos.witcheryexpansion.item.OwlOrderScrollItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

public class OwleryPerchBlockEntity extends BlockEntity {
    private int flightTicksRemaining = 0;
    private final List<ItemStack> arrivedParcel = new ArrayList<>();
    private final List<ItemStack> inFlightParcel = new ArrayList<>();

    public OwleryPerchBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.OWLERY_PERCH_BE.get(), pos, state);
    }

    public boolean isOwlInFlight() {
        return flightTicksRemaining > 0;
    }

    public int getRemainingTicks() {
        return flightTicksRemaining;
    }

    public boolean hasArrivedParcel() {
        return !arrivedParcel.isEmpty();
    }

    public void dispatchOrder(OwlOrderScrollItem.OrderCatalog order) {
        this.inFlightParcel.clear();
        this.inFlightParcel.addAll(order.createDeliveryParcel());
        this.flightTicksRemaining = 400; // 20 seconds flight
        setChanged();
    }

    public void claimParcel(Player player) {
        for (ItemStack s : arrivedParcel) {
            WitchCurrencyHelper.giveStack(player, s.copy());
        }
        arrivedParcel.clear();
        setChanged();
    }

    public List<ItemStack> drainPendingParcel() {
        List<ItemStack> all = new ArrayList<>(arrivedParcel);
        all.addAll(inFlightParcel);
        arrivedParcel.clear();
        inFlightParcel.clear();
        return all;
    }

    public static void serverTick(Level level, BlockPos pos, BlockState state, OwleryPerchBlockEntity be) {
        if (be.flightTicksRemaining > 0) {
            be.flightTicksRemaining--;
            if (be.flightTicksRemaining == 0) {
                be.arrivedParcel.addAll(be.inFlightParcel);
                be.inFlightParcel.clear();
                be.setChanged();
                if (level instanceof ServerLevel sl) {
                    sl.playSound(null, pos, SoundEvents.PARROT_AMBIENT, SoundSource.BLOCKS, 1.0f, 0.7f);
                    sl.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 14, 0.25, 0.3, 0.25, 0.02);
                }
            }
        } else if (!be.arrivedParcel.isEmpty() && level.getGameTime() % 40L == 0L && level instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 3, 0.2, 0.2, 0.2, 0.01);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putInt("FlightTicks", flightTicksRemaining);
        ListTag arrived = new ListTag();
        for (ItemStack s : arrivedParcel) arrived.add(s.save(new CompoundTag()));
        tag.put("ArrivedParcel", arrived);

        ListTag flying = new ListTag();
        for (ItemStack s : inFlightParcel) flying.add(s.save(new CompoundTag()));
        tag.put("InFlightParcel", flying);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        this.flightTicksRemaining = tag.getInt("FlightTicks");
        this.arrivedParcel.clear();
        ListTag arrived = tag.getList("ArrivedParcel", Tag.TAG_COMPOUND);
        for (int i = 0; i < arrived.size(); i++) arrivedParcel.add(ItemStack.of(arrived.getCompound(i)));

        this.inFlightParcel.clear();
        ListTag flying = tag.getList("InFlightParcel", Tag.TAG_COMPOUND);
        for (int i = 0; i < flying.size(); i++) inFlightParcel.add(ItemStack.of(flying.getCompound(i)));
    }
}
