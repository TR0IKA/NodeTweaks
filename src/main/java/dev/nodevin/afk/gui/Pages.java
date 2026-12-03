package dev.nodevin.afk.gui;

import dev.nodevin.afk.NodevinAFK;
import dev.nodevin.afk.combat.EntityCategory;
import dev.nodevin.afk.combat.EntityCatalog;
import dev.nodevin.afk.config.ConfigManager;
import dev.nodevin.afk.config.Settings;
import dev.nodevin.afk.config.Settings.*;
import dev.nodevin.afk.gui.ThemeManager.Kind;
import dev.nodevin.afk.gui.components.Ui;
import dev.nodevin.afk.gui.components.Ui.R;
import dev.nodevin.afk.keybind.KeybindManager;
import dev.nodevin.afk.modules.AutoChat;
import dev.nodevin.afk.modules.Module;
import dev.nodevin.afk.modules.ModuleManager;
import dev.nodevin.afk.profile.ProfileManager;
import dev.nodevin.afk.util.ItemCatalog;
import net.minecraft.entity.EntityType;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import dev.nodevin.afk.util.Stats;

import java.util.*;

/** Содержимое страниц. Здесь только отрисовка и запись настроек — игровая логика живёт в модулях. */
public final class Pages {
    private Pages() {}

    private static Settings cfg() {
        return ConfigManager.get();
    }

    // ------------------------------------------------------------------ shared pieces

