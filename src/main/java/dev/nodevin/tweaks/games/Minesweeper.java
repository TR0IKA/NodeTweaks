package dev.nodevin.tweaks.games;

import dev.nodevin.tweaks.util.I18n;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.Items;

/** Сапёр. Нажатие открывает клетку; кнопка «Флаг» переключает режим флажков (нужно для телефона). */
public final class Minesweeper extends Game {
    private static final int[][] DIFF = {{8, 8, 8}, {10, 10, 16}, {12, 12, 30}}; // колонки, строки, мины
    private static final String[] NAMES = {"Лёгкий", "Средний", "Сложный"};
    private static final int[] NUM = {0, 0xFF4DA3FF, 0xFF4DD68C, 0xFFFF6B6B, 0xFFA78BFA, 0xFFF59E0B, 0xFF2DD4BF, 0xFFFFFFFF, 0xFF9CA3AF};
    private static final int HEAD = 32;

    private final Random rng = new Random();
    private int diff, cols, rows, mines;
    private boolean[] mine, open, flag;
    private int[] adj;
    private long[] openAt, flagAt, unflagAt;
    private boolean started, over, won, flagMode;
    private long startMs, endMs;
    private int openCount, boom = -1;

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
        openAt = new long[n];
        flagAt = new long[n];
        unflagAt = new long[n];
        started = false;
        over = false;
        won = false;
        openCount = 0;
        boom = -1;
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

    /** Открывает клетку и «волной» соседние пустые: чем дальше от нажатия, тем позже клетка проявляется. */
    private void reveal(int start) {
        long now = System.currentTimeMillis();
        ArrayDeque<int[]> q = new ArrayDeque<>();
        q.add(new int[]{start, 0});
        while (!q.isEmpty()) {
            int[] e = q.poll();
            int i = e[0];
            if (open[i] || flag[i]) continue;
            open[i] = true;
            openCount++;
            openAt[i] = now + Math.min(e[1] * 40L, 700L);
            if (adj[i] != 0) continue;
            for (int dy = -1; dy <= 1; dy++)
                for (int dx = -1; dx <= 1; dx++) {
                    int xx = i % cols + dx, yy = i / cols + dy;
                    if (xx >= 0 && yy >= 0 && xx < cols && yy < rows && !open[yy * cols + xx]) q.add(new int[]{yy * cols + xx, e[1] + 1});
                }
        }
    }

    private void finish(boolean win, int at) {
        long now = System.currentTimeMillis();
        over = true;
        won = win;
        endMs = now;
        GameStore.add(id, "played", 1);
        GameStore.add(id, "played" + diff, 1);
        if (win) {
            GameStore.add(id, "wins", 1);
            GameStore.add(id, "wins" + diff, 1);
            GameStore.minPositive(id, "best" + diff, endMs - startMs);
            for (int i = 0; i < mine.length; i++) {
                if (mine[i] && !flag[i]) {
                    flag[i] = true;
                    flagAt[i] = now + (i % cols + i / cols) * 30L;
                }
            }
        } else {
            boom = at;
            for (int i = 0; i < mine.length; i++) {
                if (!mine[i]) continue;
                int dist = Math.abs(i % cols - at % cols) + Math.abs(i / cols - at / cols);
                open[i] = true;
                openAt[i] = i == at ? now : now + 150 + Math.min(dist * 45L, 800L);
            }
        }
    }

    private void toggleFlag(int idx) {
        if (open[idx] || over) return;
        flag[idx] = !flag[idx];
        if (flag[idx]) flagAt[idx] = System.currentTimeMillis();
        else unflagAt[idx] = System.currentTimeMillis();
    }

    // раскладка: {размер клетки, x доски, y доски} относительно угла области
    private int[] geom(int w, int h) {
        int cell = Math.max(7, Math.min((w - 10) / cols, (h - HEAD - 8) / rows));
        return new int[]{cell, (w - cell * cols) / 2, HEAD + 3};
    }

    private int cellAt(int lx, int ly, int w, int h) {
        int[] gm = geom(w, h);
        if (lx < gm[1] || ly < gm[2]) return -1;
        int i = (lx - gm[1]) / gm[0], j = (ly - gm[2]) / gm[0];
        return i >= cols || j >= rows ? -1 : j * cols + i;
    }

    // ------------------------------------------------------------------ рисование

