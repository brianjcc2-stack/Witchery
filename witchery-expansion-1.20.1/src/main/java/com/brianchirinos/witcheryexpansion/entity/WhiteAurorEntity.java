package com.brianchirinos.witcheryexpansion.entity;

import com.brianchirinos.witcheryexpansion.effect.ModEffects;
import com.brianchirinos.witcheryexpansion.path.MorphManager;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * White Witch Hunter / Auror NPC that hunts players with high Dark Notoriety (>= 55) or dark witches.
 * Wields radiant white magic: chains, revealing light (dispelling morphs), and judgment bolts!
 */
public class WhiteAurorEntity extends Monster implements RangedAttackMob {

    public WhiteAurorEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 45;
        this.setCustomName(Component.literal("Auror de la Llama Blanca").withStyle(ChatFormatting.YELLOW));
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 80.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.31D)
                .add(Attributes.FOLLOW_RANGE, 36.0D)
                .add(Attributes.ARMOR, 8.0D)
                .add(Attributes.ATTACK_DAMAGE, 6.0D);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(2, new RangedAttackGoal(this, 1.05D, 30, 20.0F));
        this.goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 1.0D));
        this.goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 12.0F));
        this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, RivalWitchEntity.class, true));
    }

    @Override
    public void performRangedAttack(LivingEntity target, float distanceFactor) {
        if (level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.END_ROD, getX(), getEyeY() - 0.2, getZ(), 10, 0.2, 0.2, 0.2, 0.08);
            sl.sendParticles(ParticleTypes.END_ROD, target.getX(), target.getY() + 1.0, target.getZ(), 18, 0.4, 0.6, 0.4, 0.08);
        }
        if (target instanceof ServerPlayer sp) {
            // Forces disguised Animagi / Vampire Bats back to human form!
            MorphManager.setMorph(sp, com.brianchirinos.witcheryexpansion.path.ActiveMorph.HUMAN);
        }
        target.addEffect(new MobEffectInstance(ModEffects.ETHEREAL_CHAINS.get(), 80, 0));
        target.addEffect(new MobEffectInstance(ModEffects.SILENCE.get(), 80, 0));
        target.hurt(level().damageSources().indirectMagic(this, this), 6.5f);
        playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.1f, 1.4f);
    }
}
