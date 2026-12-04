package dev.nodevin.afk.util;

import dev.nodevin.afk.config.Settings.AfkBlock;
import dev.nodevin.afk.config.Settings.StudioCfg;
import dev.nodevin.afk.modules.AntiAfkStudio;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.List;

/** Рисует окно Anti-AFK (и в игре, и в предпросмотре конструктора). */
public final class StudioRenderer {
    private static final int PAD = 5, GAP = 3;

    private StudioRenderer() {}

    private static List<AfkBlock> visible(StudioCfg c) {
        List<AfkBlock> l = new ArrayList<>();
        for (AfkBlock b : c.blocks) if (b.enabled) l.add(b);
        return l;
    }

    public static int[] size(StudioCfg c, boolean all) {
        int n = all ? c.blocks.size() : visible(c).size();
        int rows = (Math.max(n, 1) + c.cols - 1) / c.cols;
        int h = PAD * 2 + (c.showTitle ? 12 : 0) + rows * (c.blockH + GAP) - GAP;
        return new int[]{c.width, h};
    }

    public static void drawIcon(DrawContext g, int x, int y, String icon, int size) {
        if (icon == null) return;
        if (icon.startsWith("img:")) {
            if (ImageStore.draw(g, x, y, icon.substring(4), size)) return;
            g.fill(x, y, x + size, y + size, 0x66FFFFFF);
            return;
        }
        drawItemIcon(g, x, y, icon);
    }

    private static void drawItemIcon(DrawContext g, int x, int y, String id) {
        net.minecraft.item.ItemStack s = ItemCatalog.stack(id);
        if (!s.isEmpty()) g.drawItem(s, x, y);
    }

    private static void rr(DrawContext g, int x, int y, int w, int h, int r, int color) {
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

    /** all=true — показывать и выключенные блоки (предпросмотр). */
    public static void draw(DrawContext g, TextRenderer tr, StudioCfg c, int x, int y, boolean all) {
        List<AfkBlock> list = all ? c.blocks : visible(c);
        int[] sz = size(c, all);
        int w = sz[0], h = sz[1];
        int accent = 0xFF000000 | (c.accent & 0xFFFFFF);
        rr(g, x, y, w, h, c.radius, ((c.bgAlpha & 255) << 24) | (c.bgColor & 0xFFFFFF));
        // тонкая рамка и блик
        rr(g, x, y, w, 1, 0, 0x30FFFFFF);
        g.fill(x, y + h - 1, x + w, y + h, 0x20000000);
        int cy = y + PAD;
        if (c.showTitle) {
            g.drawText(tr, tr.trimToWidth(c.title, w - 2 * PAD), x + PAD, cy, accent, true);
            cy += 12;
        }
        int bw = (w - 2 * PAD - GAP * (c.cols - 1)) / c.cols;
        for (int i = 0; i < list.size(); i++) {
            AfkBlock b = list.get(i);
            int bx = x + PAD + (i % c.cols) * (bw + GAP);
            int by = cy + (i / c.cols) * (c.blockH + GAP);
            int fill = b.enabled ? 0x30FFFFFF : 0x14FFFFFF;
            rr(g, bx, by, bw, c.blockH, Math.max(0, c.radius - 1), fill);
            int tx = bx + 4;
            if (c.showIcons) {
                int is = Math.min(16, c.blockH - 4);
                drawIcon(g, bx + 3, by + (c.blockH - is) / 2, b.icon, is);
                tx = bx + 3 + is + 4;
            }
            String timer = "";
            if (c.showTimers && b.enabled) timer = Math.max(0, AntiAfkStudio.remainingMs(b) / 1000) + "с";
            int tw = timer.isEmpty() ? 0 : tr.getWidth(timer) + 4;
            String name = tr.trimToWidth(b.name, Math.max(4, bx + bw - tx - tw - 3));
            g.drawText(tr, name, tx, by + (c.blockH - 8) / 2 - (c.showTimers ? 0 : 0), b.enabled ? 0xFFFFFFFF : 0xFF8A8A92, true);
            if (!timer.isEmpty()) g.drawText(tr, timer, bx + bw - tw + 2, by + (c.blockH - 8) / 2, 0xFFB8B8C0, true);
            if (b.enabled) {
                int pw = (int) ((bw - 6) * AntiAfkStudio.progress(b));
                g.fill(bx + 3, by + c.blockH - 3, bx + bw - 3, by + c.blockH - 2, 0x30FFFFFF);
                if (pw > 0) g.fill(bx + 3, by + c.blockH - 3, bx + 3 + pw, by + c.blockH - 2, accent);
            }
        }
    }
}
