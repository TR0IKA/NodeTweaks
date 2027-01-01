package dev.nodevin.tweaks.gui;

import dev.nodevin.tweaks.util.Icons;
import dev.nodevin.tweaks.util.I18n;
import dev.nodevin.tweaks.NodeTweaks;
import dev.nodevin.tweaks.combat.EntityCategory;
import dev.nodevin.tweaks.combat.EntityCatalog;
import dev.nodevin.tweaks.config.ConfigManager;
import dev.nodevin.tweaks.config.Settings;
import dev.nodevin.tweaks.config.Settings.*;
import dev.nodevin.tweaks.gui.ThemeManager.Kind;
import dev.nodevin.tweaks.gui.components.Ui;
import dev.nodevin.tweaks.gui.components.Ui.R;
import dev.nodevin.tweaks.keybind.KeybindManager;
import dev.nodevin.tweaks.modules.AutoChat;
import dev.nodevin.tweaks.modules.Module;
import dev.nodevin.tweaks.modules.ModuleManager;
import dev.nodevin.tweaks.profile.ProfileManager;
import dev.nodevin.tweaks.util.ItemCatalog;
import dev.nodevin.tweaks.util.Stats;

import java.util.*;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;

/** Содержимое страниц. Здесь только отрисовка и запись настроек — игровая логика живёт в модулях. */
public final class Pages {
    private Pages() {}

    static Settings cfg() {
        return ConfigManager.get();
    }

    // ------------------------------------------------------------------ shared pieces

    /** Карточка модуля: значок, название, описание и переключатель. Нажатие в любом месте включает или выключает. */
    static void moduleToggle(Ui ui, Module m) {
        R r = ui.row(30);
        R sw = new R(r.x2() - 34, r.y + 9, 28, 12);
        if (ui.tapped(r)) m.toggle();
        ui.card(r, ui.hovered(r));
        ui.item(Icons.of(m.icon), r.x + 6, r.y + 7);
        ui.dot(r.x + 26, r.y + 5, m.isEnabled());
        ui.text(ui.fit(m.name, r.w - 78), r.x + 35, r.y + 4, ThemeManager.text());
        ui.text(ui.fit(m.description, r.w - 68), r.x + 26, r.y + 17, ThemeManager.dim());
        ui.drawSwitch(sw, ui.anim(("hdr" + m.id).hashCode(), m.isEnabled() ? 1 : 0));
        ui.space(3);
    }

    public static void entityCard(Ui ui, R c, String typeId, boolean selected, boolean hover, boolean removable) {
        ui.card(c, hover);
        if (selected) {
            int ac = ThemeManager.accent();
            ui.fill(c.x, c.y, c.w, 1, ac);
            ui.fill(c.x, c.y2() - 1, c.w, 1, ac);
            ui.fill(c.x, c.y, 1, c.h, ac);
            ui.fill(c.x2() - 1, c.y, 1, c.h, ac);
            ui.fill(c.x2() - 9, c.y + 7, 6, 6, ac);
        }
        ItemStack ic = EntityCatalog.icon(typeId);
        if (!ic.isEmpty()) ui.item(ic, c.x + 2, c.y + 2);
        else {
            int col = 0xFF000000 | (typeId.hashCode() & 0x7F7F7F) + 0x303030;
            ui.fill(c.x + 3, c.y + 3, 14, 14, col);
            String l = EntityCatalog.name(typeId);
            ui.text(l.isEmpty() ? "?" : l.substring(0, 1).toUpperCase(), c.x + 8, c.y + 6, 0xFFFFFFFF);
        }
        int reserve = removable ? 38 : (selected ? 32 : 24);
        ui.text(ui.fit(EntityCatalog.name(typeId), c.w - reserve), c.x + 21, c.y + 6, ThemeManager.text());
    }

    private static int countAllowed(CategoryCfg cc, EntityCategory cat) {
        List<EntityType<?>> l = EntityCatalog.list(cat);
        if (cc.optIn) {
            int n = 0;
            for (EntityType<?> t : l) if (cc.enabledTypes.contains(EntityCatalog.id(t))) n++;
            return n;
        }
        int n = 0;
        for (EntityType<?> t : l) if (!cc.disabledTypes.contains(EntityCatalog.id(t))) n++;
        return n;
    }

    private static Modals.Modal categoryPicker(EntityCategory cat) {
        CategoryCfg cc = cfg().attack.cat(cat);
        return Modals.entityPicker(I18n.t(cat.title) + I18n.t(": разрешённые типы"), () -> EntityCatalog.list(cat),
                id -> cc.optIn ? cc.enabledTypes.contains(id) : !cc.disabledTypes.contains(id),
                id -> {
                    Set<String> s = cc.optIn ? cc.enabledTypes : cc.disabledTypes;
                    if (!s.remove(id)) s.add(id);
                },
                () -> {
                    if (cc.optIn) for (EntityType<?> t : EntityCatalog.list(cat)) cc.enabledTypes.add(EntityCatalog.id(t));
                    else cc.disabledTypes.clear();
                },
                () -> {
                    if (cc.optIn) cc.enabledTypes.clear();
                    else for (EntityType<?> t : EntityCatalog.list(cat)) cc.disabledTypes.add(EntityCatalog.id(t));
                });
    }

    // ------------------------------------------------------------------ HOME

