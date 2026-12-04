package dev.nodevin.afk.util;

import net.minecraft.client.gui.DrawContext;

/** Общие помощники рисования иконок (предмет Minecraft или своя картинка). */
public final class StudioRenderer {
    private StudioRenderer() {}

    public static void drawIcon(DrawContext g, int x, int y, String icon, int size) {
        if (icon == null || icon.isEmpty()) return;
        if (icon.startsWith("img:")) {
            if (ImageStore.draw(g, x, y, icon.substring(4), size)) return;
            g.fill(x, y, x + size, y + size, 0x66FFFFFF);
            return;
        }
        net.minecraft.item.ItemStack s = ItemCatalog.stack(icon);
        if (!s.isEmpty()) g.drawItem(s, x + (size - 16) / 2, y + (size - 16) / 2);
    }
}
