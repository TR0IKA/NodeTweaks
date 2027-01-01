package dev.nodevin.tweaks.gui;

import dev.nodevin.tweaks.util.I18n;
import dev.nodevin.tweaks.config.Settings.StudioCfg;
import dev.nodevin.tweaks.config.Settings.Widget;
import dev.nodevin.tweaks.util.StudioActions;
import dev.nodevin.tweaks.util.StudioRenderer;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Рисует окно Anti-AFK и его элементы. Одно и то же для редактора, окна и плашки в игре. */
public final class WindowView {
    public static final int TITLE_H = 16;

    private WindowView() {}

    // ------------------------------------------------------------------ примитивы

    private static void rr(GuiGraphicsExtractor g, int x, int y, int w, int h, int r, int color) {
        if (r <= 0 || w < 2 * r + 1 || h < 2 * r + 1) {
            g.fill(x, y, x + w, y + h, color);
            return;
        }
        g.fill(x, y + r, x + w, y + h - r, color);
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            int inset = r - (int) Math.round(Math.sqrt(r * (double) r - dy * dy));
            g.fill(x + inset, y + i, x + w - inset, y + i + 1, color);
            g.fill(x + inset, y + h - 1 - i, x + w - inset, y + h - i, color);
        }
    }

    private static void ring(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y, x + 1, y + h, color);
        g.fill(x + w - 1, y, x + w, y + h, color);
    }

    private static void outline(GuiGraphicsExtractor g, int x, int y, int w, int h, int r, int color) {
        int rd = Math.max(0, Math.min(r, Math.min(w, h) / 2 - 1));
        g.fill(x + rd, y, x + w - rd, y + 1, color);
        g.fill(x + rd, y + h - 1, x + w - rd, y + h, color);
        g.fill(x, y + rd, x + 1, y + h - rd, color);
        g.fill(x + w - 1, y + rd, x + w, y + h - rd, color);
        for (int i = 0; i < rd; i++) {
            double dy = rd - i - 0.5;
            int inset = rd - (int) Math.round(Math.sqrt(rd * (double) rd - dy * dy));
            g.fill(x + inset, y + i, x + inset + 1, y + i + 1, color);
            g.fill(x + w - inset - 1, y + i, x + w - inset, y + i + 1, color);
            g.fill(x + inset, y + h - 1 - i, x + inset + 1, y + h - i, color);
            g.fill(x + w - inset - 1, y + h - 1 - i, x + w - inset, y + h - i, color);
        }
    }

    private static int mix(int a, int b, float t) {
        int r = 0;
        for (int s = 24; s >= 0; s -= 8) {
            int ca = (a >>> s) & 255, cb = (b >>> s) & 255;
            r |= ((int) (ca + (cb - ca) * t) & 255) << s;
        }
        return r;
    }

    private static boolean light;

    private static void prep(StudioCfg c) {
        int lum = dev.nodevin.tweaks.util.TextFx.lum(c.bgColor & 0xFFFFFF);
        light = !"MC".equals(c.style) && lum > 150 && (!"GLASS".equals(c.style) || (c.bgAlpha & 255) >= 0x80);
    }

    private static int fg() {
        return light ? 0xFF15151A : 0xFFE6E6EC;
    }

    private static int fgHi() {
        return light ? 0xFF000000 : 0xFFFFFFFF;
    }

    private static int muted() {
        return light ? 0xFF55555C : 0xFF8A8A92;
    }

    private static void put(GuiGraphicsExtractor g, Font tr, String s, int x, int y, int color) {
        dev.nodevin.tweaks.util.TextFx.draw(g, tr, s, x, y, color);
    }

    private static int accentOf(StudioCfg c, Widget w) {
        return 0xFF000000 | ((w.color >= 0 ? w.color : c.accent) & 0xFFFFFF);
    }

    // ------------------------------------------------------------------ окно

    public static int[] rect(Widget w, int ox, int oy) {
        return new int[]{ox + w.x, oy + w.y, w.w, w.h};
    }

    /** Верхний элемент под точкой (px,py) или null. */
    public static Widget hit(StudioCfg c, int ox, int oy, int px, int py) {
        for (int i = c.widgets.size() - 1; i >= 0; i--) {
            Widget w = c.widgets.get(i);
            if (px >= ox + w.x && py >= oy + w.y && px < ox + w.x + w.w && py < oy + w.y + w.h) return w;
        }
        return null;
    }

    public static boolean inside(StudioCfg c, int ox, int oy, int px, int py) {
        return px >= ox && py >= oy && px < ox + c.width && py < oy + c.height;
    }

    public static void drawFrame(GuiGraphicsExtractor g, StudioCfg c, int x, int y) {
        int w = c.width, h = c.height, r = c.radius;
        int base = (Math.max(0x50, c.bgAlpha & 255) << 24) | (c.bgColor & 0xFFFFFF); // совсем прозрачное окно нечитаемо
        int ac = 0xFF000000 | (c.accent & 0xFFFFFF);
        switch (c.style) {
            case "DARK" -> {
                rr(g, x, y, w, h, r, 0xFF000000 | (c.bgColor & 0xFFFFFF));
                rr(g, x + 1, y + 1, w - 2, h - 2, Math.max(0, r - 1), mix(0xFF000000 | (c.bgColor & 0xFFFFFF), 0xFFFFFFFF, 0.04f));
                ring(g, x, y, w, h, 0xFF2A2A30);
            }
            case "MC" -> {
                g.fill(x, y, x + w, y + h, 0xFF000000);
                g.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFF3B3B3B);
                g.fill(x + 1, y + 1, x + w - 1, y + 2, 0x55FFFFFF);
                g.fill(x + 1, y + 1, x + 2, y + h - 1, 0x55FFFFFF);
                g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, 0x66000000);
                g.fill(x + w - 2, y + 1, x + w - 1, y + h - 1, 0x66000000);
            }
            default -> { // GLASS: матовое стекло — тонировка (цвет и прозрачность настраиваются) и лёгкая дымка
                rr(g, x, y, w, h, r, base);
                rr(g, x, y, w, h, r, 0x14FFFFFF);
                outline(g, x, y, w, h, r, 0x50FFFFFF);
            }
        }
    }

    public static void draw(GuiGraphicsExtractor g, Font tr, StudioCfg c, int ox, int oy, int mx, int my,
                            String selectedId, boolean editing) {
        prep(c);
        drawFrame(g, c, ox, oy);
        if (c.showTitle) {
            int tc = 0xFF000000 | (c.accent & 0xFFFFFF);
            // акцент, слишком близкий к фону по яркости, заменяем на обычный цвет текста
            int bgl = dev.nodevin.tweaks.util.TextFx.lum(c.bgColor & 0xFFFFFF);
            if (Math.abs(dev.nodevin.tweaks.util.TextFx.lum(tc) - bgl) < 70 || (light != dev.nodevin.tweaks.util.TextFx.lum(tc) < 110)) tc = fgHi();
            put(g, tr, tr.plainSubstrByWidth(c.title, c.width - 12), ox + 7, oy + 5, tc);
        }
        for (Widget w : c.widgets) {
            boolean hover = mx >= ox + w.x && my >= oy + w.y && mx < ox + w.x + w.w && my < oy + w.y + w.h;
            drawWidget(g, tr, c, w, ox + w.x, oy + w.y, hover, editing, mx, my);
            if (editing && w.id.equals(selectedId)) {
                ring(g, ox + w.x - 1, oy + w.y - 1, w.w + 2, w.h + 2, 0xFFFFFFFF);
                g.fill(ox + w.x + w.w - 3, oy + w.y + w.h - 3, ox + w.x + w.w + 2, oy + w.y + w.h + 2, 0xFFFFFFFF);
            }
        }
    }

    // ------------------------------------------------------------------ элементы

    private static void drawWidget(GuiGraphicsExtractor g, Font tr, StudioCfg c, Widget w, int x, int y, boolean hover, boolean editing, int mx, int my) {
        int ac = accentOf(c, w);
        boolean broken = !editing && !w.type.equals("TEXT") && !w.type.equals("IMAGE") && !w.type.equals("LINE") && !w.type.equals("GAME")
                && !StudioActions.valid(w);
        switch (w.type) {
            case "SWITCH" -> {
                boolean on = StudioActions.isOn(w);
                int sw = 24, sh = 12;
                int tx = x;
                if (!w.icon.isEmpty()) {
                    StudioRenderer.drawIcon(g, x, y + (w.h - 16) / 2, w.icon, 16);
                    tx = x + 20;
                }
                String label = tr.plainSubstrByWidth(w.label.isEmpty() ? StudioActions.targetName(w.target) : w.label, w.w - sw - (tx - x) - 6);
                put(g, tr, label, tx, y + (w.h - 8) / 2, broken ? muted() : hover ? fgHi() : fg());
                int bx = x + w.w - sw, by = y + (w.h - sh) / 2;
                rr(g, bx, by, sw, sh, 6, on ? ac : 0x55808090);
                ring(g, bx, by, sw, sh, on ? 0x33FFFFFF : 0x22FFFFFF);
                int kx = on ? bx + sw - 10 : bx + 2;
                rr(g, kx, by + 2, 8, 8, 4, 0xFFFFFFFF);
            }
            case "BUTTON" -> {
                int fill = hover ? mix(light ? 0x40000000 : 0x40FFFFFF, (0x90 << 24) | (ac & 0xFFFFFF), 0.7f) : (light ? 0x22000000 : 0x30FFFFFF);
                rr(g, x, y, w.w, w.h, Math.min(5, w.h / 2), fill);
                ring(g, x, y, w.w, w.h, hover ? ac : (light ? 0x66000000 : 0x44FFFFFF));
                g.fill(x + 3, y + 1, x + w.w - 3, y + 2, 0x50FFFFFF);
                String label = w.label.isEmpty() ? StudioActions.targetName(w.target) : w.label;
                int iw = w.icon.isEmpty() ? 0 : 18;
                String t = tr.plainSubstrByWidth(label, w.w - 8 - iw);
                int tw = tr.width(t);
                int tx = x + (w.w - tw - iw) / 2;
                if (iw > 0) StudioRenderer.drawIcon(g, tx, y + (w.h - 16) / 2, w.icon, 16);
                put(g, tr, t, tx + iw, y + (w.h - 8) / 2, broken ? muted() : fgHi());
            }
            case "SLIDER" -> {
                var e = dev.nodevin.tweaks.util.SettingsRegistry.find(w.target);
                String label = w.label.isEmpty() ? (e == null ? I18n.t("Ползунок") : e.label) : w.label;
                String val = e == null ? "?" : StudioActions.valueText(w);
                int vw = tr.width(val);
                put(g, tr, tr.plainSubstrByWidth(label, w.w - vw - 6), x, y + 1, fg());
                put(g, tr, val, x + w.w - vw, y + 1, fgHi());
                int ty = y + Math.min(w.h - 6, 14);
                rr(g, x, ty, w.w, 4, 2, 0x55808090);
                float t = 0;
                if (e != null) t = (StudioActions.get(w) - e.min) / (e.max - e.min);
                t = Math.max(0, Math.min(1, t));
                rr(g, x, ty, Math.max(4, (int) (w.w * t)), 4, 2, ac);
                int kx = x + (int) ((w.w - 8) * t);
                rr(g, kx, ty - 2, 8, 8, 4, 0xFFFFFFFF);
            }
            case "TEXT" -> {
                int col = w.color >= 0 ? (0xFF000000 | w.color) : fgHi();
                String t = tr.plainSubstrByWidth(w.label, w.w);
                int tx = x;
                if ("CENTER".equals(w.align)) tx = x + (w.w - tr.width(t)) / 2;
                else if ("RIGHT".equals(w.align)) tx = x + w.w - tr.width(t);
                put(g, tr, t, tx, y + Math.max(0, (w.h - 8) / 2), col);
            }
            case "IMAGE" -> {
                StudioRenderer.drawImage(g, x, y, w.w, w.h, w.icon, w.pixel);
            }
            case "GAME" -> {
                var gm = dev.nodevin.tweaks.games.Games.byTarget(w.target);
                if (gm == null) put(g, tr, I18n.t("Игра не выбрана"), x + 2, y + 2, muted());
                else gm.render(g, tr, x, y, w.w, w.h, mx, my);
            }
            case "LINE" -> {
                int col = w.color >= 0 ? (0xFF000000 | w.color) : (light ? 0x66000000 : 0x55FFFFFF);
                g.fill(x, y + w.h / 2, x + w.w, y + w.h / 2 + 1, col);
            }
            default -> {
            }
        }
        if (editing && (w.type.equals("TEXT") || w.type.equals("IMAGE") || w.type.equals("LINE"))) {
            // тонкая подсветка границ в редакторе, чтобы пустые элементы можно было найти
            ring(g, x, y, w.w, w.h, 0x22FFFFFF);
        }
    }
}