    static void home(Ui ui, MainScreen s) {
        int active = ModuleManager.activeCount();
        R st = ui.row(14);
        ui.dot(st.x, st.y + 4, active > 0);
        ui.text(active > 0 ? I18n.t("Активно модулей: ") + active : I18n.t("Все модули выключены"), st.x + 11, st.y + 3, ThemeManager.text());
        ui.note(I18n.t("Профиль: ") + ProfileManager.active() + I18n.t("  ·  Тема: ") + I18n.t(ThemeManager.kind().title));
        ui.note(I18n.t("Сессия: ударов ") + Stats.hits + I18n.t(" · съедено ") + Stats.eaten + I18n.t(" · сообщений ") + Stats.messages);
        int colsN = ui.lw >= 300 ? 2 : 1;
        int cw = (ui.lw - 3 * (colsN - 1)) / colsN;
        for (MainScreen.Page pg : MainScreen.Page.values()) {
            List<Module> group = new ArrayList<>();
            for (Module m : ModuleManager.all()) if (MainScreen.pageOf(m.id) == pg) group.add(m);
            if (group.isEmpty()) continue;
            ui.space(3);
            ui.title(pg.title);
            ui.flowBegin();
            for (Module m : group) {
                R c = ui.flow(cw, 40);
                R sw = new R(c.x2() - 34, c.y + 14, 30, 12);
                boolean swTap = ui.tapped(sw);
                if (swTap) m.toggle();
                boolean hov = ui.hovered(c);
                if (!swTap && ui.tapped(c)) s.openModulePage(m.id);
                ui.card(c, hov);
                ui.item(Icons.of(m.icon), c.x + 6, c.y + 12);
                ui.dot(c.x + 26, c.y + 6, m.isEnabled());
                ui.text(ui.fit(m.name, c.w - 70), c.x + 35, c.y + 5, ThemeManager.text());
                ui.text(ui.fit(m.description, c.w - 66), c.x + 26, c.y + 23, ThemeManager.dim());
                ui.drawSwitch(sw, ui.anim(m.id.hashCode(), m.isEnabled() ? 1 : 0));
            }
            ui.flowEnd();
        }
        ui.space(2);
        R[] pr = ui.row(18).cols(2, 3);
        if (ui.button(pr[0], I18n.t("Запустить пресет"), true)) {
            for (Module m : ModuleManager.all()) m.setEnabled(cfg().presetModules.contains(m.id));
        }
        if (ui.button(pr[1], I18n.t("Запомнить включённые"), false)) {
            cfg().presetModules = new ArrayList<>();
            for (Module m : ModuleManager.all()) if (m.isEnabled()) cfg().presetModules.add(m.id);
            ConfigManager.markDirty();
            s.flash(I18n.t("Пресет сохранён (") + cfg().presetModules.size() + I18n.t(" модулей)"));
        }
        if (s.flash != null && System.currentTimeMillis() < s.flashUntil) ui.note(s.flash);
        R[] stop = ui.row(18).cols(1, 0);
        if (ui.button(stop[0], I18n.t("Выключить все модули"), false)) ModuleManager.stopAll();
    }

    // ------------------------------------------------------------------ ATTACK

    static void attack(Ui ui, MainScreen s) {
        Module m = ModuleManager.get("autoattack");
        AttackCfg c = cfg().attack;
        moduleToggle(ui, m);
        ui.hint(I18n.t("Сам бьёт подходящие цели рядом с вами. Кого бить, настраивается во вкладках «Цели» и «Списки»."));
        s.attackTab = ui.segmented(new String[]{I18n.t("Общие"), I18n.t("Цели"), I18n.t("Списки"), I18n.t("Камера")}, s.attackTab);
        ui.space(4);
        switch (s.attackTab) {
            case 0 -> {
                ui.title(I18n.t("Темп и дальность"));
                c.intervalMs = ui.sliderInt(I18n.t("Время между ударами"), c.intervalMs, 50, 2000, 25, I18n.t(" мс"));
                c.radius = ui.slider(I18n.t("Радиус обнаружения"), c.radius, 1f, 6f, 0.1f, I18n.t(" бл."));
                ui.hint(I18n.t("Считается от глаз до хитбокса цели. Дальше удара сервера (обычно 3 блока) удар не засчитается."));
                c.respectCooldown = ui.toggle(I18n.t("Ждать перезарядку оружия"), c.respectCooldown);
                ui.hint(I18n.t("Бьёт, только когда заполнилась шкала удара: так урон полный."));
                ui.title(I18n.t("Условия удара"));
                c.requireSight = ui.toggle(I18n.t("Не бить сквозь стены"), c.requireSight);
                c.crit = ui.toggle(I18n.t("Критические удары"), c.crit);
                ui.hint(I18n.t("Прыгает и бьёт на спуске."));
                c.onlyCrosshair = ui.toggle(I18n.t("Бить только цель под прицелом"), c.onlyCrosshair);
                c.pauseBelowHearts = ui.sliderInt(I18n.t("Пауза при здоровье ≤ (0 = выкл)"), c.pauseBelowHearts, 0, 10, 1, I18n.t(" сердец"));
                ui.title(I18n.t("Оружие"));
                c.weaponOnly = ui.toggle(I18n.t("Бить только с оружием в руке"), c.weaponOnly);
                c.autoSwitch = ui.toggle(I18n.t("Брать лучшее оружие из хотбара"), c.autoSwitch);
                ui.title(I18n.t("Выбор цели"));
                ui.text(I18n.t("Приоритет"), ui.lx, ui.ly, ThemeManager.dim());
                ui.space(11);
                c.priority = ui.segmented(new String[]{I18n.t("Ближайшая"), I18n.t("Меньше здоровья")}, "LOWEST_HEALTH".equals(c.priority) ? 1 : 0) == 1 ? "LOWEST_HEALTH" : "NEAREST";
                c.aim = ui.toggle(I18n.t("Плавно наводиться на цель"), c.aim);
                if (c.aim) c.aimSpeed = ui.slider(I18n.t("Предельная скорость наведения"), c.aimSpeed, 1f, 60f, 1f, I18n.t(" °/тик"), "%.0f");
                ui.note(I18n.t("Автоеда и автолечение важнее: пока идёт употребление предмета, атака ждёт."));
            }
            case 1 -> targets(ui, s, c);
            case 2 -> lists(ui, s, c);
            default -> camera(ui, c.rotation);
        }
    }

