package dev.nodevin.tweaks.util;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import javax.imageio.ImageIO;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Stream;

/**
 * Собственные картинки: положите PNG/JPG/GIF в config/nodetweaks/images/.
 * Картинка рисуется без текстур игры — сеткой цветных клеток. По умолчанию клетка = 1 пиксель интерфейса
 * (картинка выглядит плавно, без пикселизации). Пикселизация — отдельная функция: параметр pixel задаёт размер клетки.
 */
public final class ImageStore {
    /** Больше этого числа клеток по длинной стороне не строим — иначе рисование слишком тяжёлое. */
    private static final int[] CELLS = {64, 112, 160};
    private static final int[] MASK = {0xE0E0E0, 0xF0F0F0, 0xF8F8F8};
    private static final int MAX_SRC = 512;

    private static final class Src {
        int w, h;
        int[] argb;
    }

    private static final class Grid {
        int cols, rows, cell, dw, dh, offX, offY;
        int[] px;
        int[] rects = new int[0]; // x1, y1, x2, y2, цвет — склеенные прямоугольники
    }

    private static final Map<String, Src> SRC = new HashMap<>();
    private static final Map<String, Grid> GRID = new HashMap<>();
    private static final Src NO_SRC = new Src();

    private ImageStore() {}

    public static Path dir() {
        return FabricLoader.getInstance().getConfigDir().resolve("nodetweaks").resolve("images");
    }

    public static void init() {
        try {
            Files.createDirectories(dir());
        } catch (IOException ignored) {
        }
    }

    public static List<String> files() {
        List<String> out = new ArrayList<>();
        try (Stream<Path> s = Files.list(dir())) {
            s.map(p -> p.getFileName().toString()).filter(n -> {
                String l = n.toLowerCase(Locale.ROOT);
                return l.endsWith(".png") || l.endsWith(".jpg") || l.endsWith(".jpeg") || l.endsWith(".gif");
            }).forEach(out::add);
        } catch (Throwable ignored) {
        }
        Collections.sort(out, String.CASE_INSENSITIVE_ORDER);
        return out;
    }

    public static void reload() {
        SRC.clear();
        GRID.clear();
    }

    private static Src source(String name) {
        Src cached = SRC.get(name);
        if (cached != null) return cached;
        Src s = loadSource(name);
        SRC.put(name, s);
        return s;
    }

    private static Src loadSource(String name) {
        try {
            BufferedImage img = ImageIO.read(dir().resolve(name).toFile());
            if (img == null) return NO_SRC;
            int w = img.getWidth(), h = img.getHeight();
            if (Math.max(w, h) > MAX_SRC) {
                double k = MAX_SRC / (double) Math.max(w, h);
                int nw = Math.max(1, (int) Math.round(w * k)), nh = Math.max(1, (int) Math.round(h * k));
                BufferedImage small = new BufferedImage(nw, nh, BufferedImage.TYPE_INT_ARGB);
                java.awt.Graphics2D g2 = small.createGraphics();
                g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                g2.drawImage(img, 0, 0, nw, nh, null);
                g2.dispose();
                img = small;
                w = nw;
                h = nh;
            }
            Src s = new Src();
            s.w = w;
            s.h = h;
            s.argb = img.getRGB(0, 0, w, h, null, 0, w);
            return s;
        } catch (Throwable t) {
            return NO_SRC; // нет ImageIO в этой Java или файл битый
        }
    }

    private static Grid grid(String name, int w, int h, int pixel) {
        int q = Math.max(1, Math.min(3, dev.nodevin.tweaks.config.ConfigManager.get().tweaks.imageQuality));
        String key = name + "|" + w + "x" + h + "|" + pixel + "|" + q;
        Grid cached = GRID.get(key);
        if (cached != null) return cached;
        if (GRID.size() > 40) GRID.clear();
        Grid g = buildGrid(source(name), w, h, pixel, q);
        GRID.put(key, g);
        return g;
    }

