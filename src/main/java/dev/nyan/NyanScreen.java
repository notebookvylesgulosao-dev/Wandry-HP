package dev.nyan;

import dev.nyan.bot.SkillTier;
import dev.nyan.module.BotSettingsModule;
import dev.nyan.module.Module;
import dev.nyan.module.Modules;
import dev.nyan.spearmace.SpearMaceBot;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.client.util.InputUtil;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.Util;
import java.util.ArrayList;
import java.util.List;

/** GUI em coordenadas lógicas de 512x252 (imagem de referência / 3). */
public class NyanScreen extends Screen {
    private static final int W = 512, H = 252, PURPLE = 0xFFA855F7, DEEP = 0xFF6D28D9, WHITE = 0xFFF1EAFE, MUTED = 0xFF9D7BD0;
    private static final String[] TABS = {"Bots", "Combat", "Visuals", "Movement", "Misc", "Profiles", "Settings"};

    private record Hit(int x, int y, int w, int h, Runnable run) {}
    private final List<Hit> hits = new ArrayList<>();
    private int tab = 1; // abre em Combat
    private int botPage; // página de configurações do CPvP Bot (aba Bots)
    private int botSel, smPage; // bot exibido na aba Bots (0 = CPvP, 1 = Spear Mace) e página do Spear Mace
    private float scale, left, top, tabY = -1, knob = -1;
    private long opened, last;
    private boolean minimized, confirmReset;
    private KeyBinding binding;
    private Module selected;

    public NyanScreen() { super(Text.literal("Nyan Client")); }

    @Override
    protected void init() {
        if (opened == 0) opened = last = Util.getMeasuringTimeMs();
    }

    private static String tr(String pt, String en) { return Config.get().english ? en : pt; }

    private static int glass(int rgb) { return (Config.get().opacity * 255 / 100) << 24 | rgb; }

    private void hit(int x, int y, int w, int h, Runnable r) { hits.add(new Hit(x, y, w, h, r)); }

    private void button(DrawContext c, String label, int x, int y, int w, int h, boolean on, int mx, int my, Runnable r) {
        boolean hover = mx >= x && mx < x + w && my >= y && my < y + h;
        Draw.box(c, x, y, w, h, 6, on ? 0xE0502090 : glass(hover ? 0x453A55 : 0x35303F), on ? PURPLE : 0x60A090C0);
        Draw.text(c, label, x + (w - textRenderer.getWidth(label)) / 2f, y + (h - 8) / 2f, 1, WHITE);
        hit(x, y, w, h, r);
    }

    @Override
    public void renderBackground(DrawContext c, int mx, int my, float delta) {
        c.fill(0, 0, width, height, 0x40100820);
    }

    @Override
    public void render(DrawContext c, int mouseX, int mouseY, float delta) {
        renderBackground(c, mouseX, mouseY, delta);
        hits.clear();
        long now = Util.getMeasuringTimeMs();
        float step = Math.min(1, (now - last) / 70f);
        last = now;
        float t = Math.min(1, (now - opened) / 180f), ease = 1 - (1 - t) * (1 - t);
        float size = new float[]{0.75f, 0.87f, 1f}[Math.floorMod(Config.get().size, 3)];
        scale = Math.min((width - 12f) / W, (height - 12f) / H) * size * (0.94f + 0.06f * ease);
        left = (width - W * scale) / 2;
        top = (height - H * scale) / 2;
        int mx = (int) ((mouseX - left) / scale), my = (int) ((mouseY - top) / scale);

        c.getMatrices().push();
        c.getMatrices().translate(left, top, 0);
        c.getMatrices().scale(scale, scale, 1);

        // moldura, logo e botões da janela
        if (minimized) Draw.box(c, 0, 0, W, 38, 14, glass(0x211D29), 0x908B5CF6);
        else Draw.box(c, 0, 0, W, H, 14, glass(0x211D29), 0x908B5CF6);
        Draw.icon(c, 11, 14, 8, 24, PURPLE);
        Draw.text(c, "Nyan", 57, 8, 1.7f, WHITE);
        Draw.text(c, "Client", 57 + textRenderer.getWidth("Nyan ") * 1.7f, 8, 1.7f, PURPLE);
        Draw.text(c, "v1.0", 57, 25, 0.9f, MUTED);
        Draw.round(c, 432, 2, 78, 24, 11, glass(0x302A3C));
        String[] win = {"—", "□", "✕"};
        Runnable[] act = {() -> minimized = !minimized,
                () -> { Config.get().size = Config.get().size == 2 ? 1 : 2; Config.save(); }, this::close};
        for (int i = 0; i < 3; i++) {
            Draw.text(c, win[i], 442 + i * 25, 9, 1.2f, PURPLE);
            hit(438 + i * 25, 2, 22, 24, act[i]);
        }
        button(c, "HUD Editor", 346, 5, 78, 19, false, mx, my, () -> client.setScreen(new HudEditorScreen(this)));
        if (!minimized) {
            sidebar(c, step);
            switch (tab) {
                case 0 -> bots(c, mx, my, step);
                case 5 -> profiles(c, mx, my);
                case 6 -> settings(c, mx, my);
                default -> modules(c, mx, my);
            }
        }
        c.getMatrices().pop();
        Modules.NOTIFICATIONS.draw(c, client);
    }