    private static void targets(Ui ui, MainScreen s, AttackCfg c) {
        ui.title(I18n.t("Категории целей"));
        ui.note(I18n.t("По умолчанию включены только враждебные мобы."));
        for (EntityCategory cat : EntityCategory.values()) {
            CategoryCfg cc = c.cat(cat);
            cc.enabled = ui.toggle(cat.title, cc.enabled);
            if (cat != EntityCategory.PLAYERS) {
                int total = EntityCatalog.list(cat).size();
                String l = cat == EntityCategory.OTHER
                        ? I18n.t("Разрешённые типы: ") + countAllowed(cc, cat) + I18n.t(" из ") + total + I18n.t(" (по умолчанию ни одного)")
                        : I18n.t("Типы: ") + countAllowed(cc, cat) + I18n.t(" из ") + total;
                if (ui.button(ui.row(16), l, false)) s.modal = categoryPicker(cat);
            }
            ui.space(3);
        }
        ui.note(I18n.t("Чёрный список главнее всего. Белый список разрешает тип, даже если категория выключена."));
    }

    private static void lists(Ui ui, MainScreen s, AttackCfg c) {
        listSection(ui, s, I18n.t("Белый список"), I18n.t("Разрешены всегда (если нет в чёрном)"), c.whitelist);
        ui.space(6);
        listSection(ui, s, I18n.t("Чёрный список"), I18n.t("Не бьются никогда — приоритет над всем"), c.blacklist);
        ui.space(6);
        ui.title(I18n.t("Друзья (ники игроков)"));
        ui.note(I18n.t("Эти игроки никогда не будут целью автоатаки и не вызывают срабатывание Safety."));
        if (ui.button(ui.row(16), I18n.t("+ Добавить ник"), true)) {
            s.modal = Modals.textDialog(I18n.t("Ник друга"), "", I18n.t("Ник игрока"), 16, v -> {
                if (v.isEmpty()) return false;
                c.friends.add(v.toLowerCase(Locale.ROOT));
                ConfigManager.markDirty();
                return true;
            });
        }
        String rem = null;
        ui.flowBegin();
        for (String f : c.friends) {
            R fc = ui.flow(Math.min(ui.lw, 110), 20);
            R fx = new R(fc.x2() - 16, fc.y + 3, 14, 14);
            if (ui.tapped(fc)) rem = f;
            ui.card(fc, ui.hovered(fc));
            ui.text(ui.fit(f, fc.w - 26), fc.x + 6, fc.y + 6, ThemeManager.text());
            ui.textC("×", fx, 0xFFFF6B6B);
        }
        ui.flowEnd();
        if (!c.friends.isEmpty()) ui.note(I18n.t("Нажмите на ник, чтобы убрать его."));
        if (rem != null) {
            c.friends.remove(rem);
            ConfigManager.markDirty();
        }
    }

    private static void listSection(Ui ui, MainScreen s, String title, String sub, Set<String> set) {
        ui.title(title);
        ui.note(sub);
        if (ui.button(ui.row(16), I18n.t("+ Добавить / убрать (с поиском)"), true)) {
            s.modal = Modals.entityPicker(title, EntityCatalog::all, set::contains, id -> {
                if (!set.remove(id)) set.add(id);
            }, null, null);
        }
        if (set.isEmpty()) {
            ui.note(I18n.t("Список пуст."));
            return;
        }
        ui.flowBegin();
        String remove = null;
        for (String id : set) {
            R c = ui.flow(Math.min(ui.lw, 130), 20);
            R x = new R(c.x2() - 16, c.y + 3, 14, 14);
            if (ui.tapped(c)) remove = id;
            entityCard(ui, c, id, false, ui.hovered(c), true);
            ui.textC("×", x, 0xFFFF6B6B);
        }
        ui.flowEnd();
        ui.note(I18n.t("Нажмите на карточку, чтобы убрать её из списка."));
        if (ui.button(ui.row(16), I18n.t("Очистить список"), false)) {
            set.clear();
            ConfigManager.markDirty();
        }
        if (remove != null) {
            set.remove(remove);
            ConfigManager.markDirty();
        }
    }

