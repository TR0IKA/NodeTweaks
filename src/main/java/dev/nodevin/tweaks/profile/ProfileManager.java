package dev.nodevin.tweaks.profile;

import dev.nodevin.tweaks.config.ConfigManager;
import dev.nodevin.tweaks.config.Settings;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.regex.Pattern;
import java.util.stream.Stream;

public final class ProfileManager {
    private static final Pattern VALID = Pattern.compile("[\\p{L}\\p{N} _\\-]{1,24}");

    private ProfileManager() {}

    public static boolean validName(String n) {
        return n != null && VALID.matcher(n.trim()).matches();
    }

    public static List<String> list() {
        List<String> out = new ArrayList<>();
        try (Stream<Path> s = Files.list(ConfigManager.profilesDir())) {
            s.map(p -> p.getFileName().toString())
                    .filter(n -> n.endsWith(".json"))
                    .map(n -> n.substring(0, n.length() - 5))
                    .forEach(out::add);
        } catch (IOException ignored) {
        }
        if (!out.contains(ConfigManager.activeProfile())) out.add(ConfigManager.activeProfile());
        Collections.sort(out, String.CASE_INSENSITIVE_ORDER);
        return out;
    }

    public static String active() {
        return ConfigManager.activeProfile();
    }

    /** Создаёт новый профиль как копию текущих настроек. */
    public static boolean create(String name) {
        name = name.trim();
        if (!validName(name) || list().contains(name)) return false;
        ConfigManager.saveNow();
        ConfigManager.writeProfile(name, copy(ConfigManager.get()));
        return true;
    }

    public static boolean rename(String old, String nw) {
        nw = nw.trim();
        if (!validName(nw) || list().contains(nw)) return false;
        ConfigManager.saveNow();
        try {
            Path from = ConfigManager.profilesDir().resolve(ConfigManager.fileName(old));
            Path to = ConfigManager.profilesDir().resolve(ConfigManager.fileName(nw));
            if (Files.exists(from)) Files.move(from, to);
            else ConfigManager.writeProfile(nw, ConfigManager.get());
        } catch (IOException e) {
            return false;
        }
        if (old.equals(active())) ConfigManager.setActive(nw, ConfigManager.get());
        return true;
    }

    public static boolean delete(String name) {
        List<String> all = list();
        if (all.size() <= 1) return false;
        try {
            Files.deleteIfExists(ConfigManager.profilesDir().resolve(ConfigManager.fileName(name)));
        } catch (IOException e) {
            return false;
        }
        if (name.equals(active())) {
            all.remove(name);
            switchTo(all.get(0));
        }
        return true;
    }

    public static void switchTo(String name) {
        if (name.equals(active())) return;
        ConfigManager.saveNow();
        ConfigManager.setActive(name, ConfigManager.readProfile(name));
    }

    public static String export() {
        return ConfigManager.toJson(ConfigManager.get());
    }

    /** Импорт JSON как новый профиль. */
    public static boolean importAs(String name, String json) {
        name = name.trim();
        if (!validName(name) || list().contains(name)) return false;
        Settings s = ConfigManager.parse(json);
        if (s == null) return false;
        ConfigManager.writeProfile(name, s);
        return true;
    }

    private static Settings copy(Settings s) {
        Settings c = ConfigManager.parse(ConfigManager.toJson(s));
        return c != null ? c : new Settings();
    }
}
