package dev.nodevin.afk.games;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.Items;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Сапёр. Нажатие открывает клетку; кнопка «Флаг» переключает режим флажков (нужно для телефона). */
public final class Minesweeper extends Game {
    private static final int[][] DIFF = {{8, 8, 8}, {10, 10, 16}, {12, 12, 30}}; // колонки, строки, мины
    private static final String[] NAMES = {"Лёгкий", "Средний", "Сложный"};
    private static final int[] NUM = {0, 0xFF4DA3FF, 0xFF4DD68C, 0xFFFF6B6B, 0xFFA78BFA, 0xFFF59E0B, 0xFF2DD4BF, 0xFFFFFFFF, 0xFF9CA3AF};
    private static final int HEAD = 26;

    private final Random rng = new Random();
    private int diff, cols, rows, mines;
    private boolean[] mine, open, flag;
    private int[] adj;
    private boolean started, over, won, flagMode;
    private long startMs, endMs;
    private int openCount;

    public Minesweeper() {
        super("minesweeper", "Сапёр", Items.TNT, 170, 205);
        diff = (int) Math.max(0, Math.min(2, GameStore.get(id, "diff")));
        newGame();
    }

    private void newGame() {
        cols = DIFF[diff][0];
        rows = DIFF[diff][1];
        mines = DIFF[diff][2];
        int n = cols * rows;
        mine = new boolean[n];
        open = new boolean[n];
        flag = new boolean[n];
        adj = new int[n];
        started = false;
        over = false;
        won = false;
        openCount = 0;
    }

    private void place(int safe) {
        int n = cols * rows;
        int sx = safe % cols, sy = safe / cols;
        int placed = 0;
        boolean wide = mines + 9 <= n;
        while (placed < mines) {
            int i = rng.nextInt(n);
            if (mine[i] || i == safe) continue;
            if (wide && Math.abs(i % cols - sx) <= 1 && Math.abs(i / cols - sy) <= 1) continue;
            mine[i] = true;
            placed++;
        }
        for (int i = 0; i < n; i++) {
            int c = 0;
            for (int dy = -1; dy <= 1; dy++)
                for (int dx = -1; dx <= 1; dx++) {
                    int xx = i % cols + dx, yy = i / cols + dy;
                    if ((dx != 0 || dy != 0) && xx >= 0 && yy >= 0 && xx < cols && yy < rows && mine[yy * cols + xx]) c++;
                }
            adj[i] = c;
        }
    }

    private void reveal(int start) {
        ArrayDeque<Integer> q = new ArrayDeque<>();
        q.add(start);
        while (!q.isEmpty()) {
            int i = q.poll();
            if (open[i] || flag[i]) continue;
            open[i] = true;
            openCount++;
            if (adj[i] != 0) continue;
            for (int dy = -1; dy <= 1; dy++)
                for (int dx = -1; dx <= 1; dx++) {
                    int xx = i % cols + dx, yy = i / cols + dy;
                    if (xx >= 0 && yy >= 0 && xx < cols && yy < rows && !open[yy * cols + xx]) q.add(yy * cols + xx);
                }
        }
    }

    private void finish(boolean win) {
        over = true;
        won = win;
        endMs = System.currentTimeMillis();
        GameStore.add(id, "played", 1);
        GameStore.add(id, "played" + diff, 1);
        if (win) {
            GameStore.add(id, "wins", 1);
            GameStore.add(id, "wins" + diff, 1);
            GameStore.minPositive(id, "best" + diff, endMs - startMs);
            for (int i = 0; i < mine.length; i++) if (mine[i]) flag[i] = true;
        } else {
            for (int i = 0; i < mine.length; i++) if (mine[i]) open[i] = true;
        }
    }

    // раскладка: {размер клетки, x доски, y доски} относительно угла области
    private int[] geom(int w, int h) {
        int cell = Math.max(6, Math.min((w - 6) / cols, (h - HEAD - 6) / rows));
        return new int[]{cell, (w - cell * cols) / 2, HEAD + 2};
    }

