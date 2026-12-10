package dev.nodevin.afk.games;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import java.util.List;

/**
 * Мини-игра. Одна и та же игра рисуется и на странице «Игры», и как элемент окна Студии.
 * Координаты в draw — абсолютные (x, y — левый верхний угол области), в click — локальные (от угла области).
 */
public abstract class Game {
    public final String id, name;
    public final ItemStack icon;
    public final int prefW, prefH;

    protected Game(String id, String name, Item icon, int prefW, int prefH) {
        this.id = id;
        this.name = name;
        this.icon = new ItemStack(icon);
        this.prefW = prefW;
        this.prefH = prefH;
    }

    /** Рисует игру внутри прямоугольника, ничего не выходит за его границы. */
    public final void render(DrawContext g, TextRenderer tr, int x, int y, int w, int h, int mx, int my) {
        g.enableScissor(x, y, x + w, y + h);
        try {
            rect(g, x, y, w, h, 0x66000000);
            draw(g, tr, x, y, w, h, mx, my);
        } finally {
            g.disableScissor();
        }
    }

    protected abstract void draw(DrawContext g, TextRenderer tr, int x, int y, int w, int h, int mx, int my);

    /** Нажатие внутри области игры; lx, ly — от левого верхнего угла, w, h — размер области. */
    public abstract void click(int lx, int ly, int w, int h);

    /** Долгое нажатие (удержание); координаты как в click. По умолчанию ничего не делает. */
    public void longPress(int lx, int ly, int w, int h) {}

    /** Строки статистики для страницы «Игры». */
    public abstract List<String> statLines();

    /** Вызывается каждый тик клиента (для игр, которые идут сами по себе). */
    public void tick() {}

    public final void resetStats() {
        GameStore.reset(id);
        onReset();
    }

    protected void onReset() {}

    // ------------------------------------------------------------------ помощники рисования

    protected static boolean in(int px, int py, int x, int y, int w, int h) {
        return px >= x && py >= y && px < x + w && py < y + h;
    }

    protected static void rect(DrawContext g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + h, color);
    }

    protected static void frame(DrawContext g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y, x + 1, y + h, color);
        g.fill(x + w - 1, y, x + w, y + h, color);
    }

    protected static void text(DrawContext g, TextRenderer tr, String s, int x, int y, int color) {
        g.drawText(tr, s, x, y, color, true);
    }

    /** Текст по центру горизонтали области шириной w. */
    protected static void textC(DrawContext g, TextRenderer tr, String s, int x, int y, int w, int color) {
        String t = tr.trimToWidth(s, Math.max(1, w));
        g.drawText(tr, t, x + (w - tr.getWidth(t)) / 2, y, color, true);
    }

    protected static void button(DrawContext g, TextRenderer tr, String label, int x, int y, int w, int h,
                                 int mx, int my, boolean active) {
        boolean hov = in(mx, my, x, y, w, h);
        rect(g, x, y, w, h, active ? 0xAA3B82F6 : hov ? 0x66FFFFFF : 0x33FFFFFF);
        frame(g, x, y, w, h, active ? 0xFF3B82F6 : 0x55FFFFFF);
        textC(g, tr, label, x + 2, y + (h - 8) / 2, w - 4, 0xFFFFFFFF);
    }

    protected static String fmt(long v) {
        if (v < 10_000) return String.valueOf(v);
        String[] suf = {"", "K", "M", "B", "T"};
        double d = v;
        int i = 0;
        while (d >= 1000 && i < suf.length - 1) {
            d /= 1000;
            i++;
        }
        return String.format("%.1f%s", d, suf[i]);
    }

    protected static String time(long ms) {
        long s = ms / 1000;
        return s >= 60 ? (s / 60) + "м " + (s % 60) + "с" : (ms / 100) / 10.0 + "с";
    }
}
