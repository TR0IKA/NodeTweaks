package dev.nodevin.afk.util;

import dev.nodevin.afk.config.ConfigManager;
import dev.nodevin.afk.config.Settings.StudioCfg;
import dev.nodevin.afk.config.Settings.Widget;
import dev.nodevin.afk.gui.AfkWindowScreen;
import dev.nodevin.afk.gui.MainScreen;
import dev.nodevin.afk.gui.StudioScreen;
import dev.nodevin.afk.gui.WindowView;
import net.minecraft.client.MinecraftClient;
import org.lwjgl.glfw.GLFW;

/**
 * Плашка окна Anti-AFK поверх игры.
 *  • ПК: нажимается, пока открыт инвентарь (или любой экран с курсором).
 *  • Телефон: включите «Нажатие в игре» — тогда нажатие по плашке работает и без экрана.
 */
public final class OverlayInput {
    private static boolean prevDown;
    private static Widget dragSlider;

    private OverlayInput() {}

    public static boolean ownScreen(MinecraftClient mc) {
        return mc.currentScreen instanceof AfkWindowScreen || mc.currentScreen instanceof StudioScreen
                || mc.currentScreen instanceof MainScreen;
    }

    public static int[] origin(MinecraftClient mc, StudioCfg c) {
        int sw = mc.getWindow().getScaledWidth(), sh = mc.getWindow().getScaledHeight();
        return new int[]{4 + (sw - c.width - 8) * c.posX / 100, 4 + (sh - c.height - 8) * c.posY / 100};
    }

    public static int[] guiMouse(MinecraftClient mc) {
        double x = mc.mouse.getX() * mc.getWindow().getScaledWidth() / (double) mc.getWindow().getWidth();
        double y = mc.mouse.getY() * mc.getWindow().getScaledHeight() / (double) mc.getWindow().getHeight();
        return new int[]{(int) x, (int) y};
    }

    public static void tick(MinecraftClient mc) {
        if (mc.getWindow() == null || mc.player == null) return;
        StudioCfg c = ConfigManager.get().studio;
        boolean down = GLFW.glfwGetMouseButton(mc.getWindow().getHandle(), GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean edge = down && !prevDown;
        prevDown = down;
        if (!c.overlay || ownScreen(mc)) {
            dragSlider = null;
            return;
        }
        boolean inScreen = mc.currentScreen != null;
        boolean inGame = mc.currentScreen == null && c.mobileTap;
        if (!inScreen && !inGame) {
            dragSlider = null;
            return;
        }
        int[] o = origin(mc, c);
        int[] m = guiMouse(mc);
        if (edge && WindowView.inside(c, o[0], o[1], m[0], m[1])) {
            Widget w = WindowView.hit(c, o[0], o[1], m[0], m[1]);
            if (w == null) return;
            switch (w.type) {
                case "SWITCH" -> StudioActions.toggle(w);
                case "BUTTON" -> {
                    String r = StudioActions.press(w);
                    if ("menu".equals(r)) mc.setScreen(new MainScreen(null));
                    else if ("studio".equals(r)) mc.setScreen(new StudioScreen(null));
                }
                case "SLIDER" -> dragSlider = w;
                default -> {
                }
            }
        }
        if (!down) dragSlider = null;
        if (dragSlider != null) setFromMouse(dragSlider, o[0], m[0]);
    }

    public static void setFromMouse(Widget w, int ox, int mouseX) {
        var e = SettingsRegistry.find(w.target);
        if (e == null) return;
        float t = Math.max(0f, Math.min(1f, (mouseX - (ox + w.x)) / (float) w.w));
        StudioActions.set(w, e.min + t * (e.max - e.min));
    }
}
