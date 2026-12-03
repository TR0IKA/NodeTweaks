package dev.nodevin.afk.gui;

import dev.nodevin.afk.combat.EntityCatalog;
import dev.nodevin.afk.config.ConfigManager;
import dev.nodevin.afk.gui.components.Ui;
import dev.nodevin.afk.gui.components.Ui.R;
import dev.nodevin.afk.util.ItemCatalog;
import net.minecraft.entity.EntityType;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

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
                ui.text(title, a.x + 8, a.y + 8, ThemeManager.accent());
                R f = new R(a.x + 8, a.y + 24, a.w - 16, 18);
                value = ui.textField(f, value, hint, maxLen);
                int y = a.y + 48;
                if (error != null) {
                    ui.text(ui.fit(error, a.w - 16), a.x + 8, y, 0xFFFF6B6B);
                    y += 12;
                }
                R[] b = new R(a.x + 8, y, a.w - 16, 18).cols(2, 6);
                boolean ok = ui.button(b[0], "Готово", true) || ui.enterHit;
                boolean cancel = ui.button(b[1], "Отмена", false);
                if (ok) {
                    if (onOk.test(value.trim())) return true;
                    error = "Неверное значение";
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
                ui.text(title, a.x + 8, a.y + 8, ThemeManager.accent());
                R done = new R(a.x2() - 62, a.y + 5, 54, 16);
                boolean close = ui.button(done, "Готово", true);
                R sr = new R(a.x + 8, a.y + 26, a.w - 16 - (all != null ? 96 : 0), 16);
                q = ui.textField(sr, q, "Поиск по названию…", 32);
                if (all != null) {
                    R[] b = new R(sr.x2() + 4, sr.y, 92, 16).cols(2, 2);
                    if (ui.button(b[0], "Все", false)) {
                        all.run();
                        ConfigManager.markDirty();
                    }
                    if (ui.button(b[1], "Ни одной", false)) {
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
                    String name = t.getName().getString();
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
                ui.text(title, a.x + 8, a.y + 8, ThemeManager.accent());
                boolean close = ui.button(new R(a.x2() - 62, a.y + 5, 54, 16), closeOnPick ? "Закрыть" : "Готово", !closeOnPick);
                q = ui.textField(new R(a.x + 8, a.y + 26, a.w - 16, 16), q, "Поиск по названию…", 32);
                R vp = new R(a.x + 8, a.y + 46, a.w - 16, a.h - 46 - 20);
                ui.beginScroll(key, vp);
                ui.flowBegin();
                String ql = q.toLowerCase(Locale.ROOT);
                hover = "";
                for (Item it : source.get()) {
                    String id = ItemCatalog.id(it);
                    String name = it.getName().getString();
                    if (!ql.isEmpty() && !name.toLowerCase(Locale.ROOT).contains(ql) && !id.contains(ql)) continue;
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
                    ui.item(it.getDefaultStack(), c.x + 3, c.y + 3);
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

    public static ItemStack stackOf(String id) {
        return ItemCatalog.stack(id);
    }
}