    private static void camera(Ui ui, RotationCfg r) {
        ui.title(I18n.t("Поворот камеры при ударе"));
        r.enabled = ui.toggle(I18n.t("Поворачивать камеру при ударе"), r.enabled);
        ui.hint(I18n.t("После удара камера плавно уходит в выбранную сторону и возвращается."));
        if (!r.enabled) {
            ui.note(I18n.t("Выключено: камера при ударах не двигается."));
            return;
        }
        r.onManual = ui.toggle(I18n.t("Также при моих ударах"), r.onManual);
        ui.hint(I18n.t("Выключено: камера крутится только при ударах автоатаки."));

        ui.title(I18n.t("Куда крутить"));
        ui.hint(I18n.t("Нажмите или проведите по кругу: стрелка показывает, в какую сторону уйдёт камера."));
        r.dirDeg = ui.compass(r.dirDeg, r.dirSpread, 64);
        R[] q = ui.row(18).cols(4, 3);
        if (ui.button(q[0], I18n.t("Вправо"), Math.round(r.dirDeg) == 0)) r.dirDeg = 0;
        if (ui.button(q[1], I18n.t("Вверх"), Math.round(r.dirDeg) == 90)) r.dirDeg = 90;
        if (ui.button(q[2], I18n.t("Влево"), Math.round(r.dirDeg) == 180)) r.dirDeg = 180;
        if (ui.button(q[3], I18n.t("Вниз"), Math.round(r.dirDeg) == 270)) r.dirDeg = 270;
        r.dirDeg = ui.slider(I18n.t("Направление"), r.dirDeg, 0f, 359f, 1f, "°", "%.0f");
        r.angle = ui.slider(I18n.t("Насколько повернуть"), r.angle, 1f, 360f, 1f, "°", "%.0f");
        double rad = Math.toRadians(r.dirDeg);
        long ay = Math.round(r.angle * Math.cos(rad)), ap = Math.round(r.angle * Math.sin(rad));
        ui.hint(I18n.t("Итого: ") + (ay >= 0 ? I18n.t("вправо ") : I18n.t("влево ")) + Math.abs(ay) + I18n.t("° и ") + (ap >= 0 ? I18n.t("вверх ") : I18n.t("вниз ")) + Math.abs(ap) + "°.");

        ui.title(I18n.t("Разброс"));
        r.dirSpread = ui.slider(I18n.t("Разброс направления ±"), r.dirSpread, 0f, 180f, 1f, "°", "%.0f");
        ui.hint(I18n.t("Каждый раз направление чуть отклоняется на случайный угол в этих пределах. На круге показано бледными линиями."));
        r.angleSpread = ui.slider(I18n.t("Разброс расстояния ±"), r.angleSpread, 0f, 180f, 1f, "°", "%.0f");
        ui.hint(I18n.t("Насколько случайно меняется угол поворота."));
        r.regenerate = ui.toggle(I18n.t("Новое значение при каждом ударе"), r.regenerate);
        ui.hint(I18n.t("Выключено: случайные значения выбираются один раз и дальше повторяются."));

        ui.title(I18n.t("Скорость"));
        r.speed = ui.slider(I18n.t("Скорость поворота"), r.speed, 0.5f, 180f, 0.5f, I18n.t(" °/тик"));
        r.returnEnabled = ui.toggle(I18n.t("Возвращать камеру назад"), r.returnEnabled);
        if (r.returnEnabled) r.returnSpeed = ui.slider(I18n.t("Скорость возвращения"), r.returnSpeed, 0.5f, 180f, 0.5f, I18n.t(" °/тик"));
        ui.note(I18n.t("Камера возвращается плавно, только на тот угол, который добавил мод. Если камеру перехватывает другой мод (например, Freelook), поворот сам отменяется."));
    }

    // ------------------------------------------------------------------ CHAT

    static void chat(Ui ui, MainScreen s) {
        Module m = ModuleManager.get("autochat");
        ChatCfg c = cfg().chat;
        moduleToggle(ui, m);
        ui.title(I18n.t("Отправка"));
        c.intervalMs = ui.sliderInt(I18n.t("Интервал"), c.intervalMs / 1000, 1, 600, 1, I18n.t(" с")) * 1000;
        c.initialDelayMs = ui.sliderInt(I18n.t("Задержка перед первым"), c.initialDelayMs / 1000, 0, 300, 1, I18n.t(" с")) * 1000;
        c.mode = ui.segmented(new String[]{I18n.t("По порядку"), I18n.t("Случайно")}, "RANDOM".equals(c.mode) ? 1 : 0) == 1 ? "RANDOM" : "SEQUENTIAL";
        c.randomDelay = ui.toggle(I18n.t("Случайная задержка в диапазоне"), c.randomDelay);
        if (c.randomDelay) {
            c.minDelayMs = ui.sliderInt(I18n.t("Минимум"), c.minDelayMs / 1000, 1, 600, 1, I18n.t(" с")) * 1000;
            c.maxDelayMs = ui.sliderInt(I18n.t("Максимум"), c.maxDelayMs / 1000, 1, 600, 1, I18n.t(" с")) * 1000;
            if (c.maxDelayMs < c.minDelayMs) c.maxDelayMs = c.minDelayMs;
        }
        ui.space(3);
        ui.title(I18n.t("Сообщения (") + c.messages.size() + ")");
        messageEditor(ui, s, c.messages);
        ui.note(I18n.t("Максимум ") + AutoChat.MAX_LEN + I18n.t(" символов. Сообщения со знаком / отправляются как команды. На многих серверах есть антиспам — не ставьте слишком малый интервал."));
        ui.space(8);
        ReplyCfg rp = cfg().reply;
        ui.title(I18n.t("Auto Reply (ответ на упоминание ника)"));
        moduleToggle(ui, ModuleManager.get("autoreply"));
        rp.cooldownMs = ui.sliderInt(I18n.t("Не чаще, чем раз в"), rp.cooldownMs / 1000, 2, 600, 1, I18n.t(" с")) * 1000;
        ui.label(I18n.t("Варианты ответа (") + rp.replies.size() + "):", ThemeManager.dim());
        messageEditor(ui, s, rp.replies);
        ui.note(I18n.t("Срабатывает, когда в чате встречается ваш ник. Ответ уходит через 1,5–4 секунды, как у человека."));
    }

