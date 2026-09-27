package com.example.customenchants.client.keybind;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;

public final class ModKeyBindings {

    public static final String CATEGORY = "key.categories.nexus_enchanting";

    public static final KeyMapping SHADOW_STEP = new KeyMapping(
            "key.nexus_enchanting.shadow_step",
            InputConstants.Type.KEYSYM,
            InputConstants.KEY_V,
            CATEGORY
    );

    private ModKeyBindings() {}
}
