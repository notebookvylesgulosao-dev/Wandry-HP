package dev.autototem;
import com.google.gson.*; import net.fabricmc.loader.api.FabricLoader; import java.nio.file.*;
public class Config {
  public boolean enabled = false, animation = true, customCursor = false;
  public int delayMin = 80, delayMax = 120, cursorSize = 16;
  public float speed = 900f; // px/s
  static final Path DIR = FabricLoader.getInstance().getConfigDir().resolve("autototem");
  static final Path FILE = DIR.resolve("config.json");
  public static final Path CURSOR = DIR.resolve("cursor.png");
  static final Gson G = new GsonBuilder().setPrettyPrinting().create();
  public static Config load() {
    try { if (Files.exists(FILE)) return G.fromJson(Files.readString(FILE), Config.class); } catch (Exception ignored) {}
    return new Config();
  }
  public void save() { try { Files.createDirectories(DIR); Files.writeString(FILE, G.toJson(this)); } catch (Exception e) { e.printStackTrace(); } }
}
