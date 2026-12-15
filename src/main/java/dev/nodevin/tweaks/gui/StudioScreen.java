package dev.nodevin.tweaks.gui;

import dev.nodevin.tweaks.util.I18n;
import dev.nodevin.tweaks.config.ConfigManager;
import dev.nodevin.tweaks.config.Settings.AfkBlock;
import dev.nodevin.tweaks.config.Settings.StudioCfg;
import dev.nodevin.tweaks.config.Settings.Widget;
import dev.nodevin.tweaks.gui.components.Ui.R;
import dev.nodevin.tweaks.modules.AntiAfkStudio;
import dev.nodevin.tweaks.modules.ModuleManager;
import dev.nodevin.tweaks.util.StudioRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.util.math.MathHelper;

/**
 * Студия Anti-AFK — редактор окна. Макет: добавляйте элементы, тяните их пальцем/мышью, тяните правый нижний угол
 * выбранного элемента, чтобы менять размер. «Действия» — что умеет Anti-AFK. «Окно» — вид. Само окно открывается клавишей.
 */
public class StudioScreen extends UiScreen {
    private int tab = 0;
    private String selectedId;

    public StudioScreen(Screen parent) {
        super("Anti-AFK Studio", parent);
    }

    private StudioCfg cfg() {
        return ConfigManager.get().studio;
    }

    private Widget selected() {
        if (selectedId == null) return null;
        for (Widget w : cfg().widgets) if (w.id.equals(selectedId)) return w;
        return null;
    }

    @Override
    protected void content(DrawContext g, int mx, int my) {
        int ww = Math.min(width - 10, 620), wh = Math.min(height - 10, 360);
        R win = new R((width - ww) / 2, (height - wh) / 2, ww, wh);
        ui.shadow(win);
        ui.panel(win);

        ui.text("Anti-AFK Studio", win.x + 8, win.y + 7, ThemeManager.accent());
        R close = new R(win.x2() - 22, win.y + 4, 16, 16);
        if (ui.button(close, "×", false)) close();
        R open = new R(win.x2() - 22 - 76, win.y + 4, 72, 16);
        if (ui.button(open, I18n.t("Окно"), true) && client != null) client.setScreen(new AfkWindowScreen(this));

        R tabs = new R(win.x + 8, win.y + 24, win.w - 16, 16);
        tab = ui.segmented(tabs, new String[]{I18n.t("Макет"), I18n.t("Действия"), I18n.t("Окно")}, tab);

        R vp = new R(win.x + 8, win.y + 44, win.w - 16, win.h - 50);
        ui.beginPage(60 + tab);
        ui.beginScroll("studio" + tab, vp);
        switch (tab) {
            case 0 -> layout();
            case 1 -> actions();
            default -> windowTab();
        }
        ui.space(6);
        ui.endScroll();
    }

    // ------------------------------------------------------------------ МАКЕТ

    private Widget make(String type) {
        StudioCfg c = cfg();
        Widget w = new Widget();
        w.type = type;
        int y = 8;
        for (Widget o : c.widgets) y = Math.max(y, o.y + o.h + 4);
        w.x = 8;
        w.y = Math.min(y, Math.max(8, c.height - 24));
        int full = Math.max(40, c.width - 16);
        switch (type) {
            case "SWITCH" -> {
                w.w = full;
                w.h = 18;
            }
            case "BUTTON" -> {
                w.w = Math.min(full, 110);
                w.h = 20;
            }
            case "SLIDER" -> {
                w.w = full;
                w.h = 22;
            }
            case "TEXT" -> {
                w.w = full;
                w.h = 12;
                w.label = I18n.t("Текст");
            }
            case "GAME" -> {
                w.w = 150;
                w.h = 150;
            }
            case "IMAGE" -> {
                w.w = 32;
                w.h = 32;
                w.icon = "minecraft:clock";
            }
            default -> {
                w.w = full;
                w.h = 6;
            }
        }
        return w;
    }

    private void add(String type) {
        Widget nw = make(type);
        modal = WidgetModal.open(nw, true, saved -> {
            if ("GAME".equals(saved.type)) dev.nodevin.tweaks.games.Games.place(saved);
            cfg().widgets.add(saved);
            selectedId = saved.id;
        });
    }

