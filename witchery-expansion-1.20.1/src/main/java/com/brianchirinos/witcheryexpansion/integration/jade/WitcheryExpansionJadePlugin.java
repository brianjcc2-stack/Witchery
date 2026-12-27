package com.brianchirinos.witcheryexpansion.integration.jade;

import art.arcane.witchery.block.entity.AltarBlockEntity;
import com.brianchirinos.witcheryexpansion.WitcheryExpansion;
import com.brianchirinos.witcheryexpansion.block.ApothecaryBlockEntity;
import com.brianchirinos.witcheryexpansion.block.DeityStatueBlock;
import com.brianchirinos.witcheryexpansion.block.HorrocruxReliquaryBlock;
import com.brianchirinos.witcheryexpansion.devotion.Deity;
import com.brianchirinos.witcheryexpansion.devotion.DeityDevotionManager;
import com.brianchirinos.witcheryexpansion.horrocrux.HorrocruxSavedData;
import com.brianchirinos.witcheryexpansion.integration.AddonAltarPowerBridge;
import com.brianchirinos.witcheryexpansion.integration.WitcheryCompat;
import com.brianchirinos.witcheryexpansion.world.LegacyWorldSavedData;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

import java.util.List;

/**
 * Live Jade HUD inspection plugin for Witchery Expansion & unified native Witchery blocks:
 * - Native Witchery Altar: displays combined Addon Reserve Power (+capacity, +scale, +range)
 * - Native Chalice: displays consecrated Portkey destination
 * - Deity Shrine Statues: displays Pantheon Deity, player's Devotion Rank, & quick interaction hints
 * - Horrocrux Reliquary: displays anchored Soul Charges (for owner) or cursed aura warning
 * - Apothecary Jar / Potion Shelf / Herbalist Desk: displays stored magical reagent summary
 */
@WailaPlugin
public class WitcheryExpansionJadePlugin implements IWailaPlugin {
    public static final ResourceLocation UID = new ResourceLocation(WitcheryExpansion.MOD_ID, "magical_blocks");

    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerBlockDataProvider(Provider.INSTANCE, BlockEntity.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(Provider.INSTANCE, Block.class);
    }

    public enum Provider implements IBlockComponentProvider, IServerDataProvider<BlockAccessor> {
        INSTANCE;

        @Override
        public ResourceLocation getUid() {
            return UID;
        }

        @Override
        public void appendServerData(CompoundTag data, BlockAccessor accessor) {
            if (!(accessor.getLevel() instanceof ServerLevel sl)) return;
            BlockPos pos = accessor.getPosition();
            BlockState state = accessor.getBlockState();
            String dim = sl.dimension().location().toString();

            // 1. Native Witchery Altar -> Addon 12-block Reserve Power
            if (accessor.getBlockEntity() instanceof AltarBlockEntity altarBe) {
                AltarBlockEntity core = altarBe.resolveCore(sl);
                if (core != null) {
                    var bonus = AddonAltarPowerBridge.getBonusForCore(sl, core.getBlockPos());
                    if (bonus.extraCapacity() > 0) {
                        data.putFloat("WITCAddonReserve", AddonAltarPowerBridge.getReservePower(sl, core.getBlockPos()));
                        data.putInt("WITCAddonCap", bonus.extraCapacity());
                        data.putInt("WITCAddonScale", bonus.powerScaleBonus());
                        data.putInt("WITCAddonRange", bonus.rangeBonus());
                    }
                }
            }

            // 2. Native Chalice -> Portkey destination
            if (WitcheryCompat.isChaliceBlock(state)) {
                var cp = LegacyWorldSavedData.get(sl).getChalicePortkey(dim, pos);
                if (cp != null) {
                    data.putString("WITCPortkeyDim", cp.destDim());
                    data.putInt("WITCPortkeyX", (int) Math.round(cp.destX()));
                    data.putInt("WITCPortkeyY", (int) Math.round(cp.destY()));
                    data.putInt("WITCPortkeyZ", (int) Math.round(cp.destZ()));
                }
            }

            // 3. Deity Statue -> Player's live devotion rank with this deity
            if (state.getBlock() instanceof DeityStatueBlock statue && accessor.getPlayer() instanceof ServerPlayer sp) {
                Deity d = statue.getDeity();
                int rank = DeityDevotionManager.getDeityRank(sp, d);
                data.putInt("WITCDeityRank", rank);
            }
        }

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            BlockState state = accessor.getBlockState();
            CompoundTag serverData = accessor.getServerData();

            // 1. Altar Addon Reserve
            if (serverData.contains("WITCAddonCap")) {
                int res = Math.round(serverData.getFloat("WITCAddonReserve"));
                int cap = serverData.getInt("WITCAddonCap");
                int scale = serverData.getInt("WITCAddonScale");
                int range = serverData.getInt("WITCAddonRange");
                tooltip.add(Component.translatable("jade.witchery_expansion.altar_reserve", res, cap, scale, range)
                        .withStyle(ChatFormatting.LIGHT_PURPLE));
            }

            // 2. Chalice Portkey
            if (serverData.contains("WITCPortkeyDim")) {
                tooltip.add(Component.translatable("jade.witchery_expansion.chalice_portkey",
                                serverData.getInt("WITCPortkeyX"),
                                serverData.getInt("WITCPortkeyY"),
                                serverData.getInt("WITCPortkeyZ"),
                                serverData.getString("WITCPortkeyDim"))
                        .withStyle(ChatFormatting.GOLD));
            }

            // 3. Deity Shrine Statue
            if (state.getBlock() instanceof DeityStatueBlock statue) {
                Deity deity = statue.getDeity();
                tooltip.add(Component.translatable(deity.getTitleKey()).withStyle(deity.getColor()));
                if (serverData.contains("WITCDeityRank")) {
                    int rank = serverData.getInt("WITCDeityRank");
                    tooltip.add(Component.translatable("jade.witchery_expansion.deity_rank", rank)
                            .withStyle(rank >= 3 ? ChatFormatting.GOLD : ChatFormatting.GRAY));
                }
            }

            // 4. Horrocrux Reliquary
            if (state.getBlock() instanceof HorrocruxReliquaryBlock) {
                tooltip.add(Component.translatable("jade.witchery_expansion.horrocrux_aura")
                        .withStyle(ChatFormatting.DARK_PURPLE));
            }

            // 5. Apothecary Jar / Potion Shelf / Herbalist Desk quick preview
            if (accessor.getBlockEntity() instanceof ApothecaryBlockEntity jar) {
                List<ItemStack> preview = jar.getDisplayItems(3);
                if (!preview.isEmpty()) {
                    StringBuilder sb = new StringBuilder();
                    for (int i = 0; i < preview.size(); i++) {
                        if (i > 0) sb.append(", ");
                        sb.append(preview.get(i).getCount()).append("× ").append(preview.get(i).getHoverName().getString());
                    }
                    tooltip.add(Component.literal("⚗ " + sb).withStyle(ChatFormatting.AQUA));
                }
            }
        }
    }
}