    private static void moduleToggle(Ui ui, Module m) {
        boolean on = ui.toggle("Включить: " + m.name, m.isEnabled());
        if (on != m.isEnabled()) m.setEnabled(on);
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
        return Modals.entityPicker(cat.title + ": разрешённые типы", () -> EntityCatalog.list(cat),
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
        ui.text(active > 0 ? "Активно модулей: " + active : "Все модули выключены", st.x + 11, st.y + 3, ThemeManager.text());
        ui.note("Профиль: " + ProfileManager.active() + "  ·  Тема: " + ThemeManager.kind().title);
        ui.note("Сессия: ударов " + Stats.hits + " · съедено " + Stats.eaten + " · сообщений " + Stats.messages);
        ui.space(3);
        ui.title("Модули");
        int colsN = ui.lw >= 300 ? 2 : 1;
        int cw = (ui.lw - 3 * (colsN - 1)) / colsN;
        ui.flowBegin();
        for (Module m : ModuleManager.all()) {
            R c = ui.flow(cw, 40);
            R sw = new R(c.x2() - 34, c.y + 14, 30, 12);
            boolean swTap = ui.tapped(sw);
            if (swTap) m.toggle();
            boolean hov = ui.hovered(c);
            if (!swTap && ui.tapped(c)) s.openModulePage(m.id);
            ui.card(c, hov);
            ui.item(m.icon, c.x + 6, c.y + 12);
            ui.dot(c.x + 26, c.y + 6, m.isEnabled());
            ui.text(ui.fit(m.name, c.w - 70), c.x + 35, c.y + 5, ThemeManager.text());
            ui.text(ui.fit(m.description, c.w - 66), c.x + 26, c.y + 23, ThemeManager.dim());
            ui.drawSwitch(sw, ui.anim(m.id.hashCode(), m.isEnabled() ? 1 : 0));
        }
        ui.flowEnd();
        ui.space(2);
        R[] b = ui.row(18).cols(3, 3);
        if (ui.button(b[0], "Профили", false)) s.page = MainScreen.Page.PROFILES;
        if (ui.button(b[1], "Внешний вид", false)) s.page = MainScreen.Page.LOOK;
        if (ui.button(b[2], "Клавиши", false)) s.page = MainScreen.Page.KEYS;
        ui.space(2);
        R[] pr = ui.row(18).cols(2, 3);
        if (ui.button(pr[0], "Запустить пресет", true)) {
            for (Module m : ModuleManager.all()) m.setEnabled(cfg().presetModules.contains(m.id));
        }
        if (ui.button(pr[1], "Запомнить включённые", false)) {
            cfg().presetModules = new ArrayList<>();
            for (Module m : ModuleManager.all()) if (m.isEnabled()) cfg().presetModules.add(m.id);
            ConfigManager.markDirty();
            s.flash("Пресет сохранён (" + cfg().presetModules.size() + " модулей)");
        }
        if (s.flash != null && System.currentTimeMillis() < s.flashUntil) ui.note(s.flash);
        R[] stop = ui.row(18).cols(1, 0);
        if (ui.button(stop[0], "Выключить все модули", false)) ModuleManager.stopAll();
    }

    // ------------------------------------------------------------------ ATTACK

    static void attack(Ui ui, MainScreen s) {
        Module m = ModuleManager.get("autoattack");
        AttackCfg c = cfg().attack;
        moduleToggle(ui, m);
        s.attackTab = ui.segmented(new String[]{"Общие", "Цели", "Списки", "Камера"}, s.attackTab);
        ui.space(4);
        switch (s.attackTab) {
            case 0 -> {
                ui.title("Темп и дальность");
                c.intervalMs = ui.sliderInt("Время между ударами", c.intervalMs, 50, 2000, 25, " мс");
                c.radius = ui.slider("Радиус обнаружения", c.radius, 1f, 6f, 0.1f, " бл.");
                c.respectCooldown = ui.toggle("Учитывать перезарядку оружия", c.respectCooldown);
                c.requireSight = ui.toggle("Не бить сквозь стены", c.requireSight);
                c.crit = ui.toggle("Критические удары (прыжок + удар на спуске)", c.crit);
                c.weaponOnly = ui.toggle("Бить только с оружием в руке", c.weaponOnly);
                c.autoSwitch = ui.toggle("Брать лучшее оружие из хотбара", c.autoSwitch);
                c.pauseBelowHearts = ui.sliderInt("Пауза при здоровье ≤ (0 = выкл)", c.pauseBelowHearts, 0, 10, 1, " сердец");
                ui.text("Приоритет цели", ui.lx, ui.ly, ThemeManager.dim());
                ui.space(11);
                c.priority = ui.segmented(new String[]{"Ближайшая", "Меньше здоровья"}, "LOWEST_HEALTH".equals(c.priority) ? 1 : 0) == 1 ? "LOWEST_HEALTH" : "NEAREST";
                c.aim = ui.toggle("Наводиться на цель", c.aim);
                if (c.aim) c.aimSpeed = ui.slider("Скорость наведения", c.aimSpeed, 1f, 60f, 1f, " °/тик", "%.0f");
                ui.note("Дальность считается от глаз до хитбокса цели и не больше дальности удара сервера (обычно 3 блока) — дальше сервер удар не засчитает.");
                ui.note("Удар происходит, только когда прошёл заданный интервал И оружие перезарядилось — быстрее допустимого темпа мод не бьёт.");
                ui.note("Автоеда и автовосстановление имеют приоритет: пока идёт употребление предмета, атака ждёт.");
            }
            case 1 -> targets(ui, s, c);
            case 2 -> lists(ui, s, c);
            default -> camera(ui, c.rotation);
        }
    }

    private static void targets(Ui ui, MainScreen s, AttackCfg c) {
        ui.title("Категории целей");
        ui.note("По умолчанию включены только враждебные мобы.");
        for (EntityCategory cat : EntityCategory.values()) {
            CategoryCfg cc = c.cat(cat);
            cc.enabled = ui.toggle(cat.title, cc.enabled);
            if (cat != EntityCategory.PLAYERS) {
                int total = EntityCatalog.list(cat).size();
                String l = cat == EntityCategory.OTHER
                        ? "Разрешённые типы: " + countAllowed(cc, cat) + " из " + total + " (по умолчанию ни одного)"
                        : "Типы: " + countAllowed(cc, cat) + " из " + total;
                if (ui.button(ui.row(16), l, false)) s.modal = categoryPicker(cat);
            }
            ui.space(3);
        }
        ui.note("Чёрный список главнее всего. Белый список разрешает тип, даже если категория выключена.");
    }

    private static void lists(Ui ui, MainScreen s, AttackCfg c) {
        listSection(ui, s, "Белый список", "Разрешены всегда (если нет в чёрном)", c.whitelist);
        ui.space(6);
        listSection(ui, s, "Чёрный список", "Не бьются никогда — приоритет над всем", c.blacklist);
        ui.space(6);
        ui.title("Друзья (ники игроков)");
        ui.note("Эти игроки никогда не будут целью автоатаки и не вызывают срабатывание Safety.");
        if (ui.button(ui.row(16), "+ Добавить ник", true)) {
            s.modal = Modals.textDialog("Ник друга", "", "Ник игрока", 16, v -> {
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
            if (ui.tapped(fx)) rem = f;
            ui.card(fc, ui.hovered(fc));
            ui.text(ui.fit(f, fc.w - 26), fc.x + 6, fc.y + 6, ThemeManager.text());
            ui.textC("×", fx, 0xFFFF6B6B);
        }
        ui.flowEnd();
        if (rem != null) {
            c.friends.remove(rem);
            ConfigManager.markDirty();
        }
    }

    private static void listSection(Ui ui, MainScreen s, String title, String sub, Set<String> set) {
        ui.title(title);
        ui.note(sub);
        if (ui.button(ui.row(16), "+ Добавить / убрать (с поиском)", true)) {
            s.modal = Modals.entityPicker(title, EntityCatalog::all, set::contains, id -> {
                if (!set.remove(id)) set.add(id);
            }, null, null);
        }
        if (set.isEmpty()) {
            ui.note("Список пуст.");
            return;
        }
        ui.flowBegin();
        String remove = null;
        for (String id : set) {
            R c = ui.flow(Math.min(ui.lw, 130), 20);
            R x = new R(c.x2() - 16, c.y + 3, 14, 14);
            if (ui.tapped(x)) remove = id;
            entityCard(ui, c, id, false, ui.hovered(c), true);
            ui.textC("×", x, 0xFFFF6B6B);
        }
        ui.flowEnd();
        if (remove != null) {
            set.remove(remove);
            ConfigManager.markDirty();
        }
    }

    private static void camera(Ui ui, RotationCfg r) {
        ui.title("Поворот камеры при ударе");
        r.enabled = ui.toggle("Включить поворот камеры", r.enabled);
        if (!r.enabled) {
            ui.note("Выключено: камера при ударах не двигается.");
            return;
        }
        int mode = ui.segmented(new String[]{"Заданное направление", "Случайное направление"},
                "RANDOM".equals(r.mode) ? 1 : 0);
        r.mode = mode == 1 ? "RANDOM" : "FIXED";
        ui.space(3);
        String[] dirs = {"LEFT", "RIGHT", "UP", "DOWN"};
        String[] dirNames = {"Влево", "Вправо", "Вверх", "Вниз"};
        if (mode == 0) {
            ui.text("Угол поворота", ui.lx, ui.ly, ThemeManager.dim());
            ui.space(11);
            r.angle = ui.dial(r.angle, 56);
            r.direction = dirs[ui.segmented(dirNames, Math.max(0, Arrays.asList(dirs).indexOf(r.direction)))];
        } else {
            r.minAngle = ui.slider("Минимальный угол", r.minAngle, 1f, 180f, 1f, "°", "%.0f");
            r.maxAngle = ui.slider("Максимальный угол", r.maxAngle, 1f, 180f, 1f, "°", "%.0f");
            if (r.maxAngle < r.minAngle) r.maxAngle = r.minAngle;
            r.randomDirection = ui.toggle("Случайное направление", r.randomDirection);
            if (!r.randomDirection)
                r.direction = dirs[ui.segmented(dirNames, Math.max(0, Arrays.asList(dirs).indexOf(r.direction)))];
            r.regenerate = ui.toggle("Новое значение при каждом ударе", r.regenerate);
        }
        ui.space(3);
        ui.title("Скорость");
        r.speed = ui.slider("Скорость поворота", r.speed, 0.5f, 30f, 0.5f, " °/тик");
        r.returnEnabled = ui.toggle("Возвращать камеру", r.returnEnabled);
        if (r.returnEnabled) r.returnSpeed = ui.slider("Скорость возвращения", r.returnSpeed, 0.5f, 30f, 0.5f, " °/тик");
        ui.note("Камера возвращается плавно, только на тот угол, который добавил мод. При выключении автоатаки камера всегда возвращается.");
    }

    // ------------------------------------------------------------------ CHAT

    static void chat(Ui ui, MainScreen s) {
        Module m = ModuleManager.get("autochat");
        ChatCfg c = cfg().chat;
        moduleToggle(ui, m);
        ui.title("Отправка");
        c.intervalMs = ui.sliderInt("Интервал", c.intervalMs / 1000, 1, 600, 1, " с") * 1000;
        c.initialDelayMs = ui.sliderInt("Задержка перед первым", c.initialDelayMs / 1000, 0, 300, 1, " с") * 1000;
        c.mode = ui.segmented(new String[]{"По порядку", "Случайно"}, "RANDOM".equals(c.mode) ? 1 : 0) == 1 ? "RANDOM" : "SEQUENTIAL";
        c.randomDelay = ui.toggle("Случайная задержка в диапазоне", c.randomDelay);
        if (c.randomDelay) {
            c.minDelayMs = ui.sliderInt("Минимум", c.minDelayMs / 1000, 1, 600, 1, " с") * 1000;
            c.maxDelayMs = ui.sliderInt("Максимум", c.maxDelayMs / 1000, 1, 600, 1, " с") * 1000;
            if (c.maxDelayMs < c.minDelayMs) c.maxDelayMs = c.minDelayMs;
        }
        ui.space(3);
        ui.title("Сообщения (" + c.messages.size() + ")");
        messageEditor(ui, s, c.messages);
        ui.note("Максимум " + AutoChat.MAX_LEN + " символов. Сообщения со знаком / отправляются как команды. На многих серверах есть антиспам — не ставьте слишком малый интервал.");
        ui.space(8);
        ReplyCfg rp = cfg().reply;
        ui.title("Auto Reply (ответ на упоминание ника)");
        moduleToggle(ui, ModuleManager.get("autoreply"));
        rp.cooldownMs = ui.sliderInt("Не чаще, чем раз в", rp.cooldownMs / 1000, 2, 600, 1, " с") * 1000;
        ui.label("Варианты ответа (" + rp.replies.size() + "):", ThemeManager.dim());
        messageEditor(ui, s, rp.replies);
        ui.note("Срабатывает, когда в чате встречается ваш ник. Ответ уходит через 1,5–4 секунды, как у человека.");
    }

    private static void messageEditor(Ui ui, MainScreen s, List<String> list) {
        if (ui.button(ui.row(16), "+ Добавить сообщение", true)) {
            s.modal = Modals.textDialog("Новое сообщение", "", "Текст или /команда", AutoChat.MAX_LEN, v -> {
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
                s.modal = Modals.textDialog("Редактирование", list.get(i), "Текст или /команда", AutoChat.MAX_LEN, v -> {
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
            ui.textC("Изм.", edit, ThemeManager.text());
            ui.buttonBox(del, ui.hovered(del), false);
            ui.textC("×", del, 0xFFFF6B6B);
        }
        if (remove >= 0) {
            list.remove(remove);
            ConfigManager.markDirty();
        }
        if (list.isEmpty()) ui.note("Список пуст.");
    }

    // ------------------------------------------------------------------ FOOD

    static void food(Ui ui, MainScreen s) {
        Module m = ModuleManager.get("autofood");
        FoodCfg c = cfg().food;
        moduleToggle(ui, m);
        ui.title("Порог голода");
        c.thresholdUnits = ui.hungerBar(c.thresholdUnits, new ItemStack(Items.COOKED_CHICKEN));
        ui.note("Есть, когда голод ≤ " + c.thresholdUnits + " из 10 единиц (1 единица = 2 очка голода). Нажмите на нужную ножку.");
        ui.space(3);
        ui.title("Еда");
        R r = ui.row(26);
        ui.card(r, false);
        if (c.item.isEmpty()) {
            ui.text("Еда не выбрана", r.x + 8, r.y + 9, ThemeManager.dim());
        } else {
            ui.item(ItemCatalog.stack(c.item), r.x + 5, r.y + 5);
            ui.text(ui.fit(ItemCatalog.name(c.item), r.w - 34), r.x + 26, r.y + 9, ThemeManager.text());
        }
        R[] b = ui.row(18).cols(2, 3);
        if (ui.button(b[0], c.item.isEmpty() ? "Выбрать еду" : "Сменить еду", true)) {
            s.modal = Modals.itemPicker("Выбор еды", ItemCatalog::foods, id -> id.equals(c.item), id -> c.item = id, true);
        }
        if (ui.button(b[1], "Сбросить", false)) {
            c.item = "";
            ConfigManager.markDirty();
        }
        c.checkIntervalMs = ui.sliderInt("Интервал проверки", c.checkIntervalMs, 250, 5000, 250, " мс");
        ui.note("Мод ест только выбранный предмет. Если его нет в инвентаре — ничего не происходит и другая еда не берётся. Предмет из рюкзака временно меняется местами с активным слотом и возвращается обратно.");
    }

    // ------------------------------------------------------------------ EXTRAS

    static void extras(Ui ui, MainScreen s) {
        AntiIdleCfg ai = cfg().antiIdle;
        ui.title("Anti Idle");
        moduleToggle(ui, ModuleManager.get("antiidle"));
        ai.intervalMs = ui.sliderInt("Интервал", ai.intervalMs / 1000, 2, 300, 1, " с") * 1000;
        ai.swing = ui.toggle("Взмах рукой", ai.swing);
        ai.look = ui.toggle("Небольшой взгляд по сторонам", ai.look);
        ai.jump = ui.toggle("Прыжок", ai.jump);
        ai.sneak = ui.toggle("Приседание", ai.sneak);
        ai.step = ui.toggle("Шаг вперёд и назад", ai.step);
        ui.note("Каждый интервал выбирается одно случайное из включённых действий.");
        ui.space(8);
        ui.title("Auto Sprint");
        moduleToggle(ui, ModuleManager.get("autosprint"));
        ui.note("Удерживает спринт: достаточно идти вперёд.");
        ui.space(8);

        JumpCfg j = cfg().jump;
        ui.title("Auto Jump");
        moduleToggle(ui, ModuleManager.get("autojump"));
        j.intervalMs = ui.sliderInt("Интервал", j.intervalMs, 100, 10000, 50, " мс");
        j.onlyOnGround = ui.toggle("Только с земли", j.onlyOnGround);
        j.skipInLiquid = ui.toggle("Не прыгать в воде и лаве", j.skipInLiquid);
        j.skipWhileSneaking = ui.toggle("Не прыгать при приседании", j.skipWhileSneaking);
        ui.space(8);

        TurnCfg t = cfg().turn;
        ui.title("Auto Turn");
        moduleToggle(ui, ModuleManager.get("autoturn"));
        String[] dirs = {"LEFT", "RIGHT", "ALTERNATE"};
        t.direction = dirs[ui.segmented(new String[]{"Влево", "Вправо", "По очереди"},
                Math.max(0, Arrays.asList(dirs).indexOf(t.direction)))];
        t.intervalMs = ui.sliderInt("Интервал", t.intervalMs, 200, 60000, 100, " мс");
        t.stepAngle = ui.slider("Угол за поворот", t.stepAngle, 5f, 360f, 5f, "°", "%.0f");
        t.speed = ui.slider("Скорость", t.speed, 0.5f, 30f, 0.5f, " °/тик");
        ui.space(8);

        RecoveryCfg rc = cfg().recovery;
        ui.title("Auto Recovery");
        moduleToggle(ui, ModuleManager.get("autorecovery"));
        ui.text("Порог здоровья", ui.lx, ui.ly, ThemeManager.dim());
        ui.space(11);
        rc.healthHearts = ui.heartBar(rc.healthHearts);
        ui.note("Лечиться при здоровье ≤ " + rc.healthHearts + " из 10 сердец.");
        rc.cooldownMs = ui.sliderInt("Пауза между использованиями", rc.cooldownMs, 250, 10000, 250, " мс");
        if (ui.button(ui.row(16), "Разрешённые предметы: " + rc.items.size(), true)) {
            s.modal = Modals.itemPicker("Предметы для восстановления", ItemCatalog::foods, rc.items::contains, id -> {
                if (!rc.items.remove(id)) rc.items.add(id);
            }, false);
        }
        if (!rc.items.isEmpty()) {
            ui.flowBegin();
            for (String id : rc.items) {
                R c = ui.flow(Math.min(ui.lw, 120), 20);
                ui.card(c, false);
                ui.item(ItemCatalog.stack(id), c.x + 2, c.y + 2);
                ui.text(ui.fit(ItemCatalog.name(id), c.w - 24), c.x + 21, c.y + 6, ThemeManager.text());
            }
            ui.flowEnd();
        }
        ui.note("Работают предметы с компонентом еды (золотые яблоки и т. п.). Следуйте правилам вашего сервера.");
    }

    // ------------------------------------------------------------------ KEYS

    static void keys(Ui ui, MainScreen s) {
        ui.title("Горячие клавиши");
        if (s.listening != null) {
            R r = ui.row(16);
            ui.fill(r.x, r.y, r.w, r.h, Ui.argb(ThemeManager.accent(), 0x55));
            ui.textC("Нажмите клавишу…  (Esc — отмена)", r, ThemeManager.text());
        } else if (s.keyInfo != null) {
            ui.label(s.keyInfo, s.keyWarn ? 0xFFFFB86B : 0xFF7FE0A0);
        } else {
            ui.note("Нажмите «Назначить», затем клавишу или боковую/среднюю кнопку мыши.");
        }
        ui.space(2);
        String[] ids = {"menu", "panic", "autoattack", "autochat", "autoreply", "autofood", "autorecovery", "autoshield", "autototem", "autoarmor", "safety", "antiidle", "autojump", "autoturn", "autosprint", "automine", "autoclick", "autofish"};
        for (String id : ids) {
            int code = cfg().binds.getOrDefault(id, -1);
            R r = ui.row(24);
            ui.card(r, false);
            ui.text(ui.fit(KeybindManager.moduleTitle(id), r.w - 150), r.x + 6, r.y + 4, ThemeManager.text());
            boolean listening = id.equals(s.listening);
            ui.text(listening ? "…" : ui.fit(KeybindManager.keyName(code), r.w - 150), r.x + 6, r.y + 14,
                    code < 0 ? ThemeManager.dim() : ThemeManager.accent());
            R clr = new R(r.x2() - 20, r.y + 4, 16, 16);
            R set = new R(clr.x - 80, r.y + 4, 76, 16);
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
            ui.textC(listening ? "Отмена" : "Назначить", set, listening ? ThemeManager.onAccent() : ThemeManager.text());
            ui.buttonBox(clr, ui.hovered(clr), false);
            ui.textC("×", clr, 0xFFFF6B6B);
            String conf = KeybindManager.conflict(id, code);
            if (conf != null) {
                R w = ui.row(10);
                ui.text("! Совпадает: " + conf, w.x + 4, w.y, 0xFFFFB86B);
            }
        }
        ui.space(4);
        if (ui.button(ui.row(16), "Сбросить клавиши по умолчанию", false)) {
            Settings.defaultBinds(cfg().binds);
            ConfigManager.markDirty();
        }
        ui.note("Левая и правая кнопки мыши не назначаются — клик отменяет ожидание.");
    }

    // ------------------------------------------------------------------ PROFILES

    static void profiles(Ui ui, MainScreen s) {
        ui.title("Профили");
        if (s.flash != null && System.currentTimeMillis() < s.flashUntil) ui.label(s.flash, 0xFF7FE0A0);
        ui.note("Профиль хранит настройки всех модулей, тему, акцент и клавиши. Активные модули при смене профиля не выключаются.");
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
            ui.textC(isActive ? "Активен" : "Выбрать", bSel, isActive ? ThemeManager.onAccent() : ThemeManager.text());
            ui.buttonBox(bRen, ui.hovered(bRen), false);
            ui.textC("Изм.", bRen, ThemeManager.text());
            boolean conf = name.equals(s.confirmDelete);
            ui.buttonBox(bDel, ui.hovered(bDel), conf);
            ui.textC("×", bDel, conf ? ThemeManager.onAccent() : 0xFFFF6B6B);
        }
        if (s.confirmDelete != null) ui.note("Нажмите × ещё раз, чтобы удалить «" + s.confirmDelete + "».");
        if (act != null) {
            ProfileManager.switchTo(act);
            s.flash("Профиль «" + act + "» загружен");
            s.confirmDelete = null;
        }
        if (del != null) {
            boolean ok = ProfileManager.delete(del);
            s.flash(ok ? "Профиль удалён" : "Нельзя удалить последний профиль");
            s.confirmDelete = null;
        }
        if (ren != null) {
            final String old = ren;
            s.modal = Modals.textDialog("Переименовать профиль", old, "Имя профиля", 24, v -> {
                boolean ok = ProfileManager.rename(old, v);
                if (ok) s.flash("Профиль переименован");
                return ok;
            });
        }
        ui.space(4);
        R[] b = ui.row(18).cols(3, 3);
        if (ui.button(b[0], "+ Новый", true)) {
            s.modal = Modals.textDialog("Новый профиль (копия текущего)", "", "Имя профиля", 24, v -> {
                boolean ok = ProfileManager.create(v);
                if (ok) s.flash("Профиль «" + v + "» создан");
                return ok;
            });
        }
        if (ui.button(b[1], "Экспорт", false)) {
            ui.mc.keyboard.setClipboard(ProfileManager.export());
            s.flash("Конфигурация скопирована в буфер обмена");
        }
        if (ui.button(b[2], "Импорт", false)) {
            String json = ui.mc.keyboard.getClipboard();
            if (ConfigManager.parse(json) == null) s.flash("В буфере обмена нет корректной конфигурации");
            else s.modal = Modals.textDialog("Импорт: имя нового профиля", "Imported", "Имя профиля", 24, v -> {
                boolean ok = ProfileManager.importAs(v, json);
                if (ok) s.flash("Профиль «" + v + "» импортирован");
                return ok;
            });
        }
        ui.space(2);
        var entry = ui.mc.getCurrentServerEntry();
        if (entry != null) {
            String bound = ConfigManager.serverProfile(entry.address);
            ui.note("Сервер: " + entry.address + (bound != null ? " → профиль «" + bound + "»" : " (профиль не привязан)"));
            R[] sb = ui.row(18).cols(2, 3);
            if (ui.button(sb[0], "Привязать «" + active + "»", true)) {
                ConfigManager.bindServer(entry.address, active);
                s.flash("Профиль «" + active + "» привязан к серверу");
            }
            if (ui.button(sb[1], "Отвязать", false)) {
                ConfigManager.bindServer(entry.address, null);
                s.flash("Привязка снята");
            }
        } else {
            ui.note("Подключитесь к серверу, чтобы привязать к нему профиль — он будет включаться при входе.");
        }
        ui.note("Экспорт копирует JSON текущих настроек в буфер обмена; импорт создаёт новый профиль из буфера.");
    }

    // ------------------------------------------------------------------ LOOK

    static void look(Ui ui, MainScreen s) {
        Settings c = cfg();
        ui.title("Тема");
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
                    ui.rrect(pv.x + 3, pv.y + 4, 30, 14, 3, 0x55FFFFFF);
                }
                case MINECRAFT -> {
                    ui.fill(pv.x, pv.y, pv.w, pv.h, 0xFF2E2E2E);
                    ui.fill(pv.x + 3, pv.y + 4, 30, 6, 0xFF6F6F6F);
                    ui.fill(pv.x + 3, pv.y + 12, 30, 6, 0xFF5DB33A);
                }
            }
            ui.text(k.title, r.x + 50, r.y + 8, ThemeManager.text());
            ui.text(switch (k) {
                case MINIMALISM -> "Тёмная, чёткая, с акцентом";
                case GLASS -> "Стеклянные полупрозрачные панели";
                case MINECRAFT -> "Игровой стиль с пиксельными деталями";
            }, r.x + 50, r.y + 19, ThemeManager.dim());
        }
        ui.space(4);
        ui.title("Цвет акцента");
        if (!ThemeManager.usesAccent()) {
            ui.note("В теме Minecraft акцент фиксированный (зелёный). Выбранный цвет применится в Minimalism и Glassmorphism.");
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
        ui.space(4);
        ui.title("Прочее");
        c.notifications = ui.toggle("Сообщения о включении модулей", c.notifications);
        c.hud = ui.toggle("Плашка со списком включённых модулей", c.hud);
        if (c.hud) c.hudCorner = ui.segmented(new String[]{"Л-верх", "П-верх", "Л-низ", "П-низ"}, c.hudCorner);
        ui.note("Версия мода: " + NodevinAFK.VERSION + ". Масштаб интерфейса можно менять в настройках видео Minecraft (Масштаб GUI).");
    }

    private static void g(Ui ui, R r, int top, int bottom) {
        ui.g.fillGradient(r.x, r.y, r.x2(), r.y2(), top, bottom);
    }

    // ------------------------------------------------------------------ SURVIVAL

    static void survival(Ui ui, MainScreen s) {
        ShieldCfg sh = cfg().shield;
        ui.title("Auto Shield");
        moduleToggle(ui, ModuleManager.get("autoshield"));
        sh.projectiles = ui.toggle("Летящая стрела/снаряд в вашу сторону", sh.projectiles);
        sh.archers = ui.toggle("Лучник целится в вас", sh.archers);
        sh.melee = ui.toggle("Враждебный моб вплотную", sh.melee);
        if (sh.melee) sh.meleeRange = ui.slider("Дистанция ближнего боя", sh.meleeRange, 1.5f, 6f, 0.5f, " бл.");
        sh.holdTicks = ui.sliderInt("Держать после угрозы", sh.holdTicks, 2, 40, 1, " тик.");
        ui.note("Как мод понимает, что ударят: для снарядов по скорости и направлению считает, пролетит ли он рядом с вами в ближайшие ~0,6 с. Для лучников смотрит, натянут ли лук и направлен ли он на вас. Для мобов — дистанция; при включённой автоатаке щит поднимается только пока оружие перезаряжается.");
        ui.note("Щит должен быть в руке. Во второй руке — тогда в основной меч, инструмент или пусто. Пока щит поднят, автоатака ждёт.");
        ui.space(8);

        ui.title("Auto Totem");
        moduleToggle(ui, ModuleManager.get("autototem"));
        ui.note("Держит тотем бессмертия во второй руке. Если там щит и включён Auto Shield, тотем не трогает.");
        ui.space(8);

        ui.title("Auto Armor");
        moduleToggle(ui, ModuleManager.get("autoarmor"));
        ui.note("Надевает броню лучшего материала из инвентаря (незеритовая > алмазная > железная и т. д.). Чары и прочность не учитываются.");
        ui.space(8);

        SafetyCfg sf = cfg().safety;
        ui.title("Safety");
        moduleToggle(ui, ModuleManager.get("safety"));
        sf.lowHealthHearts = ui.sliderInt("Низкое здоровье ≤ (0 = выкл)", sf.lowHealthHearts, 0, 10, 1, " сердец");
        if (sf.lowHealthHearts > 0)
            sf.lowHealthAction = ui.segmented(new String[]{"Остановить модули", "Выйти с сервера"}, "LEAVE".equals(sf.lowHealthAction) ? 1 : 0) == 1 ? "LEAVE" : "STOP";
        sf.playerRadius = ui.sliderInt("Чужой игрок ближе (0 = выкл)", sf.playerRadius, 0, 64, 1, " бл.");
        if (sf.playerRadius > 0)
            sf.playerAction = ui.segmented(new String[]{"Остановить модули", "Выйти с сервера"}, "LEAVE".equals(sf.playerAction) ? 1 : 0) == 1 ? "LEAVE" : "STOP";
        ui.note("Друзья из списка автоатаки не считаются чужими. Аварийная клавиша (по умолчанию End) выключает все модули сразу.");
    }

    // ------------------------------------------------------------------ FARM

    static void farm(Ui ui, MainScreen s) {
        MineCfg mn = cfg().mine;
        ui.title("Auto Mine");
        moduleToggle(ui, ModuleManager.get("automine"));
        mn.walkForward = ui.toggle("Идти вперёд", mn.walkForward);
        ui.note("Удерживает «ломать». Когда автоеда или автовосстановление начинают есть, мод отпускает кнопки добычи и ходьбы, а после еды продолжает.");
        ui.space(8);

        ClickCfg ck = cfg().click;
        ui.title("Auto Click");
        moduleToggle(ui, ModuleManager.get("autoclick"));
        ck.hold = ui.toggle("Удерживать вместо кликов", ck.hold);
        if (!ck.hold) ck.intervalMs = ui.sliderInt("Интервал", ck.intervalMs, 50, 5000, 50, " мс");
        ui.note("Правая кнопка мыши: фермы, раздатчики, кнопки. Во время еды клики приостанавливаются.");
        ui.space(8);

        FishCfg fs = cfg().fish;
        ui.title("Auto Fish");
        moduleToggle(ui, ModuleManager.get("autofish"));
        fs.castDelayMs = ui.sliderInt("Пауза перед забросом", fs.castDelayMs, 200, 5000, 100, " мс");
        ui.note("Удочка должна быть в основной руке. Клёв определяется по резкому движению поплавка вниз — на серверах с изменённой физикой воды может срабатывать неточно.");
    }

    // ------------------------------------------------------------------ LOG

    static void log(Ui ui, MainScreen s) {
        ui.title("Статистика сессии");
        ui.label("Ударов: " + Stats.hits + "   Съедено: " + Stats.eaten + "   Сообщений: " + Stats.messages, ThemeManager.text());
        ui.label("Рыбы: " + Stats.fish + "   Щит: " + Stats.shields + "   Тотемов: " + Stats.totems + "   Брони: " + Stats.armor, ThemeManager.text());
        if (ui.button(ui.row(16), "Сбросить статистику и журнал", false)) Stats.reset();
        ui.space(4);
        ui.title("Журнал событий");
        List<String> lines = Stats.lines();
        if (lines.isEmpty()) ui.note("Пока пусто.");
        for (String l : lines) {
            R r = ui.row(10);
            ui.text(ui.fit(l, r.w), r.x, r.y, ThemeManager.dim());
        }
    }
}