    private void layout() {
        StudioCfg c = cfg();
        ui.note(I18n.t("Нажмите на элемент в окне, чтобы выбрать. Тяните — переместить. Тяните белый уголок — изменить размер."));
        String[][] pal = {{"SWITCH", I18n.t("+ Переключатель")}, {"BUTTON", I18n.t("+ Кнопка")}, {"SLIDER", I18n.t("+ Ползунок")},
                {"TEXT", I18n.t("+ Текст")}, {"IMAGE", I18n.t("+ Картинка")}, {"LINE", I18n.t("+ Линия")}, {"GAME", I18n.t("+ Игра")}};
        ui.flowBegin();
        for (String[] p : pal) {
            R b = ui.flow(Math.max(70, Math.min(96, (ui.lw - 6) / 3)), 16);
            if (ui.button(b, p[1], false)) add(p[0]);
        }
        ui.flowEnd();

        Widget sel = selected();
        if (sel != null) {
            ui.label(I18n.t("Выбрано: ") + WidgetModal.typeTitle(sel.type) + (sel.label.isEmpty() ? "" : " «" + sel.label + "»"), ThemeManager.text());
            R[] t = ui.row(16).cols(5, 2);
            if (ui.button(t[0], I18n.t("Изменить"), true)) {
                int idx = c.widgets.indexOf(sel);
                modal = WidgetModal.open(sel, false, saved -> {
                    int i = cfg().widgets.indexOf(sel);
                    if (i >= 0) cfg().widgets.set(i, saved);
                });
            }
            if (ui.button(t[1], I18n.t("Дубль"), false)) {
                Widget d = WidgetModal.copyOf(sel);
                d.id = java.util.UUID.randomUUID().toString().substring(0, 8);
                d.x = Math.min(d.x + 8, Math.max(0, c.width - d.w));
                d.y = Math.min(d.y + 8, Math.max(0, c.height - d.h));
                c.widgets.add(d);
                selectedId = d.id;
                ConfigManager.markDirty();
            }
            if (ui.button(t[2], I18n.t("Удалить"), false)) {
                c.widgets.remove(sel);
                selectedId = null;
                ConfigManager.markDirty();
            }
            int i = c.widgets.indexOf(sel);
            if (ui.button(t[3], I18n.t("Выше"), false) && i >= 0 && i < c.widgets.size() - 1) {
                c.widgets.remove(i);
                c.widgets.add(i + 1, sel);
                ConfigManager.markDirty();
            }
            if (ui.button(t[4], I18n.t("Ниже"), false) && i > 0) {
                c.widgets.remove(i);
                c.widgets.add(i - 1, sel);
                ConfigManager.markDirty();
            }
        }

        // холст: окно в натуральную величину на «шахматном» фоне, чтобы было видно прозрачность
        R cv = ui.row(c.height + 12);
        int ox = cv.x + Math.max(2, (cv.w - c.width) / 2), oy = cv.y + 6;
        for (int yy = 0; yy < cv.h; yy += 8)
            for (int xx = 0; xx < cv.w; xx += 8)
                ui.fill(cv.x + xx, cv.y + yy, Math.min(8, cv.w - xx), Math.min(8, cv.h - yy), (((xx + yy) >> 3) & 1) == 0 ? 0xFF26282E : 0xFF2F3138);
        WindowView.draw(ui.g, ui.tr, c, ox, oy, ui.mx, ui.my, selectedId, true);

        // перетаскивание: сначала уголок выбранного, потом тела сверху вниз
        if (sel != null) {
            R grip = new R(ox + sel.x + sel.w - 6, oy + sel.y + sel.h - 6, 12, 12);
            if (ui.dragging(grip, ("rs" + sel.id).hashCode())) {
                sel.w = MathHelper.clamp(sel.w + ui.dragDX, 8, Math.max(8, c.width - sel.x));
                sel.h = MathHelper.clamp(sel.h + ui.dragDY, 4, Math.max(4, c.height - sel.y));
                ConfigManager.markDirty();
            }
        }
        for (int i = c.widgets.size() - 1; i >= 0; i--) {
            Widget w = c.widgets.get(i);
            R body = new R(ox + w.x, oy + w.y, w.w, w.h);
            if (ui.dragging(body, ("mv" + w.id).hashCode())) {
                selectedId = w.id;
                w.x = MathHelper.clamp(w.x + ui.dragDX, 0, Math.max(0, c.width - w.w));
                w.y = MathHelper.clamp(w.y + ui.dragDY, 0, Math.max(0, c.height - w.h));
                ConfigManager.markDirty();
            }
        }
        ui.note(I18n.t("Размер окна, цвета и стиль — на вкладке «Окно»."));
    }

    // ------------------------------------------------------------------ ДЕЙСТВИЯ