    private static Grid buildGrid(Src s, int w, int h, int pixel, int q) {
        Grid g = new Grid();
        g.px = new int[0];
        if (s.argb == null || s.w <= 0 || s.h <= 0 || w < 1 || h < 1) return g;
        double scale = Math.min(w / (double) s.w, h / (double) s.h);
        int dw = Math.max(1, (int) Math.round(s.w * scale)), dh = Math.max(1, (int) Math.round(s.h * scale));
        int cell = Math.max(Math.max(1, pixel), (Math.max(dw, dh) + CELLS[q - 1] - 1) / CELLS[q - 1]);
        int cols = (dw + cell - 1) / cell, rows = (dh + cell - 1) / cell;
        int[] out = new int[cols * rows];
        for (int j = 0; j < rows; j++) {
            int y0 = j * cell * s.h / dh, y1 = Math.max(y0 + 1, Math.min(s.h, (j + 1) * cell * s.h / dh));
            for (int i = 0; i < cols; i++) {
                int x0 = i * cell * s.w / dw, x1 = Math.max(x0 + 1, Math.min(s.w, (i + 1) * cell * s.w / dw));
                long a = 0, r = 0, gr = 0, b = 0;
                int n = 0;
                for (int y = y0; y < y1 && y < s.h; y++) {
                    for (int x = x0; x < x1 && x < s.w; x++) {
                        int p = s.argb[y * s.w + x];
                        int al = p >>> 24;
                        a += al;
                        r += ((p >> 16) & 255) * al;
                        gr += ((p >> 8) & 255) * al;
                        b += (p & 255) * al;
                        n++;
                    }
                }
                if (n == 0 || a == 0) continue; // 0 = прозрачно
                int ar = (int) (a / n);
                int c = (ar << 24) | ((int) (r / a) << 16) | ((int) (gr / a) << 8) | (int) (b / a);
                c = (c & 0xFF000000) | (c & MASK[q - 1]); // слитнее цвета — больше одинаковых клеток, меньше рисования
                out[j * cols + i] = c;
            }
        }
        g.cols = cols;
        g.rows = rows;
        g.cell = cell;
        g.dw = dw;
        g.dh = dh;
        g.offX = (w - dw) / 2;
        g.offY = (h - dh) / 2;
        g.px = out;
        g.rects = merge(out, cols, rows, cell, dw, dh);
        return g;
    }

    /** Склеивает одинаковые соседние клетки в крупные прямоугольники: рисовать надо в разы меньше. */
    private static int[] merge(int[] px, int cols, int rows, int cell, int dw, int dh) {
        boolean[] used = new boolean[px.length];
        int[] r = new int[256];
        int n = 0;
        for (int j = 0; j < rows; j++) {
            for (int i = 0; i < cols; i++) {
                int idx = j * cols + i;
                if (used[idx]) continue;
                int c = px[idx];
                if ((c >>> 24) < 16) {
                    used[idx] = true;
                    continue;
                }
                int k = i + 1;
                while (k < cols && !used[j * cols + k] && px[j * cols + k] == c) k++;
                int m = j + 1;
                boolean ok = true;
                while (m < rows && ok) {
                    for (int x = i; x < k; x++) {
                        if (used[m * cols + x] || px[m * cols + x] != c) {
                            ok = false;
                            break;
                        }
                    }
                    if (ok) m++;
                }
                for (int y = j; y < m; y++) for (int x = i; x < k; x++) used[y * cols + x] = true;
                if (n + 5 > r.length) r = java.util.Arrays.copyOf(r, r.length * 2);
                r[n++] = i * cell;
                r[n++] = j * cell;
                r[n++] = Math.min(dw, k * cell);
                r[n++] = Math.min(dh, m * cell);
                r[n++] = c;
            }
        }
        return java.util.Arrays.copyOf(r, n);
    }

    /**
     * Рисует картинку в прямоугольник w×h с сохранением пропорций.
     * pixel = 0 — плавно, pixel ≥ 2 — пикселизация с клеткой pixel×pixel.
     * Возвращает false, если картинку прочитать не удалось.
     */
    public static boolean drawFit(GuiGraphicsExtractor g, int x, int y, int w, int h, String name, int pixel) {
        Grid gr = grid(name, w, h, pixel);
        if (gr.px.length == 0) return false;
        int ox = x + gr.offX, oy = y + gr.offY;
        int[] r = gr.rects;
        for (int i = 0; i < r.length; i += 5) g.fill(ox + r[i], oy + r[i + 1], ox + r[i + 2], oy + r[i + 3], r[i + 4]);
        return true;
    }

    /** Квадратная иконка size×size (плавно). */
    public static boolean draw(GuiGraphicsExtractor g, int x, int y, String name, int size) {
        return drawFit(g, x, y, size, size, name, 0);
    }
}
