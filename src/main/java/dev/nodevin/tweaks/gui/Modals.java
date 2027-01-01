package dev.nodevin.tweaks.gui;

import dev.nodevin.tweaks.util.I18n;
import dev.nodevin.tweaks.combat.EntityCatalog;
import dev.nodevin.tweaks.config.ConfigManager;
import dev.nodevin.tweaks.config.Settings.AfkBlock;
import dev.nodevin.tweaks.modules.AntiAfkStudio;
import dev.nodevin.tweaks.util.ImageStore;
import dev.nodevin.tweaks.util.StudioRenderer;
import dev.nodevin.tweaks.gui.components.Ui;
import dev.nodevin.tweaks.gui.components.Ui.R;
import dev.nodevin.tweaks.util.ItemCatalog;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Модальные окна: диалог ввода, выбор сущностей, выбор предметов. */
public final class Modals {
    private Modals() {}

    /** Возвращает true, когда окно нужно закрыть. */
    public interface Modal {
        boolean draw(Ui ui, int sw, int sh);
    }

    private static R centered(int sw, int sh, int w, int h) {
        w = Math.min(w, sw - 12);
        h = Math.min(h, sh - 12);
        return new R((sw - w) / 2, (sh - h) / 2, w, h);
    }

    // ------------------------------------------------------------------ text dialog

    public static Modal textDialog(String title, String initial, String hint, int maxLen,
                                   Predicate<String> onOk) {
        return new Modal() {
            String value = initial;
            boolean first = true;
            String error = null;

            @Override
            public boolean draw(Ui ui, int sw, int sh) {
                if (first) {
                    ui.requestFocus();
                    first = false;
                }
                R a = centered(sw, sh, 280, error == null ? 84 : 96);
                ui.panel(a);
                ui.text(ui.fit(title, a.w - 16), a.x + 8, a.y + 8, ThemeManager.accent());
                R f = new R(a.x + 8, a.y + 24, a.w - 16, 18);
                value = ui.textField(f, value, hint, maxLen);
                int y = a.y + 48;
                if (error != null) {
                    ui.text(ui.fit(error, a.w - 16), a.x + 8, y, 0xFFFF6B6B);
                    y += 12;
                }
                R[] b = new R(a.x + 8, y, a.w - 16, 18).cols(2, 6);
                boolean ok = ui.button(b[0], I18n.t("Готово"), true) || ui.enterHit;
                boolean cancel = ui.button(b[1], I18n.t("Отмена"), false);
                if (ok) {
                    if (onOk.test(value.trim())) return true;
                    error = I18n.t("Неверное значение");
                }
                if (cancel) return true;
                return ui.tappedOutside(a);
            }
        };
    }

    // ------------------------------------------------------------------ entity picker

    public static Modal entityPicker(String title, Supplier<List<EntityType<?>>> source, Predicate<String> selected,
                                     Consumer<String> toggle, Runnable all, Runnable none) {
        return new Modal() {
            String q = "";
            String hoverName = "";
            final String key = "ep" + System.identityHashCode(this);

            @Override
            public boolean draw(Ui ui, int sw, int sh) {
                R a = centered(sw, sh, 400, 260);
                ui.panel(a);
                ui.text(ui.fit(title, a.w - 16), a.x + 8, a.y + 8, ThemeManager.accent());
                R done = new R(a.x2() - 62, a.y + 5, 54, 16);
                boolean close = ui.button(done, I18n.t("Готово"), true);
                R sr = new R(a.x + 8, a.y + 26, a.w - 16 - (all != null ? 96 : 0), 16);
                q = ui.textField(sr, q, I18n.t("Поиск по названию…"), 32);
                if (all != null) {
                    R[] b = new R(sr.x2() + 4, sr.y, 92, 16).cols(2, 2);
                    if (ui.button(b[0], I18n.t("Все"), false)) {
                        all.run();
                        ConfigManager.markDirty();
                    }
                    if (ui.button(b[1], I18n.t("Ни одной"), false)) {
                        none.run();
                        ConfigManager.markDirty();
                    }
                }
                R vp = new R(a.x + 8, a.y + 46, a.w - 16, a.h - 46 - 20);
                ui.beginScroll(key, vp);
                ui.flowBegin();
                String ql = q.toLowerCase(Locale.ROOT);
                hoverName = "";
                for (EntityType<?> t : source.get()) {
                    String id = EntityCatalog.id(t);
                    String name = t.getDescription().getString();
                    if (!ql.isEmpty() && !name.toLowerCase(Locale.ROOT).contains(ql) && !id.contains(ql)) continue;
                    R c = ui.flow((vp.w - 7 - 6) / 3, 20);
                    boolean on = selected.test(id);
                    if (ui.tapped(c)) {
                        toggle.accept(id);
                        ConfigManager.markDirty();
                        on = selected.test(id);
                    }
                    if (ui.hovered(c)) hoverName = id;
                    Pages.entityCard(ui, c, id, on, ui.hovered(c), false);
                }
                ui.flowEnd();
                ui.endScroll();
                if (!hoverName.isEmpty())
                    ui.text(ui.fit(hoverName, a.w - 16), a.x + 8, a.y2() - 14, ThemeManager.dim());
                if (close) return true;
                return ui.tappedOutside(a);
            }
        };
    }

