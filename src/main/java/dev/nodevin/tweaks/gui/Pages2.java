package dev.nodevin.tweaks.gui;

import dev.nodevin.tweaks.config.ConfigManager;
import dev.nodevin.tweaks.config.Settings.*;
import dev.nodevin.tweaks.gui.components.Ui;
import dev.nodevin.tweaks.gui.components.Ui.R;
import dev.nodevin.tweaks.modules.AntiAfkStudio;
import dev.nodevin.tweaks.modules.Module;
import dev.nodevin.tweaks.modules.ModuleManager;
import dev.nodevin.tweaks.util.ImageStore;
import dev.nodevin.tweaks.util.ItemCatalog;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.util.Arrays;

/** Страницы: PvP, Твики, Выживание, Движение, Фарм, Anti-AFK. */
public final class Pages2 {
    private Pages2() {}

    private static dev.nodevin.tweaks.config.Settings cfg() {
        return ConfigManager.get();
    }

    private static void toggle(Ui ui, String id) {
        Pages.moduleToggle(ui, ModuleManager.get(id));
    }

    // ------------------------------------------------------------------ PvP

    static void pvp(Ui ui, MainScreen s) {
        s.tab = ui.segmented(new String[]{"Прицел", "Щит", "Булава", "Прочее"}, s.tab);
        ui.space(4);
        TweakCfg t = cfg().tweaks;
        if (s.tab == 0) {
            toggle(ui, "aimassist");
            t.aimOnAttack = ui.toggle("Только пока вы атакуете", t.aimOnAttack);
            t.aimPlayers = ui.toggle("Игроки (кроме друзей)", t.aimPlayers);
            t.aimMobs = ui.toggle("Мобы из списка целей PvE", t.aimMobs);
            t.aimPassive = ui.toggle("Мирные мобы тоже", t.aimPassive);
            t.aimFov = ui.sliderInt("Угол захвата цели", t.aimFov, 10, 180, 5, "°");
            t.aimRange = ui.slider("Дальность", t.aimRange, 2f, 8f, 0.5f, " бл.");
            t.aimSpeed = ui.sliderInt("Скорость поворота", t.aimSpeed, 30, 900, 10, " °/с");
            t.aimSmooth = ui.sliderInt("Резкость (меньше — мягче)", t.aimSmooth, 1, 15, 1, "");
            ui.note("Под прицелом на экране пишется «Aim: имя цели» или «нет цели». Автоатака по игрокам: PvE → «Цели».");
        } else if (s.tab == 1) {
            ui.title("Сбивание щита");
            toggle(ui, "shieldbreaker");
            t.breakerMode = ui.segmented(new String[]{"Сразу как закрылся", "Когда вы бьёте"}, t.breakerMode);
            ui.note("Нужен топор в хотбаре и игрок со щитом под прицелом. После удара возвращается прежний слот.");
            ui.space(8);
            ui.title("Свой щит");
            shield(ui);
        } else if (s.tab == 2) {
            ui.title("Auto Mace");
            toggle(ui, "automace");
            t.maceOnAttack = ui.toggle("Только когда вы бьёте", t.maceOnAttack);
            t.maceMinFall = ui.slider("Минимальная высота падения", t.maceMinFall, 1f, 10f, 0.5f, " бл.");
            ui.note("В падении бьёт цель под прицелом булавой из хотбара и возвращает слот. Если цель за щитом, ждёт, пока щит собьют (включите Shield Breaker).");
        } else {
            ui.title("Auto Totem");
            toggle(ui, "autototem");
            ui.note("Держит тотем во второй руке. Щит при включённом Auto Shield не трогает.");
            ui.space(8);
            ui.title("Sprint Reset");
            toggle(ui, "sprintreset");
            ui.note("После удара сбрасывает спринт, чтобы следующий снова отбрасывал.");
            ui.space(8);
            ui.title("Target HUD");
            toggle(ui, "targethud");
            ui.note("Имя, здоровье и дистанция цели под прицелом.");
        }
        ui.note("На многих серверах такие функции считаются читами и ведут к бану.");
    }

    // ------------------------------------------------------------------ ТВИКИ

