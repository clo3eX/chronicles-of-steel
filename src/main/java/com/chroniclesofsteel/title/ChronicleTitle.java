package com.chroniclesofsteel.title;

import com.chroniclesofsteel.ChroniclesOfSteel;
import com.chroniclesofsteel.data.ItemChronicleData;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;

public enum ChronicleTitle {
    ABYSS_BANE("abyss_bane", data -> false),
    DEEP_DEVOURER("deep_devourer", data -> data.deepBlocksMined() >= 5000),
    UNDYING_RELIC("undying_relic", data -> data.repairCount() >= 10),
    WORLD_STRIDER("world_strider", data -> data.visitedDimensions().contains("minecraft:overworld")
            && data.visitedDimensions().contains("minecraft:the_nether")
            && data.visitedDimensions().contains("minecraft:the_end")),
    BLOOD_REAPER("blood_reaper", data -> data.totalKills() >= 500);

    private static final Map<ResourceLocation, ChronicleTitle> BY_ID = new HashMap<>();

    static {
        for (ChronicleTitle title : values()) {
            BY_ID.put(title.getId(), title);
        }
    }

    private final ResourceLocation id;
    private final String path;
    private final Predicate<ItemChronicleData> condition;

    ChronicleTitle(String path, Predicate<ItemChronicleData> condition) {
        this.id = ResourceLocation.fromNamespaceAndPath(ChroniclesOfSteel.MOD_ID, path);
        this.path = path;
        this.condition = condition;
    }

    public ResourceLocation getId() {
        return id;
    }

    public String getPath() {
        return path;
    }

    public String getNameKey() {
        return "title." + ChroniclesOfSteel.MOD_ID + "." + path + ".name";
    }

    public String getDescriptionKey() {
        return "title." + ChroniclesOfSteel.MOD_ID + "." + path + ".desc";
    }

    public boolean isConditionMet(ItemChronicleData data) {
        return data != null && condition.test(data);
    }

    public boolean isTrackableProgress() {
        return this != ABYSS_BANE;
    }

    public int getCurrentProgress(ItemChronicleData data) {
        if (data == null) {
            return 0;
        }
        return switch (this) {
            case ABYSS_BANE -> data.bossKills();
            case DEEP_DEVOURER -> data.deepBlocksMined();
            case UNDYING_RELIC -> data.repairCount();
            case WORLD_STRIDER -> {
                int count = 0;
                if (data.visitedDimensions().contains("minecraft:overworld")) count++;
                if (data.visitedDimensions().contains("minecraft:the_nether")) count++;
                if (data.visitedDimensions().contains("minecraft:the_end")) count++;
                yield count;
            }
            case BLOOD_REAPER -> data.totalKills();
        };
    }

    public int getTargetProgress() {
        return switch (this) {
            case ABYSS_BANE -> 1;
            case DEEP_DEVOURER -> 5000;
            case UNDYING_RELIC -> 10;
            case WORLD_STRIDER -> 3;
            case BLOOD_REAPER -> 500;
        };
    }

    public float getProgressRatio(ItemChronicleData data) {
        int target = Math.max(1, getTargetProgress());
        return Math.min(1.0f, (float) getCurrentProgress(data) / (float) target);
    }

    public static ChronicleTitle byId(ResourceLocation id) {
        return BY_ID.get(id);
    }
}
