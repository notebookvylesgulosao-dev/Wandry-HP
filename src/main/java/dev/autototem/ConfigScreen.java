package dev.autototem;
import net.minecraft.client.gui.DrawContext; import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.*; import net.minecraft.text.Text; import net.minecraft.util.Util;
import java.nio.file.Files;
public class ConfigScreen extends Screen {
  final Screen parent; final Config c = AutoTotemClient.CFG; String status = "";
  public ConfigScreen(Screen p) { super(Text.literal("AUTO TOTEM")); parent = p; }
  interface Get { double g(); } interface Set { void s(double v); } interface Lbl { String l(); }
  SliderWidget slider(int y, double v, Set s, Lbl l) {
    return new SliderWidget(width / 2 - 100, y, 200, 20, Text.literal(l.l()), v) {
      { updateMessage(); }
      @Override protected void updateMessage() { setMessage(Text.literal(l.l())); }
      @Override protected void applyValue() { s.s(value); }
    };
  }
  ButtonWidget toggle(int y, String n, boolean[] ref, Runnable r) {
    return ButtonWidget.builder(Text.literal(n + ": " + (ref[0] ? "ON" : "OFF")), b -> { ref[0] = !ref[0]; r.run(); b.setMessage(Text.literal(n + ": " + (ref[0] ? "ON" : "OFF"))); })
      .dimensions(width / 2 - 100, y, 200, 20).build();
  }
  @Override protected void init() {
    int y = 40;
    boolean[] en = {c.enabled}, an = {c.animation};
    addDrawableChild(toggle(y, "Ativado", en, () -> c.enabled = en[0])); y += 24;
    addDrawableChild(slider(y, c.delayMin / 1000.0, v -> c.delayMin = (int) (v * 1000), () -> "Delay mínimo: " + c.delayMin + " ms")); y += 24;
    addDrawableChild(slider(y, c.delayMax / 1000.0, v -> c.delayMax = (int) (v * 1000), () -> "Delay máximo: " + c.delayMax + " ms")); y += 24;
    addDrawableChild(slider(y, (c.speed - 100) / 2900.0, v -> c.speed = (float) (100 + v * 2900), () -> "Velocidade: " + (int) c.speed + " px/s")); y += 24;
    addDrawableChild(toggle(y, "Animação", an, () -> c.animation = an[0])); y += 24;
    addDrawableChild(slider(y, (c.cursorSize - 8) / 56.0, v -> c.cursorSize = (int) (8 + v * 56), () -> "Tamanho do cursor: " + c.cursorSize)); y += 24;
    addDrawableChild(ButtonWidget.builder(Text.literal("Importar PNG"), b -> {
      if (Files.exists(Config.CURSOR)) { c.customCursor = true; status = CursorTexture.reload(c) ? "Cursor carregado!" : "PNG inválido"; }
      else status = "Coloque cursor.png na pasta";
    }).dimensions(width / 2 - 100, y, 98, 20).build());
    addDrawableChild(ButtonWidget.builder(Text.literal("Abrir pasta"), b -> {
      try { Files.createDirectories(Config.CURSOR.getParent()); } catch (Exception ignored) {}
      Util.getOperatingSystem().open(Config.CURSOR.getParent().toFile());
    }).dimensions(width / 2 + 2, y, 98, 20).build()); y += 24;
    addDrawableChild(ButtonWidget.builder(Text.literal("Restaurar cursor padrão"), b -> { c.customCursor = false; c.cursorSize = 16; CursorTexture.reload(c); clearAndInit(); status = "Padrão restaurado"; })
      .dimensions(width / 2 - 100, y, 200, 20).build()); y += 28;
    addDrawableChild(ButtonWidget.builder(Text.literal("Concluído"), b -> close()).dimensions(width / 2 - 100, y, 200, 20).build());
  }
  @Override public void render(DrawContext ctx, int mx, int my, float d) {
    super.render(ctx, mx, my, d);
    ctx.drawCenteredTextWithShadow(textRenderer, title, width / 2, 15, 0xFFFFFF);
    ctx.drawCenteredTextWithShadow(textRenderer, status, width / 2, 28, 0xFFFF55);
    int s = c.cursorSize, h = Math.max(1, s * CursorTexture.h / CursorTexture.w);
    ctx.drawTexture(CursorTexture.ID, width / 2 + 110, 210, s, h, 0, 0, CursorTexture.w, CursorTexture.h, CursorTexture.w, CursorTexture.h);
  }
  @Override public void close() { c.save(); client.setScreen(parent); }
}
