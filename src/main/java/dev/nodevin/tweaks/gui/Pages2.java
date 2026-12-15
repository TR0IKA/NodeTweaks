package dev.nodevin.tweaks.gui;

import dev.nodevin.tweaks.config.ConfigManager;
import dev.nodevin.tweaks.config.Settings.*;
import dev.nodevin.tweaks.gui.components.Ui;
import dev.nodevin.tweaks.gui.components.Ui.R;
import dev.nodevin.tweaks.modules.ActionBinds;
import dev.nodevin.tweaks.modules.AutoPlant;
import dev.nodevin.tweaks.modules.ModuleManager;
import dev.nodevin.tweaks.util.ItemCatalog;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

import java.util.Arrays;

/**
 * Страницы: PvP, Выживание, Фарм, Движение, Твики, Anti-AFK.
 * У каждого модуля сверху карточка с переключателем, дальше настройки по группам и пояснения серым.
 */
public final class Pages2 {
    private Pages2() {}

    private static dev.nodevin.tweaks.config.Settings cfg() {
        return ConfigManager.get();
    }

    private static void module(Ui ui, String id) {
        Pages.moduleToggle(ui, ModuleManager.get(id));
    }

    // ------------------------------------------------------------------ PvP

    static void pvp(Ui ui, MainScreen s) {
        s.tab = ui.segmented(new String[]{"Наведение", "Щит", "Булава", "Быстрые действия", "Прочее"}, s.tab);
        ui.space(4);
        TweakCfg t = cfg().tweaks;
        switch (s.tab) {
            case 0 -> {
                module(ui, "aimassist");
                ui.hint("Плавно доворачивает камеру к ближайшей цели. Двигает камеру каждый кадр, как мышь, поэтому без рывков.");
                ui.title("Когда работает");
                t.aimOnAttack = ui.toggle("Только пока вы бьёте", t.aimOnAttack);
                ui.hint("Включено: наведение идёт, пока вы атакуете (хватает и одного тапа). Выключено: камера доворачивается всегда.");
                ui.title("Кого выбирать");
                t.aimPlayers = ui.toggle("Игроки", t.aimPlayers);
                ui.hint("Друзья из списка PvE → «Списки» не выбираются.");
                t.aimMobs = ui.toggle("Враждебные мобы", t.aimMobs);
                ui.hint("Берутся те мобы, которые разрешены в PvE → «Цели».");
                t.aimPassive = ui.toggle("Мирные мобы", t.aimPassive);
                ui.hint("Коровы, овцы и т. п. Прирученные питомцы не выбираются.");
                ui.title("Как наводиться");
                t.aimFov = ui.sliderInt("Угол захвата", t.aimFov, 10, 180, 5, "°");
                ui.hint("Цель должна попадать в этот конус перед вами. Меньше — точнее, но цель легче потерять.");
                t.aimRange = ui.slider("Дальность", t.aimRange, 2f, 8f, 0.5f, " бл.");
                t.aimSpeed = ui.sliderInt("Предельная скорость поворота", t.aimSpeed, 30, 900, 10, " °/с");
                t.aimSmooth = ui.sliderInt("Резкость", t.aimSmooth, 1, 15, 1, "");
                ui.hint("Меньше — мягче и медленнее, больше — быстрее подтягивается к цели.");
                ui.note("Над прицелом показывается «Aim: имя» или «нет цели», так видно, что модуль работает.");
            }
            case 1 -> {
                module(ui, "shieldbreaker");
                ui.hint("Если игрок под прицелом закрылся щитом, берёт топор из хотбара, бьёт и возвращает прежний слот.");
                ui.text("Когда бить", ui.lx, ui.ly, ThemeManager.dim());
                ui.space(11);
                t.breakerMode = ui.segmented(new String[]{"Сразу как закрылся", "Когда я бью"}, t.breakerMode);
                ui.hint("Нужен топор в хотбаре. Булава щит не сбивает, только топор.");
                ui.space(6);
                shield(ui);
            }
            case 2 -> {
                module(ui, "automace");
                ui.hint("В падении бьёт цель под прицелом булавой из хотбара и возвращает прежний слот.");
                t.maceOnAttack = ui.toggle("Только когда я бью", t.maceOnAttack);
                ui.hint("Выключено: удар сам, как только вы падаете на цель.");
                t.maceMinFall = ui.slider("Минимальная высота падения", t.maceMinFall, 1f, 10f, 0.5f, " бл.");
                ui.hint("Меньше 1,5 блока булава не делает удар сверху. Чем выше, тем сильнее урон.");
                ui.note("Если цель за щитом, ждёт, пока щит собьют. Включите для этого Shield Breaker.");
            }
            case 3 -> quickActions(ui, s);
            default -> {
                module(ui, "autototem");
                ui.hint("Держит тотем бессмертия во второй руке. Щит не трогает, если включён Auto Shield.");
                ui.space(4);
                module(ui, "sprintreset");
                ui.hint("После удара сбрасывает спринт, чтобы следующий удар снова отбрасывал цель.");
                ui.space(4);
                module(ui, "targethud");
                ui.hint("Показывает имя, здоровье и расстояние до цели под прицелом.");
            }
        }
        ui.space(4);
        ui.note("На многих серверах такие функции считаются читами и ведут к бану.");
    }

