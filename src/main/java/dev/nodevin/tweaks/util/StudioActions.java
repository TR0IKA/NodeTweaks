package dev.nodevin.tweaks.util;

import dev.nodevin.tweaks.util.I18n;
import dev.nodevin.tweaks.config.ConfigManager;
import dev.nodevin.tweaks.config.Settings.AfkBlock;
import dev.nodevin.tweaks.config.Settings.Widget;
import dev.nodevin.tweaks.modules.AntiAfkStudio;
import dev.nodevin.tweaks.modules.Module;
import dev.nodevin.tweaks.modules.ModuleManager;

/** Что делают элементы окна Anti-AFK. */
public final class StudioActions {
    private StudioActions() {}

    public static AfkBlock block(String id) {
        for (AfkBlock b : ConfigManager.get().studio.blocks) if (b.id.equals(id)) return b;
        return null;
    }

    public static boolean isOn(Widget w) {
        String t = w.target;
        if (t.startsWith("module:")) {
            Module m = ModuleManager.get(t.substring(7));
            return m != null && m.isEnabled();
        }
        if (t.startsWith("block:")) {
            AfkBlock b = block(t.substring(6));
            Module master = ModuleManager.get("antiafk");
            return b != null && b.enabled && master != null && master.isEnabled();
        }
        return false;
    }

    public static boolean valid(Widget w) {
        String t = w.target;
        if (t.startsWith("module:")) return ModuleManager.get(t.substring(7)) != null;
        if (t.startsWith("block:")) return block(t.substring(6)) != null;
        if (t.startsWith("setting:") || t.startsWith("blockint:")) return SettingsRegistry.find(t) != null;
        if (t.startsWith("game:")) return dev.nodevin.tweaks.games.Games.byTarget(t) != null;
        return t.startsWith("action:");
    }

    public static void toggle(Widget w) {
        String t = w.target;
        if (t.startsWith("module:")) {
            Module m = ModuleManager.get(t.substring(7));
            if (m != null) m.toggle();
        } else if (t.startsWith("block:")) {
            AfkBlock b = block(t.substring(6));
            Module master = ModuleManager.get("antiafk");
            if (b == null || master == null) return;
            // включение блока запускает и сам движок Anti-AFK
            if (b.enabled && master.isEnabled()) {
                b.enabled = false;
            } else {
                b.enabled = true;
                if (!master.isEnabled()) master.setEnabled(true);
            }
            ConfigManager.markDirty();
        }
    }

    /** Нажатие кнопки. Возвращает "menu", "studio", "close", если это должен обработать экран. */
    public static String press(Widget w) {
        String t = w.target;
        if (t.equals("action:panic")) {
            ModuleManager.stopAll();
            Notify.info(I18n.t("Аварийная остановка: все модули выключены"));
        } else if (t.equals("action:preset")) {
            for (Module m : ModuleManager.all()) m.setEnabled(ConfigManager.get().presetModules.contains(m.id));
        } else if (t.equals("action:menu")) return "menu";
        else if (t.equals("action:studio")) return "studio";
        else if (t.equals("action:close")) return "close";
        else if (t.startsWith("block:")) {
            AfkBlock b = block(t.substring(6));
            if (b != null) AntiAfkStudio.runNow(b);
        }
        return null;
    }

    public static float get(Widget w) {
        SettingsRegistry.Entry e = SettingsRegistry.find(w.target);
        return e == null ? 0 : e.get.get();
    }

    public static void set(Widget w, float v) {
        SettingsRegistry.Entry e = SettingsRegistry.find(w.target);
        if (e == null) return;
        v = Math.max(e.min, Math.min(e.max, Math.round(v / e.step) * e.step));
        e.set.accept(v);
        ConfigManager.markDirty();
    }

    public static String valueText(Widget w) {
        SettingsRegistry.Entry e = SettingsRegistry.find(w.target);
        if (e == null) return "?";
        float v = e.get.get();
        String num = e.step < 1 ? String.format("%.1f", v) : String.valueOf(Math.round(v));
        return num + e.suffix;
    }

    /** Человекочитаемое имя цели для редактора. */
    public static String targetName(String t) {
        if (t == null || t.isEmpty()) return I18n.t("не выбрано");
        if (t.startsWith("module:")) {
            Module m = ModuleManager.get(t.substring(7));
            return m == null ? I18n.t("(нет модуля)") : I18n.t("Модуль: ") + m.name;
        }
        if (t.startsWith("block:")) {
            AfkBlock b = block(t.substring(6));
            return b == null ? I18n.t("(блок удалён)") : I18n.t("AFK-действие: ") + b.name;
        }
        if (t.startsWith("setting:") || t.startsWith("blockint:")) {
            SettingsRegistry.Entry e = SettingsRegistry.find(t);
            return e == null ? I18n.t("(нет настройки)") : e.label;
        }
        if (t.startsWith("game:")) {
            var gm = dev.nodevin.tweaks.games.Games.byTarget(t);
            return gm == null ? I18n.t("(нет игры)") : I18n.t("Игра: ") + gm.name;
        }
        return switch (t) {
            case "action:panic" -> "Аварийная остановка";
            case "action:preset" -> "Запустить пресет";
            case "action:menu" -> "Открыть меню мода";
            case "action:studio" -> "Открыть Студию";
            case "action:close" -> "Закрыть окно";
            default -> t;
        };
    }

    /** Ползунок окна: задать значение по положению мыши. */
    public static void setFromMouse(Widget w, int ox, int mouseX) {
        SettingsRegistry.Entry e = SettingsRegistry.find(w.target);
        if (e == null) return;
        float t = Math.max(0f, Math.min(1f, (mouseX - (ox + w.x)) / (float) w.w));
        set(w, e.min + t * (e.max - e.min));
    }
}
