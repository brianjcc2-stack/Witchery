package com.brianchirinos.witcheryexpansion.entity;

import com.brianchirinos.witcheryexpansion.effect.ModEffects;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Hostile Rival Coven Familiars ported from 1.7.10:
 * 0 - Toxic Toad, 1 - Assault Owl, 2 - Shadow Cat.
 */
public class RivalFamiliarEntity extends Monster {
    public static final int TYPE_TOAD = 0;
    public static final int TYPE_OWL = 1;
    public static final int TYPE_CAT = 2;

    private static final EntityDataAccessor<Integer> DATA_TYPE =
            SynchedEntityData.defineId(RivalFamiliarEntity.class, EntityDataSerializers.INT);

    public RivalFamiliarEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 15;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 22.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.34D)
                .add(Attributes.ATTACK_DAMAGE, 4.0D)
                .add(Attributes.FOLLOW_RANGE, 28.0D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_TYPE, TYPE_TOAD);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.25D, true));
        this.goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 1.0D));
        this.goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 10.0F));
        this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    public int getFamiliarType() {
        return this.entityData.get(DATA_TYPE);
    }

    public void setFamiliarType(int type) {
        this.entityData.set(DATA_TYPE, Math.max(0, Math.min(2, type)));
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof LivingEntity living) {
            int t = getFamiliarType();
            if (t == TYPE_TOAD) {
                living.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 1));
                living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 1));
            } else if (t == TYPE_OWL) {
                living.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 70, 0));
                living.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0));
            } else {
                living.addEffect(new MobEffectInstance(ModEffects.SILENCE.get(), 80, 0));
                living.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0));
            }
        }
        return hit;
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide) {
            int t = getFamiliarType();
            LivingEntity target = getTarget();
            if (t == TYPE_TOAD && target != null && onGround() && random.nextInt(18) == 0) {
                Vec3 diff = target.position().subtract(position());
                double dist = diff.horizontalDistance();
                if (dist > 2.0 && dist < 8.0) {
                    setDeltaMovement(diff.x / dist * 0.65, 0.42, diff.z / dist * 0.65);
                }
            } else if (t == TYPE_OWL && getDeltaMovement().y < 0) {
                setDeltaMovement(getDeltaMovement().multiply(1.0, 0.6, 1.0));
                resetFallDistance();
            }
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("FamiliarType", getFamiliarType());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setFamiliarType(tag.getInt("FamiliarType"));
    }
}
