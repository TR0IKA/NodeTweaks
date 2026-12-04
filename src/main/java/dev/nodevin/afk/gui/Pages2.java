package dev.nodevin.afk.gui;

import dev.nodevin.afk.config.ConfigManager;
import dev.nodevin.afk.config.Settings.*;
import dev.nodevin.afk.gui.components.Ui;
import dev.nodevin.afk.gui.components.Ui.R;
import dev.nodevin.afk.modules.AntiAfkStudio;
import dev.nodevin.afk.modules.Module;
import dev.nodevin.afk.modules.ModuleManager;
import dev.nodevin.afk.util.ImageStore;
import dev.nodevin.afk.util.ItemCatalog;
import dev.nodevin.afk.util.StudioRenderer;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.util.Arrays;

/** Страницы: Питание, Защита, Движение, Фарм, Anti-AFK. */
public final class Pages2 {
    private Pages2() {}

    private static dev.nodevin.afk.config.Settings cfg() {
        return ConfigManager.get();
    }

    private static void toggle(Ui ui, String id) {
        Pages.moduleToggle(ui, ModuleManager.get(id));
    }

    // ------------------------------------------------------------------ ПИТАНИЕ

    static void food(Ui ui, MainScreen s) {
        s.tab = ui.segmented(new String[]{"Автоеда", "Лечение"}, s.tab);
        ui.space(4);
        if (s.tab == 0) autoFood(ui, s);
        else heal(ui, s);
    }

    private static void autoFood(Ui ui, MainScreen s) {
        FoodCfg c = cfg().food;
        toggle(ui, "autofood");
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
        ui.note("Работает и с щитом: если щит поднят, мод сначала опускает его, съедает еду и возвращает слот.");
    }

