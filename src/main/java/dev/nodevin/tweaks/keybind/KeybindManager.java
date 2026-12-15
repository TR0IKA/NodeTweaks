package dev.nodevin.tweaks.keybind;

import dev.nodevin.tweaks.util.I18n;
import dev.nodevin.tweaks.config.ConfigManager;
import dev.nodevin.tweaks.gui.MainScreen;
import dev.nodevin.tweaks.modules.Module;
import dev.nodevin.tweaks.modules.ModuleManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.Map;

/**
 * Собственная система биндов: коды хранятся в конфиге/профиле и опрашиваются через GLFW.
 * Клавиша = GLFW key code, кнопка мыши = 1000 + номер кнопки, -1 = не назначено.
 */
public final class KeybindManager {
    public static final String MENU = "menu";
    public static final String PANIC = "panic";
    public static final int MOUSE_BASE = 1000;
    private static final Map<String, Boolean> PREV = new HashMap<>();

    private KeybindManager() {}

    public static void tick(MinecraftClient mc) {
        if (mc.getWindow() == null) return;
        long h = mc.getWindow().getHandle();
        for (Map.Entry<String, Integer> e : ConfigManager.get().binds.entrySet()) {
            int code = e.getValue();
            boolean now = code >= 0 && isDown(h, code);
            boolean was = PREV.getOrDefault(e.getKey(), false);
            PREV.put(e.getKey(), now);
            if (!now || was || mc.currentScreen != null) continue;
            if (MENU.equals(e.getKey())) {
                mc.setScreen(new MainScreen(null));
            } else if ("afkwindow".equals(e.getKey())) {
                mc.setScreen(new dev.nodevin.tweaks.gui.AfkWindowScreen(null));
            } else if (PANIC.equals(e.getKey())) {
                if (ModuleManager.activeCount() > 0) {
                    ModuleManager.stopAll();
                    dev.nodevin.tweaks.util.Notify.info(I18n.t("Аварийная остановка: все модули выключены"));
                }
            } else if (mc.player != null && dev.nodevin.tweaks.modules.ActionBinds.has(e.getKey())) {
                dev.nodevin.tweaks.modules.ActionBinds.run(e.getKey());
            } else if (mc.player != null) {
                Module m = ModuleManager.get(e.getKey());
                if (m != null) m.toggle();
            }
        }
    }

    private static boolean isDown(long window, int code) {
        if (code >= MOUSE_BASE) return GLFW.glfwGetMouseButton(window, code - MOUSE_BASE) == GLFW.GLFW_PRESS;
        return GLFW.glfwGetKey(window, code) == GLFW.GLFW_PRESS;
    }

    public static String keyName(int code) {
        if (code < 0) return I18n.t("не назначено");
        if (code >= MOUSE_BASE) return I18n.t("Мышь ") + (code - MOUSE_BASE + 1);
        try {
            return InputUtil.Type.KEYSYM.createFromCode(code).getLocalizedText().getString();
        } catch (Throwable t) {
            return I18n.t("Клавиша ") + code;
        }
    }

    public static String moduleTitle(String id) {
        if (MENU.equals(id)) return I18n.t("Главное меню");
        if (PANIC.equals(id)) return I18n.t("Аварийная остановка");
        if ("afkwindow".equals(id)) return I18n.t("Открыть окно Anti-AFK");
        if (dev.nodevin.tweaks.modules.ActionBinds.has(id)) return dev.nodevin.tweaks.modules.ActionBinds.title(id);
        Module m = ModuleManager.get(id);
        return m == null ? id : m.name;
    }

    /** Возвращает описание конфликта или null. Проверяет другие бинды мода и игровое управление. */
    public static String conflict(String id, int code) {
        if (code < 0) return null;
        for (Map.Entry<String, Integer> e : ConfigManager.get().binds.entrySet()) {
            if (!e.getKey().equals(id) && e.getValue() == code) return moduleTitle(e.getKey());
        }
        try {
            MinecraftClient mc = MinecraftClient.getInstance();
            InputUtil.Key key = code >= MOUSE_BASE
                    ? InputUtil.Type.MOUSE.createFromCode(code - MOUSE_BASE)
                    : InputUtil.Type.KEYSYM.createFromCode(code);
            String tk = key.getTranslationKey();
            for (KeyBinding kb : mc.options.allKeys) {
                if (tk.equals(kb.getBoundKeyTranslationKey())) return I18n.t("управление игры");
            }
        } catch (Throwable ignored) {
        }
        return null;
    }
}
