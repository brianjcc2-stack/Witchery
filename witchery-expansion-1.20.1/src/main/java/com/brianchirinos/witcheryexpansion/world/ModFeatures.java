package com.brianchirinos.witcheryexpansion.world;

import com.brianchirinos.witcheryexpansion.WitcheryExpansion;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModFeatures {
    public static final DeferredRegister<Feature<?>> FEATURES =
            DeferredRegister.create(Registries.FEATURE, WitcheryExpansion.MOD_ID);

    public static final RegistryObject<Feature<NoneFeatureConfiguration>> DREAM_SHRINE =
            FEATURES.register("dream_shrine", () -> new DreamShrineFeature(NoneFeatureConfiguration.CODEC));

    public static final RegistryObject<Feature<NoneFeatureConfiguration>> LEY_SHRINE =
            FEATURES.register("ley_shrine", () -> new LeyShrineFeature(NoneFeatureConfiguration.CODEC));

    private ModFeatures() {
    }

    public static void register(IEventBus modBus) {
        FEATURES.register(modBus);
    }
}