    private static void heal(Ui ui, MainScreen s) {
        RecoveryCfg rc = cfg().recovery;
        toggle(ui, "autorecovery");
        ui.title("Порог здоровья");
        rc.healthHearts = ui.heartBar(rc.healthHearts);
        ui.note("Лечиться при здоровье ≤ " + rc.healthHearts + " из 10 сердец.");
        rc.cooldownMs = ui.sliderInt("Пауза между использованиями", rc.cooldownMs, 250, 10000, 250, " мс");
        if (ui.button(ui.row(16), "Разрешённые предметы: " + rc.items.size(), true)) {
            s.modal = Modals.itemPicker("Предметы для лечения", ItemCatalog::foods, rc.items::contains, id -> {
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
        ui.note("Работают предметы с компонентом еды (золотые яблоки и т. п.). Лечение имеет приоритет над едой. Следуйте правилам вашего сервера.");
    }

    // ------------------------------------------------------------------ ЗАЩИТА

    static void survival(Ui ui, MainScreen s) {
        s.tab = ui.segmented(new String[]{"Щит", "Снаряжение", "Страховка"}, s.tab);
        ui.space(4);
        switch (s.tab) {
            case 0 -> shield(ui);
            case 1 -> gear(ui);
            default -> guard(ui);
        }
    }

    private static void shield(Ui ui) {
        ShieldCfg sh = cfg().shield;
        toggle(ui, "autoshield");

        ui.title("Что считать угрозой");
        sh.projectiles = ui.toggle("Летящие снаряды", sh.projectiles);
        if (sh.projectiles) {
            sh.arrows = ui.toggle("  Стрелы и трезубцы", sh.arrows);
            sh.fireballs = ui.toggle("  Фаерболы и черепа иссушителя", sh.fireballs);
            sh.otherProjectiles = ui.toggle("  Снежки, яйца, жемчуг", sh.otherProjectiles);
            sh.predictTicks = ui.sliderInt("Заглядывать вперёд", sh.predictTicks, 3, 30, 1, " тик.");
            sh.hitRadius = ui.slider("Насколько близко пролетает", sh.hitRadius, 0.5f, 4f, 0.1f, " бл.");
        }
        sh.archers = ui.toggle("Лучник или арбалетчик целится", sh.archers);
        if (sh.archers) {
            sh.archerRange = ui.slider("Дальность обнаружения", sh.archerRange, 8f, 48f, 1f, " бл.", "%.0f");
            sh.archerAngle = ui.slider("Конус прицеливания", sh.archerAngle, 5f, 60f, 1f, "°", "%.0f");
            sh.archerNeedSight = ui.toggle("Только если он видит вас", sh.archerNeedSight);
        }
        sh.melee = ui.toggle("Враг вплотную", sh.melee);
        if (sh.melee) {
            sh.meleeRange = ui.slider("Дистанция", sh.meleeRange, 1.5f, 6f, 0.5f, " бл.");
            sh.meleeOnlyRecharging = ui.toggle("С автоатакой — только пока оружие перезаряжается", sh.meleeOnlyRecharging);
            sh.meleePlayers = ui.toggle("Считать игроков с оружием", sh.meleePlayers);
            sh.meleeFacing = ui.toggle("Моб должен смотреть на вас", sh.meleeFacing);
        }

        ui.space(4);
        ui.title("Поведение");
        sh.onlyFrontal = ui.toggle("Только если угроза спереди", sh.onlyFrontal);
        sh.faceThreat = ui.toggle("Поворачиваться лицом к угрозе", sh.faceThreat);
        sh.holdTicks = ui.sliderInt("Держать после угрозы", sh.holdTicks, 2, 40, 1, " тик.");
        sh.minRaiseTicks = ui.sliderInt("Минимум держать (без мигания)", sh.minRaiseTicks, 0, 40, 1, " тик.");

        ui.space(4);
        ui.title("Удары");
        sh.lowerOnAutoAttack = ui.toggle("Автоатака опускает щит в момент удара", sh.lowerOnAutoAttack);
        sh.lowerOnManualAttack = ui.toggle("Ваш удар опускает щит", sh.lowerOnManualAttack);
        sh.postAttackTicks = ui.sliderInt("Пауза щита после удара", sh.postAttackTicks, 0, 20, 1, " тик.");

        ui.space(4);
        ui.note("Как мод понимает, что ударят: для снарядов считает траекторию по скорости — пролетит ли он рядом с вами за заданное число тиков. Для лучников смотрит, натянут ли лук и направлен ли он на вас. Для мобов — дистанция.");
        ui.note("Щит должен быть в руке. Во второй руке — тогда в основной меч, инструмент или пусто.");
    }

    private static void gear(Ui ui) {
        ui.title("Auto Totem");
        toggle(ui, "autototem");
        ui.note("Держит тотем бессмертия во второй руке. Если там щит и включён Auto Shield, тотем не трогает.");
        ui.space(8);
        ui.title("Auto Armor");
        toggle(ui, "autoarmor");
        ui.note("Надевает броню лучшего материала из инвентаря (незеритовая > алмазная > железная и т. д.). Чары и прочность не учитываются.");
    }

    private static void guard(Ui ui) {
        SafetyCfg sf = cfg().safety;
        ui.title("Guard");
        toggle(ui, "safety");
        sf.lowHealthHearts = ui.sliderInt("Низкое здоровье ≤ (0 = выкл)", sf.lowHealthHearts, 0, 10, 1, " сердец");
        if (sf.lowHealthHearts > 0)
            sf.lowHealthAction = ui.segmented(new String[]{"Остановить модули", "Выйти с сервера"}, "LEAVE".equals(sf.lowHealthAction) ? 1 : 0) == 1 ? "LEAVE" : "STOP";
        sf.playerRadius = ui.sliderInt("Чужой игрок ближе (0 = выкл)", sf.playerRadius, 0, 64, 1, " бл.");
        if (sf.playerRadius > 0)
            sf.playerAction = ui.segmented(new String[]{"Остановить модули", "Выйти с сервера"}, "LEAVE".equals(sf.playerAction) ? 1 : 0) == 1 ? "LEAVE" : "STOP";
        ui.note("Друзья из списка автоатаки не считаются чужими. Аварийная клавиша (по умолчанию End) выключает все модули сразу.");
    }

    // ------------------------------------------------------------------ ДВИЖЕНИЕ

    static void move(Ui ui, MainScreen s) {
        JumpCfg j = cfg().jump;
        ui.title("Auto Jump");
        toggle(ui, "autojump");
        j.intervalMs = ui.sliderInt("Интервал", j.intervalMs, 100, 10000, 50, " мс");
        j.onlyOnGround = ui.toggle("Только с земли", j.onlyOnGround);
        j.skipInLiquid = ui.toggle("Не прыгать в воде и лаве", j.skipInLiquid);
        j.skipWhileSneaking = ui.toggle("Не прыгать при приседании", j.skipWhileSneaking);
        ui.space(8);

        TurnCfg t = cfg().turn;
        ui.title("Auto Look");
        toggle(ui, "autoturn");
        String[] dirs = {"LEFT", "RIGHT", "ALTERNATE"};
        t.direction = dirs[ui.segmented(new String[]{"Влево", "Вправо", "По очереди"},
                Math.max(0, Arrays.asList(dirs).indexOf(t.direction)))];
        t.intervalMs = ui.sliderInt("Интервал", t.intervalMs, 200, 60000, 100, " мс");
        t.stepAngle = ui.slider("Угол за поворот", t.stepAngle, 5f, 360f, 5f, "°", "%.0f");
        t.speed = ui.slider("Скорость", t.speed, 0.5f, 30f, 0.5f, " °/тик");
        ui.space(8);

        ui.title("Auto Sprint");
        toggle(ui, "autosprint");
        ui.note("Удерживает спринт: достаточно идти вперёд.");
    }

    // ------------------------------------------------------------------ ФАРМ

    static void farm(Ui ui, MainScreen s) {
        MineCfg mn = cfg().mine;
        ui.title("Auto Mine");
        toggle(ui, "automine");
        mn.walkForward = ui.toggle("Идти вперёд", mn.walkForward);
        ui.note("Удерживает «ломать». Когда автоеда или лечение начинают есть, мод отпускает кнопки добычи и ходьбы, а после еды продолжает.");
        ui.space(8);

        ClickCfg ck = cfg().click;
        ui.title("Auto Use");
        toggle(ui, "autoclick");
        ck.hold = ui.toggle("Удерживать вместо кликов", ck.hold);
        if (!ck.hold) ck.intervalMs = ui.sliderInt("Интервал", ck.intervalMs, 50, 5000, 50, " мс");
        ui.note("Правая кнопка мыши: фермы, раздатчики, кнопки. Во время еды клики приостанавливаются.");
        ui.space(8);

        FishCfg fs = cfg().fish;
        ui.title("Auto Fish");
        toggle(ui, "autofish");
        fs.castDelayMs = ui.sliderInt("Пауза перед забросом", fs.castDelayMs, 200, 5000, 100, " мс");
        ui.note("Удочка должна быть в основной руке. Клёв определяется по резкому движению поплавка вниз — на серверах с изменённой физикой воды может срабатывать неточно.");
    }

    // ------------------------------------------------------------------ ANTI-AFK

    static void antiafk(Ui ui, MainScreen s) {
        s.tab = ui.segmented(new String[]{"Блоки", "Окно", "Быстрый"}, s.tab);
        ui.space(4);
        switch (s.tab) {
            case 0 -> blocks(ui, s);
            case 1 -> windowTab(ui, s);
            default -> quick(ui);
        }
    }

    private static void preview(Ui ui, StudioCfg sc) {
        int[] sz = StudioRenderer.size(sc, true);
        R r = ui.row(sz[1] + 4);
        ui.fill(r.x, r.y, r.w, r.h, 0x30000000);
        int x = r.x + Math.max(2, (r.w - sz[0]) / 2);
        StudioRenderer.draw(ui.g, ui.tr, sc, x, r.y + 2, true);
    }

    private static void blocks(Ui ui, MainScreen s) {
        StudioCfg sc = cfg().studio;
        toggle(ui, "antiafk");
        ui.note("Окно Anti-AFK открывается своей клавишей (см. «Клавиши»). В игре показывается, пока модуль включён.");
        ui.title("Предпросмотр");
        preview(ui, sc);
        if (ui.button(ui.row(18), "+ Добавить блок", true)) {
            AfkBlock nb = new AfkBlock();
            nb.name = "Новый блок";
            nb.type = "SWING";
            nb.icon = "minecraft:feather";
            s.modal = Modals.blockEditor(nb, true, b -> sc.blocks.add(b));
        }
        ui.space(2);
        int remove = -1, up = -1, down = -1;
        for (int i = 0; i < sc.blocks.size(); i++) {
            AfkBlock b = sc.blocks.get(i);
            R r = ui.row(42);
            ui.card(r, false);
            StudioRenderer.drawIcon(ui.g, r.x + 5, r.y + 4, b.icon, 16);
            ui.text(ui.fit(b.name, r.w - 80), r.x + 27, r.y + 4, b.enabled ? ThemeManager.text() : ThemeManager.dim());
            ui.text(ui.fit(AntiAfkStudio.typeName(b.type) + " · " + (b.intervalMs / 1000) + " с", r.w - 80), r.x + 27, r.y + 14, ThemeManager.dim());
            R sw = new R(r.x2() - 34, r.y + 6, 30, 12);
            if (ui.tapped(sw)) {
                b.enabled = !b.enabled;
                ConfigManager.markDirty();
            }
            ui.drawSwitch(sw, ui.anim(("blk" + b.id).hashCode(), b.enabled ? 1 : 0));
            R[] bt = new R(r.x + 4, r.y + 24, r.w - 8, 15).cols(4, 3);
            if (ui.button(bt[0], "Вверх", false) && i > 0) up = i;
            if (ui.button(bt[1], "Вниз", false) && i < sc.blocks.size() - 1) down = i;
            final int idx = i;
            if (ui.button(bt[2], "Изменить", true)) {
                s.modal = Modals.blockEditor(b, false, nb -> {
                    nb.enabled = b.enabled;
                    sc.blocks.set(idx, nb);
                });
            }
            if (ui.button(bt[3], "Удалить", false)) remove = i;
        }
        if (up > 0) {
            AfkBlock t = sc.blocks.remove(up);
            sc.blocks.add(up - 1, t);
            ConfigManager.markDirty();
        } else if (down >= 0) {
            AfkBlock t = sc.blocks.remove(down);
            sc.blocks.add(down + 1, t);
            ConfigManager.markDirty();
        }
        if (remove >= 0) {
            sc.blocks.remove(remove);
            ConfigManager.markDirty();
        }
        if (sc.blocks.isEmpty()) ui.note("Блоков нет — добавьте первый.");
    }

    private static final int[] BG = {0x101014, 0x0B1226, 0x1A1030, 0x0F1F18, 0x2A1214, 0x000000};

    private static void windowTab(Ui ui, MainScreen s) {
        StudioCfg sc = cfg().studio;
        ui.title("Предпросмотр");
        preview(ui, sc);
        ui.title("Заголовок и показ");
        sc.title = ui.textField(ui.row(18), sc.title, "Заголовок окна", 24);
        sc.overlay = ui.toggle("Показывать окно в игре", sc.overlay);
        sc.showTitle = ui.toggle("Заголовок", sc.showTitle);
        sc.showIcons = ui.toggle("Иконки", sc.showIcons);
        sc.showTimers = ui.toggle("Таймеры", sc.showTimers);
        ui.title("Размер и сетка");
        sc.width = ui.sliderInt("Ширина", sc.width, 80, 260, 2, " px");
        sc.cols = ui.sliderInt("Колонок", sc.cols, 1, 4, 1, "");
        sc.blockH = ui.sliderInt("Высота блока", sc.blockH, 16, 44, 1, " px");
        sc.radius = ui.sliderInt("Скругление", sc.radius, 0, 8, 1, " px");
        ui.title("Внешний вид");
        sc.bgAlpha = ui.sliderInt("Прозрачность фона", sc.bgAlpha, 0, 255, 5, "");
        ui.text("Цвет фона", ui.lx, ui.ly, ThemeManager.dim());
        ui.space(11);
        ui.flowBegin();
        for (int col : BG) {
            R sw = ui.flow(24, 20);
            if (ui.tapped(sw)) sc.bgColor = col;
            ui.rrect(sw.x, sw.y, sw.w, sw.h, 3, 0xFF000000 | ((sc.bgColor == col) ? ThemeManager.accent() : 0x555555));
            ui.rrect(sw.x + 1, sw.y + 1, sw.w - 2, sw.h - 2, 3, 0xFF000000 | col);
        }
        ui.flowEnd();
        ui.text("Цвет акцента окна", ui.lx, ui.ly, ThemeManager.dim());
        ui.space(11);
        ui.flowBegin();
        for (int col : ThemeManager.ACCENTS) {
            R sw = ui.flow(24, 20);
            if (ui.tapped(sw)) sc.accent = col;
            ui.rrect(sw.x, sw.y, sw.w, sw.h, 3, (sc.accent & 0xFFFFFF) == col ? 0xFFFFFFFF : 0xFF000000);
            ui.rrect(sw.x + 1, sw.y + 1, sw.w - 2, sw.h - 2, 3, 0xFF000000 | col);
        }
        ui.flowEnd();
        ui.title("Положение в игре");
        sc.posX = ui.sliderInt("По горизонтали", sc.posX, 0, 100, 1, " %");
        sc.posY = ui.sliderInt("По вертикали", sc.posY, 0, 100, 1, " %");
        ui.note("Свои картинки для блоков: папка config/nodevinafk/images/ (PNG/JPG).");
    }

    private static void quick(Ui ui) {
        AntiIdleCfg ai = cfg().antiIdle;
        ui.title("Anti-AFK Quick");
        toggle(ui, "antiidle");
        ai.intervalMs = ui.sliderInt("Интервал", ai.intervalMs / 1000, 2, 300, 1, " с") * 1000;
        ai.swing = ui.toggle("Взмах рукой", ai.swing);
        ai.look = ui.toggle("Небольшой взгляд по сторонам", ai.look);
        ai.jump = ui.toggle("Прыжок", ai.jump);
        ai.sneak = ui.toggle("Приседание", ai.sneak);
        ai.step = ui.toggle("Шаг вперёд и назад", ai.step);
        ui.note("Простой режим без окна: каждый интервал выбирается одно случайное из включённых действий. Для гибкой настройки используйте вкладку «Блоки».");
    }
}
