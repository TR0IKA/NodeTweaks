package dev.nodevin.tweaks.gui;

import dev.nodevin.tweaks.util.I18n;
import dev.nodevin.tweaks.config.ConfigManager;
import dev.nodevin.tweaks.games.Game;
import dev.nodevin.tweaks.games.Games;
import dev.nodevin.tweaks.gui.components.Ui;
import dev.nodevin.tweaks.gui.components.Ui.R;

import java.util.ArrayList;
import java.util.List;

/** Страница «Игры»: выбор игры, сама игра, статистика и добавление в Студию. */
final class PagesGames {
    private PagesGames() {}

    static void games(Ui ui, MainScreen s) {
        List<Game> all = Games.ALL;
        if (s.gameIdx < 0 || s.gameIdx >= all.size()) s.gameIdx = 0;

        ui.title(I18n.t("Игры"));
        String[] names = new String[all.size()];
        for (int i = 0; i < names.length; i++) names[i] = all.get(i).name;
        int sel = ui.segmented(names, s.gameIdx);
        if (sel != s.gameIdx) {
            s.gameIdx = sel;
            s.confirmDelete = null;
        }
        Game gm = all.get(s.gameIdx);

        int aw = Math.min(ui.lw, gm.prefW);
        R row = ui.row(gm.prefH);
        R area = new R(row.x + (row.w - aw) / 2, row.y, aw, gm.prefH);
        gm.render(ui.g, ui.tr, area.x, area.y, area.w, area.h, ui.mx, ui.my);
        int[] hold = ui.holdAt(area, ConfigManager.get().flagHoldMs);
        if (hold != null) gm.longPress(hold[0] - area.x, hold[1] - area.y, area.w, area.h);
        int[] tap = ui.tapAt(area);
        if (tap != null) gm.click(tap[0] - area.x, tap[1] - area.y, area.w, area.h);

        ui.space(4);
        ui.title(I18n.t("Статистика"));
        List<String> lines = new ArrayList<>(gm.statLines());
        for (String l : lines) ui.label(l, ThemeManager.text());
        if (gm.id.equals("minesweeper")) {
            ui.space(4);
            ui.title(I18n.t("Настройки сапёра"));
            int hm = ConfigManager.get().flagHoldMs;
            int nh = ui.sliderInt(I18n.t("Удержание для флажка"), hm, 150, 1500, 50, I18n.t(" мс"));
            if (nh != hm) {
                ConfigManager.get().flagHoldMs = nh;
                ConfigManager.markDirty();
            }
            ui.note(I18n.t("Флажок: удержите клетку это время или включите режим «Флаг»."));
        }
        ui.note(I18n.t("Статистика и прогресс игр сохраняются в отдельный файл и не пропадают при перезаходе, смене профиля и обновлении мода."));

        ui.space(4);
        R[] b = ui.row(18).cols(2, 4);
        if (ui.button(b[0], I18n.t("Добавить в Студию"), true)) {
            Games.addToStudio(gm);
            s.flash("«" + gm.name + I18n.t("» добавлена в окно Студии. Окно открывается клавишей (по умолчанию Y)."));
        }
        String key = "game:" + gm.id;
        boolean confirm = key.equals(s.confirmDelete);
        if (ui.button(b[1], confirm ? I18n.t("Точно сбросить?") : I18n.t("Сбросить статистику"), false)) {
            if (confirm) {
                gm.resetStats();
                s.confirmDelete = null;
                s.flash(I18n.t("Статистика «") + gm.name + I18n.t("» сброшена"));
            } else s.confirmDelete = key;
        }
    }
}
