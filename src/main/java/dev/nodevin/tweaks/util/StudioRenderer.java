package dev.nodevin.tweaks.util;

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Общие помощники рисования иконок (предмет Minecraft или своя картинка). */
public final class StudioRenderer {
    private StudioRenderer() {}

    public static void drawIcon(GuiGraphicsExtractor g, int x, int y, String icon, int size) {
        if (icon == null || icon.isEmpty()) return;
        if (icon.startsWith("img:")) {
            if (ImageStore.draw(g, x, y, icon.substring(4), size)) return;
            g.fill(x, y, x + size, y + size, 0x66FFFFFF);
            return;
        }
        net.minecraft.world.item.ItemStack s = ItemCatalog.stack(icon);
        if (!s.isEmpty()) g.item(s, x + (size - 16) / 2, y + (size - 16) / 2);
    }

    /** Картинка элемента «Картинка»: вписывается в w×h; pixel ≥ 2 включает пикселизацию. Предмет Minecraft — по центру. */
    public static void drawImage(GuiGraphicsExtractor g, int x, int y, int w, int h, String icon, int pixel) {
        if (icon == null || icon.isEmpty()) return;
        if (icon.startsWith("img:")) {
            if (ImageStore.drawFit(g, x, y, w, h, icon.substring(4), pixel)) return;
            g.fill(x, y, x + w, y + h, 0x66FFFFFF);
            return;
        }
        int size = Math.min(w, h);
        drawIcon(g, x + (w - size) / 2, y + (h - size) / 2, icon, size);
    }
}
