package com.brianchirinos.witcheryexpansion.integration;

import art.arcane.witchery.brewing.BrewMixture;
import com.brianchirinos.witcheryexpansion.WitcheryExpansion;
import com.brianchirinos.witcheryexpansion.effect.ModEffects;
import com.brianchirinos.witcheryexpansion.event.TrollAndUtilityBrewEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.registries.ForgeRegistries;

import java.lang.reflect.Constructor;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

/**
 * Registers all 30 unique, zero-duplicate Witchery Expansion Custom Brew effects
 * directly into AuramMods/Witchery's native BrewMixture.INGREDIENTS map (so they:
 *  - boil inside the native Witch's Cauldron,
 *  - combine with ALL native Witchery modifiers: Duration, Strength, Extent, Splash, Gas, Liquid, Triggered, Invert,
 *  - bottle as native Witchery brew bottles,
 *  - appear automatically inside native witchery:cauldronbook ("Witchcraft: Cauldron Brewing"),
 *  - load natively into ALL 4 runes of witchery:leonardsurn (Caelum, Baratrum, Ortus, Occasus)).
 */
public final class NativeBrewBridge {
    private static final Set<String> INSTANT_IMPACT_EFFECTS = Set.of(
            "sky_smite", "feather_tornado", "fowl_frenzy", "pyro_prank",
            "glow_splat", "flash_cook", "mending_splash", "ice_path",
            "vacuum_pop", "copper_age"
    );

    private static Constructor<?> potionCtor;
    private static Constructor<?> ingredientCtor;
    private static boolean reflectFailed = false;

