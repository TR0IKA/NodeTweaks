package dev.nodevin.tweaks.util;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Общие правила отрисовки текста: тень только у светлого текста, иначе она сливается с ним. */
public final class TextFx {
    private TextFx() {}

    public static int lum(int c) {
        return (((c >> 16) & 255) * 299 + ((c >> 8) & 255) * 587 + (c & 255) * 114) / 1000;
    }

    public static boolean shadow(int color) {
        return lum(color) > 110;
    }

    public static void draw(GuiGraphicsExtractor g, Font tr, String s, int x, int y, int color) {
        g.text(tr, I18n.t(s), x, y, color, shadow(color));
    }
}