    private static void messageEditor(Ui ui, MainScreen s, List<String> list) {
        if (ui.button(ui.row(16), I18n.t("+ Добавить сообщение"), true)) {
            s.modal = Modals.textDialog(I18n.t("Новое сообщение"), "", I18n.t("Текст или /команда"), AutoChat.MAX_LEN, v -> {
                if (v.isEmpty()) return false;
                list.add(v);
                ConfigManager.markDirty();
                return true;
            });
        }
        int remove = -1;
        for (int i = 0; i < list.size(); i++) {
            R r = ui.row(22);
            boolean hov = ui.hovered(r);
            R del = new R(r.x2() - 20, r.y + 3, 17, 16);
            R edit = new R(r.x2() - 20 - 34, r.y + 3, 32, 16);
            final int idx = i;
            if (ui.tapped(del)) remove = i;
            else if (ui.tapped(edit)) {
                s.modal = Modals.textDialog(I18n.t("Редактирование"), list.get(i), I18n.t("Текст или /команда"), AutoChat.MAX_LEN, v -> {
                    if (v.isEmpty()) return false;
                    list.set(idx, v);
                    ConfigManager.markDirty();
                    return true;
                });
            }
            ui.card(r, hov);
            ui.text((i + 1) + ".", r.x + 5, r.y + 7, ThemeManager.dim());
            ui.text(ui.fit(list.get(i), r.w - 20 - 34 - 28), r.x + 20, r.y + 7, ThemeManager.text());
            ui.buttonBox(edit, ui.hovered(edit), false);
            ui.textC(I18n.t("Изм."), edit, ThemeManager.text());
            ui.buttonBox(del, ui.hovered(del), false);
            ui.textC("×", del, 0xFFFF6B6B);
        }
        if (remove >= 0) {
            list.remove(remove);
            ConfigManager.markDirty();
        }
        if (list.isEmpty()) ui.note(I18n.t("Список пуст."));
    }

    // ------------------------------------------------------------------ SETTINGS

    static void settings(Ui ui, MainScreen s) {
        s.tab = ui.segmented(new String[]{I18n.t("Клавиши"), I18n.t("Профили"), I18n.t("Вид"), I18n.t("Журнал")}, s.tab);
        ui.space(4);
        switch (s.tab) {
            case 0 -> keys(ui, s);
            case 1 -> profiles(ui, s);
            case 2 -> look(ui, s);
            default -> log(ui, s);
        }
    }

    // ------------------------------------------------------------------ KEYS

    static void keys(Ui ui, MainScreen s) {
        ui.title(I18n.t("Горячие клавиши"));
        if (s.listening != null) {
            R r = ui.row(16);
            ui.fill(r.x, r.y, r.w, r.h, Ui.argb(ThemeManager.accent(), 0x55));
            ui.textC(I18n.t("Нажмите клавишу…  (Esc — отмена)"), r, ThemeManager.text());
        } else if (s.keyInfo != null) {
            ui.label(s.keyInfo, s.keyWarn ? 0xFFFFB86B : 0xFF7FE0A0);
        } else {
            ui.note(I18n.t("Нажмите «Назначить», затем клавишу или боковую/среднюю кнопку мыши."));
        }
        ui.space(2);
        for (String id : List.of("menu", "panic", "afkwindow")) bindRow(ui, s, id);
        ui.space(4);
        ui.title(I18n.t("Быстрые действия"));
        for (var act : dev.nodevin.tweaks.modules.ActionBinds.ALL) bindRow(ui, s, act.id());
        ui.space(4);
        ui.title(I18n.t("Включение модулей"));
        for (Module m : ModuleManager.all()) bindRow(ui, s, m.id);
        ui.space(4);
        if (ui.button(ui.row(16), I18n.t("Сбросить клавиши по умолчанию"), false)) {
            Settings.defaultBinds(cfg().binds);
            for (var act : dev.nodevin.tweaks.modules.ActionBinds.ALL) cfg().binds.put(act.id(), -1);
            ConfigManager.markDirty();
        }
        ui.note(I18n.t("Левая и правая кнопки мыши не назначаются — клик отменяет ожидание."));
    }

