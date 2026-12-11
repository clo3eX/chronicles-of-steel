package com.chroniclesofsteel.config;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class ModClientConfig {
    public static final ModConfigSpec SPEC;

    private static final ModConfigSpec.BooleanValue SHOW_TOOLTIP_HINT;
    private static final ModConfigSpec.BooleanValue SHOW_TRAITS_IN_COMPACT_TOOLTIP;
    private static final ModConfigSpec.BooleanValue ENABLE_GUI_BLUR;
    private static final ModConfigSpec.BooleanValue ENABLE_RELIC_SHADER_AURA;

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();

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
