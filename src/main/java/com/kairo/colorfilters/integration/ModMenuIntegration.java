package com.kairo.colorfilters.integration;

import com.kairo.colorfilters.gui.ColorFiltersScreen;
import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

public final class ModMenuIntegration implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return ColorFiltersScreen::new;
    }
}
