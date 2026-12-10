package dev.autototem;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.MinecraftClient; import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.gui.screen.ingame.InventoryScreen; import net.minecraft.client.util.InputUtil;
import net.minecraft.item.Items; import net.minecraft.screen.slot.*; import org.lwjgl.glfw.GLFW;
import java.util.Random;
public class AutoTotemClient implements ClientModInitializer {
  public static Config CFG; static KeyBinding key; static final Random RNG = new Random();
  enum St { IDLE, WAIT, MOVE, DONE } static St st = St.IDLE;
  static boolean hadTotem; static long t0, waitUntil, moveMs; static int slotId;
  static double sx, sy, tx, ty, ox, oy, cx, cy;
  @Override public void onInitializeClient() {
    CFG = Config.load();
    key = KeyBindingHelper.registerKeyBinding(new KeyBinding("key.autototem.config", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, "category.autototem"));
    ClientTickEvents.END_CLIENT_TICK.register(AutoTotemClient::tick);
    ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> {
      if (screen instanceof InventoryScreen) ScreenEvents.afterRender(screen).register((s, ctx, mx, my, d) -> {
        if (st != St.MOVE) return;
        double p = Math.min(1, (System.currentTimeMillis() - t0) / (double) moveMs), e = p * p * (3 - 2 * p);
        cx = sx + (tx - sx) * e + ox * Math.sin(Math.PI * e); cy = sy + (ty - sy) * e + oy * Math.sin(Math.PI * e);
        int dw = CFG.cursorSize, dh = Math.max(1, CFG.cursorSize * CursorTexture.h / CursorTexture.w);
        ctx.getMatrices().push(); ctx.getMatrices().translate(0, 0, 500);
        ctx.drawTexture(CursorTexture.ID, (int) cx, (int) cy, dw, dh, 0, 0, CursorTexture.w, CursorTexture.h, CursorTexture.w, CursorTexture.h);
        ctx.getMatrices().pop();
      });
    });
  }
  static boolean hasTotem(MinecraftClient mc) { return mc.player.getOffHandStack().isOf(Items.TOTEM_OF_UNDYING); }
  static void tick(MinecraftClient mc) {
    if (CursorTexture.w == 16 && !loaded) { loaded = CursorTexture.reload(CFG); }
    while (key.wasPressed()) mc.setScreen(new ConfigScreen(mc.currentScreen));
    if (mc.player == null || mc.interactionManager == null) { st = St.IDLE; return; }
    boolean now = hasTotem(mc); long t = System.currentTimeMillis();
    switch (st) {
      case IDLE -> {
        if (CFG.enabled && hadTotem && !now && mc.player.isAlive() && mc.player.getOffHandStack().isEmpty()) {
          int lo = Math.min(CFG.delayMin, CFG.delayMax), hi = Math.max(CFG.delayMin, CFG.delayMax);
          waitUntil = t + lo + RNG.nextInt(hi - lo + 1); st = St.WAIT;
        }
      }
      case WAIT -> {
        if (t < waitUntil || mc.currentScreen != null) break; // aguarda delay e tela livre
        slotId = -1;
        for (int i = 9; i <= 44; i++) if (mc.player.playerScreenHandler.getSlot(i).getStack().isOf(Items.TOTEM_OF_UNDYING)) { slotId = i; break; }
        if (slotId < 0 || !mc.player.getOffHandStack().isEmpty()) { st = St.IDLE; break; }
        InventoryScreen inv = new InventoryScreen(mc.player); mc.setScreen(inv);
        Slot s = mc.player.playerScreenHandler.getSlot(slotId);
        int gx = (inv.width - 176) / 2, gy = (inv.height - 166) / 2;
        sx = inv.width / 2.0; sy = inv.height / 2.0; tx = gx + s.x + 6; ty = gy + s.y + 6;
        ox = (RNG.nextDouble() - .5) * 30; oy = (RNG.nextDouble() - .5) * 30;
        double dist = Math.hypot(tx - sx, ty - sy);
        moveMs = CFG.animation ? (long) (dist / Math.max(50, CFG.speed) * 1000) : 0; t0 = t; st = St.MOVE;
      }
      case MOVE -> {
        if (!(mc.currentScreen instanceof InventoryScreen)) { st = St.IDLE; break; }
        if (t - t0 < moveMs) break;
        // SWAP com botão 40 = troca atômica slot <-> mão secundária (sem duplicar/perder)
        if (mc.player.getOffHandStack().isEmpty() && mc.player.playerScreenHandler.getSlot(slotId).getStack().isOf(Items.TOTEM_OF_UNDYING))
          mc.interactionManager.clickSlot(mc.player.playerScreenHandler.syncId, slotId, 40, SlotActionType.SWAP, mc.player);
        waitUntil = t + 60; st = St.DONE;
      }
      case DONE -> { if (t >= waitUntil) { if (mc.currentScreen instanceof InventoryScreen) mc.player.closeHandledScreen(); st = St.IDLE; } }
    }
    hadTotem = hasTotem(mc) || (st != St.IDLE && hadTotem);
  }
  static boolean loaded;
}
