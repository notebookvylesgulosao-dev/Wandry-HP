package dev.nyan;

import dev.nyan.module.HudModule;
import dev.nyan.module.Modules;
import net.minecraft.client.MinecraftClient;
import dev.nyan.bot.CpvpBot;
import dev.nyan.spearmace.SpearMaceBot;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class NyanClient implements ClientModInitializer {
    public static KeyBinding openKey, editorKey, zoomKey, botKey, smBotKey;

    @Override
    public void onInitializeClient() {
        Config.load();
        openKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("Nyan Client GUI",
                InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "Nyan Client"));
        editorKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("Nyan HUD Editor", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_H, "Nyan Client"));
        zoomKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("Nyan Zoom", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_C, "Nyan Client"));
        botKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("Nyan CPvP Bot ON/OFF", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_B, "Nyan Client"));
        smBotKey = KeyBindingHelper.registerKeyBinding(new KeyBinding("Nyan Spear Mace Bot ON/OFF", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_N, "Nyan Client"));
        // câmera do Spear Mace Bot (Tracking Aim): também por frame
        WorldRenderEvents.START.register(ctx -> SpearMaceBot.CAMERA.frame(MinecraftClient.getInstance()));
        // câmera do CPvP Bot: interpolada a cada frame (decisões continuam no END_CLIENT_TICK)
        WorldRenderEvents.START.register(ctx -> CpvpBot.CAMERA.frame(MinecraftClient.getInstance()));
        HudRenderCallback.EVENT.register((c, counter) -> {
            var mc = MinecraftClient.getInstance();
            if (mc.options.hudHidden || mc.currentScreen instanceof HudEditorScreen) return;
            for (var m : Modules.ALL) if (m instanceof HudModule h && h.enabled())
                h.render(c, mc, h.x(c.getScaledWindowWidth()), h.y(c.getScaledWindowHeight()), false);
            if (mc.currentScreen == null) Modules.NOTIFICATIONS.draw(c, mc);
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            for (var m : Modules.ALL) if (m.enabled()) m.tick(mc);
            if (Config.get().bot) CpvpBot.tick(mc);   // CPvP Bot (configurações na aba Bots)
            if (Config.get().smBot) SpearMaceBot.tick(mc);   // Spear Mace Bot (configurações na aba Bots)
            while (editorKey.wasPressed()) if (mc.currentScreen == null) mc.setScreen(new HudEditorScreen(null));
            while (openKey.wasPressed()) if (mc.currentScreen == null) mc.setScreen(new NyanScreen());
            while (botKey.wasPressed()) if (mc.currentScreen == null) {
                Modules.BOT.get(0).toggle();   // liga/desliga (também é a parada de emergência)
                Modules.NOTIFICATIONS.push("CPvP Bot: " + (Config.get().bot ? "ON" : "OFF"));
            }
            while (smBotKey.wasPressed()) if (mc.currentScreen == null) {
                Modules.SM.get(0).toggle();   // liga/desliga (também é a parada de emergência)
                Modules.NOTIFICATIONS.push("Spear Mace Bot: " + (Config.get().smBot ? "ON" : "OFF"));
            }
        });
    }
}
