package dev.autototem;
import net.minecraft.client.MinecraftClient; import net.minecraft.client.texture.*; import net.minecraft.util.Identifier;
import java.io.InputStream; import java.nio.file.Files;
public class CursorTexture {
  public static final Identifier ID = Identifier.of("autototem", "cursor_dyn");
  public static int w = 16, h = 16;
  /** Carrega o PNG personalizado (se ativo) ou o padrão, sem reiniciar o jogo. */
  public static boolean reload(Config c) {
    MinecraftClient mc = MinecraftClient.getInstance();
    try (InputStream in = c.customCursor && Files.exists(Config.CURSOR) ? Files.newInputStream(Config.CURSOR)
        : CursorTexture.class.getResourceAsStream("/assets/autototem/cursor_default.png")) {
      NativeImage img = NativeImage.read(in); w = img.getWidth(); h = img.getHeight();
      mc.getTextureManager().registerTexture(ID, new NativeImageBackedTexture(img)); return true;
    } catch (Exception e) { e.printStackTrace(); return false; }
  }
}
