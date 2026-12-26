package com.brianchirinos.witcheryexpansion.effect;

import com.brianchirinos.witcheryexpansion.WitcheryExpansion;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/**
 * All 20 custom Witchery Expansion potion effects ported from 1.7.10.
 */
public final class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, WitcheryExpansion.MOD_ID);

    public static final RegistryObject<MobEffect> ASTRAL_PROJECTION = EFFECTS.register("astral_projection",
            () -> new CustomMobEffect(MobEffectCategory.BENEFICIAL, 0x88E5FF));

    public static final RegistryObject<MobEffect> BANISHMENT = EFFECTS.register("banishment",
            () -> new CustomMobEffect(MobEffectCategory.HARMFUL, 0x5B2C6F));

    public static final RegistryObject<MobEffect> BERSERK = EFFECTS.register("berserk",
            () -> new CustomMobEffect(MobEffectCategory.BENEFICIAL, 0xD92027)
                    .addAttributeModifier(Attributes.ATTACK_DAMAGE, "7107DE5E-7CE8-4030-940E-514C1F160890",
                            0.35D, AttributeModifier.Operation.MULTIPLY_TOTAL));

    public static final RegistryObject<MobEffect> BRITTLE = EFFECTS.register("brittle",
            () -> new CustomMobEffect(MobEffectCategory.HARMFUL, 0xA9CCE3)
                    .addAttributeModifier(Attributes.ARMOR, "7107DE5E-7CE8-4030-940E-514C1F160891",
                            -0.40D, AttributeModifier.Operation.MULTIPLY_TOTAL));

    public static final RegistryObject<MobEffect> COMPREHENSION = EFFECTS.register("comprehension",
            () -> new CustomMobEffect(MobEffectCategory.BENEFICIAL, 0xF4D03F));

    public static final RegistryObject<MobEffect> ETHEREAL_CHAINS = EFFECTS.register("ethereal_chains",
            () -> new CustomMobEffect(MobEffectCategory.HARMFUL, 0x5DADE2)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED, "7107DE5E-7CE8-4030-940E-514C1F160892",
                            -0.85D, AttributeModifier.Operation.MULTIPLY_TOTAL));

    public static final RegistryObject<MobEffect> FRAILTY = EFFECTS.register("frailty",
            () -> new CustomMobEffect(MobEffectCategory.HARMFUL, 0x7F8C8D));

    public static final RegistryObject<MobEffect> FRENZY = EFFECTS.register("frenzy",
            () -> new CustomMobEffect(MobEffectCategory.BENEFICIAL, 0xFF5733)
                    .addAttributeModifier(Attributes.ATTACK_SPEED, "7107DE5E-7CE8-4030-940E-514C1F160893",
                            0.30D, AttributeModifier.Operation.MULTIPLY_TOTAL)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED, "7107DE5E-7CE8-4030-940E-514C1F160894",
                            0.20D, AttributeModifier.Operation.MULTIPLY_TOTAL));

    public static final RegistryObject<MobEffect> LIFESTEAL = EFFECTS.register("lifesteal",
            () -> new CustomMobEffect(MobEffectCategory.BENEFICIAL, 0x922B21));

    public static final RegistryObject<MobEffect> MANA_SIPHON = EFFECTS.register("mana_siphon",
            () -> new CustomMobEffect(MobEffectCategory.BENEFICIAL, 0x8E44AD));

    public static final RegistryObject<MobEffect> MARIONETTE = EFFECTS.register("marionette",
            () -> new CustomMobEffect(MobEffectCategory.HARMFUL, 0x6C3483));

    public static final RegistryObject<MobEffect> PACIFIED = EFFECTS.register("pacified",
            () -> new CustomMobEffect(MobEffectCategory.HARMFUL, 0xF8C471));

    public static final RegistryObject<MobEffect> PHASE_WALK = EFFECTS.register("phase_walk",
            () -> new CustomMobEffect(MobEffectCategory.BENEFICIAL, 0xAED6F1)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED, "7107DE5E-7CE8-4030-940E-514C1F160895",
                            0.25D, AttributeModifier.Operation.MULTIPLY_TOTAL));

    public static final RegistryObject<MobEffect> POLYMORPH = EFFECTS.register("polymorph",
            () -> new CustomMobEffect(MobEffectCategory.NEUTRAL, 0x52BE80)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED, "7107DE5E-7CE8-4030-940E-514C1F160896",
                            0.30D, AttributeModifier.Operation.MULTIPLY_TOTAL));

    public static final RegistryObject<MobEffect> PROVOKE = EFFECTS.register("provoke",
            () -> new CustomMobEffect(MobEffectCategory.HARMFUL, 0xCB4335));

    public static final RegistryObject<MobEffect> ROOTED = EFFECTS.register("rooted",
            () -> new CustomMobEffect(MobEffectCategory.HARMFUL, 0x1E8449)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED, "7107DE5E-7CE8-4030-940E-514C1F160897",
                            -1.0D, AttributeModifier.Operation.MULTIPLY_TOTAL));

    public static final RegistryObject<MobEffect> SILENCE = EFFECTS.register("silence",
            () -> new CustomMobEffect(MobEffectCategory.HARMFUL, 0x4A235A));

    public static final RegistryObject<MobEffect> SIREN_SONG = EFFECTS.register("siren_song",
            () -> new CustomMobEffect(MobEffectCategory.HARMFUL, 0xFF85C0));

    public static final RegistryObject<MobEffect> SPECTRAL_SIGHT = EFFECTS.register("spectral_sight",
            () -> new CustomMobEffect(MobEffectCategory.BENEFICIAL, 0x76D7C4));

    public static final RegistryObject<MobEffect> VOODOO_LINK = EFFECTS.register("voodoo_link",
            () -> new CustomMobEffect(MobEffectCategory.HARMFUL, 0x641E16));

    // --- Tandas 1-3 Consolidated (30 distinct, non-overlapping Brew Effects) ---
    public static final RegistryObject<MobEffect> CREATURE_TRUCE = EFFECTS.register("creature_truce",
            () -> new CustomMobEffect(MobEffectCategory.BENEFICIAL, 0xFFE082));

    public static final RegistryObject<MobEffect> WATER_STRIDER = EFFECTS.register("water_strider",
            () -> new CustomMobEffect(MobEffectCategory.BENEFICIAL, 0x4FC3F7));

    public static final RegistryObject<MobEffect> COOL_FEET = EFFECTS.register("cool_feet",
            () -> new CustomMobEffect(MobEffectCategory.BENEFICIAL, 0xFF7043));

    public static final RegistryObject<MobEffect> AUTO_PICKUP = EFFECTS.register("auto_pickup",
            () -> new CustomMobEffect(MobEffectCategory.BENEFICIAL, 0xFFD54F));

    public static final RegistryObject<MobEffect> STEP_UP = EFFECTS.register("step_up",
            () -> new CustomMobEffect(MobEffectCategory.BENEFICIAL, 0x81C784)
                    .addAttributeModifier(net.minecraftforge.common.ForgeMod.STEP_HEIGHT_ADDITION.get(),
                            "7107DE5E-7CE8-4030-940E-514C1F160902", 0.5D, AttributeModifier.Operation.ADDITION));

    public static final RegistryObject<MobEffect> EASY_GLIDE = EFFECTS.register("easy_glide",
            () -> new CustomMobEffect(MobEffectCategory.BENEFICIAL, 0xE0F7FA));

    public static final RegistryObject<MobEffect> FEATHER_CROPS = EFFECTS.register("feather_crops",
            () -> new CustomMobEffect(MobEffectCategory.BENEFICIAL, 0xAED581));

    public static final RegistryObject<MobEffect> SAFE_FEAST = EFFECTS.register("safe_feast",
            () -> new CustomMobEffect(MobEffectCategory.BENEFICIAL, 0xA1887F));

    public static final RegistryObject<MobEffect> INSIGHT_SIP = EFFECTS.register("insight_sip",
            () -> new CustomMobEffect(MobEffectCategory.BENEFICIAL, 0xBA68C8));

    public static final RegistryObject<MobEffect> POCKET_MEND = EFFECTS.register("pocket_mend",
            () -> new CustomMobEffect(MobEffectCategory.BENEFICIAL, 0x64FFDA));

    public static final RegistryObject<MobEffect> DAMAGE_ECHO = EFFECTS.register("damage_echo",
            () -> new CustomMobEffect(MobEffectCategory.BENEFICIAL, 0xCE93D8));

    public static final RegistryObject<MobEffect> SHADOW_GLIDE = EFFECTS.register("shadow_glide",
            () -> new CustomMobEffect(MobEffectCategory.BENEFICIAL, 0x546E7A)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED, "7107DE5E-7CE8-4030-940E-514C1F160901",
                            0.35D, AttributeModifier.Operation.MULTIPLY_TOTAL));

    public static final RegistryObject<MobEffect> FAST_SWIM = EFFECTS.register("fast_swim",
            () -> new CustomMobEffect(MobEffectCategory.BENEFICIAL, 0x26C6DA)
                    .addAttributeModifier(net.minecraftforge.common.ForgeMod.SWIM_SPEED.get(),
                            "7107DE5E-7CE8-4030-940E-514C1F160903", 0.8D, AttributeModifier.Operation.MULTIPLY_TOTAL));

    public static final RegistryObject<MobEffect> BUILDER_REACH = EFFECTS.register("builder_reach",
            () -> new CustomMobEffect(MobEffectCategory.BENEFICIAL, 0x4DB6AC)
                    .addAttributeModifier(net.minecraftforge.common.ForgeMod.BLOCK_REACH.get(),
                            "7107DE5E-7CE8-4030-940E-514C1F160904", 2.0D, AttributeModifier.Operation.ADDITION));

    public static final RegistryObject<MobEffect> CURSED_WOUND = EFFECTS.register("cursed_wound",
            () -> new CustomMobEffect(MobEffectCategory.HARMFUL, 0xB71C1C));

    public static final RegistryObject<MobEffect> DELAYED_HEX = EFFECTS.register("delayed_hex",
            () -> new CustomMobEffect(MobEffectCategory.HARMFUL, 0xF50057));

    public static final RegistryObject<MobEffect> MIST_ESCAPE = EFFECTS.register("mist_escape",
            () -> new CustomMobEffect(MobEffectCategory.BENEFICIAL, 0xCFD8DC));

    public static final RegistryObject<MobEffect> BOUNCY_WORLD = EFFECTS.register("bouncy_world",
            () -> new CustomMobEffect(MobEffectCategory.BENEFICIAL, 0x76FF03));

    public static final RegistryObject<MobEffect> LEAD_WEIGHT = EFFECTS.register("lead_weight",
            () -> new CustomMobEffect(MobEffectCategory.HARMFUL, 0x455A64));

    public static final RegistryObject<MobEffect> SHADOW_BLINK = EFFECTS.register("shadow_blink",
            () -> new CustomMobEffect(MobEffectCategory.BENEFICIAL, 0x37474F));

    public static final RegistryObject<MobEffect> GLOW_AURA = EFFECTS.register("glow_aura",
            () -> new CustomMobEffect(MobEffectCategory.BENEFICIAL, 0xFFF59D));

    public static final RegistryObject<MobEffect> DOUBLE_JUMP = EFFECTS.register("double_jump",
            () -> new CustomMobEffect(MobEffectCategory.BENEFICIAL, 0xB3E5FC));

    public static final RegistryObject<MobEffect> STONE_STATUE = EFFECTS.register("stone_statue",
            () -> new CustomMobEffect(MobEffectCategory.HARMFUL, 0x90A4AE)
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED, "7107DE5E-7CE8-4030-940E-514C1F160905",
                            -1.0D, AttributeModifier.Operation.MULTIPLY_TOTAL));

    public static final RegistryObject<MobEffect> RECALL_SIP = EFFECTS.register("recall_sip",
            () -> new CustomMobEffect(MobEffectCategory.BENEFICIAL, 0x4DD0E1));

    public static final RegistryObject<MobEffect> INK_SPLASH = EFFECTS.register("ink_splash",
            () -> new CustomMobEffect(MobEffectCategory.HARMFUL, 0x263238));

    public static final RegistryObject<MobEffect> PHANTOM_STRIKE = EFFECTS.register("phantom_strike",
            () -> new CustomMobEffect(MobEffectCategory.BENEFICIAL, 0x9575CD));

    public static final RegistryObject<MobEffect> STICKY_HANDS = EFFECTS.register("sticky_hands",
            () -> new CustomMobEffect(MobEffectCategory.HARMFUL, 0x8D6E63));

    public static final RegistryObject<MobEffect> HEAT_VISION = EFFECTS.register("heat_vision",
            () -> new CustomMobEffect(MobEffectCategory.BENEFICIAL, 0xEF5350));

    public static final RegistryObject<MobEffect> BELL_CURSE = EFFECTS.register("bell_curse",
            () -> new CustomMobEffect(MobEffectCategory.HARMFUL, 0xFF7043));

    public static final RegistryObject<MobEffect> SOFT_DIG = EFFECTS.register("soft_dig",
            () -> new CustomMobEffect(MobEffectCategory.BENEFICIAL, 0xD7CCC8));

    // --- Tanda 4: Distinct Signature Effects (PvP, Chaos, World Control, Utility) ---
    public static final RegistryObject<MobEffect> MAGNETIC_ARROWS = EFFECTS.register("magnetic_arrows",
            () -> new CustomMobEffect(MobEffectCategory.BENEFICIAL, 0x80DEEA));

    public static final RegistryObject<MobEffect> WITCHS_JIG = EFFECTS.register("witchs_jig",
            () -> new CustomMobEffect(MobEffectCategory.HARMFUL, 0xF48FB1));

    public static final RegistryObject<MobEffect> ZERO_GRAVITY = EFFECTS.register("zero_gravity",
            () -> new CustomMobEffect(MobEffectCategory.NEUTRAL, 0xB39DDB));

    public static final RegistryObject<MobEffect> SLIPPERY_HEX = EFFECTS.register("slippery_hex",
            () -> new CustomMobEffect(MobEffectCategory.HARMFUL, 0xFFE082));

    public static final RegistryObject<MobEffect> CHRONO_SLOW = EFFECTS.register("chrono_slow",
            () -> new CustomMobEffect(MobEffectCategory.BENEFICIAL, 0x9FA8DA));

    public static final RegistryObject<MobEffect> GEYSER_STEP = EFFECTS.register("geyser_step",
            () -> new CustomMobEffect(MobEffectCategory.BENEFICIAL, 0x4FC3F7));

    public static final RegistryObject<MobEffect> HOME_WHISPER = EFFECTS.register("home_whisper",
            () -> new CustomMobEffect(MobEffectCategory.BENEFICIAL, 0xFFAB91));

    public static final RegistryObject<MobEffect> INSTANT_TAME = EFFECTS.register("instant_tame",
            () -> new CustomMobEffect(MobEffectCategory.BENEFICIAL, 0xF06292));

    private ModEffects() {
    }

    public static void register(IEventBus modBus) {
        EFFECTS.register(modBus);
    }
}
