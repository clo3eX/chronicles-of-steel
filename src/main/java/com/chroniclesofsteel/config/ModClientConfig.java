package com.chroniclesofsteel.config;

import net.minecraftforge.common.ForgeConfigSpec;

public final class ModClientConfig {
    public static final ForgeConfigSpec SPEC;

    private static final ForgeConfigSpec.BooleanValue SHOW_TOOLTIP_HINT;
    private static final ForgeConfigSpec.BooleanValue SHOW_TRAITS_IN_COMPACT_TOOLTIP;
    private static final ForgeConfigSpec.BooleanValue ENABLE_GUI_BLUR;
    private static final ForgeConfigSpec.BooleanValue ENABLE_RELIC_SHADER_AURA;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();

        builder.push("tooltip");
        SHOW_TOOLTIP_HINT = builder.define("showTooltipHint", true);
        SHOW_TRAITS_IN_COMPACT_TOOLTIP = builder.define("showTraitsInCompactTooltip", true);
        builder.pop();

        builder.push("visuals");
        ENABLE_GUI_BLUR = builder.define("enableGuiBlur", true);
        ENABLE_RELIC_SHADER_AURA = builder.define("enableRelicShaderAura", true);
        builder.pop();

        SPEC = builder.build();
    }

    private ModClientConfig() {
    }

    public static boolean showTooltipHint() {
        return !SPEC.isLoaded() || SHOW_TOOLTIP_HINT.get();
    }

    public static boolean showTraitsInCompactTooltip() {
        return !SPEC.isLoaded() || SHOW_TRAITS_IN_COMPACT_TOOLTIP.get();
    }

    public static boolean enableGuiBlur() {
        return !SPEC.isLoaded() || ENABLE_GUI_BLUR.get();
    }

    public static boolean enableRelicShaderAura() {
        return !SPEC.isLoaded() || ENABLE_RELIC_SHADER_AURA.get();
    }
}
