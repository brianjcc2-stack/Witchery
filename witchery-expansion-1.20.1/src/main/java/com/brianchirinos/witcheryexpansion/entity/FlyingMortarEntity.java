package com.brianchirinos.witcheryexpansion.entity;

import com.brianchirinos.witcheryexpansion.item.ModItems;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.SmallFireball;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;
import org.jetbrains.annotations.Nullable;

/**
 * Baba Yaga's Flying Mortar mount ported from 1.7.10.
 * Right-click to mount; Shift+Attack or kill to pick back up as an item; steers in 3D look direction.
 */
public class FlyingMortarEntity extends Entity {
    private int shellCooldown = 0;

    public FlyingMortarEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.blocksBuilding = true;
    }

    @Override
    protected void defineSynchedData() {
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (player.isSecondaryUseActive()) {
            if (!level().isClientSide) {
                spawnAtLocation(new ItemStack(ModItems.FLYING_MORTAR.get()));
                discard();
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (!level().isClientSide) {
            player.startRiding(this);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide && source.getEntity() instanceof Player player) {
            if (!player.getAbilities().instabuild) {
                spawnAtLocation(new ItemStack(ModItems.FLYING_MORTAR.get()));
            }
            discard();
            return true;
        }
        return false;
    }

    public void fireMortarShell(Player rider) {
        if (shellCooldown > 0 || level().isClientSide) return;
        shellCooldown = 25;
        Vec3 look = rider.getLookAngle();
        SmallFireball shell = new SmallFireball(level(), rider, look.x, look.y, look.z);
        shell.setPos(getX() + look.x * 1.4, getY() + 1.0, getZ() + look.z * 1.4);
        level().addFreshEntity(shell);
        playSound(SoundEvents.BLAZE_SHOOT, 1.0f, 0.85f);
    }

    @Override
    public void tick() {
        super.tick();
        if (shellCooldown > 0) shellCooldown--;

        LivingEntity pilot = getControllingPassenger();
        if (pilot instanceof Player player) {
            setYRot(player.getYRot());
            setXRot(player.getXRot() * 0.5f);

            float forward = player.zza;
            float strafe = player.xxa;
            Vec3 look = player.getLookAngle();
            Vec3 right = new Vec3(-look.z, 0, look.x).normalize();

            Vec3 motion = Vec3.ZERO;
            if (Math.abs(forward) > 0.01f) {
                motion = motion.add(look.scale(forward * 0.55));
            }
            if (Math.abs(strafe) > 0.01f) {
                motion = motion.add(right.scale(-strafe * 0.35));
            }
            if (motion.lengthSqr() < 0.001) {
                // Gentle hover
                motion = new Vec3(0, Math.sin(tickCount * 0.12) * 0.02, 0);
            }
            setDeltaMovement(getDeltaMovement().scale(0.45).add(motion.scale(0.55)));
            move(MoverType.SELF, getDeltaMovement());
            resetFallDistance();
            player.resetFallDistance();

            if (!level().isClientSide && level() instanceof ServerLevel sl && tickCount % 4 == 0) {
                sl.sendParticles(ParticleTypes.WITCH, getX(), getY() + 0.15, getZ(), 2, 0.25, 0.1, 0.25, 0.01);
            }
        } else {
            // Settle slowly to the ground when unoccupied
            if (!onGround()) {
                setDeltaMovement(getDeltaMovement().x * 0.8, Math.max(-0.25, getDeltaMovement().y - 0.04), getDeltaMovement().z * 0.8);
                move(MoverType.SELF, getDeltaMovement());
            }
        }
    }

    @Nullable
    @Override
    public LivingEntity getControllingPassenger() {
        return getFirstPassenger() instanceof LivingEntity living ? living : null;
    }

    @Override
    public double getPassengersRidingOffset() {
        return 0.35D;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