    /** Флажок, нарисованный прямоугольниками: древко, красный вымпел и основание. */
    private static void drawFlag(GuiGraphicsExtractor g, int x, int y, int ts, float scale, int yoff) {
        if (scale <= 0.02f) return;
        float s = ts * scale;
        int cx = x + ts / 2;
        int bottom = y + ts / 2 + Math.round(s * 0.38f) + yoff;
        int poleW = Math.max(1, Math.round(s * 0.1f));
        int poleH = Math.max(3, Math.round(s * 0.74f));
        int top = bottom - poleH;
        int px = cx - Math.round(s * 0.14f);
        g.fill(px, top, px + poleW, bottom, 0xFFE9EDF5);
        int ph = Math.max(3, Math.round(s * 0.4f)), pw = Math.max(2, Math.round(s * 0.5f));
        for (int r = 0; r < ph; r++) {
            float f = 1f - Math.abs((r + 0.5f) / ph * 2f - 1f);
            int wr = Math.max(1, Math.round(pw * (0.2f + 0.8f * f)));
            g.fill(px + poleW, top + r, px + poleW + wr, top + r + 1, r < ph / 2 ? 0xFFFF5A5F : 0xFFD9363E);
        }
        int bw = Math.max(3, Math.round(s * 0.5f));
        g.fill(cx - bw / 2, bottom, cx + bw / 2 + 1, bottom + Math.max(1, Math.round(s * 0.1f)), 0xFFB8C0CF);
    }

    /** Мина: чёрный шар с шипами и бликом. */
    private static void drawMine(GuiGraphicsExtractor g, int cx, int cy, int r) {
        if (r < 2) return;
        circle(g, cx, cy, r, 0xFF0E1015);
        g.fill(cx - r - 2, cy, cx + r + 3, cy + 1, 0xFF0E1015);
        g.fill(cx, cy - r - 2, cx + 1, cy + r + 3, 0xFF0E1015);
        int d = r + 1;
        g.fill(cx - d, cy - d, cx - d + 1, cy - d + 1, 0xFF0E1015);
        g.fill(cx + d, cy - d, cx + d + 1, cy - d + 1, 0xFF0E1015);
        g.fill(cx - d, cy + d, cx - d + 1, cy + d + 1, 0xFF0E1015);
        g.fill(cx + d, cy + d, cx + d + 1, cy + d + 1, 0xFF0E1015);
        g.fill(cx - r / 2, cy - r / 2, cx - r / 2 + 1, cy - r / 2 + 1, 0xFFFFFFFF);
    }

    @Override
    protected void draw(GuiGraphicsExtractor g, Font tr, int x, int y, int w, int h, int mx, int my) {
        long now = System.currentTimeMillis();
        int bw = (w - 10) / 3;
        button(g, tr, NAMES[diff], x + 3, y + 3, bw, 15, mx, my, false);
        button(g, tr, flagMode ? I18n.t("Флаг: ДА") : I18n.t("Флаг: нет"), x + 5 + bw, y + 3, bw, 15, mx, my, flagMode);
        button(g, tr, I18n.t("Заново"), x + 7 + bw * 2, y + 3, bw, 15, mx, my, false);

        int flags = 0;
        for (boolean f : flag) if (f) flags++;
        drawMine(g, x + 9, y + 25, 3);
        text(g, tr, String.valueOf(mines - flags), x + 18, y + 22, 0xFFFFFFFF);
        long ms = !started ? 0 : (over ? endMs : now) - startMs;
        String status = over ? (won ? I18n.t("Победа! ") : I18n.t("Взрыв! ")) + time(ms) : time(ms);
        text(g, tr, status, x + w - tr.width(status) - 5, y + 22, over ? (won ? 0xFF4DD68C : 0xFFFF6B6B) : 0xFFC3CAE0);

        int[] gm = geom(w, h);
        int cell = gm[0], ox = x + gm[1], oy = y + gm[2];
        int gap = cell >= 12 ? 2 : 1, tile = cell - gap, rad = cell >= 12 ? 3 : 2;
        rrect(g, ox - 3, oy - 3, cell * cols + 6, cell * rows + 6, 4, 0x66000000);

        for (int j = 0; j < rows; j++) {
            for (int i = 0; i < cols; i++) {
                int idx = j * cols + i;
                int tx = ox + i * cell, ty = oy + j * cell;
                boolean shown = open[idx] && now >= openAt[idx];
                float p = shown ? clamp01((now - openAt[idx]) / 200f) : 0f;

                if (shown) {
                    int bg = mine[idx] ? (idx == boom ? 0xFFC0392B : 0xFF3A1F26) : 0xFF1A1E29;
                    rrect(g, tx, ty, tile, tile, rad, bg);
                    float flash = won ? winPulse(now, i, j) : 0f;
                    if (flash > 0f) rrect(g, tx, ty, tile, tile, rad, alpha(0xFF3DDC84, 0.55f * flash));
                }
                if (!shown || p < 1f) {
                    // закрытая плитка: при открытии сжимается и тает
                    float k = shown ? 1f - easeOut(p) : 1f;
                    int sz = Math.max(1, Math.round(tile * k));
                    int sx = tx + (tile - sz) / 2, sy = ty + (tile - sz) / 2;
                    boolean hov = !shown && !over && in(mx, my, tx, ty, cell, cell);
                    float fade = shown ? 1f - p : 1f;
                    int top = alpha(hov ? 0xFF7384A3 : 0xFF5E6B86, fade), bot = alpha(hov ? 0xFF4C5876 : 0xFF3F4960, fade);
                    rrectV(g, sx, sy, sz, sz, rad, top, bot);
                    if (sz > 5) g.fill(sx + 1, sy, sx + sz - 1, sy + 1, alpha(0x66FFFFFF, fade));
                }
                if (shown) {
                    if (mine[idx]) drawMine(g, tx + tile / 2, ty + tile / 2, Math.max(2, Math.round(tile * 0.24f * easeOutBack(p))));
                    else if (adj[idx] > 0 && p > 0.15f) textC(g, tr, String.valueOf(adj[idx]), tx, ty + (tile - 8) / 2 + 1, tile, alpha(NUM[adj[idx]], p));
                }
                if (!open[idx] || !shown) {
                    if (flag[idx] && !open[idx] && now >= flagAt[idx]) {
                        float t = (now - flagAt[idx]) / 280f;
                        drawFlag(g, tx, ty, tile, easeOutBack(t), Math.round((1f - easeOut(t * 1.4f)) * -tile * 0.5f));
                    } else if (!flag[idx] && !open[idx] && now - unflagAt[idx] < 140 && unflagAt[idx] > 0) {
                        drawFlag(g, tx, ty, tile, 1f - (now - unflagAt[idx]) / 140f, 0);
                    }
                }
            }
        }

        // взрыв: расходящееся кольцо и красная вспышка по полю
        if (over && !won && boom >= 0) {
            long age = now - endMs;
            if (age < 700) {
                float t = age / 700f;
                int bx = ox + (boom % cols) * cell + cell / 2, by = oy + (boom / cols) * cell + cell / 2;
                ring(g, bx, by, Math.max(2, Math.round(cell * (0.6f + 5f * easeOut(t)))), 2, alpha(0xFFFF8A3D, 1f - t));
                if (age < 350) rrect(g, ox - 3, oy - 3, cell * cols + 6, cell * rows + 6, 4, alpha(0x55FF3B30, 1f - age / 350f));
            }
        }
    }

