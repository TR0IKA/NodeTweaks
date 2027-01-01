package dev.nodevin.tweaks.gui;

import dev.nodevin.tweaks.util.Icons;
import dev.nodevin.tweaks.util.I18n;
import dev.nodevin.tweaks.config.ConfigManager;
import dev.nodevin.tweaks.config.Settings.AfkBlock;
import dev.nodevin.tweaks.config.Settings.StudioCfg;
import dev.nodevin.tweaks.config.Settings.Widget;
import dev.nodevin.tweaks.gui.Modals.Modal;
import dev.nodevin.tweaks.gui.components.Ui;
import dev.nodevin.tweaks.gui.components.Ui.R;
import dev.nodevin.tweaks.modules.Module;
import dev.nodevin.tweaks.modules.ModuleManager;
import dev.nodevin.tweaks.util.ImageStore;
import dev.nodevin.tweaks.util.ItemCatalog;
import dev.nodevin.tweaks.util.SettingsRegistry;
import dev.nodevin.tweaks.util.StudioActions;
import dev.nodevin.tweaks.util.StudioRenderer;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import net.minecraft.world.item.Item;

/** Окно настройки одного элемента Студии. */
public final class WidgetModal {
    private WidgetModal() {}

    public static String typeTitle(String type) {
        return switch (type) {
            case "SWITCH" -> "Переключатель";
            case "BUTTON" -> "Кнопка";
            case "SLIDER" -> "Ползунок";
            case "TEXT" -> "Текст";
            case "IMAGE" -> "Картинка";
            case "GAME" -> "Игра";
            default -> I18n.t("Линия");
        };
    }

    public static Widget copyOf(Widget a) {
        Widget b = new Widget();
        b.id = a.id;
        b.type = a.type;
        b.x = a.x;
        b.y = a.y;
        b.w = a.w;
        b.h = a.h;
        b.label = a.label;
        b.target = a.target;
        b.icon = a.icon;
        b.color = a.color;
        b.align = a.align;
        b.pixel = a.pixel;
        return b;
    }

    private static R centered(int sw, int sh, int w, int h) {
        w = Math.min(w, sw - 12);
        h = Math.min(h, sh - 12);
        return new R((sw - w) / 2, (sh - h) / 2, w, h);
    }

