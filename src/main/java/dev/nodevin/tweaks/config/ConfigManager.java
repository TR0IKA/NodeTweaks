package dev.nodevin.tweaks.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.nodevin.tweaks.NodeTweaks;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;

/** Загрузка/сохранение JSON. Активный профиль лежит в config/nodetweaks/profiles/&lt;имя&gt;.json. */
public final class ConfigManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path DIR = FabricLoader.getInstance().getConfigDir().resolve("nodetweaks");
    private static final Path PROFILES = DIR.resolve("profiles");
    private static final Path META = DIR.resolve("meta.json");

    private static class Meta {
        int version = 1;
        String activeProfile = "Default";
        java.util.Map<String, String> serverProfiles = new java.util.LinkedHashMap<>();
    }

    private static Settings current = new Settings();
    private static Meta meta = new Meta();
    private static volatile long dirtyAt = 0;

    private ConfigManager() {}

    public static Settings get() {
        return current;
    }

    public static String activeProfile() {
        return meta.activeProfile;
    }

    public static String serverProfile(String addr) {
        if (meta.serverProfiles == null) return null;
        return meta.serverProfiles.get(addr.toLowerCase(java.util.Locale.ROOT));
    }

    public static void bindServer(String addr, String profile) {
        if (meta.serverProfiles == null) meta.serverProfiles = new java.util.LinkedHashMap<>();
        if (profile == null) meta.serverProfiles.remove(addr.toLowerCase(java.util.Locale.ROOT));
        else meta.serverProfiles.put(addr.toLowerCase(java.util.Locale.ROOT), profile);
        writeMeta();
    }

    public static Path profilesDir() {
        return PROFILES;
    }

    // ------------------------------------------------------------ lifecycle

    public static void load() {
        try {
            Files.createDirectories(PROFILES);
        } catch (IOException e) {
            NodeTweaks.LOG.error("Не удалось создать папку конфигурации", e);
        }
        Meta m = readJson(META, Meta.class);
        if (m != null && m.activeProfile != null && !m.activeProfile.isBlank()) meta = m;
        current = readProfile(meta.activeProfile);
        if (current == null) current = new Settings();
        // Всегда пишем, чтобы файл появился и был актуальной версии.
        writeProfile(meta.activeProfile, current);
        writeMeta();
    }

    public static void markDirty() {
        dirtyAt = System.currentTimeMillis();
    }

    /** Вызывать каждый тик: автосохранение с задержкой, чтобы не писать файл на каждый кадр слайдера. */
    public static void tickSave() {
        long d = dirtyAt;
        if (d != 0 && System.currentTimeMillis() - d > 600) {
            saveNow();
        }
    }

    public static void saveNow() {
        dirtyAt = 0;
        writeProfile(meta.activeProfile, current);
    }

    /** Заменяет текущие настройки (используется при смене профиля). */
    public static void setActive(String name, Settings s) {
        meta.activeProfile = name;
        current = s;
        writeMeta();
        saveNow();
    }

    // ------------------------------------------------------------ profile io

    public static Settings readProfile(String name) {
        Path p = PROFILES.resolve(fileName(name));
        if (!Files.exists(p)) return new Settings();
        try {
            String json = Files.readString(p, StandardCharsets.UTF_8);
            Settings s = GSON.fromJson(json, Settings.class);
            if (s == null) throw new IllegalStateException("empty");
            s.migrate();
            s.sanitize();
            return s;
        } catch (Exception e) {
            NodeTweaks.LOG.error("Файл профиля повреждён: {} — создаю резервную копию и сбрасываю настройки", p, e);
            try {
                Files.move(p, PROFILES.resolve(fileName(name) + ".broken-" + System.currentTimeMillis()),
                        StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException ignored) {
            }
            return new Settings();
        }
    }

    public static void writeProfile(String name, Settings s) {
        writeJson(PROFILES.resolve(fileName(name)), s);
    }

    public static Settings parse(String json) {
        try {
            Settings s = GSON.fromJson(json, Settings.class);
            if (s == null) return null;
            s.migrate();
            s.sanitize();
            return s;
        } catch (Exception e) {
            return null;
        }
    }

    public static String toJson(Settings s) {
        return GSON.toJson(s);
    }

    public static String fileName(String profile) {
        return profile + ".json";
    }

    private static void writeMeta() {
        writeJson(META, meta);
    }

    private static <T> T readJson(Path p, Class<T> cls) {
        if (!Files.exists(p)) return null;
        try {
            return GSON.fromJson(Files.readString(p, StandardCharsets.UTF_8), cls);
        } catch (Exception e) {
            NodeTweaks.LOG.warn("Не удалось прочитать {}", p, e);
            return null;
        }
    }

    private static void writeJson(Path p, Object o) {
        try {
            Files.createDirectories(p.getParent());
            Path tmp = p.resolveSibling(p.getFileName() + ".tmp");
            Files.writeString(tmp, GSON.toJson(o), StandardCharsets.UTF_8);
            try {
                Files.move(tmp, p, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, p, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            NodeTweaks.LOG.error("Не удалось сохранить {}", p, e);
        }
    }
}
