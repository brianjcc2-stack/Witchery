package com.brianchirinos.witcheryexpansion.entity;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * Illusory Mirror Clone summoned by the Quicksilver Mirror to draw aggro and shatter into glass shards.
 */
public class MirrorCloneEntity extends PathfinderMob {
    private int lifeTicks = 240; // 12 seconds

    public MirrorCloneEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 20.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.30D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 1.0D));
        this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 10.0F));
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide && level() instanceof ServerLevel sl) {
            if (tickCount % 20 == 0) {
                for (Mob mob : sl.getEntitiesOfClass(Mob.class, new AABB(blockPosition()).inflate(10.0), m -> m != this)) {
                    if (mob.getTarget() instanceof Player) {
                        mob.setTarget(this);
                    }
                }
            }
            if (--lifeTicks <= 0) {
                shatter(sl);
            }
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean res = super.hurt(source, amount);
        if (!isAlive() && level() instanceof ServerLevel sl) {
            shatter(sl);
        }
        return res;
    }

    private void shatter(ServerLevel sl) {
        playSound(SoundEvents.GLASS_BREAK, 1.0f, 1.2f);
        sl.sendParticles(ParticleTypes.END_ROD, getX(), getY() + 1.0, getZ(), 24, 0.4, 0.7, 0.4, 0.08);
        discard();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("LifeTicks", lifeTicks);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("LifeTicks")) lifeTicks = tag.getInt("LifeTicks");
    }
}