    private void sidebar(DrawContext c, float step) {
        Draw.box(c, 3, 39, 93, 211, 10, glass(0x292432), 0x40A090C0);
        float target = 45 + tab * 28;
        tabY = tabY < 0 ? target : tabY + (target - tabY) * step;
        Draw.box(c, 6, (int) tabY, 87, 28, 8, 0xD0482878, 0xC08B5CF6);
        for (int i = 0; i < TABS.length; i++) {
            int y = 45 + i * 28, index = i;
            Draw.icon(c, i, 15, y + 7, 14, i == tab ? WHITE : PURPLE);
            Draw.text(c, TABS[i], 39, y + 10, 1, i == tab ? WHITE : MUTED);
            hit(6, y, 87, 28, () -> { tab = index; binding = null; selected = null; });
        }
    }

    /** Texto que encolhe para caber em 'max' pixels lógicos (nunca passa de 'scale'). */
    private void fitText(DrawContext c, String text, float x, float y, float max, float scale, int color) {
        float w = textRenderer.getWidth(text) * scale;
        if (w > max) scale *= max / w;
        Draw.text(c, text, x, y, scale, color);
    }

    /**
     * Aba Bots: tudo do CPvP Bot num lugar só.
     *  1) cabeçalho com ativação;  2) Skill Tier HT1..HT5;  3) configurações de combate em três páginas
     *  (Tempos, Câmera/Mov., Estratégia), duas colunas por página.
     */
    private void bots(DrawContext c, int mx, int my, float step) {
        Config.Profile p = Config.get();

        // ---- 1) cabeçalho: seletor de bot + ativação do bot selecionado ----
        boolean sm = botSel == 1, on = sm ? p.smBot : p.bot;
        Draw.box(c, 103, 42, 403, 30, 9, glass(0x302B3A), 0x50A090C0);
        Draw.icon(c, 0, 111, 47, 20, PURPLE);
        button(c, "CPvP Bot", 137, 47, 80, 20, !sm, mx, my, () -> botSel = 0);
        button(c, "Spear Mace", 221, 47, 84, 20, sm, mx, my, () -> botSel = 1);
        Draw.icon(c, 7, 318, 52, 10, PURPLE);
        Draw.text(c, tr("Ativar Bot", "Enable Bot"), 334, 53, 1, WHITE);
        float target = on ? 1 : 0;
        knob = knob < 0 ? target : knob + (target - knob) * step;
        Draw.round(c, 462, 49, 32, 17, 8, on ? DEEP : 0xFF4A4555);
        Draw.round(c, 464 + (int) (knob * 15), 51, 13, 13, 6, WHITE);
        hit(310, 44, 192, 26, () -> {
            if (sm) { Modules.SM.get(0).toggle(); note("Spear Mace Bot: " + (p.smBot ? "ON" : "OFF")); }
            else { Modules.BOT.get(0).toggle(); note("CPvP Bot: " + (p.bot ? "ON" : "OFF")); }
        });
        if (sm) { spearMacePanel(c, mx, my); return; }

        // ---- 2) Skill Tier ----
        SkillTier cur = SkillTier.current();
        Draw.box(c, 103, 76, 403, 46, 9, glass(0x302B3A), 0x50A090C0);
        Draw.icon(c, 8, 111, 81, 10, PURPLE);
        Draw.text(c, "Skill Tier", 126, 82, 1, PURPLE);
        fitText(c, "HT" + cur.level + " · " + tr(cur.pt, cur.en) + " — " + tr(cur.descPt, cur.descEn), 186, 83, 312, 0.8f, MUTED);
        for (int i = 1; i <= 5; i++) {
            int tier = i;
            button(c, "HT" + i, 111 + (i - 1) * 78, 94, 74, 22, p.tier == i, mx, my, () -> p.tier = tier);
        }

        // ---- 3) configurações de combate ----
        Draw.box(c, 103, 126, 403, 115, 9, glass(0x302B3A), 0x50A090C0);
        for (int i = 0; i < Modules.BOT.size(); i++) {
            int page = i;
            var pm = Modules.BOT.get(i);
            button(c, p.english ? pm.en : pm.pt, 109 + i * 131, 130, 127, 16, botPage == i, mx, my, () -> botPage = page);
        }
        BotSettingsModule m = Modules.BOT.get(botPage);
        int k = 0;
        for (var s : m.settings) {
            int x = 109 + (k / 5) * 199, y = 149 + (k % 5) * 18;
            k++;
            int v = m.get(s);
            fitText(c, p.english ? s.en() : s.pt(), x, y + 4, 88, 0.8f, WHITE);
            button(c, "<", x + 90, y, 14, 16, false, mx, my, () -> { m.change(s, -1); note(tr("Configuração alterada", "Setting changed")); });
            String value = s.options().length > 0 ? s.options()[v] : String.valueOf(v);
            Draw.text(c, value, x + 136 - textRenderer.getWidth(value) * 0.9f / 2f, y + 4, 0.9f, MUTED);
            button(c, ">", x + 168, y, 14, 16, false, mx, my, () -> { m.change(s, 1); note(tr("Configuração alterada", "Setting changed")); });
        }
    }

