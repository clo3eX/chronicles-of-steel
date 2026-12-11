package com.chroniclesofsteel.client;

import com.chroniclesofsteel.ChroniclesOfSteel;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.common.util.Lazy;
import org.lwjgl.glfw.GLFW;

public final class ModKeyMappings {
    public static final String CATEGORY_KEY = "key.categories." + ChroniclesOfSteel.MOD_ID;

    public static final Lazy<KeyMapping> OPEN_CHRONICLE = Lazy.of(() -> new KeyMapping(
            "key." + ChroniclesOfSteel.MOD_ID + ".open_chronicle",
            KeyConflictContext.UNIVERSAL,
            InputConstants.Type.KEYSYM,
            GLFW.GLFW_KEY_H,
            CATEGORY_KEY
    ));

    private ModKeyMappings() {
    }
}
