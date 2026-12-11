package com.chroniclesofsteel.config;

import net.minecraftforge.common.ForgeConfigSpec;

public final class ModCommonConfig {
    public static final ForgeConfigSpec SPEC;

    private static final ForgeConfigSpec.BooleanValue RADIANCE_ENABLED;
    private static final ForgeConfigSpec.IntValue RADIANCE_UNDEAD_KILLS_THRESHOLD;
    private static final ForgeConfigSpec.DoubleValue RADIANCE_UNDEAD_DAMAGE_BONUS;
    private static final ForgeConfigSpec.DoubleValue RADIANCE_DETECTION_RADIUS;

    private static final ForgeConfigSpec.BooleanValue HEART_ENABLED;
    private static final ForgeConfigSpec.IntValue HEART_DEEP_BLOCKS_THRESHOLD;
    private static final ForgeConfigSpec.IntValue HEART_HASTE_DURATION_TICKS;
    private static final ForgeConfigSpec.DoubleValue HEART_EXTRA_ORE_DROP_CHANCE;

    private static final ForgeConfigSpec.BooleanValue BATTLE_ENABLED;
    private static final ForgeConfigSpec.DoubleValue BATTLE_DAMAGE_ABSORBED_THRESHOLD;
    private static final ForgeConfigSpec.DoubleValue BATTLE_KNOCKBACK_RESISTANCE_BONUS;
    private static final ForgeConfigSpec.DoubleValue BATTLE_DURABILITY_SAVE_CHANCE;

    private static final ForgeConfigSpec.BooleanValue SLAYERS_ENABLED;
    private static final ForgeConfigSpec.IntValue SLAYERS_BOSS_KILLS_THRESHOLD;
    private static final ForgeConfigSpec.DoubleValue SLAYERS_XP_DROP_BONUS;

    private static final ForgeConfigSpec.BooleanValue DIMENSION_WALKER_ENABLED;
    private static final ForgeConfigSpec.DoubleValue DIMENSION_WALKER_SPEED_BONUS;

    private static final ForgeConfigSpec.IntValue SOUL_TRANSFER_XP_LEVEL_COST;

    private static final ForgeConfigSpec.BooleanValue BLOODLUST_ENABLED;
    private static final ForgeConfigSpec.IntValue BLOODLUST_TOTAL_KILLS_THRESHOLD;
    private static final ForgeConfigSpec.IntValue BLOODLUST_PASSIVE_KILLS_THRESHOLD;
    private static final ForgeConfigSpec.DoubleValue BLOODLUST_MELEE_DAMAGE_BONUS;
    private static final ForgeConfigSpec.DoubleValue BLOODLUST_EXTRA_EXHAUSTION;

    private static final ForgeConfigSpec.BooleanValue UNDYING_OATH_ENABLED;
    private static final ForgeConfigSpec.IntValue UNDYING_OATH_OWNER_DEATHS_THRESHOLD;
    private static final ForgeConfigSpec.IntValue UNDYING_OATH_LIFESPAN_TICKS;

    private static final ForgeConfigSpec.BooleanValue FORGED_UNITY_ENABLED;
    private static final ForgeConfigSpec.DoubleValue FORGED_UNITY_HEALTH_BONUS;
    private static final ForgeConfigSpec.DoubleValue FORGED_UNITY_REGEN_THRESHOLD_RATIO;
    private static final ForgeConfigSpec.IntValue FORGED_UNITY_REGEN_DURATION_TICKS;
    private static final ForgeConfigSpec.IntValue FORGED_UNITY_REGEN_COOLDOWN_TICKS;

    private static final ForgeConfigSpec.IntValue MASTER_SMITH_REQUIRED_ITEMS;
    private static final ForgeConfigSpec.DoubleValue MASTER_MARK_ANVIL_DISCOUNT;

    private static final ForgeConfigSpec.DoubleValue BOSS_FRAME_ELITE_CHANCE;
    private static final ForgeConfigSpec.DoubleValue BOSS_FRAME_OTHER_CHANCE;

    private static final ForgeConfigSpec.BooleanValue REDEMPTION_ENABLED;
    private static final ForgeConfigSpec.IntValue REDEMPTION_XP_LEVEL_COST;
    private static final ForgeConfigSpec.BooleanValue REDEMPTION_REQUIRE_ENCHANTED_APPLE;
    private static final ForgeConfigSpec.DoubleValue REDEEMED_XP_BONUS;