    /** Зелёная волна по полю при победе. */
    private float winPulse(long now, int i, int j) {
        float t = (now - endMs - (i + j) * 45L) / 500f;
        return t < 0f || t > 1f ? 0f : (float) Math.sin(Math.PI * t);
    }

    @Override
    public void click(int lx, int ly, int w, int h) {
        if (ly < HEAD - 2) {
            int bw = (w - 10) / 3;
            if (in(lx, ly, 3, 3, bw, 15)) {
                diff = (diff + 1) % 3;
                GameStore.set(id, "diff", diff);
                newGame();
            } else if (in(lx, ly, 5 + bw, 3, bw, 15)) flagMode = !flagMode;
            else if (in(lx, ly, 7 + bw * 2, 3, bw, 15)) newGame();
            return;
        }
        int idx = cellAt(lx, ly, w, h);
        if (idx < 0) return;
        if (over) {
            newGame();
            return;
        }
        if (flagMode) {
            toggleFlag(idx);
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
            finish(false, idx);
            return;
        }
        reveal(idx);
        if (openCount >= cols * rows - mines) finish(true, idx);
    }

    /** Удержание клетки — поставить или снять флажок (независимо от режима «Флаг»). */
    @Override
    public void longPress(int lx, int ly, int w, int h) {
        if (over || ly < HEAD - 2) return;
        int idx = cellAt(lx, ly, w, h);
        if (idx >= 0) toggleFlag(idx);
    }

    @Override
    public List<String> statLines() {
        List<String> out = new ArrayList<>();
        long played = GameStore.get(id, "played"), wins = GameStore.get(id, "wins");
        out.add(I18n.t("Игр: ") + played + I18n.t("   Побед: ") + wins + (played > 0 ? " (" + (wins * 100 / played) + "%)" : ""));
        for (int d = 0; d < 3; d++) {
            long best = GameStore.get(id, "best" + d);
            out.add(NAMES[d] + I18n.t(": побед ") + GameStore.get(id, "wins" + d) + I18n.t(" из ") + GameStore.get(id, "played" + d)
                    + I18n.t(", лучшее время ") + (best > 0 ? time(best) : "—"));
        }
        return out;
    }

    @Override
    protected void onReset() {
        diff = 0;
        newGame();
    }
}
