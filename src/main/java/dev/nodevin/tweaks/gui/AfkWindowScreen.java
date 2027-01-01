package dev.nodevin.tweaks.gui;

import dev.nodevin.tweaks.util.I18n;
import dev.nodevin.tweaks.config.ConfigManager;
import dev.nodevin.tweaks.config.Settings.StudioCfg;
import dev.nodevin.tweaks.config.Settings.Widget;
import dev.nodevin.tweaks.gui.components.Ui.R;
import dev.nodevin.tweaks.util.StudioActions;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

/** Окно Anti-AFK: только те переключатели, кнопки и настройки, которые вы собрали в Студии. */
public class AfkWindowScreen extends UiScreen {
    public AfkWindowScreen(Screen parent) {
        super("Anti-AFK", parent);
    }

    @Override
    protected boolean handleKey(int key) {
        if (key == ConfigManager.get().binds.getOrDefault("afkwindow", -1)) {
            onClose();
            return true;
        }
        return false;
    }

    private void act(String r) {
        if (r == null || minecraft == null) return;
        switch (r) {
            case "menu" -> minecraft.gui.setScreen(new MainScreen(null));
            case "studio" -> minecraft.gui.setScreen(new StudioScreen(null));
            case "close" -> onClose();
            default -> {
            }
        }
    }

    @Override
    protected void content(GuiGraphicsExtractor g, int mx, int my) {
        StudioCfg c = ConfigManager.get().studio;
        int ox = (width - c.width) / 2, oy = Math.max(6, (height - c.height) / 2 - 12);
        WindowView.draw(g, ui.tr, c, ox, oy, mx, my, null, false);

        for (Widget w : c.widgets) {
            R r = new R(ox + w.x, oy + w.y, w.w, w.h);
            switch (w.type) {
                case "SWITCH" -> {
                    if (ui.tapped(r)) StudioActions.toggle(w);
                }
                case "BUTTON" -> {
                    if (ui.tapped(r)) act(StudioActions.press(w));
                }
                case "SLIDER" -> {
                    boolean drag = ui.dragging(r, ("sl" + w.id).hashCode());
                    boolean tap = ui.tapped(r);
                    if (drag || tap) StudioActions.setFromMouse(w, ox, mx);
                }
                case "GAME" -> {
                    var gm = dev.nodevin.tweaks.games.Games.byTarget(w.target);
                    int[] hd = gm == null ? null : ui.holdAt(r, dev.nodevin.tweaks.config.ConfigManager.get().flagHoldMs);
                    if (hd != null) gm.longPress(hd[0] - r.x, hd[1] - r.y, r.w, r.h);
                    int[] t = gm == null ? null : ui.tapAt(r);
                    if (t != null) gm.click(t[0] - r.x, t[1] - r.y, r.w, r.h);
                }
                default -> {
                }
            }
        }

        // служебные кнопки под окном
        int bw = 74, gap = 4, total = bw * 3 + gap * 2;
        int bx = (width - total) / 2, by = Math.min(height - 24, oy + c.height + 8);
        if (ui.button(new R(bx, by, bw, 16), I18n.t("Студия"), false)) minecraft.gui.setScreen(new StudioScreen(this));
        if (ui.button(new R(bx + bw + gap, by, bw, 16), I18n.t("Меню мода"), false)) minecraft.gui.setScreen(new MainScreen(null));
        if (ui.button(new R(bx + (bw + gap) * 2, by, bw, 16), I18n.t("Закрыть"), true)) onClose();
    }
}