    private static final ForgeConfigSpec.BooleanValue BROKEN_RELIC_ENABLED;
    private static final ForgeConfigSpec.DoubleValue PEDESTAL_REPAIR_PERCENT;

    static {        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();

        builder.push("radiance_of_the_warden");
        RADIANCE_ENABLED = builder.define("enabled", true);
        RADIANCE_UNDEAD_KILLS_THRESHOLD = builder.defineInRange("undeadKillsThreshold", 100, 1, 100000);
        RADIANCE_UNDEAD_DAMAGE_BONUS = builder.defineInRange("undeadDamageBonus", 0.15, 0.0, 5.0);
        RADIANCE_DETECTION_RADIUS = builder.defineInRange("detectionRadius", 12.0, 1.0, 64.0);
        builder.pop();

        builder.push("heart_of_the_deep");
        HEART_ENABLED = builder.define("enabled", true);
        HEART_DEEP_BLOCKS_THRESHOLD = builder.defineInRange("deepBlocksThreshold", 2500, 1, 1000000);
        HEART_HASTE_DURATION_TICKS = builder.defineInRange("hasteDurationTicks", 60, 1, 1200);
        HEART_EXTRA_ORE_DROP_CHANCE = builder.defineInRange("extraOreDropChance", 0.05, 0.0, 1.0);
        builder.pop();

        builder.push("battle_hardened");
        BATTLE_ENABLED = builder.define("enabled", true);
        BATTLE_DAMAGE_ABSORBED_THRESHOLD = builder.defineInRange("damageAbsorbedThreshold", 500.0, 1.0, 1000000.0);
        BATTLE_KNOCKBACK_RESISTANCE_BONUS = builder.defineInRange("knockbackResistanceBonus", 0.05, 0.0, 1.0);
        BATTLE_DURABILITY_SAVE_CHANCE = builder.defineInRange("durabilitySaveChance", 0.10, 0.0, 1.0);
        builder.pop();

        builder.push("slayers_echo");
        SLAYERS_ENABLED = builder.define("enabled", true);
        SLAYERS_BOSS_KILLS_THRESHOLD = builder.defineInRange("bossKillsThreshold", 3, 1, 1000);
        SLAYERS_XP_DROP_BONUS = builder.defineInRange("xpDropBonus", 0.25, 0.0, 5.0);
        builder.pop();

        builder.push("dimension_walker");
        DIMENSION_WALKER_ENABLED = builder.define("enabled", true);
        DIMENSION_WALKER_SPEED_BONUS = builder.defineInRange("movementSpeedBonus", 0.05, 0.0, 2.0);
        builder.pop();

        builder.push("soul_transfer");
        SOUL_TRANSFER_XP_LEVEL_COST = builder.defineInRange("xpLevelCost", 20, 0, 100);
        builder.pop();

        builder.push("bloodlust");
        BLOODLUST_ENABLED = builder.define("enabled", true);
        BLOODLUST_TOTAL_KILLS_THRESHOLD = builder.defineInRange("totalKillsThreshold", 150, 1, 100000);
        BLOODLUST_PASSIVE_KILLS_THRESHOLD = builder.defineInRange("passiveKillsThreshold", 30, 1, 100000);
        BLOODLUST_MELEE_DAMAGE_BONUS = builder.defineInRange("meleeDamageBonus", 0.20, 0.0, 5.0);
        BLOODLUST_EXTRA_EXHAUSTION = builder.defineInRange("extraExhaustion", 0.05, 0.0, 4.0);
        builder.pop();

        builder.push("undying_oath");
        UNDYING_OATH_ENABLED = builder.define("enabled", true);
        UNDYING_OATH_OWNER_DEATHS_THRESHOLD = builder.defineInRange("ownerDeathsThreshold", 3, 1, 1000);
        UNDYING_OATH_LIFESPAN_TICKS = builder.defineInRange("lifespanTicks", 18000, 600, 1000000);
        builder.pop();

        builder.push("forged_unity");
        FORGED_UNITY_ENABLED = builder.define("enabled", true);
        FORGED_UNITY_HEALTH_BONUS = builder.defineInRange("healthBonus", 4.0, 0.0, 40.0);
        FORGED_UNITY_REGEN_THRESHOLD_RATIO = builder.defineInRange("regenThresholdRatio", 0.30, 0.05, 0.95);
        FORGED_UNITY_REGEN_DURATION_TICKS = builder.defineInRange("regenDurationTicks", 100, 20, 1200);
        FORGED_UNITY_REGEN_COOLDOWN_TICKS = builder.defineInRange("regenCooldownTicks", 600, 20, 12000);
        builder.pop();

        builder.push("masters_mark");
        MASTER_SMITH_REQUIRED_ITEMS = builder.defineInRange("masterSmithRequiredItems", 5, 1, 100);
        MASTER_MARK_ANVIL_DISCOUNT = builder.defineInRange("anvilDiscount", 0.15, 0.0, 0.75);
        builder.pop();

        builder.push("boss_trophy_frames");
        BOSS_FRAME_ELITE_CHANCE = builder.defineInRange("eliteChance", 1.0, 0.0, 1.0);
        BOSS_FRAME_OTHER_CHANCE = builder.defineInRange("otherChance", 0.35, 0.0, 1.0);
        builder.pop();

        builder.push("redemption_ritual");
        REDEMPTION_ENABLED = builder.define("enabled", true);
        REDEMPTION_XP_LEVEL_COST = builder.defineInRange("xpLevelCost", 15, 0, 100);
        REDEMPTION_REQUIRE_ENCHANTED_APPLE = builder.define("requireEnchantedApple", false);
        REDEEMED_XP_BONUS = builder.defineInRange("redeemedXpBonus", 0.05, 0.0, 1.0);
        builder.pop();

        builder.push("broken_relic");
        BROKEN_RELIC_ENABLED = builder.define("enabled", true);
        PEDESTAL_REPAIR_PERCENT = builder.defineInRange("pedestalRepairPercent", 0.35, 0.1, 1.0);
        builder.pop();

        SPEC = builder.build();
    }