    public static Modal open(Widget src, boolean isNew, Consumer<Widget> onSave) {
        return new Modal() {
            final Widget w = copyOf(src);
            int mode; // 0 правка, 1 выбор цели, 2 выбор иконки
            int iconTab;
            String q = "";
            String err;
            final String key = "we" + System.identityHashCode(this);

            @Override
            public boolean draw(Ui ui, int sw, int sh) {
                R a = centered(sw, sh, 380, 300);
                ui.panel(a);
                if (mode == 1) return drawTarget(ui, a);
                if (mode == 2) return drawIcon(ui, a);
                return drawEdit(ui, a);
            }

            private boolean drawEdit(Ui ui, R a) {
                StudioCfg c = ConfigManager.get().studio;
                ui.text(ui.fit((isNew ? I18n.t("Новый элемент: ") : I18n.t("Элемент: ")) + typeTitle(w.type), a.w - 16), a.x + 8, a.y + 8, ThemeManager.accent());
                R vp = new R(a.x + 8, a.y + 24, a.w - 16, a.h - 24 - 30);
                ui.beginScroll(key, vp);

                boolean hasLabel = !w.type.equals("LINE") && !w.type.equals("IMAGE") && !w.type.equals("GAME");
                if (hasLabel) {
                    ui.text(w.type.equals("TEXT") ? I18n.t("Текст") : I18n.t("Подпись (пусто = название цели)"), ui.lx, ui.ly, ThemeManager.dim());
                    ui.space(11);
                    w.label = ui.textField(ui.row(18), w.label, I18n.t("Подпись"), 40);
                }
                if (w.type.equals("SWITCH") || w.type.equals("BUTTON") || w.type.equals("SLIDER") || w.type.equals("GAME")) {
                    R tr = ui.row(26);
                    ui.card(tr, false);
                    ui.text(ui.fit(StudioActions.targetName(w.target), tr.w - 100), tr.x + 6, tr.y + 9,
                            StudioActions.valid(w) ? ThemeManager.text() : 0xFFFFB86B);
                    if (ui.button(new R(tr.x2() - 90, tr.y + 4, 86, 18), w.target.isEmpty() ? (w.type.equals("GAME") ? I18n.t("Выбрать игру") : I18n.t("Выбрать цель")) : (w.type.equals("GAME") ? I18n.t("Сменить игру") : I18n.t("Сменить цель")), true)) {
                        mode = 1;
                    }
                }
                if (w.type.equals("TEXT")) {
                    String[] al = {"LEFT", "CENTER", "RIGHT"};
                    int idx = java.util.Arrays.asList(al).indexOf(w.align);
                    w.align = al[ui.segmented(new String[]{I18n.t("Слева"), I18n.t("По центру"), I18n.t("Справа")}, Math.max(0, idx))];
                }
                if (w.type.equals("SWITCH") || w.type.equals("BUTTON") || w.type.equals("IMAGE")) {
                    R ir = ui.row(26);
                    ui.card(ir, false);
                    StudioRenderer.drawIcon(ui.g, ir.x + 5, ir.y + 5, w.icon, 16);
                    String name = w.icon.isEmpty() ? I18n.t("Иконка не выбрана") : w.icon.startsWith("img:") ? I18n.t("Картинка: ") + w.icon.substring(4) : ItemCatalog.name(w.icon);
                    ui.text(ui.fit(name, ir.w - 150), ir.x + 28, ir.y + 9, ThemeManager.text());
                    R clr = new R(ir.x2() - 22, ir.y + 4, 18, 18);
                    if (!w.icon.isEmpty() && ui.button(clr, "×", false)) w.icon = "";
                    if (ui.button(new R(ir.x2() - 24 - 78, ir.y + 4, 76, 18), I18n.t("Иконка…"), true)) {
                        mode = 2;
                        q = "";
                    }
                }
                if (w.type.equals("IMAGE") && w.icon.startsWith("img:")) {
                    ui.title(I18n.t("Пикселизация"));
                    boolean pxOn = ui.toggle(I18n.t("Включить пикселизацию"), w.pixel > 0);
                    if (pxOn) w.pixel = ui.sliderInt(I18n.t("Размер пикселя"), Math.max(2, w.pixel), 2, 16, 1, " px");
                    else w.pixel = 0;
                }
                if (!w.type.equals("IMAGE") && !w.type.equals("GAME")) {
                    ui.text(I18n.t("Цвет"), ui.lx, ui.ly, ThemeManager.dim());
                    ui.space(11);
                    ui.flowBegin();
                    R def = ui.flow(54, 18);
                    if (ui.button(def, I18n.t("По умолч."), w.color < 0)) w.color = -1;
                    for (int col : ThemeManager.ACCENTS) {
                        R sw = ui.flow(22, 18);
                        if (ui.tapped(sw)) w.color = col;
                        ui.rrect(sw.x, sw.y, sw.w, sw.h, 3, w.color == col ? 0xFFFFFFFF : 0xFF000000);
                        ui.rrect(sw.x + 1, sw.y + 1, sw.w - 2, sw.h - 2, 3, 0xFF000000 | col);
                    }
                    ui.flowEnd();
                }
                ui.title(I18n.t("Положение и размер"));
                w.x = ui.sliderInt("X", Math.min(w.x, c.width - 4), 0, Math.max(1, c.width - 4), 1, " px");
                w.y = ui.sliderInt("Y", Math.min(w.y, c.height - 4), 0, Math.max(1, c.height - 4), 1, " px");
                w.w = ui.sliderInt(I18n.t("Ширина"), w.w, 8, Math.max(9, c.width), 1, " px");
                if (!w.type.equals("LINE")) w.h = ui.sliderInt(I18n.t("Высота"), w.h, 4, Math.max(5, c.height), 1, " px");
                ui.endScroll();

                int by = a.y2() - 24;
                if (err != null) ui.text(ui.fit(err, a.w - 16), a.x + 8, by - 11, 0xFFFF6B6B);
                R[] bs = new R(a.x + 8, by, a.w - 16, 18).cols(2, 6);
                boolean ok = ui.button(bs[0], I18n.t("Готово"), true);
                boolean cancel = ui.button(bs[1], I18n.t("Отмена"), false);
                if (ok) {
                    boolean needsTarget = w.type.equals("SWITCH") || w.type.equals("BUTTON") || w.type.equals("SLIDER") || w.type.equals("GAME");
                    if (needsTarget && !StudioActions.valid(w)) err = w.type.equals("GAME") ? I18n.t("Выберите игру") : I18n.t("Выберите, чем управляет этот элемент");
                    else {
                        onSave.accept(w);
                        ConfigManager.markDirty();
                        return true;
                    }
                }
                if (cancel) return true;
                return ui.tappedOutside(a);
            }

            private boolean drawTarget(Ui ui, R a) {
                ui.text(ui.fit(I18n.t("Что делает «") + typeTitle(w.type) + "»", a.w - 16), a.x + 8, a.y + 8, ThemeManager.accent());
                if (ui.button(new R(a.x2() - 62, a.y + 5, 54, 16), I18n.t("Назад"), false)) mode = 0;
                R vp = new R(a.x + 8, a.y + 24, a.w - 16, a.h - 32);
                ui.beginScroll(key + "t", vp);
                StudioCfg c = ConfigManager.get().studio;
                switch (w.type) {
                    case "SWITCH" -> {
                        ui.title(I18n.t("Модули мода"));
                        for (Module m : ModuleManager.all()) {
                            R r = ui.row(20);
                            boolean on = w.target.equals("module:" + m.id);
                            if (ui.tapped(r)) {
                                w.target = "module:" + m.id;
                                mode = 0;
                            }
                            card(ui, r, on);
                            ui.item(Icons.of(m.icon), r.x + 3, r.y + 2);
                            ui.text(ui.fit(m.name, r.w - 30), r.x + 24, r.y + 6, ThemeManager.text());
                        }
                        ui.title(I18n.t("AFK-действия"));
                        if (c.blocks.isEmpty()) ui.note(I18n.t("Создайте действия на вкладке «Действия»."));
                        for (AfkBlock b : c.blocks) {
                            R r = ui.row(20);
                            boolean on = w.target.equals("block:" + b.id);
                            if (ui.tapped(r)) {
                                w.target = "block:" + b.id;
                                if (w.label.isEmpty()) w.label = b.name;
                                mode = 0;
                            }
                            card(ui, r, on);
                            StudioRenderer.drawIcon(ui.g, r.x + 3, r.y + 2, b.icon, 16);
                            ui.text(ui.fit(b.name, r.w - 30), r.x + 24, r.y + 6, ThemeManager.text());
                        }
                    }
                    case "GAME" -> {
                        ui.title(I18n.t("Игры"));
                        for (dev.nodevin.tweaks.games.Game gm : dev.nodevin.tweaks.games.Games.ALL) {
                            R r = ui.row(20);
                            String t = "game:" + gm.id;
                            if (ui.tapped(r)) {
                                w.target = t;
                                mode = 0;
                            }
                            card(ui, r, w.target.equals(t));
                            ui.item(Icons.of(gm.icon), r.x + 3, r.y + 2);
                            ui.text(ui.fit(gm.name, r.w - 30), r.x + 24, r.y + 6, ThemeManager.text());
                        }
                    }
                    case "BUTTON" -> {
                        ui.title(I18n.t("Действия"));
                        String[] acts = {"action:panic", "action:preset", "action:menu", "action:studio", "action:close"};
                        for (String t : acts) {
                            R r = ui.row(20);
                            if (ui.tapped(r)) {
                                w.target = t;
                                mode = 0;
                            }
                            card(ui, r, w.target.equals(t));
                            ui.text(ui.fit(StudioActions.targetName(t), r.w - 12), r.x + 6, r.y + 6, ThemeManager.text());
                        }
                        ui.title(I18n.t("Выполнить AFK-действие один раз"));
                        for (AfkBlock b : c.blocks) {
                            R r = ui.row(20);
                            if (ui.tapped(r)) {
                                w.target = "block:" + b.id;
                                mode = 0;
                            }
                            card(ui, r, w.target.equals("block:" + b.id));
                            StudioRenderer.drawIcon(ui.g, r.x + 3, r.y + 2, b.icon, 16);
                            ui.text(ui.fit(b.name, r.w - 30), r.x + 24, r.y + 6, ThemeManager.text());
                        }
                    }
                    default -> {
                        ui.title(I18n.t("Настройки"));
                        for (SettingsRegistry.Entry e : SettingsRegistry.all()) {
                            String t = e.key.startsWith("blockint:") ? e.key : "setting:" + e.key;
                            R r = ui.row(20);
                            if (ui.tapped(r)) {
                                w.target = t;
                                mode = 0;
                            }
                            card(ui, r, w.target.equals(t));
                            ui.text(ui.fit(e.label, r.w - 12), r.x + 6, r.y + 6, ThemeManager.text());
                        }
                    }
                }
                ui.endScroll();
                return false;
            }

            private void card(Ui ui, R r, boolean on) {
                ui.card(r, ui.hovered(r));
                if (on) {
                    int ac = ThemeManager.accent();
                    ui.fill(r.x, r.y, r.w, 1, ac);
                    ui.fill(r.x, r.y2() - 1, r.w, 1, ac);
                    ui.fill(r.x, r.y, 1, r.h, ac);
                    ui.fill(r.x2() - 1, r.y, 1, r.h, ac);
                }
            }

            private boolean drawIcon(Ui ui, R a) {
                ui.text(I18n.t("Иконка"), a.x + 8, a.y + 8, ThemeManager.accent());
                if (ui.button(new R(a.x2() - 62, a.y + 5, 54, 16), I18n.t("Назад"), false)) mode = 0;
                iconTab = ui.segmented(new R(a.x + 8, a.y + 24, a.w - 16, 16), new String[]{I18n.t("Предметы Minecraft"), I18n.t("Мои картинки")}, iconTab);
                int top = a.y + 44;
                if (iconTab == 0) {
                    q = ui.textField(new R(a.x + 8, top, a.w - 16, 16), q, I18n.t("Поиск по названию…"), 32);
                    top += 20;
                }
                R vp = new R(a.x + 8, top, a.w - 16, a.y2() - top - 8);
                ui.beginScroll(key + "i" + iconTab, vp);
                if (iconTab == 0) {
                    ui.flowBegin();
                    String ql = q.toLowerCase(Locale.ROOT);
                    int shown = 0;
                    for (Item it : ItemCatalog.all()) {
                        String id = ItemCatalog.id(it);
                        String name = Icons.name(it);
                        if (!ql.isEmpty() && !name.toLowerCase(Locale.ROOT).contains(ql) && !id.contains(ql)) continue;
                        if (++shown > 220) break;
                        R c = ui.flow(22, 22);
                        if (ui.tapped(c)) {
                            w.icon = id;
                            mode = 0;
                        }
                        ui.card(c, ui.hovered(c));
                        ui.item(Icons.of(it), c.x + 3, c.y + 3);
                    }
                    ui.flowEnd();
                    if (shown > 220) ui.note(I18n.t("Показаны первые 220 — уточните поиск."));
                } else {
                    if (ui.button(ui.row(16), I18n.t("Обновить список"), false)) ImageStore.reload();
                    ui.note(I18n.t("Положите PNG/JPG в папку config/nodetweaks/images/ — картинка рисуется плавно, пикселизацию можно включить в настройках элемента."));
                    List<String> files = ImageStore.files();
                    if (files.isEmpty()) ui.note(I18n.t("Папка пока пуста."));
                    for (String f : files) {
                        R c = ui.row(22);
                        if (ui.tapped(c)) {
                            w.icon = "img:" + f;
                            mode = 0;
                        }
                        ui.card(c, ui.hovered(c));
                        ImageStore.draw(ui.g, c.x + 4, c.y + 3, f, 16);
                        ui.text(ui.fit(f, c.w - 30), c.x + 26, c.y + 7, ThemeManager.text());
                    }
                }
                ui.endScroll();
                return false;
            }
        };
    }
}