    private void actions() {
        StudioCfg c = cfg();
        dev.nodevin.tweaks.gui.Pages.moduleToggle(ui, ModuleManager.get("antiafk"));
        ui.note(I18n.t("Здесь создаются AFK-действия: что делать и как часто. Затем на вкладке «Макет» добавьте для них переключатели и ползунки."));
        if (ui.button(ui.row(18), I18n.t("+ Добавить действие"), true)) {
            AfkBlock nb = new AfkBlock();
            nb.name = I18n.t("Новое действие");
            nb.type = "SWING";
            nb.icon = "minecraft:feather";
            modal = Modals.blockEditor(nb, true, b -> {
                c.blocks.add(b);
                // сразу кладём переключатель в окно
                Widget w = make("SWITCH");
                w.label = b.name;
                w.target = "block:" + b.id;
                c.widgets.add(w);
            });
        }
        ui.space(2);
        int remove = -1, up = -1, down = -1;
        for (int i = 0; i < c.blocks.size(); i++) {
            AfkBlock b = c.blocks.get(i);
            R r = ui.row(42);
            ui.card(r, false);
            StudioRenderer.drawIcon(ui.g, r.x + 5, r.y + 4, b.icon, 16);
            ui.text(ui.fit(b.name, r.w - 80), r.x + 27, r.y + 4, ThemeManager.text());
            ui.text(ui.fit(AntiAfkStudio.typeName(b.type) + " · " + (b.intervalMs / 1000) + I18n.t(" с"), r.w - 80), r.x + 27, r.y + 14, ThemeManager.dim());
            R sw = new R(r.x2() - 34, r.y + 6, 30, 12);
            if (ui.tapped(sw)) {
                b.enabled = !b.enabled;
                ConfigManager.markDirty();
            }
            ui.drawSwitch(sw, ui.anim(("blk" + b.id).hashCode(), b.enabled ? 1 : 0));
            R[] bt = new R(r.x + 4, r.y + 24, r.w - 8, 15).cols(4, 3);
            if (ui.button(bt[0], I18n.t("Вверх"), false) && i > 0) up = i;
            if (ui.button(bt[1], I18n.t("Вниз"), false) && i < c.blocks.size() - 1) down = i;
            final int idx = i;
            if (ui.button(bt[2], I18n.t("Изменить"), true)) {
                modal = Modals.blockEditor(b, false, nb -> {
                    nb.enabled = b.enabled;
                    c.blocks.set(idx, nb);
                });
            }
            if (ui.button(bt[3], I18n.t("Удалить"), false)) remove = i;
        }
        if (up > 0) {
            AfkBlock t = c.blocks.remove(up);
            c.blocks.add(up - 1, t);
            ConfigManager.markDirty();
        } else if (down >= 0) {
            AfkBlock t = c.blocks.remove(down);
            c.blocks.add(down + 1, t);
            ConfigManager.markDirty();
        }
        if (remove >= 0) {
            c.blocks.remove(remove);
            ConfigManager.markDirty();
        }
        if (c.blocks.isEmpty()) ui.note(I18n.t("Действий нет — добавьте первое."));
    }

    // ------------------------------------------------------------------ ОКНО

    private static final int[] BG = {0x0B1224, 0x101014, 0x1A1030, 0x0F1F18, 0x2A1214, 0x000000};

    private void windowTab() {
        StudioCfg c = cfg();
        ui.title(I18n.t("Заголовок"));
        c.title = ui.textField(ui.row(18), c.title, I18n.t("Заголовок окна"), 24);
        c.showTitle = ui.toggle(I18n.t("Показывать заголовок"), c.showTitle);
        ui.title(I18n.t("Стиль"));
        String[] st = {"GLASS", "DARK", "MC"};
        int idx = java.util.Arrays.asList(st).indexOf(c.style);
        c.style = st[ui.segmented(new String[]{I18n.t("Матовое стекло"), I18n.t("Тёмное"), "Minecraft"}, Math.max(0, idx))];
        c.width = ui.sliderInt(I18n.t("Ширина"), c.width, 80, 400, 2, " px");
        c.height = ui.sliderInt(I18n.t("Высота"), c.height, 40, 300, 2, " px");
        c.radius = ui.sliderInt(I18n.t("Скругление"), c.radius, 0, 10, 1, " px");
        c.bgAlpha = ui.sliderInt(I18n.t("Прозрачность фона"), c.bgAlpha, 0, 255, 5, "");
        ui.text(I18n.t("Цвет фона"), ui.lx, ui.ly, ThemeManager.dim());
        ui.space(11);
        ui.flowBegin();
        for (int col : BG) {
            R sw = ui.flow(24, 20);
            if (ui.tapped(sw)) c.bgColor = col;
            ui.rrect(sw.x, sw.y, sw.w, sw.h, 3, c.bgColor == col ? 0xFFFFFFFF : 0xFF000000);
            ui.rrect(sw.x + 1, sw.y + 1, sw.w - 2, sw.h - 2, 3, 0xFF000000 | col);
        }
        ui.flowEnd();
        ui.text(I18n.t("Цвет акцента"), ui.lx, ui.ly, ThemeManager.dim());
        ui.space(11);
        ui.flowBegin();
        for (int col : ThemeManager.ACCENTS) {
            R sw = ui.flow(24, 20);
            if (ui.tapped(sw)) c.accent = col;
            ui.rrect(sw.x, sw.y, sw.w, sw.h, 3, (c.accent & 0xFFFFFF) == col ? 0xFFFFFFFF : 0xFF000000);
            ui.rrect(sw.x + 1, sw.y + 1, sw.w - 2, sw.h - 2, 3, 0xFF000000 | col);
        }
        ui.flowEnd();
        ui.note(I18n.t("Элементы, вышедшие за новые границы окна, можно вернуть на вкладке «Макет»."));
    }
}
