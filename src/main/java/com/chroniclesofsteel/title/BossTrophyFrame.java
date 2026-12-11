package com.chroniclesofsteel.title;

import com.chroniclesofsteel.ChroniclesOfSteel;
import net.minecraft.resources.ResourceLocation;

import java.util.HashMap;
import java.util.Map;

public enum BossTrophyFrame {
    ENDER_DRAGON("ender_dragon", 0xFF9B4DFF, 0xFF3E1B5E, 0xFFE3B84F),
    WITHER("wither", 0xFF9E2A2B, 0xFF2B181A, 0xFFD96B43),
    WARDEN("warden", 0xFF28B5B5, 0xFF0E2930, 0xFF5CF2E8),
    ABYSSAL_SOVEREIGN("abyssal_sovereign", 0xFFD4385C, 0xFF36121C, 0xFFFFB74D);

    private static final Map<ResourceLocation, BossTrophyFrame> BY_ID = new HashMap<>();

    static {
        for (BossTrophyFrame frame : values()) {
            BY_ID.put(frame.getId(), frame);
        }
    }

    private final ResourceLocation id;
    private final String path;
    private final int outerColor;
    private final int innerColor;
    private final int accentColor;

    BossTrophyFrame(String path, int outerColor, int innerColor, int accentColor) {
        this.id = ResourceLocation.fromNamespaceAndPath(ChroniclesOfSteel.MOD_ID, path);
        this.path = path;
        this.outerColor = outerColor;
        this.innerColor = innerColor;
        this.accentColor = accentColor;
    }

    public ResourceLocation getId() {
        return id;
    }

    public String getPath() {
        return path;
    }

    public String getNameKey() {
        return "frame." + ChroniclesOfSteel.MOD_ID + "." + path + ".name";
    }

    public int getOuterColor() {
        return outerColor;
    }

    public int getInnerColor() {
        return innerColor;
    }

    public int getAccentColor() {
        return accentColor;
    }

    public static BossTrophyFrame byId(ResourceLocation id) {
        return BY_ID.get(id);
    }
}
