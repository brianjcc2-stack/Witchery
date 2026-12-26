package com.brianchirinos.witcheryexpansion.item;

import com.brianchirinos.witcheryexpansion.WitcheryExpansion;
import com.brianchirinos.witcheryexpansion.brewing.BrewDispersalType;
import com.brianchirinos.witcheryexpansion.capability.MagicDataProvider;
import com.brianchirinos.witcheryexpansion.entity.ThrownCustomBrewEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Custom Cauldron Brew Flask supporting DispersalChain, DispersalMantle, and DispersalSpirit
 * combined with any of the 20 custom Witchery Expansion potion effects!
 * - Shift + Right-click: cycles unlocked Dispersal modes (Chain -> Mantle -> Spirit)
 * - Right-click: hurls the brew flask
 */
public class CustomBrewFlaskItem extends Item {
    private static final String[] BREW_EFFECT_CYCLE = {
            WitcheryExpansion.MOD_ID + ":frailty",
            WitcheryExpansion.MOD_ID + ":rooted",
            WitcheryExpansion.MOD_ID + ":silence",
            WitcheryExpansion.MOD_ID + ":ethereal_chains",
            WitcheryExpansion.MOD_ID + ":brittle",
            WitcheryExpansion.MOD_ID + ":voodoo_link",
            WitcheryExpansion.MOD_ID + ":polymorph",
            WitcheryExpansion.MOD_ID + ":lifesteal",
            WitcheryExpansion.MOD_ID + ":creature_truce",
            WitcheryExpansion.MOD_ID + ":water_strider",
            WitcheryExpansion.MOD_ID + ":cool_feet",
            WitcheryExpansion.MOD_ID + ":auto_pickup",
            WitcheryExpansion.MOD_ID + ":step_up",
            WitcheryExpansion.MOD_ID + ":easy_glide",
            WitcheryExpansion.MOD_ID + ":feather_crops",
            WitcheryExpansion.MOD_ID + ":safe_feast",
            WitcheryExpansion.MOD_ID + ":insight_sip",
            WitcheryExpansion.MOD_ID + ":pocket_mend",
            WitcheryExpansion.MOD_ID + ":damage_echo",
            WitcheryExpansion.MOD_ID + ":shadow_glide",
            WitcheryExpansion.MOD_ID + ":fast_swim",
            WitcheryExpansion.MOD_ID + ":builder_reach",
            WitcheryExpansion.MOD_ID + ":cursed_wound",
            WitcheryExpansion.MOD_ID + ":delayed_hex",
            WitcheryExpansion.MOD_ID + ":mist_escape",
            WitcheryExpansion.MOD_ID + ":bouncy_world",
            WitcheryExpansion.MOD_ID + ":lead_weight",
            WitcheryExpansion.MOD_ID + ":shadow_blink",
            WitcheryExpansion.MOD_ID + ":glow_aura",
            WitcheryExpansion.MOD_ID + ":double_jump",
            WitcheryExpansion.MOD_ID + ":stone_statue",
            WitcheryExpansion.MOD_ID + ":recall_sip",
            WitcheryExpansion.MOD_ID + ":ink_splash",
            WitcheryExpansion.MOD_ID + ":phantom_strike",
            WitcheryExpansion.MOD_ID + ":sticky_hands",
            WitcheryExpansion.MOD_ID + ":heat_vision",
            WitcheryExpansion.MOD_ID + ":bell_curse",
            WitcheryExpansion.MOD_ID + ":soft_dig",
            WitcheryExpansion.MOD_ID + ":magnetic_arrows",
            WitcheryExpansion.MOD_ID + ":witchs_jig",
            WitcheryExpansion.MOD_ID + ":zero_gravity",
            WitcheryExpansion.MOD_ID + ":slippery_hex",
            WitcheryExpansion.MOD_ID + ":chrono_slow",
            WitcheryExpansion.MOD_ID + ":geyser_step",
            WitcheryExpansion.MOD_ID + ":home_whisper",
            WitcheryExpansion.MOD_ID + ":instant_tame",
            // 14 Witchery Expansion 1.7.10 BrewAction effects
            "action:amnesia",
            "action:blood_boil",
            "action:corrosion",
            "action:coven_call",
            "action:dimensional_lock",
            "action:doppelganger",
            "action:life_drain",
            "action:regrowth",
            "action:shadow_fade",
            "action:soul_link",
            "action:soul_stun",
            "action:soul_swap",
            "action:spectral_thief",
            "action:spirit_flame"
    };

