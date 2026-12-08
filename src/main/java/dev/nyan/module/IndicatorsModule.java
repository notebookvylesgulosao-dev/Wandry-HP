package dev.nyan.module;
import java.util.ArrayList;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

public class IndicatorsModule extends HudModule {
    public IndicatorsModule() {
        super("indicators", "Indicadores", "Indicators", 2, 10, 300);
        width = 120; height = 60;
        choice("armor", "Armadura", "Armor", 1, "Off", "On");
        choice("potions", "Poções", "Potions", 1, "Off", "On");
        choice("sprint", "Sprint", "Sprint", 1, "Off", "On");
    }
    @Override public void render(DrawContext c, MinecraftClient mc, int x, int y, boolean preview) {
        var lines = new ArrayList<String>();
        if (mc.player != null) {
            if (get("armor") == 1) {
                int lowest = 101;
                for (var s : mc.player.getArmorItems())
                    if (s.isDamageable()) lowest = Math.min(lowest, 100 * (s.getMaxDamage() - s.getDamage()) / s.getMaxDamage());
                if (lowest <= 100) lines.add("Armor " + lowest + "%");
            }
            if (get("sprint") == 1) lines.add("Sprint: " + (mc.player.isSprinting() ? "ON" : "OFF"));
            if (get("potions") == 1) for (var e : mc.player.getStatusEffects()) {
                int sec = e.getDuration() / 20;
                lines.add(e.getEffectType().value().getName().getString() + " " + (e.getAmplifier() + 1) + " "
                        + (e.isInfinite() ? "∞" : sec / 60 + ":" + String.format("%02d", sec % 60)));
            }
        }
        if (preview && lines.isEmpty()) lines.add("Sprint: OFF");
        height = Math.max(14, lines.size() * 14);
        for (int i = 0; i < lines.size(); i++) label(c, mc, lines.get(i), x, y + i * 14);
    }
}
