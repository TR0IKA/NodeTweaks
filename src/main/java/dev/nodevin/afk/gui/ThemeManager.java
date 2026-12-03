package dev.nodevin.afk.gui;

import dev.nodevin.afk.config.ConfigManager;

public final class ThemeManager {
    public enum Kind {
        MINIMALISM("Minimalism"), GLASS("Glassmorphism"), MINECRAFT("Minecraft");
        public final String title;

        Kind(String t) {
            title = t;
        }
    }

    public static final int[] ACCENTS = {0xE5484D, 0x3B82F6, 0xF5C518, 0x3DD68C, 0x8B5CF6, 0x2DD4BF, 0xFFFFFF};
    public static final String[] ACCENT_NAMES = {"Красный", "Синий", "Жёлтый", "Зелёный", "Фиолетовый", "Бирюзовый", "Белый"};

    private ThemeManager() {}

    public static Kind kind() {
        try {
            return Kind.valueOf(ConfigManager.get().theme);
        } catch (Exception e) {
            return Kind.MINIMALISM;
        }
    }

    public static void set(Kind k) {
        ConfigManager.get().theme = k.name();
        ConfigManager.markDirty();
    }

    public static boolean usesAccent() {
        return kind() != Kind.MINECRAFT;
    }

    public static int accent() {
        if (kind() == Kind.MINECRAFT) return 0xFF5DB33A;
        return 0xFF000000 | (ConfigManager.get().accent & 0xFFFFFF);
    }

    /** Цвет текста поверх акцентной заливки (чтобы белый/жёлтый акцент оставался читаемым). */
    public static int onAccent() {
        int c = accent();
        int lum = (((c >> 16) & 255) * 299 + ((c >> 8) & 255) * 587 + (c & 255) * 114) / 1000;
        return lum > 150 ? 0xFF101012 : 0xFFFFFFFF;
    }

    public static int panel() {
        return switch (kind()) {
            case MINIMALISM -> 0xFF141416;
            case GLASS -> 0x26FFFFFF;
            case MINECRAFT -> 0xFF3B3B3B;
        };
    }

    public static int card() {
        return switch (kind()) {
            case MINIMALISM -> 0xFF1B1B1F;
            case GLASS -> 0x30FFFFFF;
            case MINECRAFT -> 0xFF484848;
        };
    }

    public static int field() {
        return switch (kind()) {
            case MINIMALISM -> 0xFF0E0E10;
            case GLASS -> 0x40000000;
            case MINECRAFT -> 0xFF101010;
        };
    }

    public static int border() {
        return switch (kind()) {
            case MINIMALISM -> 0xFF2A2A30;
            case GLASS -> 0x48FFFFFF;
            case MINECRAFT -> 0xFF000000;
        };
    }

    public static int text() {
        return kind() == Kind.MINIMALISM ? 0xFFEDEDF0 : 0xFFFFFFFF;
    }

    public static int dim() {
        return switch (kind()) {
            case MINIMALISM -> 0xFF8E8E98;
            case GLASS -> 0xFFC3CAE0;
            case MINECRAFT -> 0xFFAAAAAA;
        };
    }

    public static boolean shadow() {
        return kind() != Kind.MINIMALISM;
    }

    public static int radius() {
        return switch (kind()) {
            case MINIMALISM -> 3;
            case GLASS -> 5;
            case MINECRAFT -> 0;
        };
    }
}