    public CustomBrewFlaskItem(Properties properties) {
        super(properties);
    }

    public static BrewDispersalType getDispersal(ItemStack stack) {
        if (stack.hasTag() && stack.getTag().contains("Dispersal")) {
            return BrewDispersalType.byId(stack.getTag().getString("Dispersal"));
        }
        return BrewDispersalType.CHAIN;
    }

    public static String getEffectId(ItemStack stack) {
        if (stack.hasTag() && stack.getTag().contains("BrewEffect")) {
            return stack.getTag().getString("BrewEffect");
        }
        return BREW_EFFECT_CYCLE[0];
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayer sp) {
            if (sp.isShiftKeyDown()) {
                // Cycle dispersal & effect
                BrewDispersalType[] types = BrewDispersalType.values();
                BrewDispersalType nextDisp = types[(getDispersal(stack).ordinal() + 1) % types.length];
                int effIdx = 0;
                String curEff = getEffectId(stack);
                for (int i = 0; i < BREW_EFFECT_CYCLE.length; i++) {
                    if (BREW_EFFECT_CYCLE[i].equals(curEff)) {
                        effIdx = (i + 1) % BREW_EFFECT_CYCLE.length;
                        break;
                    }
                }
                stack.getOrCreateTag().putString("Dispersal", nextDisp.getId());
                stack.getOrCreateTag().putString("BrewEffect", BREW_EFFECT_CYCLE[effIdx]);
                sp.displayClientMessage(Component.literal("⚗ Brebaje: Dispersal=" + nextDisp.getId().toUpperCase()
                                + " | Efecto=" + BREW_EFFECT_CYCLE[effIdx].split(":")[1])
                        .withStyle(ChatFormatting.LIGHT_PURPLE), true);
                return InteractionResultHolder.success(stack);
            }

            BrewDispersalType disp = getDispersal(stack);
            boolean unlocked = MagicDataProvider.get(sp).map(d -> d.hasCodexEntry(disp.getCodexId())).orElse(false);
            if (!unlocked && !sp.isCreative()) {
                sp.displayClientMessage(Component.literal("Desbloquea " + disp.getCodexId()
                                + " en la rama de Alquimia para lanzar este Dispersal.")
                        .withStyle(ChatFormatting.RED), true);
                return InteractionResultHolder.fail(stack);
            }

            ThrownCustomBrewEntity proj = new ThrownCustomBrewEntity(level, sp);
            proj.setItem(stack.copyWithCount(1));
            proj.shootFromRotation(sp, sp.getXRot(), sp.getYRot(), -20.0F, 0.65F, 1.0F);
            level.addFreshEntity(proj);
            level.playSound(null, sp.blockPosition(), SoundEvents.SPLASH_POTION_THROW, SoundSource.PLAYERS, 0.7f, 0.9f);
            MagicDataProvider.get(sp).ifPresent(d -> {
                d.addXp(9f, com.brianchirinos.witcheryexpansion.progression.MagicBranch.ALCHEMY);
                com.brianchirinos.witcheryexpansion.network.ModNetwork.syncToClient(sp);
            });
            if (!sp.getAbilities().instabuild) {
                float saveChance = com.brianchirinos.witcheryexpansion.tailoring.GarmentStitchHelper.hasEquippedStitch(
                        sp, com.brianchirinos.witcheryexpansion.tailoring.GarmentStitchHelper.STITCH_APOTHECARY_POCKET) ? 0.15f : 0f;
                saveChance += MagicDataProvider.get(sp).map(d ->
                        d.getPrimarySpecialty() == com.brianchirinos.witcheryexpansion.progression.MagicBranch.ALCHEMY
                                ? d.getBranchRank(com.brianchirinos.witcheryexpansion.progression.MagicBranch.ALCHEMY) * 0.025f
                                : 0f).orElse(0f);
                if (sp.getRandom().nextFloat() >= saveChance) {
                    stack.shrink(1);
                }
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.literal("Dispersal: " + getDispersal(stack).getId().toUpperCase())
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.literal("Efecto: " + getEffectId(stack))
                .withStyle(ChatFormatting.LIGHT_PURPLE));
        tooltip.add(Component.translatable("item.witchery_expansion.custom_brew_flask.desc")
                .withStyle(ChatFormatting.GRAY));
    }
}