    /** Строка «действие — клавиша — назначить». Используется на странице клавиш и во вкладке быстрых действий. */
    static void bindRow(Ui ui, MainScreen s, String id) {
        int code = cfg().binds.getOrDefault(id, -1);
        boolean narrow = ui.lw < 250;
        R r = ui.row(narrow ? 40 : 26);
        ui.card(r, false);
        int by = narrow ? r.y + 21 : r.y + 5;
        R clr = new R(r.x2() - 20, by, 16, 16);
        R set = new R(clr.x - 80, by, 76, 16);
        boolean listening = id.equals(s.listening);
        // название — сверху (или слева, если места хватает), текущая клавиша — под ним
        int nameW = narrow ? r.w - 12 : r.w - 114;
        ui.text(ui.fit(KeybindManager.moduleTitle(id), nameW), r.x + 6, r.y + (narrow ? 4 : 4), ThemeManager.text());
        ui.text(listening ? I18n.t("нажмите клавишу…") : ui.fit(KeybindManager.keyName(code), narrow ? set.x - r.x - 10 : nameW),
                r.x + 6, narrow ? r.y + 25 : r.y + 15, code < 0 ? ThemeManager.dim() : ThemeManager.accent());
        if (ui.tapped(clr)) {
            cfg().binds.put(id, -1);
            ConfigManager.markDirty();
            s.keyInfo = null;
        }
        if (ui.tapped(set)) {
            s.listening = listening ? null : id;
            s.keyInfo = null;
        }
        ui.buttonBox(set, ui.hovered(set), listening);
        ui.textC(listening ? I18n.t("Отмена") : I18n.t("Назначить"), set, listening ? ThemeManager.onAccent() : ThemeManager.text());
        ui.buttonBox(clr, ui.hovered(clr), false);
        ui.textC("×", clr, 0xFFFF6B6B);
        String conf = KeybindManager.conflict(id, code);
        if (conf != null) {
            R w = ui.row(10);
            ui.text(ui.fit(I18n.t("! Совпадает: ") + conf, w.w - 8), w.x + 4, w.y, 0xFFFFB86B);
        }
    }

    // ------------------------------------------------------------------ PROFILES

    static void profiles(Ui ui, MainScreen s) {
        ui.title(I18n.t("Профили"));
        if (s.flash != null && System.currentTimeMillis() < s.flashUntil) ui.label(s.flash, 0xFF7FE0A0);
        ui.note(I18n.t("Профиль хранит настройки всех модулей, тему, акцент и клавиши. Активные модули при смене профиля не выключаются."));
        String active = ProfileManager.active();
        String act = null, del = null, ren = null;
        for (String name : ProfileManager.list()) {
            boolean isActive = name.equals(active);
            R r = ui.row(26);
            R bDel = new R(r.x2() - 20, r.y + 5, 17, 16);
            R bRen = new R(bDel.x - 34, r.y + 5, 32, 16);
            R bSel = new R(bRen.x - 58, r.y + 5, 56, 16);
            if (ui.tapped(bDel)) {
                if (name.equals(s.confirmDelete)) del = name;
                else s.confirmDelete = name;
            } else if (ui.tapped(bRen)) ren = name;
            else if (!isActive && ui.tapped(bSel)) act = name;
            ui.card(r, false);
            if (isActive) ui.fill(r.x, r.y + 2, 2, r.h - 4, ThemeManager.accent());
            ui.text(ui.fit(name, bSel.x - r.x - 12), r.x + 8, r.y + 9, ThemeManager.text());
            ui.buttonBox(bSel, !isActive && ui.hovered(bSel), isActive);
            ui.textC(isActive ? I18n.t("Активен") : I18n.t("Выбрать"), bSel, isActive ? ThemeManager.onAccent() : ThemeManager.text());
            ui.buttonBox(bRen, ui.hovered(bRen), false);
            ui.textC(I18n.t("Изм."), bRen, ThemeManager.text());
            boolean conf = name.equals(s.confirmDelete);
            ui.buttonBox(bDel, ui.hovered(bDel), conf);
            ui.textC("×", bDel, conf ? ThemeManager.onAccent() : 0xFFFF6B6B);
        }
        if (s.confirmDelete != null) ui.note(I18n.t("Нажмите × ещё раз, чтобы удалить «") + s.confirmDelete + "».");
        if (act != null) {
            ProfileManager.switchTo(act);
            s.flash(I18n.t("Профиль «") + act + I18n.t("» загружен"));
            s.confirmDelete = null;
        }
        if (del != null) {
            boolean ok = ProfileManager.delete(del);
            s.flash(ok ? I18n.t("Профиль удалён") : I18n.t("Нельзя удалить последний профиль"));
            s.confirmDelete = null;
        }
        if (ren != null) {
            final String old = ren;
            s.modal = Modals.textDialog(I18n.t("Переименовать профиль"), old, I18n.t("Имя профиля"), 24, v -> {
                boolean ok = ProfileManager.rename(old, v);
                if (ok) s.flash(I18n.t("Профиль переименован"));
                return ok;
            });
        }
        ui.space(4);
        R[] b = ui.row(18).cols(3, 3);
        if (ui.button(b[0], I18n.t("+ Новый"), true)) {
            s.modal = Modals.textDialog(I18n.t("Новый профиль (копия текущего)"), "", I18n.t("Имя профиля"), 24, v -> {
                boolean ok = ProfileManager.create(v);
                if (ok) s.flash(I18n.t("Профиль «") + v + I18n.t("» создан"));
                return ok;
            });
        }
        if (ui.button(b[1], I18n.t("Экспорт"), false)) {
            ui.mc.keyboardHandler.setClipboard(ProfileManager.export());
            s.flash(I18n.t("Конфигурация скопирована в буфер обмена"));
        }
        if (ui.button(b[2], I18n.t("Импорт"), false)) {
            String json = ui.mc.keyboardHandler.getClipboard();
            if (ConfigManager.parse(json) == null) s.flash(I18n.t("В буфере обмена нет корректной конфигурации"));
            else s.modal = Modals.textDialog(I18n.t("Импорт: имя нового профиля"), "Imported", I18n.t("Имя профиля"), 24, v -> {
                boolean ok = ProfileManager.importAs(v, json);
                if (ok) s.flash(I18n.t("Профиль «") + v + I18n.t("» импортирован"));
                return ok;
            });
        }
        ui.space(2);
        var entry = ui.mc.getCurrentServer();
        if (entry != null) {
            String bound = ConfigManager.serverProfile(entry.ip);
            ui.note(I18n.t("Сервер: ") + entry.ip + (bound != null ? I18n.t(" → профиль «") + bound + "»" : I18n.t(" (профиль не привязан)")));
            R[] sb = ui.row(18).cols(2, 3);
            if (ui.button(sb[0], I18n.t("Привязать «") + active + "»", true)) {
                ConfigManager.bindServer(entry.ip, active);
                s.flash(I18n.t("Профиль «") + active + I18n.t("» привязан к серверу"));
            }
            if (ui.button(sb[1], I18n.t("Отвязать"), false)) {
                ConfigManager.bindServer(entry.ip, null);
                s.flash(I18n.t("Привязка снята"));
            }
        } else {
            ui.note(I18n.t("Подключитесь к серверу, чтобы привязать к нему профиль — он будет включаться при входе."));
        }
        ui.note(I18n.t("Экспорт копирует JSON текущих настроек в буфер обмена; импорт создаёт новый профиль из буфера."));
    }

