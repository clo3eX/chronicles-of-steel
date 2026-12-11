package com.chroniclesofsteel.trait;

import com.chroniclesofsteel.ChroniclesOfSteel;
import com.chroniclesofsteel.config.ModCommonConfig;
import com.chroniclesofsteel.data.ChronicleEligibility;
import com.chroniclesofsteel.data.ItemChronicleData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.HashMap;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;

public enum AwakenedTrait {
    RADIANCE_OF_THE_WARDEN(
            "radiance_of_the_warden",
            false,
            () -> Items.GOLDEN_SWORD,
            ModCommonConfig::isRadianceEnabled,
            ChronicleEligibility::isWeapon,
            ItemChronicleData::undeadKills,
            ModCommonConfig::radianceUndeadKillsThreshold
    ),
    HEART_OF_THE_DEEP(
            "heart_of_the_deep",
            false,
            () -> Items.DIAMOND_PICKAXE,
            ModCommonConfig::isHeartOfTheDeepEnabled,
            ChronicleEligibility::isMiningTool,
            ItemChronicleData::deepBlocksMined,
            ModCommonConfig::heartDeepBlocksThreshold
    ),
    BATTLE_HARDENED(
            "battle_hardened",
            false,
            () -> Items.NETHERITE_CHESTPLATE,
            ModCommonConfig::isBattleHardenedEnabled,
            ChronicleEligibility::isArmor,
            data -> Math.round(data.damageAbsorbed()),
            () -> (int) Math.ceil(ModCommonConfig.battleDamageAbsorbedThreshold())
    ),
    SLAYERS_ECHO(
            "slayers_echo",
            false,
            () -> Items.NETHER_STAR,
            ModCommonConfig::isSlayersEchoEnabled,
            ChronicleEligibility::isWeapon,
            ItemChronicleData::bossKills,
            ModCommonConfig::slayersBossKillsThreshold
    ),
    DIMENSION_WALKER(
            "dimension_walker",
            false,
            () -> Items.ENDER_EYE,
            ModCommonConfig::isDimensionWalkerEnabled,
            ChronicleEligibility::isEligible,
            AwakenedTrait::countVanillaDimensions,
            () -> 3
    ),
    BLOODLUST(
            "bloodlust",
            true,
            () -> Items.CRIMSON_FUNGUS,
            ModCommonConfig::isBloodlustEnabled,
            ChronicleEligibility::isWeapon,
            ItemChronicleData::passiveOrNeutralKills,
            ModCommonConfig::bloodlustPassiveKillsThreshold
    ),
    UNDYING_OATH(
            "undying_oath",
            true,
            () -> Items.SOUL_LANTERN,
            ModCommonConfig::isUndyingOathEnabled,
            ChronicleEligibility::isEligible,
            ItemChronicleData::ownerDeaths,
            ModCommonConfig::undyingOathOwnerDeathsThreshold
    );

    private static final String OVERWORLD_ID = "minecraft:overworld";
    private static final String NETHER_ID = "minecraft:the_nether";
    private static final String END_ID = "minecraft:the_end";
    private static final Map<ResourceLocation, AwakenedTrait> BY_ID = new HashMap<>();

    static {
        for (AwakenedTrait trait : values()) {
            BY_ID.put(trait.id, trait);
        }
    }

    private final ResourceLocation id;
    private final String path;
    private final boolean cursed;
    private final Supplier<Item> iconSupplier;
    private final BooleanSupplier enabledSupplier;
    private final Predicate<ItemStack> itemPredicate;
    private final ToIntFunction<ItemChronicleData> progressExtractor;
    private final IntSupplier targetExtractor;

    AwakenedTrait(
            String path,
            boolean cursed,
            Supplier<Item> iconSupplier,
            BooleanSupplier enabledSupplier,
            Predicate<ItemStack> itemPredicate,
            ToIntFunction<ItemChronicleData> progressExtractor,
            IntSupplier targetExtractor
    ) {
        this.id = new ResourceLocation(ChroniclesOfSteel.MOD_ID, path);
        this.path = path;
        this.cursed = cursed;
        this.iconSupplier = iconSupplier;
        this.enabledSupplier = enabledSupplier;
        this.itemPredicate = itemPredicate;
        this.progressExtractor = progressExtractor;
        this.targetExtractor = targetExtractor;
    }

    public static AwakenedTrait byId(ResourceLocation id) {
        return BY_ID.get(id);
    }

    public ResourceLocation getId() {
        return id;
    }

    public boolean isCursed() {
        return cursed;
    }

    public String getNameKey() {
        return "trait." + ChroniclesOfSteel.MOD_ID + "." + path + ".name";
    }

    public String getDescriptionKey() {
        return "trait." + ChroniclesOfSteel.MOD_ID + "." + path + ".desc";
    }

    public String getProgressKey() {
        return "trait." + ChroniclesOfSteel.MOD_ID + "." + path + ".progress";
    }

    public Item getIconItem() {
        return iconSupplier.get();
    }

    public boolean isEnabled() {
        return enabledSupplier.getAsBoolean();
    }

    public boolean isApplicableTo(ItemStack stack) {
        return itemPredicate.test(stack);
    }

    public int getCurrentProgress(ItemChronicleData data) {
        if (data == null) {
            return 0;
        }
        return Math.max(0, progressExtractor.applyAsInt(data));
    }

    public int getTargetProgress() {
        return Math.max(1, targetExtractor.getAsInt());
    }

    public float getProgressRatio(ItemChronicleData data) {
        int target = getTargetProgress();
        return Math.min(1.0f, (float) getCurrentProgress(data) / (float) target);
    }

    public boolean isConditionMet(ItemChronicleData data) {
        if (data == null) {
            return false;
        }
        if (this == BATTLE_HARDENED) {
            return data.damageAbsorbed() >= ModCommonConfig.battleDamageAbsorbedThreshold();
        }
        if (this == BLOODLUST) {
            return data.totalKills() >= ModCommonConfig.bloodlustTotalKillsThreshold()
                    && data.passiveOrNeutralKills() >= ModCommonConfig.bloodlustPassiveKillsThreshold();
        }
        return getCurrentProgress(data) >= getTargetProgress();
    }

    private static int countVanillaDimensions(ItemChronicleData data) {
        int count = 0;
        if (data.visitedDimensions().contains(OVERWORLD_ID)) {
            count++;
        }
        if (data.visitedDimensions().contains(NETHER_ID)) {
            count++;
        }
        if (data.visitedDimensions().contains(END_ID)) {
            count++;
        }
        return count;
    }
}