    private static void quickActions(Ui ui, MainScreen s) {
        ui.title("Быстрые действия");
        ui.hint("Назначьте клавишу на действие. Мод сам возьмёт нужный предмет из хотбара или второй руки, применит его и вернёт прежний слот.");
        if (s.listening != null) {
            R r = ui.row(16);
            ui.fill(r.x, r.y, r.w, r.h, Ui.argb(ThemeManager.accent(), 0x55));
            ui.textC("Нажмите клавишу…  (Esc — отмена)", r, ThemeManager.text());
        } else if (s.keyInfo != null) ui.label(s.keyInfo, s.keyWarn ? 0xFFFFB86B : 0xFF7FE0A0);
        for (var a : ActionBinds.ALL) {
            Pages.bindRow(ui, s, a.id());
            ui.hint(a.hint());
        }
        ui.note("Если нужного предмета нет в хотбаре, на экране появится сообщение. Клавиши работают, пока не открыто меню.");
    }

    // ------------------------------------------------------------------ ТВИКИ

    static void tweaks(Ui ui, MainScreen s) {
        s.tab = ui.segmented(new String[]{"Инструменты", "Экран"}, s.tab);
        ui.space(4);
        if (s.tab == 0) {
            module(ui, "autotool");
            ui.hint("Пока вы ломаете блок, берёт из хотбара самый быстрый инструмент, потом возвращает слот.");
            module(ui, "autorefill");
            ui.hint("Стопка в руке закончилась — кладёт такую же из рюкзака.");
            module(ui, "autorespawn");
            ui.hint("Возрождает через секунду после смерти.");
            module(ui, "nightvision");
            ui.hint("Видно в темноте. Эффект только у вас, сервер о нём не знает.");
        } else {
            module(ui, "infohud");
            ui.hint("FPS, координаты и куда вы смотрите, в левом верхнем углу.");
            module(ui, "armorhud");
            ui.hint("Прочность брони и предмета в руке справа. Меньше 15% — красным.");
            ui.note("Плашку со списком включённых модулей настраивает «Настройки» → «Вид».");
        }
    }

    // ------------------------------------------------------------------ ВЫЖИВАНИЕ

    static void survival(Ui ui, MainScreen s) {
        s.tab = ui.segmented(new String[]{"Еда", "Лечение", "Броня", "Страховка"}, s.tab);
        ui.space(4);
        switch (s.tab) {
            case 0 -> autoFood(ui, s);
            case 1 -> heal(ui, s);
            case 2 -> {
                module(ui, "autoarmor");
                ui.hint("Надевает броню лучшего материала из инвентаря. Чары и прочность не сравниваются.");
            }
            default -> guard(ui);
        }
    }

