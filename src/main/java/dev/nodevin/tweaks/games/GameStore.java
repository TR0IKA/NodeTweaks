package dev.nodevin.tweaks.games;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import dev.nodevin.tweaks.NodeTweaks;
import net.fabricmc.loader.api.FabricLoader;

import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Статистика и прогресс игр. Хранится в отдельном файле config/nodetweaks/games.json,
 * поэтому не зависит от профилей и не пропадает при перезаходе в игру и при обновлении мода.
 */
public final class GameStore {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type TYPE = new TypeToken<Map<String, Map<String, Long>>>() {}.getType();

    private static Map<String, Map<String, Long>> data = new LinkedHashMap<>();
    private static boolean dirty;
    private static long dirtyAt;

    private GameStore() {}

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("nodetweaks").resolve("games.json");
    }

    public static void load() {
        Path p = file();
        if (!Files.exists(p)) return;
        try {
            Map<String, Map<String, Long>> d = GSON.fromJson(Files.readString(p, StandardCharsets.UTF_8), TYPE);
            if (d != null) data = d;
        } catch (Throwable t) {
            NodeTweaks.LOG.error("games.json повреждён, файл сохранён рядом как .broken", t);
            try {
                Files.move(p, p.resolveSibling("games.json.broken-" + System.currentTimeMillis()));
            } catch (Throwable ignored) {
            }
        }
    }

    private static Map<String, Long> of(String game) {
        return data.computeIfAbsent(game, k -> new LinkedHashMap<>());
    }

    private static void touch() {
        if (!dirty) dirtyAt = System.currentTimeMillis();
        dirty = true;
    }

    public static long get(String game, String key) {
        Long v = of(game).get(key);
        return v == null ? 0L : v;
    }

    public static void set(String game, String key, long v) {
        of(game).put(key, v);
        touch();
    }

    public static void add(String game, String key, long d) {
        set(game, key, get(game, key) + d);
    }

    /** Записать, если новое значение больше. */
    public static void max(String game, String key, long v) {
        if (v > get(game, key)) set(game, key, v);
    }

    /** Записать, если новое значение меньше (0 = «ещё нет рекорда»). */
    public static void minPositive(String game, String key, long v) {
        long cur = get(game, key);
        if (cur <= 0 || v < cur) set(game, key, v);
    }

    public static void reset(String game) {
        data.remove(game);
        touch();
    }

    public static void tick() {
        Games.tick();
        if (dirty && System.currentTimeMillis() - dirtyAt > 1500) saveNow();
    }

    public static void saveNow() {
        dirty = false;
        try {
            Path p = file();
            Files.createDirectories(p.getParent());
            Path tmp = p.resolveSibling("games.json.tmp");
            Files.writeString(tmp, GSON.toJson(data, TYPE), StandardCharsets.UTF_8);
            try {
                Files.move(tmp, p, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (Exception e) {
                Files.move(tmp, p, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (Throwable t) {
            NodeTweaks.LOG.error("Не удалось сохранить games.json", t);
        }
    }
}
