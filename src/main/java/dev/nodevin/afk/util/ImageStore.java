package dev.nodevin.afk.util;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.DrawContext;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Stream;

/**
 * Собственные картинки для блоков Anti-AFK: положите PNG/JPG в config/nodevinafk/images/.
 * Картинка уменьшается до 16×16 и рисуется пикселями — без работы с текстурами игры.
 */
public final class ImageStore {
    public static final int SIZE = 16;
    private static final Map<String, int[]> CACHE = new HashMap<>();
    private static final int[] NONE = new int[0];

    private ImageStore() {}

    public static Path dir() {
        return FabricLoader.getInstance().getConfigDir().resolve("nodevinafk").resolve("images");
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
        CACHE.clear();
    }

    private static int[] load(String name) {
        try {
            BufferedImage img = ImageIO.read(dir().resolve(name).toFile());
            if (img == null) return NONE;
            int w = img.getWidth(), h = img.getHeight();
            int side = Math.min(w, h), ox = (w - side) / 2, oy = (h - side) / 2;
            int[] out = new int[SIZE * SIZE];
            for (int dy = 0; dy < SIZE; dy++) {
                for (int dx = 0; dx < SIZE; dx++) {
                    int x0 = ox + dx * side / SIZE, x1 = Math.max(x0 + 1, ox + (dx + 1) * side / SIZE);
                    int y0 = oy + dy * side / SIZE, y1 = Math.max(y0 + 1, oy + (dy + 1) * side / SIZE);
                    long a = 0, r = 0, g = 0, b = 0;
                    int n = 0;
                    for (int y = y0; y < y1 && y < h; y++)
                        for (int x = x0; x < x1 && x < w; x++) {
                            int px = img.getRGB(x, y);
                            int al = px >>> 24;
                            a += al;
                            r += ((px >> 16) & 255) * al;
                            g += ((px >> 8) & 255) * al;
                            b += (px & 255) * al;
                            n++;
                        }
                    if (n == 0 || a == 0) {
                        out[dy * SIZE + dx] = 0;
                        continue;
                    }
                    int ar = (int) (a / n);
                    out[dy * SIZE + dx] = (ar << 24) | ((int) (r / a) << 16) | ((int) (g / a) << 8) | (int) (b / a);
                }
            }
            return out;
        } catch (Throwable t) {
            return NONE; // нет ImageIO в этой Java или файл битый
        }
    }

    /** Рисует картинку size×size пикселей (кратно 16 выглядит лучше). Возвращает false, если не удалось. */
    public static boolean draw(DrawContext g, int x, int y, String name, int size) {
        int[] px = CACHE.computeIfAbsent(name, ImageStore::load);
        if (px.length == 0) return false;
        for (int j = 0; j < SIZE; j++)
            for (int i = 0; i < SIZE; i++) {
                int c = px[j * SIZE + i];
                if ((c >>> 24) < 16) continue;
                int x1 = x + i * size / SIZE, x2 = x + (i + 1) * size / SIZE;
                int y1 = y + j * size / SIZE, y2 = y + (j + 1) * size / SIZE;
                g.fill(x1, y1, Math.max(x2, x1 + 1), Math.max(y2, y1 + 1), c);
            }
        return true;
    }
}