    private ModCommonConfig() {
    }

    public static boolean isRadianceEnabled() {
        return !SPEC.isLoaded() || RADIANCE_ENABLED.get();
    }

    public static int radianceUndeadKillsThreshold() {
        return SPEC.isLoaded() ? RADIANCE_UNDEAD_KILLS_THRESHOLD.get() : 100;
    }

    public static double radianceUndeadDamageBonus() {
        return SPEC.isLoaded() ? RADIANCE_UNDEAD_DAMAGE_BONUS.get() : 0.15;
    }

    public static double radianceDetectionRadius() {
        return SPEC.isLoaded() ? RADIANCE_DETECTION_RADIUS.get() : 12.0;
    }

    public static boolean isHeartOfTheDeepEnabled() {
        return !SPEC.isLoaded() || HEART_ENABLED.get();
    }

    public static int heartDeepBlocksThreshold() {
        return SPEC.isLoaded() ? HEART_DEEP_BLOCKS_THRESHOLD.get() : 2500;
    }

    public static int heartHasteDurationTicks() {
        return SPEC.isLoaded() ? HEART_HASTE_DURATION_TICKS.get() : 60;
    }

    public static double heartExtraOreDropChance() {
        return SPEC.isLoaded() ? HEART_EXTRA_ORE_DROP_CHANCE.get() : 0.05;
    }

    public static boolean isBattleHardenedEnabled() {
        return !SPEC.isLoaded() || BATTLE_ENABLED.get();
    }

    public static double battleDamageAbsorbedThreshold() {
        return SPEC.isLoaded() ? BATTLE_DAMAGE_ABSORBED_THRESHOLD.get() : 500.0;
    }

    public static double battleKnockbackResistanceBonus() {
        return SPEC.isLoaded() ? BATTLE_KNOCKBACK_RESISTANCE_BONUS.get() : 0.05;
    }

    public static double battleDurabilitySaveChance() {
        return SPEC.isLoaded() ? BATTLE_DURABILITY_SAVE_CHANCE.get() : 0.10;
    }

    public static boolean isSlayersEchoEnabled() {
        return !SPEC.isLoaded() || SLAYERS_ENABLED.get();
    }

    public static int slayersBossKillsThreshold() {
        return SPEC.isLoaded() ? SLAYERS_BOSS_KILLS_THRESHOLD.get() : 3;
    }

    public static double slayersXpDropBonus() {
        return SPEC.isLoaded() ? SLAYERS_XP_DROP_BONUS.get() : 0.25;
    }