    static void tweaks(Ui ui, MainScreen s) {
        String[][] list = {
                {"autotool", "Пока ломаете блок, берёт лучший инструмент из хотбара."},
                {"autorefill", "Закончилась стопка в руке — берёт такую же из рюкзака."},
                {"autorespawn", "Возрождает через секунду после смерти."},
                {"nightvision", "Видно в темноте. Эффект только на вашей стороне."},
                {"infohud", "FPS, координаты и направление взгляда."},
                {"armorhud", "Прочность брони и предмета в руке справа от центра экрана."}};
        for (String[] e : list) {
            toggle(ui, e[0]);
            ui.note(e[1]);
            ui.space(6);
        }
    }

    // ------------------------------------------------------------------ ВЫЖИВАНИЕ

    static void survival(Ui ui, MainScreen s) {
        s.tab = ui.segmented(new String[]{"Еда", "Лечение", "Защита"}, s.tab);
        ui.space(4);
        switch (s.tab) {
            case 0 -> autoFood(ui, s);
            case 1 -> heal(ui, s);
            default -> {
                ui.title("Auto Armor");
                toggle(ui, "autoarmor");
                ui.note("Надевает броню лучшего материала из инвентаря. Чары и прочность не учитываются.");
                ui.space(8);
                guard(ui);
            }
        }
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
        ui.note("Как мод понимает, что ударят: для снарядов считает траекторию по скорости — пролетит ли он рядом с вами за заданное число тиков. Для лучников смотрит, натянут ли лук и направлен ли он на вас.");
        ui.note("Щит должен быть в руке. Во второй руке — тогда в основной меч, инструмент или пусто.");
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
        ui.space(8);

        ui.title("Auto Walk");
        toggle(ui, "autowalk");
        ui.note("Идёт вперёд без удержания кнопки.");
    }

    // ------------------------------------------------------------------ ФАРМ

    static void farm(Ui ui, MainScreen s) {
        TweakCfg t = cfg().tweaks;
        ui.title("Auto Plant");
        toggle(ui, "autoplant");
        ui.note("Что сажать. Культура должна быть в руке, а смотреть нужно на грядку (адский нарост — на песок душ).");
        ui.flowBegin();
        int cw = Math.max(60, (ui.lw - 6) / 3);
        for (String[] cr : dev.nodevin.tweaks.modules.AutoPlant.CROPS) {
            R c = ui.flow(cw, 18);
            boolean on = t.plantItem.equals(cr[0]);
            if (ui.tapped(c) && !on) {
                t.plantItem = cr[0];
                ConfigManager.markDirty();
                on = true;
            }
            ui.buttonBox(c, ui.hovered(c), on);
            ui.textC(ui.fit(cr[1], c.w - 4), c, on ? ThemeManager.onAccent() : ThemeManager.text());
        }
        ui.flowEnd();
        ui.space(8);
        ui.title("Auto Harvest");
        toggle(ui, "autoharvest");
        ui.note("Ломает созревший посев, на который вы смотрите. Недозревшие не трогает.");
        t.farmDelayTicks = ui.sliderInt("Пауза между действиями (посадка, сбор)", t.farmDelayTicks, 2, 20, 1, " тик.");
        ui.space(8);
        ui.title("Auto Shear");
        toggle(ui, "autoshear");
        ui.note("Стрижёт овцу, на которую вы смотрите, если ножницы в руке.");
        ui.space(8);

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
        s.tab = ui.segmented(new String[]{"Окно и Студия", "Быстрый"}, s.tab);
        ui.space(4);
        if (s.tab == 1) {
            quick(ui);
            return;
        }
        StudioCfg sc = cfg().studio;
        ui.title("Anti-AFK Studio");
        toggle(ui, "antiafk");
        ui.note("Студия — отдельный редактор: вы собираете своё окно из переключателей, кнопок, ползунков, текста и картинок. Окно открывается своей клавишей (по умолчанию Y) и содержит только то, что вы добавили.");
        R[] b = ui.row(20).cols(2, 4);
        if (ui.button(b[0], "Открыть Студию", true)) ui.mc.setScreen(new StudioScreen(null));
        if (ui.button(b[1], "Открыть окно", false)) ui.mc.setScreen(new AfkWindowScreen(null));
        ui.space(4);
        ui.note("Элементов в окне: " + sc.widgets.size() + ", AFK-действий: " + sc.blocks.size() + ". Окно открывается только клавишей (см. «Клавиши») или кнопкой выше.");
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
        ui.note("Простой режим без окна: каждый интервал выбирается одно случайное из включённых действий. Для гибкой настройки используйте Студию.");
    }
}
