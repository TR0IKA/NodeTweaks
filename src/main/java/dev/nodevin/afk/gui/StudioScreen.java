package dev.nodevin.afk.gui;

import dev.nodevin.afk.config.ConfigManager;
import dev.nodevin.afk.config.Settings.AfkBlock;
import dev.nodevin.afk.config.Settings.StudioCfg;
import dev.nodevin.afk.config.Settings.Widget;
import dev.nodevin.afk.gui.components.Ui.R;
import dev.nodevin.afk.modules.AntiAfkStudio;
import dev.nodevin.afk.modules.ModuleManager;
import dev.nodevin.afk.util.StudioRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.util.math.MathHelper;

/**
 * Студия Anti-AFK — редактор окна. Макет: добавляйте элементы, тяните их пальцем/мышью, тяните правый нижний угол
 * выбранного элемента, чтобы менять размер. «Действия» — что умеет Anti-AFK. «Окно» — вид. «Показ» — плашка в игре.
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
        if (ui.button(open, "Окно", true) && client != null) client.setScreen(new AfkWindowScreen(this));

        R tabs = new R(win.x + 8, win.y + 24, win.w - 16, 16);
        tab = ui.segmented(tabs, new String[]{"Макет", "Действия", "Окно", "Показ"}, tab);

        R vp = new R(win.x + 8, win.y + 44, win.w - 16, win.h - 50);
        ui.beginPage(60 + tab);
        ui.beginScroll("studio" + tab, vp);
        switch (tab) {
            case 0 -> layout();
            case 1 -> actions();
            case 2 -> windowTab();
            default -> showTab();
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
                w.label = "Текст";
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
            cfg().widgets.add(saved);
            selectedId = saved.id;
        });
    }

    private void layout() {
        StudioCfg c = cfg();
        ui.note("Нажмите на элемент в окне, чтобы выбрать. Тяните — переместить. Тяните белый уголок — изменить размер.");
        String[][] pal = {{"SWITCH", "+ Переключатель"}, {"BUTTON", "+ Кнопка"}, {"SLIDER", "+ Ползунок"},
                {"TEXT", "+ Текст"}, {"IMAGE", "+ Картинка"}, {"LINE", "+ Линия"}};
        ui.flowBegin();
        for (String[] p : pal) {
            R b = ui.flow(Math.max(70, Math.min(96, (ui.lw - 6) / 3)), 16);
            if (ui.button(b, p[1], false)) add(p[0]);
        }
        ui.flowEnd();

        Widget sel = selected();
        if (sel != null) {
            ui.label("Выбрано: " + WidgetModal.typeTitle(sel.type) + (sel.label.isEmpty() ? "" : " «" + sel.label + "»"), ThemeManager.text());
            R[] t = ui.row(16).cols(5, 2);
            if (ui.button(t[0], "Изменить", true)) {
                int idx = c.widgets.indexOf(sel);
                modal = WidgetModal.open(sel, false, saved -> {
                    int i = cfg().widgets.indexOf(sel);
                    if (i >= 0) cfg().widgets.set(i, saved);
                });
            }
            if (ui.button(t[1], "Дубль", false)) {
                Widget d = WidgetModal.copyOf(sel);
                d.id = java.util.UUID.randomUUID().toString().substring(0, 8);
                d.x = Math.min(d.x + 8, Math.max(0, c.width - d.w));
                d.y = Math.min(d.y + 8, Math.max(0, c.height - d.h));
                c.widgets.add(d);
                selectedId = d.id;
                ConfigManager.markDirty();
            }
            if (ui.button(t[2], "Удалить", false)) {
                c.widgets.remove(sel);
                selectedId = null;
                ConfigManager.markDirty();
            }
            int i = c.widgets.indexOf(sel);
            if (ui.button(t[3], "Выше", false) && i >= 0 && i < c.widgets.size() - 1) {
                c.widgets.remove(i);
                c.widgets.add(i + 1, sel);
                ConfigManager.markDirty();
            }
            if (ui.button(t[4], "Ниже", false) && i > 0) {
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
        ui.note("Размер окна, цвета и стиль — на вкладке «Окно».");
    }

    // ------------------------------------------------------------------ ДЕЙСТВИЯ

    private void actions() {
        StudioCfg c = cfg();
        dev.nodevin.afk.gui.Pages.moduleToggle(ui, ModuleManager.get("antiafk"));
        ui.note("Здесь создаются AFK-действия: что делать и как часто. Затем на вкладке «Макет» добавьте для них переключатели и ползунки.");
        if (ui.button(ui.row(18), "+ Добавить действие", true)) {
            AfkBlock nb = new AfkBlock();
            nb.name = "Новое действие";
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
            ui.text(ui.fit(AntiAfkStudio.typeName(b.type) + " · " + (b.intervalMs / 1000) + " с", r.w - 80), r.x + 27, r.y + 14, ThemeManager.dim());
            R sw = new R(r.x2() - 34, r.y + 6, 30, 12);
            if (ui.tapped(sw)) {
                b.enabled = !b.enabled;
                ConfigManager.markDirty();
            }
            ui.drawSwitch(sw, ui.anim(("blk" + b.id).hashCode(), b.enabled ? 1 : 0));
            R[] bt = new R(r.x + 4, r.y + 24, r.w - 8, 15).cols(4, 3);
            if (ui.button(bt[0], "Вверх", false) && i > 0) up = i;
            if (ui.button(bt[1], "Вниз", false) && i < c.blocks.size() - 1) down = i;
            final int idx = i;
            if (ui.button(bt[2], "Изменить", true)) {
                modal = Modals.blockEditor(b, false, nb -> {
                    nb.enabled = b.enabled;
                    c.blocks.set(idx, nb);
                });
            }
            if (ui.button(bt[3], "Удалить", false)) remove = i;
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
        if (c.blocks.isEmpty()) ui.note("Действий нет — добавьте первое.");
    }

    // ------------------------------------------------------------------ ОКНО

    private static final int[] BG = {0x0B1224, 0x101014, 0x1A1030, 0x0F1F18, 0x2A1214, 0x000000};

    private void windowTab() {
        StudioCfg c = cfg();
        ui.title("Заголовок");
        c.title = ui.textField(ui.row(18), c.title, "Заголовок окна", 24);
        c.showTitle = ui.toggle("Показывать заголовок", c.showTitle);
        ui.title("Стиль");
        String[] st = {"GLASS", "DARK", "MC"};
        int idx = java.util.Arrays.asList(st).indexOf(c.style);
        c.style = st[ui.segmented(new String[]{"Стекло", "Тёмное", "Minecraft"}, Math.max(0, idx))];
        c.width = ui.sliderInt("Ширина", c.width, 80, 400, 2, " px");
        c.height = ui.sliderInt("Высота", c.height, 40, 300, 2, " px");
        c.radius = ui.sliderInt("Скругление", c.radius, 0, 10, 1, " px");
        c.bgAlpha = ui.sliderInt("Прозрачность фона", c.bgAlpha, 0, 255, 5, "");
        ui.text("Цвет фона", ui.lx, ui.ly, ThemeManager.dim());
        ui.space(11);
        ui.flowBegin();
        for (int col : BG) {
            R sw = ui.flow(24, 20);
            if (ui.tapped(sw)) c.bgColor = col;
            ui.rrect(sw.x, sw.y, sw.w, sw.h, 3, c.bgColor == col ? 0xFFFFFFFF : 0xFF000000);
            ui.rrect(sw.x + 1, sw.y + 1, sw.w - 2, sw.h - 2, 3, 0xFF000000 | col);
        }
        ui.flowEnd();
        ui.text("Цвет акцента", ui.lx, ui.ly, ThemeManager.dim());
        ui.space(11);
        ui.flowBegin();
        for (int col : ThemeManager.ACCENTS) {
            R sw = ui.flow(24, 20);
            if (ui.tapped(sw)) c.accent = col;
            ui.rrect(sw.x, sw.y, sw.w, sw.h, 3, (c.accent & 0xFFFFFF) == col ? 0xFFFFFFFF : 0xFF000000);
            ui.rrect(sw.x + 1, sw.y + 1, sw.w - 2, sw.h - 2, 3, 0xFF000000 | col);
        }
        ui.flowEnd();
        ui.note("Элементы, вышедшие за новые границы окна, можно вернуть на вкладке «Макет».");
    }

    // ------------------------------------------------------------------ ПОКАЗ

    private void showTab() {
        StudioCfg c = cfg();
        ui.title("Плашка в игре");
        c.overlay = ui.toggle("Показывать окно на экране", c.overlay);
        c.mobileTap = ui.toggle("Нажатие прямо в игре (телефон)", c.mobileTap);
        ui.note("ПК: плашка нажимается, пока открыт инвентарь (или любой экран с курсором). Телефон: включите «Нажатие в игре» — тогда можно нажимать на плашку без экрана. Работает ли это, зависит от лаунчера (тест на ZalithLauncher не проводился).");
        ui.note("Поставьте плашку так, чтобы она не перекрывала слоты инвентаря.");

        ui.title("Где стоит на экране");
        int sw = client != null ? client.getWindow().getScaledWidth() : 400;
        int sh = client != null ? client.getWindow().getScaledHeight() : 225;
        int mapW = Math.min(ui.lw, 200);
        int mapH = Math.max(40, mapW * sh / sw);
        R map = ui.row(mapH);
        R mr = new R(map.x, map.y, mapW, mapH);
        ui.fill(mr.x, mr.y, mr.w, mr.h, 0x66000000);
        ui.fill(mr.x, mr.y, mr.w, 1, 0x55FFFFFF);
        ui.fill(mr.x, mr.y + mr.h - 1, mr.w, 1, 0x55FFFFFF);
        ui.fill(mr.x, mr.y, 1, mr.h, 0x55FFFFFF);
        ui.fill(mr.x + mr.w - 1, mr.y, 1, mr.h, 0x55FFFFFF);
        int wr_w = Math.max(6, c.width * mapW / sw), wr_h = Math.max(4, c.height * mapH / sh);
        int px = mr.x + (mapW - wr_w) * c.posX / 100, py = mr.y + (mapH - wr_h) * c.posY / 100;
        ui.rrect(px, py, wr_w, wr_h, 2, 0xAA000000 | (c.accent & 0xFFFFFF));
        if (ui.dragging(mr, 9001) || ui.tapped(mr)) {
            double tlx = (ui.mx - mr.x) / (double) mapW * sw - c.width / 2.0;
            double tly = (ui.my - mr.y) / (double) mapH * sh - c.height / 2.0;
            c.posX = MathHelper.clamp((int) Math.round((tlx - 4) / Math.max(1, sw - c.width - 8) * 100), 0, 100);
            c.posY = MathHelper.clamp((int) Math.round((tly - 4) / Math.max(1, sh - c.height - 8) * 100), 0, 100);
            ConfigManager.markDirty();
        }
        c.posX = ui.sliderInt("По горизонтали", c.posX, 0, 100, 1, " %");
        c.posY = ui.sliderInt("По вертикали", c.posY, 0, 100, 1, " %");
        ui.note("Окно, которое открывается клавишей (см. «Клавиши»), показывается по центру и всегда нажимается.");
    }
}
