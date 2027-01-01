package dev.nodevin.tweaks.games;

import dev.nodevin.tweaks.util.I18n;
import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Мини-игра. Одна и та же игра рисуется и на странице «Игры», и как элемент окна Студии.
 * Координаты в draw — абсолютные (x, y — левый верхний угол области), в click — локальные (от угла области).
 */
public abstract class Game {
    public final String id, name;
    public final Item icon;
    public final int prefW, prefH;

    protected Game(String id, String name, Item icon, int prefW, int prefH) {
        this.id = id;
        this.name = name;
        this.icon = icon;
        this.prefW = prefW;
        this.prefH = prefH;
    }

    /** Рисует игру внутри прямоугольника, ничего не выходит за его границы. */
    public final void render(GuiGraphicsExtractor g, Font tr, int x, int y, int w, int h, int mx, int my) {
        g.enableScissor(x, y, x + w, y + h);
        try {
            rrectV(g, x, y, w, h, 5, 0xCC1B2233, 0xCC0F131C);
            outline(g, x, y, w, h, 5, 0x40FFFFFF);
            draw(g, tr, x, y, w, h, mx, my);
        } finally {
            g.disableScissor();
        }
    }

    protected abstract void draw(GuiGraphicsExtractor g, Font tr, int x, int y, int w, int h, int mx, int my);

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

    protected static void rect(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + h, color);
    }

    protected static void frame(GuiGraphicsExtractor g, int x, int y, int w, int h, int color) {
        g.fill(x, y, x + w, y + 1, color);
        g.fill(x, y + h - 1, x + w, y + h, color);
        g.fill(x, y, x + 1, y + h, color);
        g.fill(x + w - 1, y, x + w, y + h, color);
    }

    protected static float clamp01(float v) {
        return v < 0f ? 0f : Math.min(v, 1f);
    }

    /** Плавное замедление к концу, t = 0..1. */
    protected static float easeOut(float t) {
        float u = 1f - clamp01(t);
        return 1f - u * u * u;
    }

    /** С небольшим «перелётом» — пружинка. */
    protected static float easeOutBack(float t) {
        float u = clamp01(t) - 1f;
        return 1f + 2.70158f * u * u * u + 1.70158f * u * u;
    }

    /** Умножает прозрачность цвета на a (0..1). */
    protected static int alpha(int c, float a) {
        int al = Math.round(((c >>> 24) & 255) * clamp01(a));
        return (al << 24) | (c & 0xFFFFFF);
    }

    protected static int mix(int a, int b, float t) {
        t = clamp01(t);
        int r = 0;
        for (int sh = 24; sh >= 0; sh -= 8) {
            int ca = (a >>> sh) & 255, cb = (b >>> sh) & 255;
            r |= (Math.round(ca + (cb - ca) * t) & 255) << sh;
        }
        return r;
    }

    /** Скруглённый прямоугольник с вертикальным градиентом. */
    protected static void rrectV(GuiGraphicsExtractor g, int x, int y, int w, int h, int r, int top, int bot) {
        if (w <= 0 || h <= 0) return;
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        for (int j = 0; j < h; j++) {
            int inset = 0;
            int jj = Math.min(j, h - 1 - j);
            if (jj < r) {
                double dy = r - jj - 0.5;
                inset = r - (int) Math.round(Math.sqrt(r * (double) r - dy * dy));
            }
            if (w - inset * 2 <= 0) continue;
            int col = top == bot ? top : mix(top, bot, h <= 1 ? 0f : j / (float) (h - 1));
            g.fill(x + inset, y + j, x + w - inset, y + j + 1, col);
        }
    }

    protected static void rrect(GuiGraphicsExtractor g, int x, int y, int w, int h, int r, int color) {
        rrectV(g, x, y, w, h, r, color, color);
    }

    /** Тонкий контур скруглённого прямоугольника. */
    protected static void outline(GuiGraphicsExtractor g, int x, int y, int w, int h, int r, int color) {
        if (w < 4 || h < 4) return;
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

    /** Круг с вертикальным градиентом. */
    protected static void circleV(GuiGraphicsExtractor g, int cx, int cy, int r, int top, int bot) {
        if (r <= 0) return;
        for (int dy = -r; dy <= r; dy++) {
            int hw = (int) Math.round(Math.sqrt(Math.max(0, r * (double) r - dy * (double) dy)));
            if (hw <= 0) continue;
            int col = top == bot ? top : mix(top, bot, (dy + r) / (2f * r));
            g.fill(cx - hw, cy + dy, cx + hw, cy + dy + 1, col);
        }
    }

    protected static void circle(GuiGraphicsExtractor g, int cx, int cy, int r, int color) {
        circleV(g, cx, cy, r, color, color);
    }

    /** Кольцо толщиной thick. */
    protected static void ring(GuiGraphicsExtractor g, int cx, int cy, int r, int thick, int color) {
        if (r <= 0) return;
        double ri = Math.max(0, r - thick);
        for (int dy = -r; dy <= r; dy++) {
            int oh = (int) Math.round(Math.sqrt(Math.max(0, r * (double) r - dy * (double) dy)));
            if (oh <= 0) continue;
            if (Math.abs(dy) < ri) {
                int ih = (int) Math.round(Math.sqrt(Math.max(0, ri * ri - dy * (double) dy)));
                g.fill(cx - oh, cy + dy, cx - ih, cy + dy + 1, color);
                g.fill(cx + ih, cy + dy, cx + oh, cy + dy + 1, color);
            } else {
                g.fill(cx - oh, cy + dy, cx + oh, cy + dy + 1, color);
            }
        }
    }

    protected static void text(GuiGraphicsExtractor g, Font tr, String s, int x, int y, int color) {
        dev.nodevin.tweaks.util.TextFx.draw(g, tr, s, x, y, color);
    }

    /** Текст по центру горизонтали области шириной w. */
    protected static void textC(GuiGraphicsExtractor g, Font tr, String s, int x, int y, int w, int color) {
        String t = tr.plainSubstrByWidth(s, Math.max(1, w));
        dev.nodevin.tweaks.util.TextFx.draw(g, tr, t, x + (w - tr.width(t)) / 2, y, color);
    }

    protected static void button(GuiGraphicsExtractor g, Font tr, String label, int x, int y, int w, int h,
                                 int mx, int my, boolean active) {
        boolean hov = in(mx, my, x, y, w, h);
        if (active) rrectV(g, x, y, w, h, 4, hov ? 0xFF6AA0FF : 0xFF4C8DFF, 0xFF2F63D9);
        else rrectV(g, x, y, w, h, 4, hov ? 0x58FFFFFF : 0x40FFFFFF, hov ? 0x30FFFFFF : 0x1EFFFFFF);
        outline(g, x, y, w, h, 4, active ? 0xFF8DB6FF : 0x44FFFFFF);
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
        return s >= 60 ? (s / 60) + I18n.t("м ") + (s % 60) + I18n.t("с") : (ms / 100) / 10.0 + I18n.t("с");
    }
}
