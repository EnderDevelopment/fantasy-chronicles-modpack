package com.enderdevelopment.eldoria;

import net.fabricmc.api.ModInitializer;

public final class EldoriaMod implements ModInitializer {
    public static final String MOD_ID = "eldoria";

    @Override
    public void onInitialize() {
        ModItems.init();
        ModCommands.init();
        ModEvents.init();
    }
}