    /** Aba Bots > Spear Mace: três páginas de configurações (duas colunas) e o estado atual do bot. */
    private void spearMacePanel(DrawContext c, int mx, int my) {
        Config.Profile p = Config.get();
        Draw.box(c, 103, 76, 403, 165, 9, glass(0x302B3A), 0x50A090C0);
        for (int i = 0; i < Modules.SM.size(); i++) {
            int page = i;
            var pm = Modules.SM.get(i);
            button(c, p.english ? pm.en : pm.pt, 109 + i * 99, 80, 95, 16, smPage == i, mx, my, () -> smPage = page);
        }
        var m = Modules.SM.get(smPage);
        int k = 0;
        for (var s : m.settings) {
            int x = 109 + (k / 5) * 199, y = 100 + (k % 5) * 18;
            k++;
            int v = m.get(s);
            fitText(c, p.english ? s.en() : s.pt(), x, y + 4, 88, 0.8f, WHITE);
            button(c, "<", x + 90, y, 14, 16, false, mx, my, () -> { m.change(s, -1); note(tr("Configuração alterada", "Setting changed")); });
            String value = s.options().length > 0 ? s.options()[v] : String.valueOf(v);
            Draw.text(c, value, x + 136 - textRenderer.getWidth(value) * 0.9f / 2f, y + 4, 0.9f, MUTED);
            button(c, ">", x + 168, y, 14, 16, false, mx, my, () -> { m.change(s, 1); note(tr("Configuração alterada", "Setting changed")); });
        }
        fitText(c, tr("Estado: ", "State: ") + SpearMaceBot.BRAIN.status(p.english), 109, 196, 390, 0.85f, PURPLE);
        fitText(c, tr("Hotbar: Mace, Wind Charge, Spear/Tridente, Ender Pearl. Totem na mão secundária.",
                "Hotbar: Mace, Wind Charge, Spear/Trident, Ender Pearl. Totem in offhand."), 109, 210, 390, 0.8f, MUTED);
        fitText(c, tr("Tecla N liga/desliga. Use só onde automação de combate é permitida.",
                "Key N toggles. Use only where combat automation is allowed."), 109, 223, 390, 0.8f, MUTED);
    }

    private void note(String text) { Modules.NOTIFICATIONS.push(text); }

    private void modules(DrawContext c, int mx, int my) {
        var list = Modules.ALL.stream().filter(m -> m.tab == tab).toList();
        if (selected == null || selected.tab != tab) selected = list.get(0);
        Config.Profile p = Config.get();
        Draw.box(c, 103, 42, 130, 199, 10, glass(0x2D2838), 0x50A090C0);
        Draw.box(c, 239, 42, 267, 199, 10, glass(0x2D2838), 0x50A090C0);
        int i = 0;
        for (var m : list) button(c, p.english ? m.en : m.pt, 109, 49 + i++ * 25, 118, 21, m == selected, mx, my, () -> selected = m);
        var m = selected;
        button(c, (p.english ? m.en : m.pt) + ": " + (m.enabled() ? "ON" : "OFF"), 246, 48, 253, 19, m.enabled(), mx, my,
                () -> { m.toggle(); note(m.pt + ": " + (m.enabled() ? "ON" : "OFF")); });
        int y = 70;
        for (var s : m.settings) {
            int v = m.get(s);
            Draw.text(c, p.english ? s.en() : s.pt(), 248, y + 5, 0.9f, WHITE);
            button(c, "<", 375, y, 18, 17, false, mx, my, () -> { m.change(s, -1); note(tr("Configuração alterada", "Setting changed")); });
            String value = s.options().length > 0 ? s.options()[v] : String.valueOf(v);
            Draw.text(c, value, 437 - textRenderer.getWidth(value) / 2f, y + 5, 1, MUTED);
            button(c, ">", 481, y, 18, 17, false, mx, my, () -> { m.change(s, 1); note(tr("Configuração alterada", "Setting changed")); });
            y += 18;
        }
        if (m == Modules.ZOOM) Draw.text(c, tr("4x fixo. Tecla em Settings.", "Fixed 4x. Key in Settings."), 248, 76, 0.9f, MUTED);
    }

