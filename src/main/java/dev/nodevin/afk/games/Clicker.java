package dev.nodevin.afk.games;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.Items;

import java.util.ArrayList;
import java.util.List;

/** Кликер: монеты за нажатия, улучшения силы клика и автодохода. Прогресс сохраняется. */
public final class Clicker extends Game {
    private long lastTs = System.currentTimeMillis();
    private long lastClick;
    private double acc;

    public Clicker() {
        super("clicker", "Кликер", Items.GOLD_INGOT, 170, 150);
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

    // раскладка относительно угла области
    private static int[] bigBtn(int w, int h) {
        return new int[]{8, 32, w - 16, Math.max(20, h - 32 - 34)};
    }

    private static int[] upBtn(int i, int w, int h) {
        int bw = (w - 8 - 4) / 2;
        return new int[]{4 + i * (bw + 4), h - 28, bw, 24};
    }

    @Override
    protected void draw(DrawContext g, TextRenderer tr, int x, int y, int w, int h, int mx, int my) {
        text(g, tr, "Монеты: " + fmt(GameStore.get(id, "coins")), x + 6, y + 6, 0xFFF5C518);
        String sub = "+" + (1 + power()) + " за клик   +" + auto() + "/с";
        text(g, tr, sub, x + 6, y + 18, 0xFFC3CAE0);

        int[] b = bigBtn(w, h);
        boolean hov = in(mx, my, x + b[0], y + b[1], b[2], b[3]);
        boolean pressed = System.currentTimeMillis() - lastClick < 90;
        int col = pressed ? 0xFFB88900 : hov ? 0xFFE0A800 : 0xFFC99700;
        rect(g, x + b[0], y + b[1], b[2], b[3], col);
        frame(g, x + b[0], y + b[1], b[2], b[3], 0xFFFFE08A);
        textC(g, tr, "КЛИК +" + (1 + power()), x + b[0], y + b[1] + (b[3] - 8) / 2, b[2], 0xFF1A1200);

        String[] names = {"Сила клика", "Автоклик"};
        long[] lvl = {power(), auto()};
        long[] cost = {powerCost(), autoCost()};
        long coins = GameStore.get(id, "coins");
        for (int i = 0; i < 2; i++) {
            int[] u = upBtn(i, w, h);
            boolean can = coins >= cost[i];
            boolean uh = in(mx, my, x + u[0], y + u[1], u[2], u[3]);
            rect(g, x + u[0], y + u[1], u[2], u[3], can ? (uh ? 0xAA2E9E5B : 0x882E9E5B) : 0x44FFFFFF);
            frame(g, x + u[0], y + u[1], u[2], u[3], can ? 0xFF4DD68C : 0x44FFFFFF);
            textC(g, tr, names[i] + " ур." + lvl[i], x + u[0], y + u[1] + 4, u[2], 0xFFFFFFFF);
            textC(g, tr, "Цена " + fmt(cost[i]), x + u[0], y + u[1] + 14, u[2], can ? 0xFFFFFFFF : 0xFF9CA3AF);
        }
    }

    @Override
    public void click(int lx, int ly, int w, int h) {
        int[] b = bigBtn(w, h);
        if (in(lx, ly, b[0], b[1], b[2], b[3])) {
            long n = 1 + power();
            earn(n);
            GameStore.add(id, "clicks", 1);
            lastClick = System.currentTimeMillis();
            return;
        }
        long coins = GameStore.get(id, "coins");
        int[] u0 = upBtn(0, w, h), u1 = upBtn(1, w, h);
        if (in(lx, ly, u0[0], u0[1], u0[2], u0[3]) && coins >= powerCost()) {
            GameStore.add(id, "coins", -powerCost());
            GameStore.add(id, "power", 1);
        } else if (in(lx, ly, u1[0], u1[1], u1[2], u1[3]) && coins >= autoCost()) {
            GameStore.add(id, "coins", -autoCost());
            GameStore.add(id, "auto", 1);
        }
    }

    @Override
    public List<String> statLines() {
        List<String> out = new ArrayList<>();
        out.add("Кликов: " + GameStore.get(id, "clicks") + "   Заработано всего: " + fmt(GameStore.get(id, "earned")));
        out.add("Сила клика: ур. " + power() + "   Автоклик: ур. " + auto());
        out.add("Прогресс сохраняется между запусками. Автоклик работает и когда окно закрыто.");
        return out;
    }
}