    private static void autoFood(Ui ui, MainScreen s) {
        FoodCfg c = cfg().food;
        module(ui, "autofood");
        ui.hint("Ест выбранный предмет, когда голод опускается до порога.");
        ui.title("Когда есть");
        c.thresholdUnits = ui.hungerBar(c.thresholdUnits, new ItemStack(Items.COOKED_CHICKEN));
        ui.hint("Есть, когда осталось " + c.thresholdUnits + " из 10 единиц голода (1 единица = 2 очка). Нажмите на нужную ножку.");
        ui.title("Что есть");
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
        ui.hint("Если выбранной еды нет в инвентаре, мод ничего не ест. Из рюкзака предмет временно меняется местами с активным слотом.");
        c.checkIntervalMs = ui.sliderInt("Как часто проверять голод", c.checkIntervalMs, 250, 5000, 250, " мс");
        ui.hint("Если поднят щит, мод сначала опускает его, ест и возвращает слот.");
    }

    private static void heal(Ui ui, MainScreen s) {
        RecoveryCfg rc = cfg().recovery;
        module(ui, "autorecovery");
        ui.hint("Использует лечебный предмет (например, золотое яблоко), когда здоровье падает до порога.");
        ui.title("Когда лечиться");
        rc.healthHearts = ui.heartBar(rc.healthHearts);
        ui.hint("Лечиться при здоровье " + rc.healthHearts + " из 10 сердец или ниже.");
        rc.cooldownMs = ui.sliderInt("Пауза между использованиями", rc.cooldownMs, 250, 10000, 250, " мс");
        ui.title("Чем лечиться");
        if (ui.button(ui.row(18), "Выбрать предметы (выбрано: " + rc.items.size() + ")", true)) {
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
        ui.hint("Подходят предметы с эффектом еды: золотые яблоки и т. п. Лечение важнее обычной еды.");
    }

    private static void shield(Ui ui) {
        ShieldCfg sh = cfg().shield;
        module(ui, "autoshield");
        ui.hint("Сам поднимает щит, когда в вас летит снаряд или целится лучник. Щит должен быть в руке.");

        ui.title("От чего защищаться");
        sh.projectiles = ui.toggle("Летящие снаряды", sh.projectiles);
        if (sh.projectiles) {
            sh.arrows = ui.toggle("  Стрелы и трезубцы", sh.arrows);
            sh.fireballs = ui.toggle("  Фаерболы и черепа иссушителя", sh.fireballs);
            sh.otherProjectiles = ui.toggle("  Снежки, яйца, жемчуг", sh.otherProjectiles);
            sh.predictTicks = ui.sliderInt("Заглядывать вперёд", sh.predictTicks, 3, 30, 1, " тик.");
            ui.hint("Мод считает траекторию снаряда на столько тиков вперёд.");
            sh.hitRadius = ui.slider("Насколько близко пролетает", sh.hitRadius, 0.5f, 4f, 0.1f, " бл.");
        }
        sh.archers = ui.toggle("Лучник или арбалетчик целится в вас", sh.archers);
        if (sh.archers) {
            sh.archerRange = ui.slider("Дальность обнаружения", sh.archerRange, 8f, 48f, 1f, " бл.", "%.0f");
            sh.archerAngle = ui.slider("Конус прицеливания", sh.archerAngle, 5f, 60f, 1f, "°", "%.0f");
            sh.archerNeedSight = ui.toggle("Только если он вас видит", sh.archerNeedSight);
        }

        ui.title("Поведение");
        sh.onlyFrontal = ui.toggle("Только угрозы спереди", sh.onlyFrontal);
        sh.faceThreat = ui.toggle("Поворачиваться к угрозе лицом", sh.faceThreat);
        sh.holdTicks = ui.sliderInt("Держать щит после угрозы", sh.holdTicks, 2, 40, 1, " тик.");
        sh.minRaiseTicks = ui.sliderInt("Минимум держать", sh.minRaiseTicks, 0, 40, 1, " тик.");
        ui.hint("Нужен, чтобы щит не мигал вверх-вниз.");

        ui.title("Свои удары");
        sh.lowerOnAutoAttack = ui.toggle("Автоатака опускает щит на удар", sh.lowerOnAutoAttack);
        sh.lowerOnManualAttack = ui.toggle("Мой удар опускает щит", sh.lowerOnManualAttack);
        sh.postAttackTicks = ui.sliderInt("Пауза щита после удара", sh.postAttackTicks, 0, 20, 1, " тик.");
    }

    private static void guard(Ui ui) {
        SafetyCfg sf = cfg().safety;
        module(ui, "safety");
        ui.hint("Выключает модули или выходит с сервера, если здоровью или вам что-то угрожает.");
        ui.title("Низкое здоровье");
        sf.lowHealthHearts = ui.sliderInt("Порог (0 — выключено)", sf.lowHealthHearts, 0, 10, 1, " сердец");
        if (sf.lowHealthHearts > 0)
            sf.lowHealthAction = ui.segmented(new String[]{"Остановить модули", "Выйти с сервера"}, "LEAVE".equals(sf.lowHealthAction) ? 1 : 0) == 1 ? "LEAVE" : "STOP";
        ui.title("Чужой игрок рядом");
        sf.playerRadius = ui.sliderInt("Расстояние (0 — выключено)", sf.playerRadius, 0, 64, 1, " бл.");
        if (sf.playerRadius > 0)
            sf.playerAction = ui.segmented(new String[]{"Остановить модули", "Выйти с сервера"}, "LEAVE".equals(sf.playerAction) ? 1 : 0) == 1 ? "LEAVE" : "STOP";
        ui.hint("Друзья из списка PvE → «Списки» чужими не считаются.");
        ui.note("Аварийная клавиша (по умолчанию End) выключает все модули сразу.");
    }

    // ------------------------------------------------------------------ ДВИЖЕНИЕ

    static void move(Ui ui, MainScreen s) {
        s.tab = ui.segmented(new String[]{"Прыжок", "Поворот", "Бег и ходьба"}, s.tab);
        ui.space(4);
        if (s.tab == 0) {
            JumpCfg j = cfg().jump;
            module(ui, "autojump");
            ui.hint("Прыгает сам через заданное время.");
            j.intervalMs = ui.sliderInt("Интервал", j.intervalMs, 100, 10000, 50, " мс");
            j.onlyOnGround = ui.toggle("Только с земли", j.onlyOnGround);
            j.skipInLiquid = ui.toggle("Не прыгать в воде и лаве", j.skipInLiquid);
            j.skipWhileSneaking = ui.toggle("Не прыгать, когда приседаете", j.skipWhileSneaking);
        } else if (s.tab == 1) {
            TurnCfg t = cfg().turn;
            module(ui, "autoturn");
            ui.hint("Периодически поворачивает камеру на заданный угол.");
            ui.text("Куда поворачивать", ui.lx, ui.ly, ThemeManager.dim());
            ui.space(11);
            String[] dirs = {"LEFT", "RIGHT", "ALTERNATE"};
            t.direction = dirs[ui.segmented(new String[]{"Влево", "Вправо", "По очереди"},
                    Math.max(0, Arrays.asList(dirs).indexOf(t.direction)))];
            t.intervalMs = ui.sliderInt("Как часто", t.intervalMs, 200, 60000, 100, " мс");
            t.stepAngle = ui.slider("Угол за один поворот", t.stepAngle, 5f, 360f, 5f, "°", "%.0f");
            t.speed = ui.slider("Скорость поворота", t.speed, 0.5f, 30f, 0.5f, " °/тик");
        } else {
            module(ui, "autosprint");
            ui.hint("Держит спринт: достаточно идти вперёд.");
            module(ui, "autowalk");
            ui.hint("Идёт вперёд без удержания кнопки.");
        }
    }

    // ------------------------------------------------------------------ ФАРМ

    static void farm(Ui ui, MainScreen s) {
        s.tab = ui.segmented(new String[]{"Посадка и сбор", "Добыча", "Рыбалка и клики"}, s.tab);
        ui.space(4);
        if (s.tab == 0) {
            TweakCfg t = cfg().tweaks;
            module(ui, "autoplant");
            ui.hint("Сажает выбранную культуру, когда она у вас в руке и вы смотрите на грядку (адский нарост: на песок душ).");
            ui.text("Что сажать", ui.lx, ui.ly, ThemeManager.dim());
            ui.space(11);
            ui.flowBegin();
            int cw = Math.max(64, (ui.lw - 6) / 3);
            for (String[] cr : AutoPlant.CROPS) {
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
            ui.hint("«Любые» сажает любое семя, которое держите.");
            ui.space(4);
            module(ui, "autoharvest");
            ui.hint("Ломает созревший посев, на который вы смотрите. Недозревшие не трогает.");
            module(ui, "autoshear");
            ui.hint("Стрижёт овцу, на которую вы смотрите, если ножницы в руке.");
            ui.title("Скорость");
            t.farmDelayTicks = ui.sliderInt("Пауза между действиями", t.farmDelayTicks, 2, 20, 1, " тик.");
            ui.hint("Один тик — 0,05 секунды. Относится к посадке и сбору.");
        } else if (s.tab == 1) {
            MineCfg mn = cfg().mine;
            module(ui, "automine");
            ui.hint("Держит кнопку «ломать». Когда начинается еда или лечение, отпускает кнопки и потом продолжает.");
            mn.walkForward = ui.toggle("Идти вперёд", mn.walkForward);
        } else {
            ClickCfg ck = cfg().click;
            module(ui, "autoclick");
            ui.hint("Нажимает правую кнопку мыши: фермы, раздатчики, кнопки. Во время еды клики ждут.");
            ck.hold = ui.toggle("Удерживать вместо кликов", ck.hold);
            if (!ck.hold) ck.intervalMs = ui.sliderInt("Интервал между кликами", ck.intervalMs, 50, 5000, 50, " мс");
            ui.space(6);
            FishCfg fs = cfg().fish;
            module(ui, "autofish");
            ui.hint("Подсекает рыбу и забрасывает удочку снова. Удочка должна быть в основной руке.");
            fs.castDelayMs = ui.sliderInt("Пауза перед забросом", fs.castDelayMs, 200, 5000, 100, " мс");
            ui.note("Клёв определяется по резкому движению поплавка вниз. На серверах с изменённой водой может срабатывать неточно.");
        }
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
        module(ui, "antiafk");
        ui.hint("Студия — редактор, в котором вы собираете своё окно из переключателей, кнопок, ползунков, текста и картинок.");
        R[] b = ui.row(20).cols(2, 4);
        if (ui.button(b[0], "Открыть Студию", true)) ui.mc.setScreen(new StudioScreen(null));
        if (ui.button(b[1], "Открыть окно", false)) ui.mc.setScreen(new AfkWindowScreen(null));
        ui.space(4);
        ui.note("Сейчас в окне элементов: " + sc.widgets.size() + ", AFK-действий: " + sc.blocks.size() + ".");
        ui.note("Окно можно открыть клавишей (по умолчанию Y, меняется в «Настройки» → «Клавиши»).");
    }

    private static void quick(Ui ui) {
        AntiIdleCfg ai = cfg().antiIdle;
        module(ui, "antiidle");
        ui.hint("Простой режим без окна: каждый интервал делает одно случайное действие из включённых.");
        ai.intervalMs = ui.sliderInt("Как часто", ai.intervalMs / 1000, 2, 300, 1, " с") * 1000;
        ui.title("Какие действия делать");
        ai.swing = ui.toggle("Взмах рукой", ai.swing);
        ai.look = ui.toggle("Небольшой взгляд по сторонам", ai.look);
        ai.jump = ui.toggle("Прыжок", ai.jump);
        ai.sneak = ui.toggle("Приседание", ai.sneak);
        ai.step = ui.toggle("Шаг вперёд и назад", ai.step);
        ui.note("Для гибкой настройки используйте Студию.");
    }
}
