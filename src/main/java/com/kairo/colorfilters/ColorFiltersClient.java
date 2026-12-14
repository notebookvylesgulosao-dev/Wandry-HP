package com.kairo.colorfilters;

import com.kairo.colorfilters.config.FilterConfig;
import com.kairo.colorfilters.gui.ColorFiltersScreen;
import com.kairo.colorfilters.render.FilterShaderManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.resource.ResourceManagerHelper;
import net.fabricmc.fabric.api.resource.SimpleSynchronousResourceReloadListener;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.resource.ResourceManager;
import net.minecraft.resource.ResourceType;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public final class ColorFiltersClient implements ClientModInitializer {
    public static final String MOD_ID = "colorfilters";

    private static KeyBinding toggleFiltersKey;
    private static KeyBinding openSettingsKey;

    @Override
    public void onInitializeClient() {
        FilterConfig.getInstance();

        toggleFiltersKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.colorfilters.toggle",
            InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_F8,
            "key.categories.colorfilters"
        ));

        openSettingsKey = KeyBindingHelper.registerKeyBinding(new KeyBinding(
            "key.colorfilters.open_settings",
            InputUtil.Type.KEYSYM,
            GLFW.GLFW_KEY_F9,
            "key.categories.colorfilters"
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggleFiltersKey.wasPressed()) {
                FilterConfig config = FilterConfig.getInstance();
                config.modEnabled = !config.modEnabled;
                config.save();

                if (config.toggleMessages && client.player != null) {
                    Text statusText = config.modEnabled
                        ? Text.translatable("message.colorfilters.enabled").formatted(Formatting.GREEN)
                        : Text.translatable("message.colorfilters.disabled").formatted(Formatting.RED);
                    client.player.sendMessage(statusText, true);
                }
            }

            while (openSettingsKey.wasPressed()) {
                if (client.currentScreen == null) {
                    client.setScreen(new ColorFiltersScreen(null));
                }
            }
        });

        ResourceManagerHelper.get(ResourceType.CLIENT_RESOURCES).registerReloadListener(
            new SimpleSynchronousResourceReloadListener() {
                @Override
                public Identifier getFabricId() {
                    return Identifier.of(MOD_ID, "shader_reload");
                }

                @Override
                public void reload(ResourceManager manager) {
                    FilterShaderManager.onResourceReload();
                }
            }
        );
    }
}
