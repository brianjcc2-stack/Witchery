package com.brianchirinos.witcheryexpansion.config;

import net.minecraftforge.common.ForgeConfigSpec;

public final class ModConfig {
    public static final ForgeConfigSpec COMMON_SPEC;

    public static final ForgeConfigSpec.IntValue MAX_MAGIC_LEVEL;
    public static final ForgeConfigSpec.DoubleValue XP_MULTIPLIER;
    public static final ForgeConfigSpec.IntValue SKILL_POINTS_PER_LEVEL;
    public static final ForgeConfigSpec.IntValue SUPREME_MIN_LEVEL;
    public static final ForgeConfigSpec.DoubleValue MAX_ALTAR_DISCOUNT;

    public static final ForgeConfigSpec.BooleanValue ENABLE_ONLINE_UPDATER;
    public static final ForgeConfigSpec.BooleanValue AUTO_STAGE_UPDATES;
    public static final ForgeConfigSpec.IntValue UPDATE_CHECK_INTERVAL_MINUTES;
    public static final ForgeConfigSpec.ConfigValue<String> UPDATE_GITHUB_REPO;
    public static final ForgeConfigSpec.ConfigValue<String> UPDATE_GITHUB_BRANCH;
    public static final ForgeConfigSpec.ConfigValue<String> CUSTOM_UPDATE_URL;
    public static final ForgeConfigSpec.BooleanValue ENABLE_BASE_WITCHERY_AUTO_UPDATE;
    public static final ForgeConfigSpec.ConfigValue<String> BASE_WITCHERY_GITHUB_REPO;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();

        builder.push("progression");
        MAX_MAGIC_LEVEL = builder
                .comment("Maximum Witchcraft Level a player can reach.")
                .defineInRange("maxMagicLevel", 50, 10, 200);
        XP_MULTIPLIER = builder
                .comment("Global multiplier applied to all witchcraft XP gains.")
                .defineInRange("xpMultiplier", 1.0, 0.1, 10.0);
        SKILL_POINTS_PER_LEVEL = builder
                .comment("Skill points granted each time the player levels up.")
                .defineInRange("skillPointsPerLevel", 1, 1, 5);
        SUPREME_MIN_LEVEL = builder
                .comment("Minimum Witchcraft Level required to claim the title of Supreme Witch (Phase 2).")
                .defineInRange("supremeMinLevel", 35, 1, 200);
        builder.pop();

        builder.push("witchery_bonuses");
        MAX_ALTAR_DISCOUNT = builder
                .comment("Maximum Altar power cost reduction granted by branches and Supreme Witch status.")
                .defineInRange("maxAltarDiscount", 0.55, 0.1, 0.85);
        builder.pop();

        builder.push("online_updater");
        ENABLE_ONLINE_UPDATER = builder
                .comment("Enable online update checks for Witchery Expansion from GitHub Releases / Branch / Custom URL.")
                .define("enableOnlineUpdater", true);
        AUTO_STAGE_UPDATES = builder
                .comment("Automatically download and SHA-256 verify new addon releases in the background so they apply cleanly on next restart.")
                .define("autoStageUpdates", true);
        UPDATE_CHECK_INTERVAL_MINUTES = builder
                .comment("Interval in minutes for periodic background update checks on dedicated servers.")
                .defineInRange("checkIntervalMinutes", 30, 5, 1440);
        UPDATE_GITHUB_REPO = builder
                .comment("GitHub owner/repository hosting Witchery Expansion 1.20.1 releases.")
                .define("githubRepo", "brianjcc2-stack/Witchery");
        UPDATE_GITHUB_BRANCH = builder
                .comment("Fallback GitHub branch containing release-1.20.1/manifest.json.")
                .define("githubBranch", "witchery-expansion");
        CUSTOM_UPDATE_URL = builder
                .comment("Optional custom HTTP/HTTPS base URL or manifest.json URL for self-hosted online addon updates (overrides GitHub when non-empty).")
                .define("customUpdateUrl", "");
        ENABLE_BASE_WITCHERY_AUTO_UPDATE = builder
                .comment("Automatically check and stage official upstream AuramMods/Witchery releases directly from GitHub Releases (no redistribution).")
                .define("enableBaseWitcheryAutoUpdate", true);
        BASE_WITCHERY_GITHUB_REPO = builder
                .comment("GitHub owner/repository hosting official upstream base Witchery Forge 1.20.1 releases.")
                .define("baseWitcheryGithubRepo", "AuramMods/Witchery");
        builder.pop();

        COMMON_SPEC = builder.build();
    }

    private ModConfig() {
    }
}
