package dev.nodevin.tweaks.games;

import dev.nodevin.tweaks.util.I18n;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.Items;

/** Кликер: монеты за нажатия, улучшения силы клика и автодохода. Прогресс сохраняется. */
public final class Clicker extends Game {
    /** Всплывающая надпись или круг-волна от нажатия. */
    private static final class Fx {
        final boolean ripple;
        final float x, y;
        final long t0;
        final String s;

        Fx(boolean ripple, float x, float y, String s) {
            this.ripple = ripple;
            this.x = x;
            this.y = y;
            this.s = s;
            this.t0 = System.currentTimeMillis();
        }
    }

    private final List<Fx> fx = new ArrayList<>();
    private final Random rng = new Random();
    private final long[] upAt = new long[2];
    private long lastTs = System.currentTimeMillis();
    private long lastClick;
    private double acc;

    public Clicker() {
        super("clicker", "Кликер", Items.GOLD_INGOT, 170, 170);
    }

    private long power() {
        return GameStore.get(id, "power");
    }

    private long auto() {
        return GameStore.get(id, "auto");
    }

    private long powerCost() {
        return (long) Math.min(4e15, Math.round(15 * Math.pow(1.5, power())));
    }

    private long autoCost() {
        return (long) Math.min(4e15, Math.round(60 * Math.pow(1.55, auto())));
    }

    private void earn(long n) {
        GameStore.add(id, "coins", n);
        GameStore.add(id, "earned", n);
    }

    @Override
    public void tick() {
        long now = System.currentTimeMillis();
        double dt = Math.min(10.0, (now - lastTs) / 1000.0);
        lastTs = now;
        long a = auto();
        if (a <= 0) return;
        acc += dt * a;
        long add = (long) acc;
        if (add > 0) {
            acc -= add;
            earn(add);
        }
    }

    // раскладка относительно угла области: {центр x, центр y, радиус монеты}
    private static int[] coin(int w, int h) {
        int regionTop = 32, regionBottom = h - 34;
        int rh = Math.max(30, regionBottom - regionTop);
        int r = Math.max(14, Math.min(w / 2 - 10, rh / 2 - 2));
        return new int[]{w / 2, regionTop + rh / 2, r};
    }

    private static int[] upBtn(int i, int w, int h) {
        int bw = (w - 10 - 4) / 2;
        return new int[]{5 + i * (bw + 4), h - 30, bw, 26};
    }

    /** Масштаб монеты: при нажатии быстро сжимается, затем пружинит обратно. */
    private float coinScale(long now) {
        float t = (now - lastClick) / 1000f;
        if (t < 0.06f) return 1f - 0.13f * (t / 0.06f);
        if (t < 0.34f) return 0.87f + 0.13f * easeOutBack((t - 0.06f) / 0.28f);
        return 1f;
    }

