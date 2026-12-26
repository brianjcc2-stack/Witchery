package com.brianchirinos.witcheryexpansion.entity;

import com.brianchirinos.witcheryexpansion.WitcheryExpansion;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, WitcheryExpansion.MOD_ID);

    public static final RegistryObject<EntityType<RivalWitchEntity>> RIVAL_WITCH = ENTITIES.register("rival_witch",
            () -> EntityType.Builder.<RivalWitchEntity>of(RivalWitchEntity::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.95f)
                    .clientTrackingRange(10)
                    .build("rival_witch"));

    public static final RegistryObject<EntityType<RivalFamiliarEntity>> RIVAL_FAMILIAR = ENTITIES.register("rival_familiar",
            () -> EntityType.Builder.<RivalFamiliarEntity>of(RivalFamiliarEntity::new, MobCategory.MONSTER)
                    .sized(0.65f, 0.7f)
                    .clientTrackingRange(8)
                    .build("rival_familiar"));

    public static final RegistryObject<EntityType<OccultMerchantEntity>> OCCULT_MERCHANT = ENTITIES.register("occult_merchant",
            () -> EntityType.Builder.<OccultMerchantEntity>of(OccultMerchantEntity::new, MobCategory.CREATURE)
                    .sized(0.6f, 1.95f)
                    .clientTrackingRange(10)
                    .build("occult_merchant"));

    public static final RegistryObject<EntityType<CovenSisterEntity>> COVEN_SISTER = ENTITIES.register("coven_sister",
            () -> EntityType.Builder.<CovenSisterEntity>of(CovenSisterEntity::new, MobCategory.CREATURE)
                    .sized(0.6f, 1.95f)
                    .clientTrackingRange(10)
                    .build("coven_sister"));

    public static final RegistryObject<EntityType<WhiteAurorEntity>> WHITE_AUROR = ENTITIES.register("white_auror",
            () -> EntityType.Builder.<WhiteAurorEntity>of(WhiteAurorEntity::new, MobCategory.MONSTER)
                    .sized(0.6f, 1.95f)
                    .clientTrackingRange(10)
                    .build("white_auror"));

    public static final RegistryObject<EntityType<FlyingMortarEntity>> FLYING_MORTAR = ENTITIES.register("flying_mortar",
            () -> EntityType.Builder.<FlyingMortarEntity>of(FlyingMortarEntity::new, MobCategory.MISC)
                    .sized(1.0f, 1.1f)
                    .clientTrackingRange(10)
                    .build("flying_mortar"));

    public static final RegistryObject<EntityType<MirrorCloneEntity>> MIRROR_CLONE = ENTITIES.register("mirror_clone",
            () -> EntityType.Builder.<MirrorCloneEntity>of(MirrorCloneEntity::new, MobCategory.CREATURE)
                    .sized(0.6f, 1.8f)
                    .clientTrackingRange(8)
                    .build("mirror_clone"));

    public static final RegistryObject<EntityType<SeatEntity>> SEAT = ENTITIES.register("seat",
            () -> EntityType.Builder.<SeatEntity>of(SeatEntity::new, MobCategory.MISC)
                    .sized(0.05f, 0.05f)
                    .noSummon()
                    .clientTrackingRange(4)
                    .build("seat"));

    public static final RegistryObject<EntityType<ThrownCustomBrewEntity>> CUSTOM_BREW = ENTITIES.register("custom_brew",
            () -> EntityType.Builder.<ThrownCustomBrewEntity>of(ThrownCustomBrewEntity::new, MobCategory.MISC)
                    .sized(0.25f, 0.25f)
                    .clientTrackingRange(4)
                    .updateInterval(10)
                    .build("custom_brew"));

    private ModEntities() {
    }

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        modBus.addListener(ModEntities::onAttributes);
    }

    private static void onAttributes(EntityAttributeCreationEvent event) {
        event.put(RIVAL_WITCH.get(), RivalWitchEntity.createAttributes().build());
        event.put(RIVAL_FAMILIAR.get(), RivalFamiliarEntity.createAttributes().build());
        event.put(OCCULT_MERCHANT.get(), OccultMerchantEntity.createAttributes().build());
        event.put(COVEN_SISTER.get(), CovenSisterEntity.createAttributes().build());
        event.put(WHITE_AUROR.get(), WhiteAurorEntity.createAttributes().build());
        event.put(MIRROR_CLONE.get(), MirrorCloneEntity.createAttributes().build());
    }
}