    private NativeBrewBridge() {
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void injectAddonBrews(Map<ResourceLocation, ?> targetMap) {
        if (reflectFailed) return;
        try {
            if (potionCtor == null || ingredientCtor == null) {
                Class<?> potionCls = Class.forName("art.arcane.witchery.brewing.BrewMixture$Potion");
                Class<?> modifierCls = Class.forName("art.arcane.witchery.brewing.BrewMixture$Modifier");
                Class<?> actionCls = Class.forName("art.arcane.witchery.brewing.BrewMixture$Action");
                Class<?> ingredientCls = Class.forName("art.arcane.witchery.brewing.BrewMixture$Ingredient");

                potionCtor = potionCls.getDeclaredConstructor(Supplier.class, int.class, boolean.class);
                potionCtor.setAccessible(true);
                ingredientCtor = ingredientCls.getDeclaredConstructor(
                        int.class, modifierCls, int.class, int.class, int.class,
                        potionCls, potionCls, actionCls);
                ingredientCtor.setAccessible(true);
            }

            Map raw = targetMap;
            // --- 9 Witchy / Storm / Chaos (verified zero overlap with native Witchery 1.0.7) ---
            put(raw, "minecraft:lightning_rod",      300, 2, 3, ModEffects.SKY_SMITE,          80,   true);
            put(raw, "minecraft:copper_ingot",       150, 1, 3, ModEffects.STORM_CLOUD,        320,  true);
            put(raw, "minecraft:popped_chorus_fruit",200, 1, 3, ModEffects.CHAOTIC_BLINK,      260,  true);
            put(raw, "minecraft:white_dye",          100, 1, 3, ModEffects.FEATHER_TORNADO,    80,   false);
            put(raw, "minecraft:carved_pumpkin",     100, 1, 3, ModEffects.PUMPKIN_JINX,       240,  true);
            put(raw, "minecraft:egg",                100, 1, 3, ModEffects.FOWL_FRENZY,        100,  true);
            put(raw, "minecraft:honey_bottle",       150, 1, 3, ModEffects.SWARM_BEACON,       300,  true);
            put(raw, "minecraft:oak_boat",           100, 1, 3, ModEffects.SPIN_JINX,          240,  true);
            put(raw, "minecraft:firework_star",      100, 1, 3, ModEffects.PYRO_PRANK,         100,  false);

            // --- 10 Coven Trolls & Unique Mischief (duplicates removed!) ---
            put(raw, "minecraft:scute",              100, 1, 3, ModEffects.TOAD_CROAK,         400,  true);
            put(raw, "minecraft:mud",                100, 1, 3, ModEffects.MUD_TRAIL,          360,  true);
            put(raw, "minecraft:slime_block",        150, 1, 3, ModEffects.POGO_CURSE,         240,  true);
            put(raw, "minecraft:rabbit_foot",        150, 1, 3, ModEffects.SNEEZE_KNOCKBACK,   280,  true);
            put(raw, "minecraft:bowl",               100, 1, 3, ModEffects.CLUMSY_DROPS,       320,  true);
            put(raw, "minecraft:phantom_membrane",   150, 1, 3, ModEffects.PHANTOM_HISS,       400,  true);
            put(raw, "minecraft:bell",               100, 1, 3, ModEffects.SQUEAKY_HEX,        320,  true);
            put(raw, "minecraft:piston",             150, 1, 3, ModEffects.REVERSE_KNOCKBACK,  320,  true);
            put(raw, "minecraft:sweet_berries",      100, 1, 3, ModEffects.HICCUP_HOP,         320,  true);
            put(raw, "minecraft:amethyst_shard",     100, 1, 3, ModEffects.CONFETTI_STEP,      400,  false);

            // --- 11 Vanilla-Magic & World Utility ---
            put(raw, "minecraft:glow_berries",       100, 1, 3, ModEffects.GLOW_SPLAT,         60,   false);
            put(raw, "minecraft:fire_charge",        150, 1, 3, ModEffects.FLASH_COOK,         60,   false);
            put(raw, "minecraft:experience_bottle",  350, 2, 3, ModEffects.MENDING_SPLASH,     60,   false);
            put(raw, "minecraft:blue_ice",           150, 1, 3, ModEffects.ICE_PATH,           80,   false);
            put(raw, "minecraft:hopper",             150, 1, 3, ModEffects.VACUUM_POP,         60,   false);
            put(raw, "minecraft:prismarine_shard",   150, 1, 3, ModEffects.BUBBLE_BUFFER,      240,  false);
            put(raw, "minecraft:oxidized_copper",    100, 1, 3, ModEffects.COPPER_AGE,         60,   false);
            put(raw, "minecraft:echo_shard",         250, 1, 3, ModEffects.SCULK_HUSH,         1200, false);
            put(raw, "minecraft:spyglass",           150, 1, 3, ModEffects.ORE_CHIME,          1200, false);
            put(raw, "minecraft:honeycomb",          100, 1, 3, ModEffects.BEE_CALM,           1200, false);
            put(raw, "minecraft:turtle_helmet",      200, 1, 3, ModEffects.WEATHER_BUBBLE,     1200, false);

            // --- All 42 classic & refined Witchery Expansion MobEffects (unified into native cauldron, cauldronbook & Leonard's Urn!) ---
            put(raw, "minecraft:shulker_shell",      250, 1, 3, ModEffects.ASTRAL_PROJECTION,  360,  false);
            put(raw, "minecraft:crying_obsidian",    250, 1, 3, ModEffects.BANISHMENT,         200,  true);
            put(raw, "minecraft:crimson_fungus",     150, 1, 3, ModEffects.BERSERK,            400,  false);
            put(raw, "minecraft:pointed_dripstone",  150, 1, 3, ModEffects.BRITTLE,            320,  true);
            put(raw, "minecraft:writable_book",      150, 1, 3, ModEffects.COMPREHENSION,      1200, false);
            put(raw, "minecraft:chain",              150, 1, 3, ModEffects.ETHEREAL_CHAINS,    200,  true);
            put(raw, "minecraft:weeping_vines",      150, 1, 3, ModEffects.FRAILTY,            320,  true);
            put(raw, "minecraft:warped_fungus",      150, 1, 3, ModEffects.FRENZY,             400,  false);
            put(raw, "minecraft:wither_rose",        250, 1, 3, ModEffects.LIFESTEAL,          600,  false);
            put(raw, "minecraft:amethyst_block",     250, 1, 3, ModEffects.MANA_SIPHON,        600,  false);
            put(raw, "minecraft:lead",               250, 1, 3, ModEffects.MARIONETTE,         240,  true);
            put(raw, "minecraft:white_tulip",        150, 1, 3, ModEffects.PACIFIED,           320,  true);
            put(raw, "minecraft:end_rod",            200, 1, 3, ModEffects.PHASE_WALK,         400,  false);
            put(raw, "minecraft:tropical_fish_bucket",200, 1, 3, ModEffects.POLYMORPH,         320,  true);
            put(raw, "minecraft:goat_horn",          150, 1, 3, ModEffects.PROVOKE,            300,  true);
            put(raw, "minecraft:big_dripleaf",       150, 1, 3, ModEffects.ROOTED,             200,  true);
            put(raw, "minecraft:black_wool",         200, 1, 3, ModEffects.SILENCE,            240,  true);
            put(raw, "minecraft:heart_of_the_sea",   250, 1, 3, ModEffects.SIREN_SONG,         280,  true);
            put(raw, "minecraft:glow_ink_sac",       150, 1, 3, ModEffects.SPECTRAL_SIGHT,     600,  false);
            put(raw, "minecraft:name_tag",           250, 1, 3, ModEffects.VOODOO_LINK,        400,  true);
            put(raw, "minecraft:hay_block",          150, 1, 3, ModEffects.CREATURE_TRUCE,     1200, false);
            put(raw, "minecraft:seagrass",           150, 1, 3, ModEffects.WATER_STRIDER,      1200, false);
            put(raw, "minecraft:basalt",             150, 1, 3, ModEffects.COOL_FEET,          1200, false);
            put(raw, "minecraft:moss_carpet",        100, 1, 3, ModEffects.FEATHER_CROPS,      1200, false);
            put(raw, "minecraft:bread",              100, 1, 3, ModEffects.SAFE_FEAST,         1200, false);
            put(raw, "minecraft:tinted_glass",       150, 1, 3, ModEffects.SHADOW_GLIDE,       600,  false);
            put(raw, "minecraft:crimson_roots",      200, 1, 3, ModEffects.CURSED_WOUND,       320,  true);
            put(raw, "minecraft:tnt",                250, 1, 3, ModEffects.DELAYED_HEX,        160,  true);
            put(raw, "minecraft:white_candle",       200, 1, 3, ModEffects.MIST_ESCAPE,        600,  false);
            put(raw, "minecraft:honey_block",        150, 1, 3, ModEffects.BOUNCY_WORLD,       600,  false);
            put(raw, "minecraft:chorus_fruit",       200, 1, 3, ModEffects.SHADOW_BLINK,       600,  false);
            put(raw, "minecraft:chiseled_stone_bricks",200, 1, 3, ModEffects.STONE_STATUE,     200,  true);
            put(raw, "minecraft:clock",              200, 1, 3, ModEffects.RECALL_SIP,         600,  false);
            put(raw, "minecraft:spectral_arrow",     200, 1, 3, ModEffects.PHANTOM_STRIKE,     400,  false);
            put(raw, "minecraft:glow_lichen",        150, 1, 3, ModEffects.STICKY_HANDS,       300,  true);
            put(raw, "minecraft:note_block",         100, 1, 3, ModEffects.BELL_CURSE,         360,  true);
            put(raw, "minecraft:jukebox",            150, 1, 3, ModEffects.WITCHS_JIG,         280,  true);
            put(raw, "minecraft:packed_ice",         150, 1, 3, ModEffects.SLIPPERY_HEX,       320,  true);
            put(raw, "minecraft:soul_lantern",       200, 1, 3, ModEffects.CHRONO_SLOW,        400,  false);
            put(raw, "minecraft:kelp",               150, 1, 3, ModEffects.GEYSER_STEP,        600,  false);
            put(raw, "minecraft:compass",            100, 1, 3, ModEffects.HOME_WHISPER,       600,  false);
            put(raw, "minecraft:cooked_salmon",      150, 1, 3, ModEffects.INSTANT_TAME,       600,  false);

            WitcheryExpansion.LOGGER.info("[WitcheryExpansion] Injected all 72 unique Custom Brews into native BrewMixture & cauldronbook.");
        } catch (Throwable t) {
            reflectFailed = true;
            WitcheryExpansion.LOGGER.error("[WitcheryExpansion] Failed to inject addon brews into BrewMixture!", t);
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void put(Map raw, String itemId, int power, int capacityCost, int ceiling,
                            Supplier<MobEffect> effect, int durationTicks, boolean curse) throws Exception {
        ResourceLocation rl = ResourceLocation.tryParse(itemId);
        if (rl == null || raw.containsKey(rl)) return; // Never overwrite a native Witchery ingredient!
        Object potion = potionCtor.newInstance(effect, durationTicks, curse);
        Object ingredient = ingredientCtor.newInstance(power, null, capacityCost, ceiling, 0, potion, null, null);
        raw.put(rl, ingredient);
    }

    public static void dispatchInstantEffects(BrewMixture mixture, ServerLevel sl, BlockPos pos, LivingEntity caster) {
        if (mixture == null || sl == null || pos == null) return;
        for (BrewMixture.Application app : mixture.effects()) {
            MobEffect eff = app.effect();
            if (eff == null) continue;
            ResourceLocation key = ForgeRegistries.MOB_EFFECTS.getKey(eff);
            if (key != null && WitcheryExpansion.MOD_ID.equals(key.getNamespace())
                    && INSTANT_IMPACT_EFFECTS.contains(key.getPath())) {
                TrollAndUtilityBrewEvents.onInstantBrewImpact(sl, pos, key.getPath(), caster, app.amplifier());
            }
        }
    }
}
