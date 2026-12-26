package com.brianchirinos.witcheryexpansion.entity;

import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.coven.WitchAdvisor;
import com.brianchirinos.witcheryexpansion.effect.ModEffects;
import com.brianchirinos.witcheryexpansion.item.ModItems;
import com.brianchirinos.witcheryexpansion.network.ModNetwork;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

import java.util.Optional;
import java.util.UUID;

/**
 * Physical Resident Coven Sister (Las 6 Hermanas del Aquelarre):
 * Lives in your sanctuary or accompanies you, performing passive sanctuary duties according to her archetype:
 * 0 - Herbolaria (fertilizes nearby crops/gardens)
 * 1 - Alquimista (brews gift flasks for the coven leader)
 * 2 - Tejedora (gifts Arcane Thread & mends garments)
 * 3 - Oráculo (channels WitchAdvisor prophecies & Spectral Sight)
 * 4 - Guardiana (defends the sanctuary against Monsters & Rival Coven Raids!)
 * 5 - Nigromante (recharges Infusion Energy & wards off phantoms)
 */
public class CovenSisterEntity extends PathfinderMob implements RangedAttackMob {
    private static final String[] SISTER_TITLES = {
            "Hermana Herbolaria", "Hermana Alquimista", "Hermana Tejedora",
            "Hermana Oráculo", "Hermana Guardiana", "Hermana Nigromante"
    };