    // ------------------------------------------------------------------ item picker

    public static Modal itemPicker(String title, Supplier<List<Item>> source, Predicate<String> selected,
                                   Consumer<String> pick, boolean closeOnPick) {
        return new Modal() {
            String q = "";
            String hover = "";
            final String key = "ip" + System.identityHashCode(this);

            @Override
            public boolean draw(Ui ui, int sw, int sh) {
                R a = centered(sw, sh, 380, 250);
                ui.panel(a);
                ui.text(ui.fit(title, a.w - 16), a.x + 8, a.y + 8, ThemeManager.accent());
                boolean close = ui.button(new R(a.x2() - 62, a.y + 5, 54, 16), closeOnPick ? I18n.t("Закрыть") : I18n.t("Готово"), !closeOnPick);
                q = ui.textField(new R(a.x + 8, a.y + 26, a.w - 16, 16), q, I18n.t("Поиск по названию…"), 32);
                R vp = new R(a.x + 8, a.y + 46, a.w - 16, a.h - 46 - 20);
                ui.beginScroll(key, vp);
                ui.flowBegin();
                String ql = q.toLowerCase(Locale.ROOT);
                hover = "";
                int shown = 0;
                for (Item it : source.get()) {
                    String id = ItemCatalog.id(it);
                    String name = it.getName().getString();
                    if (!ql.isEmpty() && !name.toLowerCase(Locale.ROOT).contains(ql) && !id.contains(ql)) continue;
                    if (++shown > 220) break;
                    R c = ui.flow(22, 22);
                    boolean on = selected.test(id);
                    if (ui.tapped(c)) {
                        pick.accept(id);
                        ConfigManager.markDirty();
                        if (closeOnPick) {
                            hover = "#close";
                        }
                        on = selected.test(id);
                    }
                    boolean h = ui.hovered(c);
                    if (h && !"#close".equals(hover)) hover = name;
                    ui.card(c, h);
                    if (on) {
                        int ac = ThemeManager.accent();
                        ui.fill(c.x, c.y, c.w, 1, ac);
                        ui.fill(c.x, c.y2() - 1, c.w, 1, ac);
                        ui.fill(c.x, c.y, 1, c.h, ac);
                        ui.fill(c.x2() - 1, c.y, 1, c.h, ac);
                    }
                    ui.item(it.getDefaultInstance(), c.x + 3, c.y + 3);
                }
                ui.flowEnd();
                ui.endScroll();
                boolean picked = "#close".equals(hover);
                if (!hover.isEmpty() && !picked) ui.text(ui.fit(hover, a.w - 16), a.x + 8, a.y2() - 14, ThemeManager.dim());
                if (picked || close) return true;
                return ui.tappedOutside(a);
            }
        };
    }

    // ------------------------------------------------------------------ редактор блока Anti-AFK

    private static AfkBlock copyOf(AfkBlock a) {
        AfkBlock b = new AfkBlock();
        b.id = a.id;
        b.name = a.name;
        b.enabled = a.enabled;
        b.type = a.type;
        b.intervalMs = a.intervalMs;
        b.randomPct = a.randomPct;
        b.param = a.param;
        b.text = a.text;
        b.icon = a.icon;
        return b;
    }