    // ------------------------------------------------------------------ LOOK

    static void look(Ui ui, MainScreen s) {
        Settings c = cfg();
        ui.title("Язык / Language");
        int li = "RU".equals(c.language) ? 1 : "EN".equals(c.language) ? 2 : 0;
        int ni = ui.segmented(new String[]{"Auto", "Русский", "English"}, li);
        if (ni != li) {
            c.language = ni == 1 ? "RU" : ni == 2 ? "EN" : "AUTO";
            ConfigManager.markDirty();
        }
        ui.hint("Авто: язык игры. Русский для ru, uk, be, kk, иначе английский.");
        ui.space(6);
        ui.title(I18n.t("Картинки в Студии"));
        c.tweaks.imageQuality = ui.sliderInt(I18n.t("Качество (1 — быстрее, 3 — чётче)"), c.tweaks.imageQuality, 1, 3, 1, "");
        ui.space(6);
        ui.title(I18n.t("Модули"));
        c.tweaks.rememberModules = ui.toggle(I18n.t("Помнить включённые модули"), c.tweaks.rememberModules);
        ui.space(6);
        ui.title(I18n.t("Тема"));
        for (Kind k : Kind.values()) {
            R r = ui.row(34);
            boolean sel = ThemeManager.kind() == k;
            if (ui.tapped(r)) ThemeManager.set(k);
            ui.card(r, ui.hovered(r));
            if (sel) {
                int ac = ThemeManager.accent();
                ui.fill(r.x, r.y, r.w, 1, ac);
                ui.fill(r.x, r.y2() - 1, r.w, 1, ac);
                ui.fill(r.x, r.y, 1, r.h, ac);
                ui.fill(r.x2() - 1, r.y, 1, r.h, ac);
            }
            // мини-превью
            R pv = new R(r.x + 6, r.y + 6, 36, 22);
            switch (k) {
                case MINIMALISM -> {
                    ui.fill(pv.x, pv.y, pv.w, pv.h, 0xFF0D0D0F);
                    ui.fill(pv.x + 3, pv.y + 3, 16, 3, 0xFF000000 | c.accent);
                    ui.fill(pv.x + 3, pv.y + 9, 28, 2, 0xFF2A2A30);
                    ui.fill(pv.x + 3, pv.y + 13, 22, 2, 0xFF2A2A30);
                }
                case GLASS -> {
                    g(ui, pv, 0xFF1D2650, 0xFF42205C);
                    ui.rrect(pv.x + 3, pv.y + 4, 30, 14, 4, 0x55FFFFFF);
                }
                case MINECRAFT -> {
                    ui.fill(pv.x, pv.y, pv.w, pv.h, 0xFF2E2E2E);
                    ui.fill(pv.x + 3, pv.y + 4, 30, 6, 0xFF6F6F6F);
                    ui.fill(pv.x + 3, pv.y + 12, 30, 6, 0xFF5DB33A);
                }
            }
            ui.text(k.title, r.x + 50, r.y + 8, ThemeManager.text());
            ui.text(switch (k) {
                case MINIMALISM -> I18n.t("Тёмная, чёткая, с акцентом");
                case GLASS -> I18n.t("Матовое стекло: свой цвет и прозрачность");
                case MINECRAFT -> I18n.t("Игровой стиль с пиксельными деталями");
            }, r.x + 50, r.y + 19, ThemeManager.dim());
        }
        ui.space(4);
        ui.title(I18n.t("Цвет акцента"));
        if (!ThemeManager.usesAccent()) {
            ui.note(I18n.t("В теме Minecraft акцент фиксированный (зелёный). Выбранный цвет применится в Minimalism и «Матовом стекле»."));
        }
        ui.flowBegin();
        for (int i = 0; i < ThemeManager.ACCENTS.length; i++) {
            R sw = ui.flow(24, 24);
            if (ui.tapped(sw)) {
                c.accent = ThemeManager.ACCENTS[i];
                s.hexBuf = String.format("%06X", c.accent);
                ConfigManager.markDirty();
            }
            int col = 0xFF000000 | ThemeManager.ACCENTS[i];
            ui.rrect(sw.x, sw.y, sw.w, sw.h, 3, 0xFF000000);
            ui.rrect(sw.x + 1, sw.y + 1, sw.w - 2, sw.h - 2, 3, col);
            if ((c.accent & 0xFFFFFF) == ThemeManager.ACCENTS[i]) {
                ui.fill(sw.x + 9, sw.y + 9, 6, 6, ThemeManager.ACCENTS[i] == 0xFFFFFF || ThemeManager.ACCENTS[i] == 0xF5C518 ? 0xFF000000 : 0xFFFFFFFF);
            }
        }
        ui.flowEnd();
        if (s.hexBuf == null) s.hexBuf = String.format("%06X", c.accent);
        R hr = ui.row(18);
        ui.text("HEX  #", hr.x, hr.y + 5, ThemeManager.dim());
        R f = new R(hr.x + 42, hr.y, 70, 18);
        String nv = ui.textField(f, s.hexBuf, "RRGGBB", 6).toUpperCase().replaceAll("[^0-9A-F]", "");
        s.hexBuf = nv;
        if (nv.length() == 6) {
            int v = Integer.parseInt(nv, 16);
            if (v != (c.accent & 0xFFFFFF)) {
                c.accent = v;
                ConfigManager.markDirty();
            }
        }
        R pvw = new R(f.x2() + 8, hr.y + 1, 16, 16);
        ui.rrect(pvw.x, pvw.y, 16, 16, 3, 0xFF000000 | c.accent);
        if (ThemeManager.kind() == Kind.GLASS) {
            ui.space(4);
            ui.title(I18n.t("Матовое стекло"));
            int pct = Math.round(c.glassAlpha * 100f / 255f);
            int np = ui.sliderInt(I18n.t("Непрозрачность стекла"), Math.max(40, pct), 40, 100, 5, " %");
            if (np != pct) {
                c.glassAlpha = Math.round(np * 255f / 100f);
                ConfigManager.markDirty();
            }
            ui.text(I18n.t("Цвет стекла"), ui.lx, ui.ly, ThemeManager.dim());
            ui.space(11);
            ui.flowBegin();
            for (int gc : ThemeManager.GLASS_COLORS) {
                R sw = ui.flow(24, 24);
                if (ui.tapped(sw)) {
                    c.glassColor = gc;
                    s.glassHexBuf = String.format("%06X", gc);
                    ConfigManager.markDirty();
                }
                ui.rrect(sw.x, sw.y, sw.w, sw.h, 3, (c.glassColor & 0xFFFFFF) == gc ? 0xFFFFFFFF : 0xFF000000);
                ui.rrect(sw.x + 1, sw.y + 1, sw.w - 2, sw.h - 2, 3, 0xFF000000 | gc);
            }
            ui.flowEnd();
            if (s.glassHexBuf == null) s.glassHexBuf = String.format("%06X", c.glassColor);
            R gr = ui.row(18);
            ui.text("HEX  #", gr.x, gr.y + 5, ThemeManager.dim());
            R gf = new R(gr.x + 42, gr.y, 70, 18);
            String gv = ui.textField(gf, s.glassHexBuf, "RRGGBB", 6).toUpperCase().replaceAll("[^0-9A-F]", "");
            s.glassHexBuf = gv;
            if (gv.length() == 6) {
                int v = Integer.parseInt(gv, 16);
                if (v != (c.glassColor & 0xFFFFFF)) {
                    c.glassColor = v;
                    ConfigManager.markDirty();
                }
            }
            ui.rrect(gf.x2() + 8, gr.y + 1, 16, 16, 3, 0xFF000000 | c.glassColor);
            ui.note(I18n.t("Это тонировка без размытия: Minecraft не умеет размывать картинку игры под окном. Чем меньше непрозрачность, тем лучше видна игра за окном."));
        }
        ui.space(4);
        ui.title(I18n.t("Прочее"));
        c.notifications = ui.toggle(I18n.t("Сообщения о включении модулей"), c.notifications);
        c.hud = ui.toggle(I18n.t("Плашка со списком включённых модулей"), c.hud);
        if (c.hud) c.hudCorner = ui.segmented(new String[]{I18n.t("Л-верх"), I18n.t("П-верх"), I18n.t("Л-низ"), I18n.t("П-низ")}, c.hudCorner);
        ui.note(I18n.t("Версия мода: ") + NodeTweaks.VERSION + I18n.t(". Масштаб интерфейса можно менять в настройках видео Minecraft (Масштаб GUI)."));
    }

    private static void g(Ui ui, R r, int top, int bottom) {
        ui.g.fillGradient(r.x, r.y, r.x2(), r.y2(), top, bottom);
    }

    // ------------------------------------------------------------------ LOG

    static void log(Ui ui, MainScreen s) {
        ui.title(I18n.t("Статистика сессии"));
        ui.label(I18n.t("Ударов: ") + Stats.hits + I18n.t("   Съедено: ") + Stats.eaten + I18n.t("   Сообщений: ") + Stats.messages, ThemeManager.text());
        ui.label(I18n.t("Рыбы: ") + Stats.fish + I18n.t("   Щит: ") + Stats.shields + I18n.t("   Тотемов: ") + Stats.totems + I18n.t("   Брони: ") + Stats.armor, ThemeManager.text());
        if (ui.button(ui.row(16), I18n.t("Сбросить статистику и журнал"), false)) Stats.reset();
        ui.space(4);
        ui.title(I18n.t("Журнал событий"));
        List<String> lines = Stats.lines();
        if (lines.isEmpty()) ui.note(I18n.t("Пока пусто."));
        for (String l : lines) {
            R r = ui.row(10);
            ui.text(ui.fit(l, r.w), r.x, r.y, ThemeManager.dim());
        }
    }
}