    private static final EntityDataAccessor<Integer> DATA_ROLE =
            SynchedEntityData.defineId(CovenSisterEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_STAYING =
            SynchedEntityData.defineId(CovenSisterEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Optional<UUID>> DATA_OWNER =
            SynchedEntityData.defineId(CovenSisterEntity.class, EntityDataSerializers.OPTIONAL_UUID);

    private long lastGiftDay = -1L;

    public CovenSisterEntity(EntityType<? extends CovenSisterEntity> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 44.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.28D)
                .add(Attributes.FOLLOW_RANGE, 24.0D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(DATA_ROLE, 0);
        this.entityData.define(DATA_STAYING, true);
        this.entityData.define(DATA_OWNER, Optional.empty());
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(1, new FloatGoal(this));
        this.goalSelector.addGoal(2, new RangedAttackGoal(this, 1.0D, 35, 16.0F));
        this.goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 0.7D));
        this.goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(5, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Monster.class, true));
    }

    public int getSisterArchetype() {
        return this.entityData.get(DATA_ROLE);
    }

    public void setSisterArchetype(int role) {
        int r = Math.floorMod(role, SISTER_TITLES.length);
        this.entityData.set(DATA_ROLE, r);
        this.setCustomName(Component.literal(SISTER_TITLES[r]).withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    public void bindToWitch(Player player) {
        this.entityData.set(DATA_OWNER, Optional.of(player.getUUID()));
    }

    @Nullable
    public UUID getOwnerUUID() {
        return this.entityData.get(DATA_OWNER).orElse(null);
    }

    public boolean isStayingInSanctuary() {
        return this.entityData.get(DATA_STAYING);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide || !(level() instanceof ServerLevel sl)) return;

        // Follow owner when not assigned to stay in sanctuary
        UUID ownerId = getOwnerUUID();
        if (!isStayingInSanctuary() && ownerId != null && tickCount % 20 == 0) {
            Player owner = sl.getPlayerByUUID(ownerId);
            if (owner != null && this.distanceTo(owner) > 5.0f && this.distanceTo(owner) < 28.0f) {
                this.getNavigation().moveTo(owner, 1.05D);
            }
        }

        // Passive Sanctuary Craft Duties every 10 seconds!
        if (tickCount % 200 == 0) {
            int role = getSisterArchetype();
            if (role == 0) {
                // Herbologist tends nearby crops
                BlockPos c = this.blockPosition();
                for (int i = 0; i < 4; i++) {
                    BlockPos targetPos = c.offset(random.nextInt(9) - 4, random.nextInt(3) - 1, random.nextInt(9) - 4);
                    if (BoneMealItem.applyBonemeal(new ItemStack(Items.BONE_MEAL), sl, targetPos, null)) {
                        sl.levelEvent(1505, targetPos, 0);
                        break;
                    }
                }
            } else if (role == 5 && ownerId != null) {
                // Necromancer gently restores owner's Infusion energy nearby
                Player owner = sl.getPlayerByUUID(ownerId);
                if (owner instanceof ServerPlayer sp && sp.distanceTo(this) <= 18.0f) {
                    MagicDataProvider.get(sp).ifPresent(d -> {
                        d.addInfusionEnergy(12f);
                        ModNetwork.syncToClient(sp);
                    });
                }
            }
        }
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!level().isClientSide && player instanceof ServerPlayer sp) {
            if (getOwnerUUID() == null) {
                bindToWitch(sp);
                MagicDataProvider.get(sp).ifPresent(d -> {
                    d.setRecruitedCovenCount(d.getRecruitedCovenCount() + 1);
                    ModNetwork.syncToClient(sp);
                });
                sp.sendSystemMessage(Component.literal("✦ " + getName().getString() + " ha jurado lealtad a tu Aquelarre.")
                        .withStyle(ChatFormatting.LIGHT_PURPLE));
                return InteractionResult.CONSUME;
            }

            if (sp.isShiftKeyDown()) {
                boolean next = !isStayingInSanctuary();
                this.entityData.set(DATA_STAYING, next);
                sp.displayClientMessage(Component.literal(next
                                ? "🏡 " + getName().getString() + " custodiará y trabajará en este Santuario."
                                : "👣 " + getName().getString() + " marchará a tu lado.")
                        .withStyle(ChatFormatting.AQUA), true);
                return InteractionResult.CONSUME;
            }

            // Daily Sisterhood Tribute / Service
            long today = level().getDayTime() / 24000L;
            int role = getSisterArchetype();
            if (role == 3) {
                WitchAdvisor.whisperProgression(sp);
                sp.addEffect(new MobEffectInstance(ModEffects.SPECTRAL_SIGHT.get(), 3600, 0));
                return InteractionResult.CONSUME;
            }

            if (lastGiftDay != today) {
                lastGiftDay = today;
                switch (role) {
                    case 0 -> sp.addItem(com.brianchirinos.witcheryexpansion.integration.WitcheryCompat.createResolvedStack(2, net.minecraft.world.item.Items.VINE, "witchery:spanish_moss"));
                    case 1 -> sp.addItem(new ItemStack(ModItems.CUSTOM_BREW_FLASK.get(), 2));
                    case 2 -> sp.addItem(new ItemStack(ModItems.ARCANE_THREAD.get(), 2));
                    case 4 -> sp.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 6000, 1));
                    case 5 -> MagicDataProvider.get(sp).ifPresent(d -> {
                        d.setInfusionEnergy(d.getMaxInfusionEnergy());
                        ModNetwork.syncToClient(sp);
                    });
                }
                playSound(SoundEvents.WITCH_CELEBRATE, 0.8f, 1.2f);
                sp.displayClientMessage(Component.literal("✦ " + getName().getString() + " te entrega su tributo diario del Aquelarre.")
                        .withStyle(ChatFormatting.GREEN), true);
            } else {
                sp.displayClientMessage(Component.literal("«Que la luna guíe tus pasos, hermana. Volveré a tener tributos al próximo alba.»")
                        .withStyle(ChatFormatting.LIGHT_PURPLE), true);
            }
            return InteractionResult.CONSUME;
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public void performRangedAttack(LivingEntity target, float distanceFactor) {
        if (level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.WITCH, getX(), getY() + 1.4, getZ(), 10, 0.2, 0.2, 0.2, 0.05);
            target.hurt(sl.damageSources().indirectMagic(this, this), getSisterArchetype() == 4 ? 7.0f : 4.5f);
            target.addEffect(new MobEffectInstance(ModEffects.ROOTED.get(), 40, 0));
            playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.9f, 1.2f);
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("SisterRole", getSisterArchetype());
        tag.putBoolean("Staying", isStayingInSanctuary());
        tag.putLong("LastGiftDay", lastGiftDay);
        if (getOwnerUUID() != null) tag.putUUID("Owner", getOwnerUUID());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setSisterArchetype(tag.getInt("SisterRole"));
        this.entityData.set(DATA_STAYING, tag.getBoolean("Staying"));
        this.lastGiftDay = tag.getLong("LastGiftDay");
        if (tag.hasUUID("Owner")) this.entityData.set(DATA_OWNER, Optional.of(tag.getUUID("Owner")));
    }
}