    private void profiles(DrawContext c, int mx, int my) {
        Draw.box(c, 103, 42, 403, 199, 10, glass(0x2D2838), 0x50A090C0);
        int i = 0;
        for (String name : Config.data.profiles.keySet()) {
            button(c, name, 118, 54 + i++ * 25, 372, 21, name.equals(Config.data.active), mx, my, () -> Config.data.active = name);
        }
        button(c, tr("Novo perfil", "New profile"), 118, 212, 182, 22, false, mx, my, Config::addProfile);
        button(c, tr("Excluir atual", "Delete current"), 308, 212, 182, 22, false, mx, my, Config::removeActive);
    }

    private void settings(DrawContext c, int mx, int my) {
        Config.Profile p = Config.get();
        Draw.box(c, 103, 42, 403, 199, 10, glass(0x2D2838), 0x50A090C0);
        String[] labels = {tr("Tamanho", "Size"), tr("Opacidade", "Opacity"), tr("Sons", "Sounds"), tr("Idioma", "Language"), tr("Tecla", "Key")};
        for (int i = 0; i < 5; i++) Draw.text(c, labels[i], 118, 62 + i * 36, 1, WHITE);
        String[] sizes = {tr("Pequeno", "Small"), tr("Médio", "Medium"), tr("Grande", "Large")};
        for (int i = 0; i < 3; i++) {
            int s = i;
            button(c, sizes[i], 220 + i * 92, 54, 84, 22, p.size == i, mx, my, () -> p.size = s);
        }
        button(c, "-", 220, 90, 30, 22, false, mx, my, () -> p.opacity = Math.max(30, p.opacity - 5));
        Draw.text(c, p.opacity + "%", 305, 97, 1, WHITE);
        button(c, "+", 370, 90, 30, 22, false, mx, my, () -> p.opacity = Math.min(100, p.opacity + 5));
        button(c, p.sounds ? tr("Ligados", "On") : tr("Desligados", "Off"), 220, 126, 180, 22, p.sounds, mx, my, () -> p.sounds = !p.sounds);
        button(c, p.english ? "English" : "Português", 220, 162, 180, 22, false, mx, my, () -> p.english = !p.english);
        KeyBinding[] keys = {NyanClient.openKey, NyanClient.editorKey, NyanClient.zoomKey};
        String[] names = {"GUI", "HUD", "Zoom"};
        for (int i = 0; i < 3; i++) {
            KeyBinding k = keys[i];
            String text = binding == k ? "..." : names[i] + ": " + k.getBoundKeyLocalizedText().getString();
            button(c, text, 220 + i * 92, 198, 84, 22, binding == k, mx, my, () -> binding = k);
        }
        button(c, confirmReset ? tr("Confirmar?", "Confirm?") : tr("Restaurar", "Reset"), 412, 162, 76, 22, confirmReset, mx, my, () -> {
            if (confirmReset) {
                Config.reset();
                for (KeyBinding k : keys) bind(k, k.getDefaultKey());
            }
            confirmReset = !confirmReset;
        });
    }

    private void bind(KeyBinding k, InputUtil.Key key) {
        k.setBoundKey(key);
        KeyBinding.updateKeysByCode();
        client.options.write();
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (button != 0) return false;
        double mx = (x - left) / scale, my = (y - top) / scale;
        for (Hit h : List.copyOf(hits)) {
            if (mx >= h.x && mx < h.x + h.w && my >= h.y && my < h.y + h.h) {
                h.run.run();
                Config.save();
                if (Config.get().sounds)
                    client.getSoundManager().play(PositionedSoundInstance.master(SoundEvents.UI_BUTTON_CLICK.value(), 1.4f, 0.25f));
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean keyPressed(int code, int scan, int mods) {
        if (binding != null) {
            if (code != 256) { bind(binding, InputUtil.fromKeyCode(code, scan)); note(tr("Tecla alterada", "Key changed")); }
            binding = null;
            return true;
        }
        if (NyanClient.openKey.matchesKey(code, scan)) { close(); return true; }
        return super.keyPressed(code, scan, mods);
    }

    @Override
    public void removed() { Config.save(); }

    @Override
    public boolean shouldPause() { return false; }
}
