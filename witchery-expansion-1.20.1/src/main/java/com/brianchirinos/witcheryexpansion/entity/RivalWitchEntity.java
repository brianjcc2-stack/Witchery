package com.brianchirinos.witcheryexpansion.entity;

import com.brianchirinos.witcheryexpansion.effect.ModEffects;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;

/**
 * Specialized Rival Coven Witches ported from 1.7.10:
 * 0 - Herbologist, 1 - Alchemist, 2 - Necromancer, 3 - Matriarch (Boss with Protego shield).
 */
public class RivalWitchEntity extends Monster implements RangedAttackMob {
    public static final int ARCHETYPE_HERBOLOGIST = 0;
    public static final int ARCHETYPE_ALCHEMIST = 1;
    public static final int ARCHETYPE_NECROMANCER = 2;
    public static final int ARCHETYPE_MATRIARCH = 3;

    private static final String[] MATRIARCH_NAMES = {
            "Morwenna la Devoradora", "Morgana del Vacío", "Alcina de la Luna Sangrienta",
            "Lilith la Hereje", "Desdémona la Espina Negra", "Grimhilda la Inmortal",
            "Vespera la Sin Piedad", "Hécate de las Ruinas", "Carmilla la Tenebrosa"
    };

    private static final EntityDataAccessor<Integer> DATA_ARCHETYPE =
            SynchedEntityData.defineId(RivalWitchEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_SHIELD =
            SynchedEntityData.defineId(RivalWitchEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<String> DATA_MATRIARCH_NAME =
            SynchedEntityData.defineId(RivalWitchEntity.class, EntityDataSerializers.STRING);

    private final ServerBossEvent bossEvent = new ServerBossEvent(
            Component.literal("Matriarca Rival").withStyle(ChatFormatting.DARK_PURPLE),
            BossEvent.BossBarColor.PURPLE,
            BossEvent.BossBarOverlay.NOTCHED_10
    );

    private int shieldDuration = 0;
    private int shieldCooldown = 0;

    public RivalWitchEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.xpReward = 35;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 60.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.28D)
                .add(Attributes.FOLLOW_RANGE, 32.0D)
                .add(Attributes.ATTACK_DAMAGE, 5.0D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_ARCHETYPE, ARCHETYPE_HERBOLOGIST);
        this.entityData.define(DATA_SHIELD, false);
        this.entityData.define(DATA_MATRIARCH_NAME, "");
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(2, new RangedAttackGoal(this, 1.0D, 35, 18.0F));
        this.goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 1.0D));
        this.goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 12.0F));
        this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    public int getArchetype() {
        return this.entityData.get(DATA_ARCHETYPE);
    }

    public void setArchetype(int archetype) {
        int clamped = Math.max(0, Math.min(3, archetype));
        this.entityData.set(DATA_ARCHETYPE, clamped);
        if (clamped == ARCHETYPE_MATRIARCH) {
            String name = MATRIARCH_NAMES[this.random.nextInt(MATRIARCH_NAMES.length)];
            this.entityData.set(DATA_MATRIARCH_NAME, name);
            this.setCustomName(Component.literal(name).withStyle(ChatFormatting.GOLD));
            this.bossEvent.setName(Component.literal(name).withStyle(ChatFormatting.LIGHT_PURPLE));
            this.xpReward = 140;
            if (getAttribute(Attributes.MAX_HEALTH) != null) {
                getAttribute(Attributes.MAX_HEALTH).setBaseValue(240.0D);
            }
        } else {
            double hp = switch (clamped) {
                case ARCHETYPE_ALCHEMIST -> 52.0D;
                case ARCHETYPE_NECROMANCER -> 66.0D;
                default -> 60.0D;
            };
            if (getAttribute(Attributes.MAX_HEALTH) != null) {
                getAttribute(Attributes.MAX_HEALTH).setBaseValue(hp);
            }
        }
        this.setHealth(this.getMaxHealth());
    }

    public boolean isMatriarch() {
        return getArchetype() == ARCHETYPE_MATRIARCH;
    }

    public String getMatriarchName() {
        String n = this.entityData.get(DATA_MATRIARCH_NAME);
        return n.isEmpty() ? "Matriarca del Aquelarre" : n;
    }

    public boolean isShieldActive() {
        return this.entityData.get(DATA_SHIELD);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (!level().isClientSide && level() instanceof ServerLevel serverLevel) {
            if (isMatriarch()) {
                bossEvent.setProgress(this.getHealth() / this.getMaxHealth());
            }
            if (isShieldActive()) {
                if (--shieldDuration <= 0) {
                    this.entityData.set(DATA_SHIELD, false);
                    this.shieldCooldown = 160;
                } else if (tickCount % 5 == 0) {
                    serverLevel.sendParticles(ParticleTypes.WITCH, getX(), getY() + 1.0, getZ(), 6, 0.5, 0.7, 0.5, 0.03);
                }
            } else if (shieldCooldown > 0) {
                shieldCooldown--;
            }

            if (getHealth() < getMaxHealth() * 0.4f && isMatriarch() && !isShieldActive() && shieldCooldown == 0) {
                this.entityData.set(DATA_SHIELD, true);
                this.shieldDuration = 100;
                this.heal(16.0f);
                playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.0f, 0.8f);
            }
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isShieldActive() && !source.getMsgId().contains("inquisitor")) {
            playSound(SoundEvents.SHIELD_BLOCK, 1.0f, 1.3f);
            return super.hurt(source, amount * 0.25f);
        }
        return super.hurt(source, amount);
    }

    @Override
    public void performRangedAttack(LivingEntity target, float distanceFactor) {
        int arch = getArchetype();
        if (arch == ARCHETYPE_HERBOLOGIST) {
            target.addEffect(new MobEffectInstance(ModEffects.ROOTED.get(), 70, 0));
            target.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 0));
            target.hurt(level().damageSources().indirectMagic(this, this), 4.0f);
        } else if (arch == ARCHETYPE_NECROMANCER) {
            target.addEffect(new MobEffectInstance(ModEffects.FRAILTY.get(), 140, 0));
            target.addEffect(new MobEffectInstance(MobEffects.WITHER, 80, 0));
            target.hurt(level().damageSources().indirectMagic(this, this), 5.5f);
        } else if (arch == ARCHETYPE_MATRIARCH) {
            target.addEffect(new MobEffectInstance(ModEffects.SILENCE.get(), 80, 0));
            target.hurt(level().damageSources().indirectMagic(this, this), 8.0f);
            if (level() instanceof ServerLevel sl) {
                sl.sendParticles(ParticleTypes.FLAME, target.getX(), target.getY() + 1.0, target.getZ(), 16, 0.4, 0.6, 0.4, 0.05);
            }
        } else {
            ThrownPotion potion = new ThrownPotion(level(), this);
            ItemStack stack = PotionUtils.setPotion(new ItemStack(Items.SPLASH_POTION), Potions.HARMING);
            potion.setItem(stack);
            double dx = target.getX() - getX();
            double dy = target.getEyeY() - 1.1 - potion.getY();
            double dz = target.getZ() - getZ();
            potion.shoot(dx, dy + Math.sqrt(dx * dx + dz * dz) * 0.2, dz, 0.75f, 6.0f);
            level().addFreshEntity(potion);
        }
        playSound(SoundEvents.WITCH_THROW, 1.0f, 0.8f + random.nextFloat() * 0.4f);
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource source, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(source, looting, recentlyHit);
        if (isMatriarch()) {
            this.spawnAtLocation(new ItemStack(com.brianchirinos.witcheryexpansion.item.ModItems.SILVER_WITCH_COIN.get(), 2 + random.nextInt(2)));
        } else {
            this.spawnAtLocation(new ItemStack(com.brianchirinos.witcheryexpansion.item.ModItems.LUNAR_OBOL.get(), 3 + random.nextInt(4)));
        }
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        if (isMatriarch()) {
            bossEvent.addPlayer(player);
        }
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bossEvent.removePlayer(player);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Archetype", getArchetype());
        tag.putString("MatriarchName", getMatriarchName());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Archetype")) setArchetype(tag.getInt("Archetype"));
        if (tag.contains("MatriarchName")) this.entityData.set(DATA_MATRIARCH_NAME, tag.getString("MatriarchName"));
    }
}