    @Override
    protected void draw(DrawContext g, TextRenderer tr, int x, int y, int w, int h, int mx, int my) {
        int bw = (w - 8) / 3;
        button(g, tr, NAMES[diff], x + 2, y + 2, bw, 14, mx, my, false);
        button(g, tr, flagMode ? "Флаг: ДА" : "Флаг: нет", x + 4 + bw, y + 2, bw, 14, mx, my, flagMode);
        button(g, tr, "Заново", x + 6 + bw * 2, y + 2, bw, 14, mx, my, false);

        int flags = 0;
        for (boolean f : flag) if (f) flags++;
        long ms = !started ? 0 : (over ? endMs : System.currentTimeMillis()) - startMs;
        text(g, tr, "Мин: " + (mines - flags), x + 4, y + 18, 0xFFFFFFFF);
        String status = over ? (won ? "Победа! " : "Мина! ") + time(ms) : time(ms);
        text(g, tr, status, x + w - tr.getWidth(status) - 4, y + 18, over ? (won ? 0xFF4DD68C : 0xFFFF6B6B) : 0xFFC3CAE0);

        int[] gm = geom(w, h);
        int cell = gm[0], ox = x + gm[1], oy = y + gm[2];
        for (int j = 0; j < rows; j++) {
            for (int i = 0; i < cols; i++) {
                int idx = j * cols + i;
                int cx = ox + i * cell, cy = oy + j * cell;
                if (open[idx]) {
                    rect(g, cx, cy, cell - 1, cell - 1, mine[idx] ? 0xFFB3363A : 0xFF23262E);
                    if (mine[idx]) textC(g, tr, "*", cx, cy + (cell - 8) / 2, cell - 1, 0xFFFFFFFF);
                    else if (adj[idx] > 0) textC(g, tr, String.valueOf(adj[idx]), cx, cy + (cell - 8) / 2, cell - 1, NUM[adj[idx]]);
                } else {
                    rect(g, cx, cy, cell - 1, cell - 1, 0xFF4A4F5C);
                    rect(g, cx, cy, cell - 1, 1, 0x55FFFFFF);
                    rect(g, cx, cy, 1, cell - 1, 0x55FFFFFF);
                    if (flag[idx]) textC(g, tr, "F", cx, cy + (cell - 8) / 2, cell - 1, 0xFFFF6B6B);
                }
            }
        }
    }

    @Override
    public void click(int lx, int ly, int w, int h) {
        if (ly < HEAD - 8) {
            int bw = (w - 8) / 3;
            if (in(lx, ly, 2, 2, bw, 14)) {
                diff = (diff + 1) % 3;
                GameStore.set(id, "diff", diff);
                newGame();
            } else if (in(lx, ly, 4 + bw, 2, bw, 14)) flagMode = !flagMode;
            else if (in(lx, ly, 6 + bw * 2, 2, bw, 14)) newGame();
            return;
        }
        int[] gm = geom(w, h);
        int cell = gm[0];
        int i = (lx - gm[1]) / cell, j = (ly - gm[2]) / cell;
        if (lx < gm[1] || ly < gm[2] || i < 0 || j < 0 || i >= cols || j >= rows) return;
        if (over) {
            newGame();
            return;
        }
        int idx = j * cols + i;
        if (flagMode) {
            if (!open[idx]) flag[idx] = !flag[idx];
            return;
        }
        if (flag[idx] || open[idx]) return;
        if (!started) {
            started = true;
            startMs = System.currentTimeMillis();
            place(idx);
        }
        if (mine[idx]) {
            open[idx] = true;
            finish(false);
            return;
        }
        reveal(idx);
        if (openCount >= cols * rows - mines) finish(true);
    }

    /** Удержание клетки — поставить или снять флажок (независимо от режима «Флаг»). */
    @Override
    public void longPress(int lx, int ly, int w, int h) {
        if (over || ly < HEAD) return;
        int[] gm = geom(w, h);
        int cell = gm[0];
        int i = (lx - gm[1]) / cell, j = (ly - gm[2]) / cell;
        if (lx < gm[1] || ly < gm[2] || i < 0 || j < 0 || i >= cols || j >= rows) return;
        int idx = j * cols + i;
        if (!open[idx]) flag[idx] = !flag[idx];
    }

    @Override
    public List<String> statLines() {
        List<String> out = new ArrayList<>();
        long played = GameStore.get(id, "played"), wins = GameStore.get(id, "wins");
        out.add("Игр: " + played + "   Побед: " + wins + (played > 0 ? " (" + (wins * 100 / played) + "%)" : ""));
        for (int d = 0; d < 3; d++) {
            long best = GameStore.get(id, "best" + d);
            out.add(NAMES[d] + ": побед " + GameStore.get(id, "wins" + d) + " из " + GameStore.get(id, "played" + d)
                    + ", лучшее время " + (best > 0 ? time(best) : "—"));
        }
        return out;
    }

    @Override
    protected void onReset() {
        diff = 0;
        newGame();
    }
}