    public static Modal blockEditor(AfkBlock src, boolean isNew, Consumer<AfkBlock> onSave) {
        return new Modal() {
            final AfkBlock b = copyOf(src);
            boolean pickIcon;
            int iconTab;
            String q = "";
            String err;
            final String key = "be" + System.identityHashCode(this);
            final String pkey = "bp" + System.identityHashCode(this);

            @Override
            public boolean draw(Ui ui, int sw, int sh) {
                R a = centered(sw, sh, 380, 290);
                ui.panel(a);
                if (pickIcon) return drawPicker(ui, a);

                ui.text(ui.fit(isNew ? I18n.t("Новый блок Anti-AFK") : I18n.t("Редактирование блока"), a.w - 16), a.x + 8, a.y + 8, ThemeManager.accent());
                R vp = new R(a.x + 8, a.y + 24, a.w - 16, a.h - 24 - 30);
                ui.beginScroll(key, vp);
                b.name = ui.textField(ui.row(18), b.name, I18n.t("Название блока"), 24);
                ui.space(2);
                ui.text(I18n.t("Что делает блок"), ui.lx, ui.ly, ThemeManager.dim());
                ui.space(11);
                String[] types = AntiAfkStudio.TYPES;
                for (int r0 = 0; r0 < types.length; r0 += 4) {
                    R[] cols = ui.row(16).cols(4, 2);
                    for (int i = 0; i < 4 && r0 + i < types.length; i++) {
                        boolean on = types[r0 + i].equals(b.type);
                        if (ui.button(cols[i], AntiAfkStudio.TYPE_NAMES[r0 + i], on)) b.type = types[r0 + i];
                    }
                }
                ui.space(2);
                b.intervalMs = ui.sliderInt(I18n.t("Интервал"), Math.max(1, b.intervalMs / 1000), 1, 900, 1, I18n.t(" с")) * 1000;
                b.randomPct = ui.sliderInt(I18n.t("Случайный разброс интервала"), b.randomPct, 0, 80, 5, " %");
                switch (b.type) {
                    case "LOOK" -> b.param = ui.sliderInt("Угол поворота", Math.min(60, b.param), 3, 60, 1, "°");
                    case "SNEAK" -> b.param = ui.sliderInt("Длительность", Math.min(40, b.param), 2, 40, 1, " тик.");
                    case "STEP" -> b.param = ui.sliderInt("Длительность шага", Math.min(20, b.param), 2, 20, 1, " тик.");
                    case "CHAT" -> b.text = ui.textField(ui.row(18), b.text, "Текст или /команда", 256);
                    default -> {
                    }
                }
                ui.space(2);
                R ir = ui.row(26);
                ui.card(ir, false);
                StudioRenderer.drawIcon(ui.g, ir.x + 5, ir.y + 5, b.icon, 16);
                ui.text(ui.fit(b.icon.startsWith("img:") ? I18n.t("Картинка: ") + b.icon.substring(4) : ItemCatalog.name(b.icon), ir.w - 130),
                        ir.x + 28, ir.y + 9, ThemeManager.text());
                if (ui.button(new R(ir.x2() - 96, ir.y + 4, 92, 18), I18n.t("Выбрать иконку"), true)) {
                    pickIcon = true;
                    q = "";
                }
                ui.endScroll();

                int by = a.y2() - 24;
                if (err != null) ui.text(ui.fit(err, a.w - 16), a.x + 8, by - 11, 0xFFFF6B6B);
                R[] bs = new R(a.x + 8, by, a.w - 16, 18).cols(2, 6);
                boolean ok = ui.button(bs[0], I18n.t("Сохранить"), true);
                boolean cancel = ui.button(bs[1], I18n.t("Отмена"), false);
                if (ok) {
                    if (b.name.trim().isEmpty()) err = I18n.t("Введите название");
                    else if ("CHAT".equals(b.type) && b.text.trim().isEmpty()) err = I18n.t("Введите текст сообщения");
                    else {
                        b.name = b.name.trim();
                        onSave.accept(b);
                        ConfigManager.markDirty();
                        return true;
                    }
                }
                if (cancel) return true;
                return ui.tappedOutside(a);
            }

            private boolean drawPicker(Ui ui, R a) {
                ui.text(I18n.t("Иконка блока"), a.x + 8, a.y + 8, ThemeManager.accent());
                if (ui.button(new R(a.x2() - 62, a.y + 5, 54, 16), I18n.t("Назад"), false)) pickIcon = false;
                R tabs = new R(a.x + 8, a.y + 24, a.w - 16, 16);
                iconTab = ui.segmented(tabs, new String[]{I18n.t("Предметы Minecraft"), I18n.t("Мои картинки")}, iconTab);
                int top = a.y + 44;
                if (iconTab == 0) {
                    q = ui.textField(new R(a.x + 8, top, a.w - 16, 16), q, I18n.t("Поиск по названию…"), 32);
                    top += 20;
                }
                R vp = new R(a.x + 8, top, a.w - 16, a.y2() - top - 8);
                ui.beginScroll(pkey + iconTab, vp);
                if (iconTab == 0) {
                    ui.flowBegin();
                    String ql = q.toLowerCase(Locale.ROOT);
                    int shown = 0;
                    for (Item it : ItemCatalog.all()) {
                        String id = ItemCatalog.id(it);
                        String name = it.getName().getString();
                        if (!ql.isEmpty() && !name.toLowerCase(Locale.ROOT).contains(ql) && !id.contains(ql)) continue;
                        if (++shown > 220) break;
                        R c = ui.flow(22, 22);
                        if (ui.tapped(c)) {
                            b.icon = id;
                            pickIcon = false;
                        }
                        ui.card(c, ui.hovered(c));
                        ui.item(it.getDefaultInstance(), c.x + 3, c.y + 3);
                    }
                    ui.flowEnd();
                    if (shown > 220) ui.note(I18n.t("Показаны первые 220 — уточните поиск."));
                } else {
                    if (ui.button(ui.row(16), I18n.t("Обновить список"), false)) ImageStore.reload();
                    ui.note(I18n.t("Положите PNG/JPG в папку config/nodetweaks/images/ — картинка рисуется плавно."));
                    List<String> files = ImageStore.files();
                    if (files.isEmpty()) ui.note(I18n.t("Папка пока пуста."));
                    for (String f : files) {
                        R c = ui.row(22);
                        if (ui.tapped(c)) {
                            b.icon = "img:" + f;
                            pickIcon = false;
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

    public static ItemStack stackOf(String id) {
        return ItemCatalog.stack(id);
    }
}