    @Override
    protected void draw(GuiGraphicsExtractor g, Font tr, int x, int y, int w, int h, int mx, int my) {
        long now = System.currentTimeMillis();

        // шапка
        circleV(g, x + 12, y + 12, 6, 0xFFFFE08A, 0xFFD9A400);
        circle(g, x + 12, y + 12, 3, 0xFFFFD34D);
        text(g, tr, fmt(GameStore.get(id, "coins")), x + 23, y + 6, 0xFFFFD34D);
        text(g, tr, "+" + (1 + power()) + I18n.t(" за клик   +") + auto() + I18n.t("/с"), x + 8, y + 19, 0xFFA9B3C9);

        // монета
        int[] c = coin(w, h);
        int cx = x + c[0], cy = y + c[1];
        boolean hov = (mx - cx) * (mx - cx) + (my - cy) * (my - cy) <= c[2] * c[2];
        int r = Math.max(8, Math.round(c[2] * coinScale(now)));
        circle(g, cx + 2, cy + 4, r, 0x55000000);
        circleV(g, cx, cy, r, hov ? 0xFFFFEBA8 : 0xFFFFE08A, 0xFFB07A00);
        int inner = Math.max(3, r - Math.max(3, r / 8));
        circleV(g, cx, cy, inner, hov ? 0xFFFFDD66 : 0xFFFFD34D, 0xFFE09A00);
        ring(g, cx, cy, Math.max(2, Math.round(inner * 0.68f)), 2, 0xFFC98B00);
        circle(g, cx - r / 3, cy - r / 3, Math.max(2, r / 6), 0x66FFFFFF);
        textC(g, tr, "+" + (1 + power()), cx - r, cy - 4, r * 2, 0xFF6B4A00);

        // волны и всплывающие надписи
        for (int i = fx.size() - 1; i >= 0; i--) {
            Fx f = fx.get(i);
            long age = now - f.t0;
            if (age > 800) {
                fx.remove(i);
                continue;
            }
            if (f.ripple) {
                float t = age / 420f;
                if (t < 1f) ring(g, cx, cy, Math.round(c[2] * (0.95f + 0.45f * easeOut(t))), 2, alpha(0xFFFFE08A, 0.7f * (1f - t)));
            } else {
                float t = age / 800f;
                text(g, tr, f.s, x + Math.round(f.x) - tr.width(f.s) / 2, y + Math.round(f.y - 34 * easeOut(t)),
                        alpha(0xFFFFF1B8, t < 0.45f ? 1f : 1f - (t - 0.45f) / 0.55f));
            }
        }

        // улучшения
        String[] names = {I18n.t("Сила клика"), I18n.t("Автоклик")};
        long[] lvl = {power(), auto()};
        long[] cost = {powerCost(), autoCost()};
        long coins = GameStore.get(id, "coins");
        for (int i = 0; i < 2; i++) {
            int[] u = upBtn(i, w, h);
            boolean can = coins >= cost[i];
            boolean uh = in(mx, my, x + u[0], y + u[1], u[2], u[3]);
            float since = (now - upAt[i]) / 220f;
            int sh = since < 1f ? Math.round(2 * (1f - since)) : 0; // кнопка «вдавливается» после покупки
            int bx = x + u[0] + sh, by = y + u[1] + sh, bw = u[2] - sh * 2, bh = u[3] - sh * 2;
            float pulse = can ? 0.5f + 0.5f * (float) Math.sin(now / 280.0) : 0f;
            if (can) rrectV(g, bx, by, bw, bh, 4, uh ? 0xFF3FBF78 : 0xFF2E9E5B, 0xFF1F7A43);
            else rrectV(g, bx, by, bw, bh, 4, 0x33FFFFFF, 0x1AFFFFFF);
            outline(g, bx, by, bw, bh, 4, can ? mix(0xFF4DD68C, 0xFFB6FFD6, pulse) : 0x44FFFFFF);
            if (since < 1f) rrect(g, bx, by, bw, bh, 4, alpha(0xAAFFFFFF, 1f - since));
            textC(g, tr, names[i] + I18n.t(" ур.") + lvl[i], bx, by + 4, bw, 0xFFFFFFFF);
            textC(g, tr, I18n.t("Цена ") + fmt(cost[i]), bx, by + 14, bw, can ? 0xFFEAFFF2 : 0xFF8F98AB);
        }
    }

    @Override
    public void click(int lx, int ly, int w, int h) {
        int[] c = coin(w, h);
        int dx = lx - c[0], dy = ly - c[1];
        long now = System.currentTimeMillis();
        if (dx * dx + dy * dy <= (c[2] * 1.08f) * (c[2] * 1.08f)) {
            long n = 1 + power();
            earn(n);
            GameStore.add(id, "clicks", 1);
            lastClick = now;
            if (fx.size() < 24) {
                fx.add(new Fx(true, lx, ly, ""));
                fx.add(new Fx(false, lx + rng.nextInt(21) - 10, ly - 6, "+" + n));
            }
            return;
        }
        long coins = GameStore.get(id, "coins");
        int[] u0 = upBtn(0, w, h), u1 = upBtn(1, w, h);
        if (in(lx, ly, u0[0], u0[1], u0[2], u0[3]) && coins >= powerCost()) {
            GameStore.add(id, "coins", -powerCost());
            GameStore.add(id, "power", 1);
            upAt[0] = now;
        } else if (in(lx, ly, u1[0], u1[1], u1[2], u1[3]) && coins >= autoCost()) {
            GameStore.add(id, "coins", -autoCost());
            GameStore.add(id, "auto", 1);
            upAt[1] = now;
        }
    }

    @Override
    public List<String> statLines() {
        List<String> out = new ArrayList<>();
        out.add(I18n.t("Кликов: ") + GameStore.get(id, "clicks") + I18n.t("   Заработано всего: ") + fmt(GameStore.get(id, "earned")));
        out.add(I18n.t("Сила клика: ур. ") + power() + I18n.t("   Автоклик: ур. ") + auto());
        out.add(I18n.t("Прогресс сохраняется между запусками. Автоклик работает и когда окно закрыто."));
        return out;
    }
}
