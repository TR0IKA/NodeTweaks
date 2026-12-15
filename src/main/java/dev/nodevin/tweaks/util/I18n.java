package dev.nodevin.tweaks.util;

import dev.nodevin.tweaks.config.ConfigManager;
import net.minecraft.client.MinecraftClient;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Язык мода. Исходные тексты в коде русские; английские лежат в assets/nodetweaks/lang/en.tsv.
 * Язык берётся из настроек мода («Авто» = язык игры): русский, украинский, белорусский и казахский дают русский текст, остальные английский.
 */
public final class I18n {
    private static final Map<String, String> EN = new HashMap<>();
    private static boolean loaded;
    private static long checkedAt;
    private static boolean english;

    private I18n() {}

    private static void load() {
        loaded = true;
        try (InputStream in = I18n.class.getResourceAsStream("/assets/nodetweaks/lang/en.tsv")) {
            if (in == null) return;
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            String line;
            while ((line = r.readLine()) != null) {
                int tab = line.indexOf('\t');
                if (tab <= 0) continue;
                EN.put(unescape(line.substring(0, tab)), unescape(line.substring(tab + 1)));
            }
        } catch (Throwable ignored) {
        }
    }

    private static String unescape(String s) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < s.length()) {
                char n = s.charAt(++i);
                sb.append(n == 'n' ? '\n' : n == 't' ? '\t' : n);
            } else sb.append(c);
        }
        return sb.toString();
    }

    /** Нужен ли сейчас английский (проверяется не чаще раза в полсекунды). */
    public static boolean en() {
        long now = System.currentTimeMillis();
        if (now - checkedAt < 500) return english;
        checkedAt = now;
        String pref = "AUTO";
        try {
            var c = ConfigManager.get();
            if (c != null && c.language != null) pref = c.language;
        } catch (Throwable ignored) {
        }
        if ("EN".equals(pref)) english = true;
        else if ("RU".equals(pref)) english = false;
        else {
            String code = "ru_ru";
            try {
                MinecraftClient mc = MinecraftClient.getInstance();
                if (mc != null && mc.getLanguageManager() != null) code = mc.getLanguageManager().getLanguage();
            } catch (Throwable ignored) {
            }
            code = code == null ? "" : code.toLowerCase(Locale.ROOT);
            english = !(code.startsWith("ru") || code.startsWith("uk") || code.startsWith("be") || code.startsWith("kk"));
        }
        return english;
    }

    /** Переводит русскую строку на английский, если выбран английский. Неизвестные строки возвращаются как есть. */
    public static String t(String ru) {
        if (ru == null || ru.isEmpty() || !en()) return ru;
        if (!loaded) load();
        String v = EN.get(ru);
        return v == null ? ru : v;
    }
}
