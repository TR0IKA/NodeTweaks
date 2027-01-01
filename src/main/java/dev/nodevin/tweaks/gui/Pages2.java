package dev.nodevin.tweaks.gui;

import dev.nodevin.tweaks.util.Icons;
import dev.nodevin.tweaks.util.I18n;
import dev.nodevin.tweaks.config.ConfigManager;
import dev.nodevin.tweaks.config.Settings.*;
import dev.nodevin.tweaks.gui.components.Ui;
import dev.nodevin.tweaks.gui.components.Ui.R;
import dev.nodevin.tweaks.modules.ActionBinds;
import dev.nodevin.tweaks.modules.AutoPlant;
import dev.nodevin.tweaks.modules.GhostBlocks;
import dev.nodevin.tweaks.modules.AutoVault;
import dev.nodevin.tweaks.modules.ModuleManager;
import dev.nodevin.tweaks.util.ItemCatalog;
import java.util.Arrays;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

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

    // ------------------------------------------------------------------ GhostBlocks

    static void ghost(Ui ui, MainScreen s) {
        TweakCfg t = cfg().tweaks;
        module(ui, "ghostblocks");
        ui.hint(I18n.t("Пока включено: клик «использовать» по блоку ставит гост-блок, клик «атаковать» убирает блок. Видите это только вы, на сервер ничего не отправляется."));
        ui.title(I18n.t("Какой блок ставить"));
        Item chosen = t.ghostBlock.isEmpty() ? null : ItemCatalog.byId(t.ghostBlock);
        String name = chosen == null ? I18n.t("блок из руки") : Icons.name(chosen);
        if (ui.button(ui.row(18), I18n.t("Выбрать блок: ") + name, false))
            s.modal = Modals.itemPicker(I18n.t("Гост-блок"), ItemCatalog::blocks, id -> id.equals(t.ghostBlock), id -> t.ghostBlock = id, true);
        ui.space(2);
        if (ui.button(ui.row(18), I18n.t("Брать блок из руки"), chosen == null)) {
            t.ghostBlock = "";
            ConfigManager.markDirty();
        }
        ui.hint(I18n.t("Если в руке нет блока, ставится камень."));
        ui.title(I18n.t("Действия по прицелу"));
        if (ui.button(ui.row(18), I18n.t("Поставить гост-блок"), false)) GhostBlocks.placeAtCrosshair();
        ui.space(2);
        if (ui.button(ui.row(18), I18n.t("Сломать только у себя"), false)) GhostBlocks.breakAtCrosshair();
        ui.space(2);
        if (ui.button(ui.row(18), I18n.t("Сбросить всё") + " (" + GhostBlocks.count() + ")", true)) GhostBlocks.reset();
        ui.title(I18n.t("Клавиши"));
        for (String id : new String[]{"ghostblocks", "act:ghostplace", "act:ghostbreak", "act:ghostreset"}) Pages.bindRow(ui, s, id);
        ui.note(I18n.t("Не вставайте на гост-блоки на сервере: он их не видит и может откинуть или кикнуть за полёт."));
    }

    // ------------------------------------------------------------------ PvP

    static void pvp(Ui ui, MainScreen s) {
        s.tab = ui.segmented(new String[]{I18n.t("Наведение"), I18n.t("Щит"), I18n.t("Булава"), I18n.t("Быстрые действия"), I18n.t("Прочее")}, s.tab);
        ui.space(4);
        TweakCfg t = cfg().tweaks;
        switch (s.tab) {
            case 0 -> {
                module(ui, "aimassist");
                ui.hint(I18n.t("Плавно доворачивает камеру к ближайшей цели. Двигает камеру каждый кадр, как мышь, поэтому без рывков."));
                ui.title(I18n.t("Когда работает"));
                t.aimOnAttack = ui.toggle(I18n.t("Только пока вы бьёте"), t.aimOnAttack);
                ui.hint(I18n.t("Включено: наведение идёт, пока вы атакуете (хватает и одного тапа). Выключено: камера доворачивается всегда."));
                ui.title(I18n.t("Кого выбирать"));
                t.aimPlayers = ui.toggle(I18n.t("Игроки"), t.aimPlayers);
                ui.hint(I18n.t("Друзья из списка PvE → «Списки» не выбираются."));
                t.aimMobs = ui.toggle(I18n.t("Враждебные мобы"), t.aimMobs);
                ui.hint(I18n.t("Берутся те мобы, которые разрешены в PvE → «Цели»."));
                t.aimPassive = ui.toggle(I18n.t("Мирные мобы"), t.aimPassive);
                ui.hint(I18n.t("Коровы, овцы и т. п. Прирученные питомцы не выбираются."));
                ui.title(I18n.t("Как наводиться"));
                t.aimFov = ui.sliderInt(I18n.t("Угол захвата"), t.aimFov, 10, 180, 5, "°");
                ui.hint(I18n.t("Цель должна попадать в этот конус перед вами. Меньше — точнее, но цель легче потерять."));
                t.aimRange = ui.slider(I18n.t("Дальность"), t.aimRange, 2f, 8f, 0.5f, I18n.t(" бл."));
                t.aimSpeed = ui.sliderInt(I18n.t("Предельная скорость поворота"), t.aimSpeed, 30, 900, 10, I18n.t(" °/с"));
                t.aimSmooth = ui.sliderInt(I18n.t("Резкость"), t.aimSmooth, 1, 15, 1, "");
                ui.hint(I18n.t("Меньше — мягче и медленнее, больше — быстрее подтягивается к цели."));
                ui.note(I18n.t("Над прицелом показывается «Aim: имя» или «нет цели», так видно, что модуль работает."));
            }
            case 1 -> {
                module(ui, "shieldbreaker");
                ui.hint(I18n.t("Если игрок под прицелом закрылся щитом, берёт топор из хотбара, бьёт и возвращает прежний слот."));
                ui.text(I18n.t("Когда бить"), ui.lx, ui.ly, ThemeManager.dim());
                ui.space(11);
                t.breakerMode = ui.segmented(new String[]{I18n.t("Сразу как закрылся"), I18n.t("Когда я бью")}, t.breakerMode);
                ui.hint(I18n.t("Нужен топор в хотбаре. Булава щит не сбивает, только топор."));
                ui.space(6);
                shield(ui);
            }
            case 2 -> {
                module(ui, "automace");
                ui.hint(I18n.t("В падении бьёт цель под прицелом булавой из хотбара и возвращает прежний слот."));
                t.maceOnAttack = ui.toggle(I18n.t("Только когда я бью"), t.maceOnAttack);
                ui.hint(I18n.t("Выключено: удар сам, как только вы падаете на цель."));
                t.maceMinFall = ui.slider(I18n.t("Минимальная высота падения"), t.maceMinFall, 1f, 10f, 0.5f, I18n.t(" бл."));
                ui.hint(I18n.t("Меньше 1,5 блока булава не делает удар сверху. Чем выше, тем сильнее урон."));
                ui.note(I18n.t("Если цель за щитом, ждёт, пока щит собьют. Включите для этого Shield Breaker."));
            }
            case 3 -> quickActions(ui, s);
            default -> {
                module(ui, "autototem");
                ui.hint(I18n.t("Держит тотем бессмертия во второй руке. Щит не трогает, если включён Auto Shield."));
                ui.space(4);
                module(ui, "sprintreset");
                ui.hint(I18n.t("После удара сбрасывает спринт, чтобы следующий удар снова отбрасывал цель."));
                ui.space(4);
                module(ui, "targethud");
                ui.hint(I18n.t("Показывает имя, здоровье и расстояние до цели под прицелом."));
            }
        }
        ui.space(4);
        ui.note(I18n.t("На многих серверах такие функции считаются читами и ведут к бану."));
    }

    private static void quickActions(Ui ui, MainScreen s) {
        ui.title(I18n.t("Быстрые действия"));
        ui.hint(I18n.t("Назначьте клавишу на действие. Мод сам возьмёт нужный предмет из хотбара или второй руки, применит его и вернёт прежний слот."));
        if (s.listening != null) {
            R r = ui.row(16);
            ui.fill(r.x, r.y, r.w, r.h, Ui.argb(ThemeManager.accent(), 0x55));
            ui.textC(I18n.t("Нажмите клавишу…  (Esc — отмена)"), r, ThemeManager.text());
        } else if (s.keyInfo != null) ui.label(s.keyInfo, s.keyWarn ? 0xFFFFB86B : 0xFF7FE0A0);
        for (var a : ActionBinds.ALL) {
            Pages.bindRow(ui, s, a.id());
            ui.hint(a.hint());
        }
        ui.note(I18n.t("Если нужного предмета нет в хотбаре, на экране появится сообщение. Клавиши работают, пока не открыто меню."));
    }

    // ------------------------------------------------------------------ ТВИКИ

    static void tweaks(Ui ui, MainScreen s) {
        s.tab = ui.segmented(new String[]{I18n.t("Инструменты"), I18n.t("Экран")}, s.tab);
        ui.space(4);
        if (s.tab == 0) {
            module(ui, "autotool");
            ui.hint(I18n.t("Пока вы ломаете блок, берёт из хотбара самый быстрый инструмент, потом возвращает слот."));
            module(ui, "autorefill");
            ui.hint(I18n.t("Стопка в руке закончилась — кладёт такую же из рюкзака."));
            module(ui, "autorespawn");
            ui.hint(I18n.t("Возрождает через секунду после смерти."));
            module(ui, "nightvision");
            ui.hint(I18n.t("Видно в темноте. Эффект только у вас, сервер о нём не знает."));
        } else {
            module(ui, "infohud");
            ui.hint(I18n.t("FPS, координаты и куда вы смотрите, в левом верхнем углу."));
            module(ui, "armorhud");
            ui.hint(I18n.t("Прочность брони и предмета в руке справа. Меньше 15% — красным."));
            ui.note(I18n.t("Плашку со списком включённых модулей настраивает «Настройки» → «Вид»."));
        }
    }

    // ------------------------------------------------------------------ ВЫЖИВАНИЕ

    static void survival(Ui ui, MainScreen s) {
        s.tab = ui.segmented(new String[]{I18n.t("Еда"), I18n.t("Лечение"), I18n.t("Броня"), I18n.t("Страховка")}, s.tab);
        ui.space(4);
        switch (s.tab) {
            case 0 -> autoFood(ui, s);
            case 1 -> heal(ui, s);
            case 2 -> {
                module(ui, "autoarmor");
                ui.hint(I18n.t("Надевает броню лучшего материала из инвентаря. Чары и прочность не сравниваются."));
            }
            default -> guard(ui);
        }
    }

    private static void autoFood(Ui ui, MainScreen s) {
        FoodCfg c = cfg().food;
        module(ui, "autofood");
        ui.hint(I18n.t("Ест выбранный предмет, когда голод опускается до порога."));
        ui.title(I18n.t("Когда есть"));
        c.thresholdUnits = ui.hungerBar(c.thresholdUnits, Icons.of(Items.COOKED_CHICKEN));
        ui.hint(I18n.t("Есть, когда осталось ") + c.thresholdUnits + I18n.t(" из 10 единиц голода (1 единица = 2 очка). Нажмите на нужную ножку."));
        ui.title(I18n.t("Что есть"));
        R r = ui.row(26);
        ui.card(r, false);
        if (c.item.isEmpty()) {
            ui.text(I18n.t("Еда не выбрана"), r.x + 8, r.y + 9, ThemeManager.dim());
        } else {
            ui.item(ItemCatalog.stack(c.item), r.x + 5, r.y + 5);
            ui.text(ui.fit(ItemCatalog.name(c.item), r.w - 34), r.x + 26, r.y + 9, ThemeManager.text());
        }
        R[] b = ui.row(18).cols(2, 3);
        if (ui.button(b[0], c.item.isEmpty() ? I18n.t("Выбрать еду") : I18n.t("Сменить еду"), true)) {
            s.modal = Modals.itemPicker(I18n.t("Выбор еды"), ItemCatalog::foods, id -> id.equals(c.item), id -> c.item = id, true);
        }
        if (ui.button(b[1], I18n.t("Сбросить"), false)) {
            c.item = "";
            ConfigManager.markDirty();
        }
        ui.hint(I18n.t("Если выбранной еды нет в инвентаре, мод ничего не ест. Из рюкзака предмет временно меняется местами с активным слотом."));
        c.checkIntervalMs = ui.sliderInt(I18n.t("Как часто проверять голод"), c.checkIntervalMs, 250, 5000, 250, I18n.t(" мс"));
        ui.hint(I18n.t("Если поднят щит, мод сначала опускает его, ест и возвращает слот."));
    }

    private static void heal(Ui ui, MainScreen s) {
        RecoveryCfg rc = cfg().recovery;
        module(ui, "autorecovery");
        ui.hint(I18n.t("Использует лечебный предмет (например, золотое яблоко), когда здоровье падает до порога."));
        ui.title(I18n.t("Когда лечиться"));
        rc.healthHearts = ui.heartBar(rc.healthHearts);
        ui.hint(I18n.t("Лечиться при здоровье ") + rc.healthHearts + I18n.t(" из 10 сердец или ниже."));
        rc.cooldownMs = ui.sliderInt(I18n.t("Пауза между использованиями"), rc.cooldownMs, 250, 10000, 250, I18n.t(" мс"));
        ui.title(I18n.t("Чем лечиться"));
        if (ui.button(ui.row(18), I18n.t("Выбрать предметы (выбрано: ") + rc.items.size() + ")", true)) {
            s.modal = Modals.itemPicker(I18n.t("Предметы для лечения"), ItemCatalog::foods, rc.items::contains, id -> {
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
        ui.hint(I18n.t("Подходят предметы с эффектом еды: золотые яблоки и т. п. Лечение важнее обычной еды."));
    }

    private static void shield(Ui ui) {
        ShieldCfg sh = cfg().shield;
        module(ui, "autoshield");
        ui.hint(I18n.t("Сам поднимает щит, когда в вас летит снаряд или целится лучник. Щит должен быть в руке."));

        ui.title(I18n.t("От чего защищаться"));
        sh.projectiles = ui.toggle(I18n.t("Летящие снаряды"), sh.projectiles);
        if (sh.projectiles) {
            sh.arrows = ui.toggle(I18n.t("  Стрелы и трезубцы"), sh.arrows);
            sh.fireballs = ui.toggle(I18n.t("  Фаерболы и черепа иссушителя"), sh.fireballs);
            sh.otherProjectiles = ui.toggle(I18n.t("  Снежки, яйца, жемчуг"), sh.otherProjectiles);
            sh.predictTicks = ui.sliderInt(I18n.t("Заглядывать вперёд"), sh.predictTicks, 3, 30, 1, I18n.t(" тик."));
            ui.hint(I18n.t("Мод считает траекторию снаряда на столько тиков вперёд."));
            sh.hitRadius = ui.slider(I18n.t("Насколько близко пролетает"), sh.hitRadius, 0.5f, 4f, 0.1f, I18n.t(" бл."));
        }
        sh.archers = ui.toggle(I18n.t("Лучник или арбалетчик целится в вас"), sh.archers);
        if (sh.archers) {
            sh.archerRange = ui.slider(I18n.t("Дальность обнаружения"), sh.archerRange, 8f, 48f, 1f, I18n.t(" бл."), "%.0f");
            sh.archerAngle = ui.slider(I18n.t("Конус прицеливания"), sh.archerAngle, 5f, 60f, 1f, "°", "%.0f");
            sh.archerNeedSight = ui.toggle(I18n.t("Только если он вас видит"), sh.archerNeedSight);
        }

        ui.title(I18n.t("Поведение"));
        sh.onlyFrontal = ui.toggle(I18n.t("Только угрозы спереди"), sh.onlyFrontal);
        sh.faceThreat = ui.toggle(I18n.t("Поворачиваться к угрозе лицом"), sh.faceThreat);
        sh.holdTicks = ui.sliderInt(I18n.t("Держать щит после угрозы"), sh.holdTicks, 2, 40, 1, I18n.t(" тик."));
        sh.minRaiseTicks = ui.sliderInt(I18n.t("Минимум держать"), sh.minRaiseTicks, 0, 40, 1, I18n.t(" тик."));
        ui.hint(I18n.t("Нужен, чтобы щит не мигал вверх-вниз."));

        ui.title(I18n.t("Свои удары"));
        sh.lowerOnAutoAttack = ui.toggle(I18n.t("Автоатака опускает щит на удар"), sh.lowerOnAutoAttack);
        sh.lowerOnManualAttack = ui.toggle(I18n.t("Мой удар опускает щит"), sh.lowerOnManualAttack);
        sh.postAttackTicks = ui.sliderInt(I18n.t("Пауза щита после удара"), sh.postAttackTicks, 0, 20, 1, I18n.t(" тик."));
    }

    private static void guard(Ui ui) {
        SafetyCfg sf = cfg().safety;
        module(ui, "safety");
        ui.hint(I18n.t("Выключает модули или выходит с сервера, если здоровью или вам что-то угрожает."));
        ui.title(I18n.t("Низкое здоровье"));
        sf.lowHealthHearts = ui.sliderInt(I18n.t("Порог (0 — выключено)"), sf.lowHealthHearts, 0, 10, 1, I18n.t(" сердец"));
        if (sf.lowHealthHearts > 0)
            sf.lowHealthAction = ui.segmented(new String[]{I18n.t("Остановить модули"), I18n.t("Выйти с сервера")}, "LEAVE".equals(sf.lowHealthAction) ? 1 : 0) == 1 ? "LEAVE" : "STOP";
        ui.title(I18n.t("Чужой игрок рядом"));
        sf.playerRadius = ui.sliderInt(I18n.t("Расстояние (0 — выключено)"), sf.playerRadius, 0, 64, 1, I18n.t(" бл."));
        if (sf.playerRadius > 0)
            sf.playerAction = ui.segmented(new String[]{I18n.t("Остановить модули"), I18n.t("Выйти с сервера")}, "LEAVE".equals(sf.playerAction) ? 1 : 0) == 1 ? "LEAVE" : "STOP";
        ui.hint(I18n.t("Друзья из списка PvE → «Списки» чужими не считаются."));
        ui.note(I18n.t("Аварийная клавиша (по умолчанию End) выключает все модули сразу."));
    }

    // ------------------------------------------------------------------ ДВИЖЕНИЕ

    static void move(Ui ui, MainScreen s) {
        s.tab = ui.segmented(new String[]{I18n.t("Прыжок"), I18n.t("Поворот"), I18n.t("Бег и ходьба")}, s.tab);
        ui.space(4);
        if (s.tab == 0) {
            JumpCfg j = cfg().jump;
            module(ui, "autojump");
            ui.hint(I18n.t("Прыгает сам через заданное время."));
            j.intervalMs = ui.sliderInt(I18n.t("Интервал"), j.intervalMs, 100, 10000, 50, I18n.t(" мс"));
            j.onlyOnGround = ui.toggle(I18n.t("Только с земли"), j.onlyOnGround);
            j.skipInLiquid = ui.toggle(I18n.t("Не прыгать в воде и лаве"), j.skipInLiquid);
            j.skipWhileSneaking = ui.toggle(I18n.t("Не прыгать, когда приседаете"), j.skipWhileSneaking);
        } else if (s.tab == 1) {
            TurnCfg t = cfg().turn;
            module(ui, "autoturn");
            ui.hint(I18n.t("Периодически поворачивает камеру на заданный угол."));
            ui.text(I18n.t("Куда поворачивать"), ui.lx, ui.ly, ThemeManager.dim());
            ui.space(11);
            String[] dirs = {"LEFT", "RIGHT", "ALTERNATE"};
            t.direction = dirs[ui.segmented(new String[]{I18n.t("Влево"), I18n.t("Вправо"), I18n.t("По очереди")},
                    Math.max(0, Arrays.asList(dirs).indexOf(t.direction)))];
            t.intervalMs = ui.sliderInt(I18n.t("Как часто"), t.intervalMs, 200, 60000, 100, I18n.t(" мс"));
            t.stepAngle = ui.slider(I18n.t("Угол за один поворот"), t.stepAngle, 5f, 360f, 5f, "°", "%.0f");
            t.speed = ui.slider(I18n.t("Скорость поворота"), t.speed, 0.5f, 30f, 0.5f, I18n.t(" °/тик"));
        } else {
            module(ui, "autosprint");
            ui.hint(I18n.t("Держит спринт: достаточно идти вперёд."));
            module(ui, "autowalk");
            ui.hint(I18n.t("Идёт вперёд без удержания кнопки."));
        }
    }

    // ------------------------------------------------------------------ ФАРМ

    static void farm(Ui ui, MainScreen s) {
        s.tab = ui.segmented(new String[]{I18n.t("Посадка и сбор"), I18n.t("Добыча"), I18n.t("Рыбалка и клики"), I18n.t("Сейфы")}, s.tab);
        ui.space(4);
        if (s.tab == 0) {
            TweakCfg t = cfg().tweaks;
            module(ui, "autoplant");
            ui.hint(I18n.t("Сажает выбранную культуру, когда она у вас в руке и вы смотрите на грядку (адский нарост: на песок душ)."));
            ui.text(I18n.t("Что сажать"), ui.lx, ui.ly, ThemeManager.dim());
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
            ui.hint(I18n.t("«Любые» сажает любое семя, которое держите."));
            ui.space(4);
            module(ui, "autoharvest");
            ui.hint(I18n.t("Ломает созревший посев, на который вы смотрите. Недозревшие не трогает."));
            module(ui, "autoshear");
            ui.hint(I18n.t("Стрижёт овцу, на которую вы смотрите, если ножницы в руке."));
            ui.title(I18n.t("Скорость"));
            t.farmDelayTicks = ui.sliderInt(I18n.t("Пауза между действиями"), t.farmDelayTicks, 2, 20, 1, I18n.t(" тик."));
            ui.hint(I18n.t("Один тик — 0,05 секунды. Относится к посадке и сбору."));
        } else if (s.tab == 1) {
            MineCfg mn = cfg().mine;
            module(ui, "automine");
            ui.hint(I18n.t("Держит кнопку «ломать». Когда начинается еда или лечение, отпускает кнопки и потом продолжает."));
            mn.walkForward = ui.toggle(I18n.t("Идти вперёд"), mn.walkForward);
        } else if (s.tab == 2) {
            ClickCfg ck = cfg().click;
            module(ui, "autoclick");
            ui.hint(I18n.t("Нажимает правую кнопку мыши: фермы, раздатчики, кнопки. Во время еды клики ждут."));
            ck.hold = ui.toggle(I18n.t("Удерживать вместо кликов"), ck.hold);
            if (!ck.hold) ck.intervalMs = ui.sliderInt(I18n.t("Интервал между кликами"), ck.intervalMs, 50, 5000, 50, I18n.t(" мс"));
            ui.space(6);
            FishCfg fs = cfg().fish;
            module(ui, "autofish");
            ui.hint(I18n.t("Подсекает рыбу и забрасывает удочку снова. Удочка должна быть в основной руке."));
            fs.castDelayMs = ui.sliderInt(I18n.t("Пауза перед забросом"), fs.castDelayMs, 200, 5000, 100, I18n.t(" мс"));
            ui.note(I18n.t("Клёв определяется по резкому движению поплавка вниз. На серверах с изменённой водой может срабатывать неточно."));
        } else {
            vault(ui);
        }
    }

    private static void vault(Ui ui) {
        TweakCfg t = cfg().tweaks;
        module(ui, "autovault");
        ui.hint(I18n.t("Смотрите на сейф: когда он покажет выбранный предмет, мод вставит ключ. Ключ берётся из рук или хотбара."));
        ui.note(I18n.t("В обычной игре показанный предмет не влияет на награду. Шанс получить его не растёт, а ключ тратится."));
        ui.title(I18n.t("Какой предмет ждать"));
        ui.flowBegin();
        for (String id : AutoVault.ITEMS) {
            Item item = ItemCatalog.byId(id);
            if (item == null) continue;
            R c = ui.flow(22, 22);
            boolean on = id.equals(t.vaultItem);
            if (ui.tapped(c) && !on) {
                t.vaultItem = id;
                ConfigManager.markDirty();
                on = true;
            }
            ui.buttonBox(c, ui.hovered(c), on);
            ui.item(Icons.of(item), c.x + 3, c.y + 3);
        }
        ui.flowEnd();
        Item chosen = ItemCatalog.byId(t.vaultItem);
        if (chosen != null) ui.hint(I18n.t("Выбрано:") + " " + Icons.name(chosen));
        ui.hint(I18n.t("Зачарованные книги не различаются по зачарованию."));
    }

    // ------------------------------------------------------------------ ANTI-AFK

    static void antiafk(Ui ui, MainScreen s) {
        s.tab = ui.segmented(new String[]{I18n.t("Окно и Студия"), I18n.t("Быстрый")}, s.tab);
        ui.space(4);
        if (s.tab == 1) {
            quick(ui);
            return;
        }
        StudioCfg sc = cfg().studio;
        module(ui, "antiafk");
        ui.hint(I18n.t("Студия — редактор, в котором вы собираете своё окно из переключателей, кнопок, ползунков, текста и картинок."));
        R[] b = ui.row(20).cols(2, 4);
        if (ui.button(b[0], I18n.t("Открыть Студию"), true)) ui.mc.gui.setScreen(new StudioScreen(null));
        if (ui.button(b[1], I18n.t("Открыть окно"), false)) ui.mc.gui.setScreen(new AfkWindowScreen(null));
        ui.space(4);
        ui.note(I18n.t("Сейчас в окне элементов: ") + sc.widgets.size() + I18n.t(", AFK-действий: ") + sc.blocks.size() + ".");
        ui.note(I18n.t("Окно можно открыть клавишей (по умолчанию Y, меняется в «Настройки» → «Клавиши»)."));
    }

    private static void quick(Ui ui) {
        AntiIdleCfg ai = cfg().antiIdle;
        module(ui, "antiidle");
        ui.hint(I18n.t("Простой режим без окна: каждый интервал делает одно случайное действие из включённых."));
        ai.intervalMs = ui.sliderInt(I18n.t("Как часто"), ai.intervalMs / 1000, 2, 300, 1, I18n.t(" с")) * 1000;
        ui.title(I18n.t("Какие действия делать"));
        ai.swing = ui.toggle(I18n.t("Взмах рукой"), ai.swing);
        ai.look = ui.toggle(I18n.t("Небольшой взгляд по сторонам"), ai.look);
        ai.jump = ui.toggle(I18n.t("Прыжок"), ai.jump);
        ai.sneak = ui.toggle(I18n.t("Приседание"), ai.sneak);
        ai.step = ui.toggle(I18n.t("Шаг вперёд и назад"), ai.step);
        ui.note(I18n.t("Для гибкой настройки используйте Студию."));
    }
}