    public static boolean isDimensionWalkerEnabled() {
        return !SPEC.isLoaded() || DIMENSION_WALKER_ENABLED.get();
    }

    public static double dimensionWalkerSpeedBonus() {
        return SPEC.isLoaded() ? DIMENSION_WALKER_SPEED_BONUS.get() : 0.05;
    }

    public static int soulTransferXpLevelCost() {
        return SPEC.isLoaded() ? SOUL_TRANSFER_XP_LEVEL_COST.get() : 20;
    }

    public static boolean isBloodlustEnabled() {
        return !SPEC.isLoaded() || BLOODLUST_ENABLED.get();
    }

    public static int bloodlustTotalKillsThreshold() {
        return SPEC.isLoaded() ? BLOODLUST_TOTAL_KILLS_THRESHOLD.get() : 150;
    }

    public static int bloodlustPassiveKillsThreshold() {
        return SPEC.isLoaded() ? BLOODLUST_PASSIVE_KILLS_THRESHOLD.get() : 30;
    }

    public static double bloodlustMeleeDamageBonus() {
        return SPEC.isLoaded() ? BLOODLUST_MELEE_DAMAGE_BONUS.get() : 0.20;
    }

    public static double bloodlustExtraExhaustion() {
        return SPEC.isLoaded() ? BLOODLUST_EXTRA_EXHAUSTION.get() : 0.05;
    }

    public static boolean isUndyingOathEnabled() {
        return !SPEC.isLoaded() || UNDYING_OATH_ENABLED.get();
    }

    public static int undyingOathOwnerDeathsThreshold() {
        return SPEC.isLoaded() ? UNDYING_OATH_OWNER_DEATHS_THRESHOLD.get() : 3;
    }

    public static int undyingOathLifespanTicks() {
        return SPEC.isLoaded() ? UNDYING_OATH_LIFESPAN_TICKS.get() : 18000;
    }

    public static boolean isForgedUnityEnabled() {
        return !SPEC.isLoaded() || FORGED_UNITY_ENABLED.get();
    }

    public static double forgedUnityHealthBonus() {
        return SPEC.isLoaded() ? FORGED_UNITY_HEALTH_BONUS.get() : 4.0;
    }

    public static double forgedUnityRegenThresholdRatio() {
        return SPEC.isLoaded() ? FORGED_UNITY_REGEN_THRESHOLD_RATIO.get() : 0.30;
    }

    public static int forgedUnityRegenDurationTicks() {
        return SPEC.isLoaded() ? FORGED_UNITY_REGEN_DURATION_TICKS.get() : 100;
    }

    public static int forgedUnityRegenCooldownTicks() {
        return SPEC.isLoaded() ? FORGED_UNITY_REGEN_COOLDOWN_TICKS.get() : 600;
    }

    public static int masterSmithRequiredItems() {
        return SPEC.isLoaded() ? MASTER_SMITH_REQUIRED_ITEMS.get() : 5;
    }

    public static double masterMarkAnvilDiscount() {
        return SPEC.isLoaded() ? MASTER_MARK_ANVIL_DISCOUNT.get() : 0.15;
    }

    public static double bossFrameEliteChance() {
        return SPEC.isLoaded() ? BOSS_FRAME_ELITE_CHANCE.get() : 1.0;
    }

    public static double bossFrameOtherChance() {
        return SPEC.isLoaded() ? BOSS_FRAME_OTHER_CHANCE.get() : 0.35;
    }

    public static boolean isRedemptionEnabled() {
        return !SPEC.isLoaded() || REDEMPTION_ENABLED.get();
    }

    public static int redemptionXpLevelCost() {
        return SPEC.isLoaded() ? REDEMPTION_XP_LEVEL_COST.get() : 15;
    }

    public static boolean redemptionRequireEnchantedApple() {
        return SPEC.isLoaded() && REDEMPTION_REQUIRE_ENCHANTED_APPLE.get();
    }

    public static double redeemedXpBonus() {
        return SPEC.isLoaded() ? REDEEMED_XP_BONUS.get() : 0.05;
    }

    public static boolean isBrokenRelicEnabled() {
        return !SPEC.isLoaded() || BROKEN_RELIC_ENABLED.get();
    }

    public static double pedestalRepairPercent() {
        return SPEC.isLoaded() ? PEDESTAL_REPAIR_PERCENT.get() : 0.35;
    }
}