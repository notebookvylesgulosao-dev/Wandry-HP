package dev.nyan.module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

public class ArmorHudModule extends HudModule {
    public ArmorHudModule() { super("armor", "Armor HUD", "Armor HUD", 2, 400, 780); width = 80; height = 20; }
    @Override public void render(DrawContext c, MinecraftClient mc, int x, int y, boolean preview) {
        ItemStack[] sample = {new ItemStack(Items.DIAMOND_BOOTS), new ItemStack(Items.DIAMOND_LEGGINGS),
                new ItemStack(Items.DIAMOND_CHESTPLATE), new ItemStack(Items.DIAMOND_HELMET)};
        for (int i = 0; i < 4; i++) {
            ItemStack s = preview || mc.player == null ? sample[3 - i] : mc.player.getInventory().getArmorStack(3 - i);
            if (s.isEmpty()) continue;
            int px = x + i * 20 + 2;
            c.drawItem(s, px, y);
            if (s.isDamageable()) {
                float left = 1f - (float) s.getDamage() / s.getMaxDamage();
                c.fill(px, y + 17, px + 16, y + 19, 0xFF201830);
                c.fill(px, y + 17, px + Math.round(16 * left), y + 19, left > 0.25f ? 0xFFA855F7 : 0xFFEF4444);
            }
        }
    }
}
