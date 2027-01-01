package dev.nodevin.tweaks.games;

import dev.nodevin.tweaks.util.I18n;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.Items;

/** 2048. Управление — четыре кнопки со стрелками под полем. */
public final class Game2048 extends Game {
    private static final int[] COLORS = {
            0x33FFFFFF, 0xFF5B6475, 0xFF4F7CAC, 0xFF3D9970, 0xFFB8860B, 0xFFD2691E, 0xFFC0392B,
            0xFF8E44AD, 0xFF6C5CE7, 0xFF00A8A8, 0xFFE5A100, 0xFFE5484D};
    private static final String[] ARROWS = {"<", ">", "^", "v"}; // влево, вправо, вверх, вниз

    private final Random rng = new Random();
    private final int[] b = new int[16]; // степень двойки, 0 = пусто
    private long score;
    private boolean over;

    public Game2048() {
        super("game2048", "2048", Items.EMERALD, 150, 190);
        newGame(false);
    }

    private void newGame(boolean countPrev) {
        if (countPrev && !over && score > 0) GameStore.add(id, "played", 1);
        java.util.Arrays.fill(b, 0);
        score = 0;
        over = false;
        spawn();
        spawn();
    }

    private void spawn() {
        List<Integer> free = new ArrayList<>();
        for (int i = 0; i < 16; i++) if (b[i] == 0) free.add(i);
        if (free.isEmpty()) return;
        b[free.get(rng.nextInt(free.size()))] = rng.nextInt(10) == 0 ? 2 : 1;
    }

    private static int idx(int line, int pos, int dir) {
        return switch (dir) {
            case 0 -> line * 4 + pos;          // влево
            case 1 -> line * 4 + (3 - pos);    // вправо
            case 2 -> pos * 4 + line;          // вверх
            default -> (3 - pos) * 4 + line;   // вниз
        };
    }

    private boolean move(int dir, boolean apply) {
        boolean changed = false;
        long gained = 0;
        for (int line = 0; line < 4; line++) {
            int[] vals = new int[4];
            int n = 0;
            for (int p = 0; p < 4; p++) {
                int v = b[idx(line, p, dir)];
                if (v != 0) vals[n++] = v;
            }
            int[] out = new int[4];
            int o = 0;
            for (int i = 0; i < n; i++) {
                if (i + 1 < n && vals[i] == vals[i + 1]) {
                    out[o++] = vals[i] + 1;
                    gained += 1L << (vals[i] + 1);
                    i++;
                } else out[o++] = vals[i];
            }
            for (int p = 0; p < 4; p++) {
                int at = idx(line, p, dir);
                if (b[at] != out[p]) changed = true;
                if (apply) b[at] = out[p];
            }
        }
        if (apply && changed) score += gained;
        return changed;
    }

    private void step(int dir) {
        if (over) return;
        if (!move(dir, true)) return;
        spawn();
        GameStore.max(id, "best", score);
        int top = 0;
        for (int v : b) top = Math.max(top, v);
        GameStore.max(id, "bestTile", top);
        if (top >= 11 && GameStore.get(id, "reached") == 0) GameStore.set(id, "reached", 1);
        if (!move(0, false) && !move(1, false) && !move(2, false) && !move(3, false)) {
            over = true;
            GameStore.add(id, "played", 1);
            GameStore.add(id, "totalScore", score);
        }
    }

    // раскладка относительно угла области: доска и кнопки
    private int[] board(int w, int h) {
        int s = Math.max(40, Math.min(w - 8, h - 22 - 22));
        return new int[]{(w - s) / 2, 22, s};
    }

    @Override
    protected void draw(GuiGraphicsExtractor g, Font tr, int x, int y, int w, int h, int mx, int my) {
        text(g, tr, I18n.t("Счёт ") + score, x + 4, y + 4, 0xFFFFFFFF);
        text(g, tr, I18n.t("Рекорд ") + GameStore.get(id, "best"), x + 4, y + 13, 0xFFC3CAE0);
        button(g, tr, I18n.t("Заново"), x + w - 46, y + 3, 42, 14, mx, my, false);

        int[] bd = board(w, h);
        int gap = 2, tile = (bd[2] - gap * 5) / 4;
        rrect(g, x + bd[0], y + bd[1], bd[2], bd[2], 4, 0x66000000);
        for (int j = 0; j < 4; j++) {
            for (int i = 0; i < 4; i++) {
                int v = b[j * 4 + i];
                int tx = x + bd[0] + gap + i * (tile + gap), ty = y + bd[1] + gap + j * (tile + gap);
                int tc = COLORS[Math.min(v, COLORS.length - 1)];
                rrectV(g, tx, ty, tile, tile, 3, v == 0 ? tc : mix(tc, 0xFFFFFFFF, 0.14f), tc);
                if (v > 0) textC(g, tr, String.valueOf(1 << v), tx, ty + (tile - 8) / 2, tile, 0xFFFFFFFF);
            }
        }
        if (over) {
            rrect(g, x + bd[0], y + bd[1], bd[2], bd[2], 4, 0x99000000);
            textC(g, tr, I18n.t("Игра окончена"), x + bd[0], y + bd[1] + bd[2] / 2 - 4, bd[2], 0xFFFF6B6B);
        }
        int bw = (w - 8 - 3 * 3) / 4;
        for (int i = 0; i < 4; i++) button(g, tr, ARROWS[i], x + 4 + i * (bw + 3), y + h - 18, bw, 14, mx, my, false);
    }

    @Override
    public void click(int lx, int ly, int w, int h) {
        if (in(lx, ly, w - 46, 3, 42, 14)) {
            newGame(true);
            return;
        }
        int bw = (w - 8 - 3 * 3) / 4;
        for (int i = 0; i < 4; i++) {
            if (in(lx, ly, 4 + i * (bw + 3), h - 18, bw, 14)) {
                step(i);
                return;
            }
        }
    }

    @Override
    public List<String> statLines() {
        List<String> out = new ArrayList<>();
        long played = GameStore.get(id, "played");
        out.add(I18n.t("Игр: ") + played + I18n.t("   Рекорд: ") + GameStore.get(id, "best"));
        long bt = GameStore.get(id, "bestTile");
        out.add(I18n.t("Лучшая плитка: ") + (bt > 0 ? String.valueOf(1L << bt) : "—") + (GameStore.get(id, "reached") > 0 ? I18n.t("   (2048 собрана!)") : ""));
        if (played > 0) out.add(I18n.t("Средний счёт: ") + GameStore.get(id, "totalScore") / played);
        return out;
    }

    @Override
    protected void onReset() {
        newGame(false);
    }
}
