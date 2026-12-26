package com.brianchirinos.witcheryexpansion;

import com.brianchirinos.witcheryexpansion.block.ModBlocks;
import com.brianchirinos.witcheryexpansion.config.ModConfig;
import com.brianchirinos.witcheryexpansion.effect.ModEffects;
import com.brianchirinos.witcheryexpansion.entity.ModEntities;
import com.brianchirinos.witcheryexpansion.integration.WitcheryCompat;
import com.brianchirinos.witcheryexpansion.item.ModItems;
import com.brianchirinos.witcheryexpansion.network.ModNetwork;
import com.brianchirinos.witcheryexpansion.ritual.RiteRegistry;
import com.brianchirinos.witcheryexpansion.updater.AddonUpdateManager;
import com.mojang.logging.LogUtils;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig.Type;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(WitcheryExpansion.MOD_ID)
public class WitcheryExpansion {
    public static final String MOD_ID = "witchery_expansion";
    public static final Logger LOGGER = LogUtils.getLogger();

    public WitcheryExpansion() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();

        ModEffects.register(modBus);
        ModBlocks.register(modBus);
        ModItems.register(modBus);
        ModEntities.register(modBus);

        ModLoadingContext.get().registerConfig(Type.COMMON, ModConfig.COMMON_SPEC);
        modBus.addListener(this::commonSetup);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            ModNetwork.register();
            RiteRegistry.ensureInitialized();
        });
        if (WitcheryCompat.isWitcheryLoaded()) {
            LOGGER.info("Witchery Unofficial Fork detected! Integration hooks enabled.");
        } else {
            LOGGER.warn("Witchery Unofficial Fork not found. Running Witchery Expansion in standalone mode.");
        }
        AddonUpdateManager.initializeOnStartup();
    }
}
