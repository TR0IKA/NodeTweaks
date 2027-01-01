package dev.nodevin.tweaks.config;

import dev.nodevin.tweaks.combat.EntityCategory;

import java.util.*;

/** Полный снимок настроек (он же содержимое файла профиля). */
public class Settings {
    public static final int VERSION = 1;

    public int configVersion = VERSION;
    public String theme = "MINIMALISM";
    public int accent = 0xE5484D;
    /** Матовое стекло: непрозрачность тонировки (0–255) и её цвет. */
    public int glassAlpha = 150;
    public int glassColor = 0x1A2236;
    /** Сапёр: сколько мс удерживать клетку, чтобы поставить флажок. */
    public int flagHoldMs = 450;
    public boolean notifications = true;

    public AttackCfg attack = new AttackCfg();
    public ChatCfg chat = new ChatCfg();
    public FoodCfg food = new FoodCfg();
    public AntiIdleCfg antiIdle = new AntiIdleCfg();
    public JumpCfg jump = new JumpCfg();
    public TurnCfg turn = new TurnCfg();
    public RecoveryCfg recovery = new RecoveryCfg();
    public MineCfg mine = new MineCfg();
    public ClickCfg click = new ClickCfg();
    public FishCfg fish = new FishCfg();
    public ShieldCfg shield = new ShieldCfg();
    public SafetyCfg safety = new SafetyCfg();
    public ReplyCfg reply = new ReplyCfg();
    public String language = "AUTO";       // AUTO | RU | EN
    public StudioCfg studio = new StudioCfg();
    public TweakCfg tweaks = new TweakCfg();
    public boolean hud = true;
    public int hudCorner = 1; // 0 лев.верх, 1 прав.верх, 2 лев.низ, 3 прав.низ
    public List<String> presetModules = new ArrayList<>(List.of("autoattack", "autofood", "antiidle"));

    /** id модуля (или "menu") -> код клавиши. -1 = не назначено, >=1000 = кнопка мыши (1000 + button). */
    public Map<String, Integer> binds = new LinkedHashMap<>();

    public Settings() {
        defaultBinds(binds);
    }

    public static void defaultBinds(Map<String, Integer> m) {
        m.put("autoattack", 75);  // K
        m.put("autochat", 74);    // J
        m.put("autofood", 72);    // H
        m.put("antiidle", 80);    // P
        m.put("autojump", -1);
        m.put("autoturn", -1);
        m.put("autorecovery", -1);
        m.put("autosprint", -1);
        m.put("antiafk", -1);
        m.put("afkwindow", 89);   // Y — открыть окно Anti-AFK
        for (String id : new String[]{"automine", "autoclick", "autofish", "autototem", "autoarmor", "autoshield", "safety", "autoreply",
                "aimassist", "shieldbreaker", "sprintreset", "targethud", "autoplant", "autoharvest", "autoshear",
                "autovault", "automace", "armorhud", "autotool", "autorefill", "autorespawn", "nightvision", "infohud", "autowalk", "ghostblocks"})
            m.put(id, -1);
        m.put("panic", 269);      // End — аварийная остановка
        m.put("menu", 344);       // Right Shift
    }

    // ---------------------------------------------------------------- Attack

    public static class CategoryCfg {
        public boolean enabled;
        /** true: разрешены только типы из enabledTypes (для «Прочих»). false: разрешены все, кроме disabledTypes. */
        public boolean optIn;
        public LinkedHashSet<String> disabledTypes = new LinkedHashSet<>();
        public LinkedHashSet<String> enabledTypes = new LinkedHashSet<>();

        public CategoryCfg() {}

        public CategoryCfg(boolean enabled, boolean optIn) {
            this.enabled = enabled;
            this.optIn = optIn;
        }
    }

    public static class RotationCfg {
        public boolean enabled = false;
        public String mode = "FIXED";          // FIXED | RANDOM
        public float angle = 20f;               // FIXED: градусы
        public String direction = "RIGHT";     // LEFT | RIGHT | UP | DOWN
        public float speed = 4f;                // градусов за тик
        public float returnSpeed = 2f;          // градусов за тик
        public boolean returnEnabled = true;
        public boolean onManual = true;         // поворачивать и при ваших ручных ударах
        public float minAngle = 5f;             // RANDOM
        public float maxAngle = 30f;
        public boolean randomDirection = true;
        public boolean regenerate = true;       // новое направление при каждом срабатывании
        public float dirDeg = 0f;               // направление поворота: 0 — вправо, 90 — вверх, 180 — влево, 270 — вниз
        public float dirSpread = 0f;            // разброс направления ± градусов
        public float angleSpread = 0f;          // разброс расстояния ± градусов
        public boolean migrated = false;        // старые настройки (LEFT/RIGHT/UP/DOWN, режим RANDOM) уже переведены
    }

    public static class AttackCfg {
        public int intervalMs = 625;
        public float radius = 3.0f;
        public boolean respectCooldown = true;
        public boolean requireSight = true;     // не бить сквозь стены
        public String priority = "NEAREST";     // NEAREST | LOWEST_HEALTH
        public boolean crit = false;            // прыгать и бить при падении (крит)
        public boolean weaponOnly = false;      // бить только с оружием в руке
        public boolean autoSwitch = false;      // брать лучшее оружие из хотбара
        public int pauseBelowHearts = 0;        // 0 = выкл
        public LinkedHashSet<String> friends = new LinkedHashSet<>(); // ники игроков, которых не бьём
        public boolean onlyCrosshair = true;    // бить только цель под прицелом (перекрестие)
        public boolean aim = false;             // наводиться на цель
        public float aimSpeed = 12f;            // градусов за тик
        public CategoryCfg hostile = new CategoryCfg(true, false);
        public CategoryCfg peaceful = new CategoryCfg(false, false);
        public CategoryCfg neutral = new CategoryCfg(false, false);
        public CategoryCfg players = new CategoryCfg(false, false);
        public CategoryCfg other = new CategoryCfg(false, true);
        public LinkedHashSet<String> whitelist = new LinkedHashSet<>();
        public LinkedHashSet<String> blacklist = new LinkedHashSet<>();
        public RotationCfg rotation = new RotationCfg();

        public CategoryCfg cat(EntityCategory c) {
            return switch (c) {
                case HOSTILE -> hostile;
                case PEACEFUL -> peaceful;
                case NEUTRAL -> neutral;
                case PLAYERS -> players;
                case OTHER -> other;
            };
        }
    }

    // ---------------------------------------------------------------- Others

    public static class ChatCfg {
        public List<String> messages = new ArrayList<>();
        public int intervalMs = 60_000;
        public int initialDelayMs = 5_000;
        public String mode = "SEQUENTIAL";     // SEQUENTIAL | RANDOM
        public boolean randomDelay = false;
        public int minDelayMs = 30_000;
        public int maxDelayMs = 90_000;
    }

    public static class FoodCfg {
        public String item = "";               // id предмета, например minecraft:cooked_beef
        public int thresholdUnits = 6;         // 1..10 «куриных ножек»
        public int checkIntervalMs = 1000;
    }

    public static class AntiIdleCfg {
        public int intervalMs = 30_000;
        public boolean swing = true;
        public boolean look = true;
        public boolean jump = false;
        public boolean sneak = false;
        public boolean step = false;
    }

    public static class JumpCfg {
        public int intervalMs = 1500;
        public boolean onlyOnGround = true;
        public boolean skipInLiquid = true;
        public boolean skipWhileSneaking = true;
    }

    public static class TurnCfg {
        public String direction = "RIGHT";     // LEFT | RIGHT | ALTERNATE
        public int intervalMs = 3000;
        public float stepAngle = 45f;
        public float speed = 4f;               // градусов за тик
    }

    public static class RecoveryCfg {
        public int healthHearts = 6;           // 1..10 сердец
        public LinkedHashSet<String> items = new LinkedHashSet<>(List.of("minecraft:golden_apple"));
        public int cooldownMs = 1500;
    }

    public static class MineCfg {
        public boolean walkForward = false;
    }

    public static class ClickCfg {
        public int intervalMs = 500;
        public boolean hold = false;
    }

    public static class FishCfg {
        public int castDelayMs = 800;
    }

    public static class ShieldCfg {
        // что считается угрозой
        public boolean projectiles = true;
        public boolean arrows = true;            // стрелы, трезубцы
        public boolean fireballs = true;         // фаерболы, черепа иссушителя
        public boolean otherProjectiles = false; // снежки, яйца, жемчуг и т. п.
        public int predictTicks = 12;            // на сколько тиков вперёд считаем траекторию
        public float hitRadius = 1.6f;           // насколько близко должен пролететь снаряд
        public boolean archers = true;
        public float archerRange = 30f;
        public float archerAngle = 20f;          // конус прицеливания, градусы
        public boolean archerNeedSight = true;
        // поведение
        public boolean onlyFrontal = true;       // поднимать, только если угроза спереди
        public boolean faceThreat = false;       // плавно поворачиваться к угрозе
        public int holdTicks = 8;                // держать после угрозы
        public int minRaiseTicks = 4;            // минимум держать, чтобы не мигал
        // взаимодействие с ударами
        public boolean lowerOnAutoAttack = true;   // автоатака опускает щит в момент удара
        public boolean lowerOnManualAttack = true; // ваш удар опускает щит
        public int postAttackTicks = 3;            // пауза щита после удара
    }

    public static class TweakCfg {
        public int aimFov = 90;             // конус захвата цели, градусы
        public float aimRange = 5f;
        public int aimSpeed = 240;          // предел поворота, градусов в секунду
        public int aimSmooth = 5;           // 1..15, меньше — мягче
        public boolean aimOnAttack = true;
        public boolean aimPlayers = true;
        public boolean aimMobs = true;
        public boolean breakerOnAttack = true; // устарело
        public int breakerMode = 0;         // 0 — сразу, 1 — только когда вы бьёте
        public boolean aimPassive = false;
        public String plantItem = "";
        public String vaultItem = "minecraft:heavy_core";
        public float maceMinFall = 1.5f;
        public boolean maceOnAttack = false;
        public String ghostBlock = "";     // пусто — блок из руки
        public int imageQuality = 2;        // 1..3
        public boolean rememberModules = true;
        public int farmRadius = 4;
        public int farmDelayTicks = 4;
    }

    public static class SafetyCfg {
        public int lowHealthHearts = 0;            // 0 = выкл
        public String lowHealthAction = "STOP";    // STOP | LEAVE
        public int playerRadius = 0;               // 0 = выкл
        public String playerAction = "STOP";
    }

    public static class AfkBlock {
        public String id = java.util.UUID.randomUUID().toString().substring(0, 8);
        public String name = "Прыжок";
        public boolean enabled = true;
        public String type = "JUMP";   // SWING LOOK JUMP SNEAK STEP CLICK HOTBAR CHAT
        public int intervalMs = 30_000;
        public int randomPct = 20;     // разброс интервала ±%
        public int param = 10;         // LOOK: угол, SNEAK/STEP: тики
        public String text = "";       // CHAT: текст или /команда
        public String icon = "minecraft:feather"; // id предмета или img:файл.png
    }

    /** Элемент окна Anti-AFK: переключатель, кнопка, ползунок, текст, картинка, линия. */
    public static class Widget {
        public String id = java.util.UUID.randomUUID().toString().substring(0, 8);
        public String type = "SWITCH";   // SWITCH BUTTON SLIDER TEXT IMAGE LINE
        public int x = 8, y = 8, w = 120, h = 18;
        public String label = "";
        /** SWITCH: module:<id> | block:<id>. BUTTON: block:<id> | action:panic|preset|menu|studio|close.
         *  SLIDER: setting:<ключ> | blockint:<id>. */
        public String target = "";
        public String icon = "";         // id предмета или img:файл.png (необязательно)
        public int color = -1;           // -1 = цвет акцента окна
        public String align = "LEFT";    // для TEXT: LEFT CENTER RIGHT
        public int pixel = 0;            // для IMAGE: 0 = плавно, 2–16 = пикселизация (размер клетки)
    }

    public static class StudioCfg {
        public String title = "Anti-AFK";
        public boolean showTitle = true;
        public int width = 190, height = 120;
        public String style = "GLASS";   // GLASS | DARK | MC
        public int bgAlpha = 150;
        public int bgColor = 0x0B1224;
        public int accent = 0xE5484D;
        public int radius = 6;
        public List<AfkBlock> blocks = new ArrayList<>();
        public List<Widget> widgets = new ArrayList<>();

        public StudioCfg() {
            AfkBlock a = new AfkBlock();
            a.name = "Прыжок";
            a.type = "JUMP";
            a.intervalMs = 25_000;
            a.icon = "minecraft:rabbit_foot";
            AfkBlock b = new AfkBlock();
            b.name = "Взгляд";
            b.type = "LOOK";
            b.intervalMs = 40_000;
            b.param = 12;
            b.icon = "minecraft:compass";
            blocks.add(a);
            blocks.add(b);
            Widget t = new Widget();
            t.type = "TEXT";
            t.label = "Anti-AFK";
            t.x = 8; t.y = 20; t.w = 174; t.h = 12;
            widgets.add(t);
            Widget w1 = new Widget();
            w1.type = "SWITCH"; w1.label = "Прыжок"; w1.target = "block:" + a.id;
            w1.x = 8; w1.y = 38; w1.w = 174; w1.h = 18;
            Widget w2 = new Widget();
            w2.type = "SWITCH"; w2.label = "Взгляд"; w2.target = "block:" + b.id;
            w2.x = 8; w2.y = 60; w2.w = 174; w2.h = 18;
            Widget w3 = new Widget();
            w3.type = "BUTTON"; w3.label = "Остановить всё"; w3.target = "action:panic";
            w3.x = 8; w3.y = 88; w3.w = 174; w3.h = 20;
            widgets.add(w1);
            widgets.add(w2);
            widgets.add(w3);
        }
    }

    public static class ReplyCfg {
        public List<String> replies = new ArrayList<>();
        public int cooldownMs = 15_000;
    }

    // ---------------------------------------------------------------- Sanitize

    /** Приводит загруженные данные к валидному виду (null-ы, диапазоны, новые поля). */
    public void sanitize() {
        if (theme == null) theme = "MINIMALISM";
        accent &= 0xFFFFFF;
        glassAlpha = clamp(glassAlpha, 0, 255);
        glassColor &= 0xFFFFFF;
        flagHoldMs = clamp(flagHoldMs, 150, 1500);
        if (attack == null) attack = new AttackCfg();
        if (chat == null) chat = new ChatCfg();
        if (food == null) food = new FoodCfg();
        if (antiIdle == null) antiIdle = new AntiIdleCfg();
        if (jump == null) jump = new JumpCfg();
        if (turn == null) turn = new TurnCfg();
        if (recovery == null) recovery = new RecoveryCfg();
        if (mine == null) mine = new MineCfg();
        if (click == null) click = new ClickCfg();
        if (fish == null) fish = new FishCfg();
        if (shield == null) shield = new ShieldCfg();
        if (safety == null) safety = new SafetyCfg();
        if (reply == null) reply = new ReplyCfg();
        if (studio == null) studio = new StudioCfg();
        if (tweaks == null) tweaks = new TweakCfg();
        if (language == null || !(language.equals("RU") || language.equals("EN"))) language = "AUTO";
        tweaks.aimFov = clamp(tweaks.aimFov, 10, 180);
        tweaks.aimRange = clamp(tweaks.aimRange, 2f, 8f);
        tweaks.maceMinFall = clamp(tweaks.maceMinFall, 1f, 10f);
        tweaks.imageQuality = clamp(tweaks.imageQuality, 1, 3);
        if (tweaks.plantItem == null) tweaks.plantItem = "";
        if (tweaks.ghostBlock == null) tweaks.ghostBlock = "";
        if (tweaks.vaultItem == null) tweaks.vaultItem = "minecraft:heavy_core";
        tweaks.breakerMode = clamp(tweaks.breakerMode, 0, 1);
        tweaks.aimSpeed = clamp(tweaks.aimSpeed, 30, 900);
        tweaks.aimSmooth = clamp(tweaks.aimSmooth, 1, 15);
        tweaks.farmRadius = clamp(tweaks.farmRadius, 1, 5);
        tweaks.farmDelayTicks = clamp(tweaks.farmDelayTicks, 2, 20);
        if (studio.blocks == null) studio.blocks = new ArrayList<>();
        if (studio.title == null) studio.title = "Anti-AFK";
        if (studio.widgets == null) studio.widgets = new ArrayList<>();
        if (studio.style == null) studio.style = "GLASS";
        studio.width = clamp(studio.width, 80, 400);
        studio.height = clamp(studio.height, 40, 300);
        studio.bgAlpha = clamp(studio.bgAlpha, 0, 255);
        studio.radius = clamp(studio.radius, 0, 10);
        for (Widget wd : studio.widgets) {
            if (wd.id == null) wd.id = java.util.UUID.randomUUID().toString().substring(0, 8);
            if (wd.type == null) wd.type = "TEXT";
            if (wd.label == null) wd.label = "";
            if (wd.target == null) wd.target = "";
            if (wd.icon == null) wd.icon = "";
            if (wd.align == null) wd.align = "LEFT";
            wd.pixel = wd.pixel <= 0 ? 0 : clamp(wd.pixel, 2, 16);
            wd.w = clamp(wd.w, 8, 400);
            wd.h = clamp(wd.h, 4, 120);
        }
        for (AfkBlock bl : studio.blocks) {
            if (bl.id == null) bl.id = java.util.UUID.randomUUID().toString().substring(0, 8);
            if (bl.name == null) bl.name = "Блок";
            if (bl.type == null) bl.type = "SWING";
            if (bl.text == null) bl.text = "";
            if (bl.icon == null || bl.icon.isEmpty()) bl.icon = "minecraft:feather";
            bl.intervalMs = clamp(bl.intervalMs, 1000, 3_600_000);
            bl.randomPct = clamp(bl.randomPct, 0, 90);
            bl.param = clamp(bl.param, 1, 180);
        }
        ShieldCfg sc = shield;
        sc.predictTicks = clamp(sc.predictTicks, 3, 30);
        sc.hitRadius = clamp(sc.hitRadius, 0.5f, 4f);
        sc.archerRange = clamp(sc.archerRange, 8f, 48f);
        sc.archerAngle = clamp(sc.archerAngle, 5f, 60f);
        sc.minRaiseTicks = clamp(sc.minRaiseTicks, 0, 40);
        sc.postAttackTicks = clamp(sc.postAttackTicks, 0, 20);
        if (presetModules == null) presetModules = new ArrayList<>();
        hudCorner = clamp(hudCorner, 0, 3);
        click.intervalMs = clamp(click.intervalMs, 50, 60_000);
        fish.castDelayMs = clamp(fish.castDelayMs, 200, 10_000);
        shield.holdTicks = clamp(shield.holdTicks, 2, 40);
        safety.lowHealthHearts = clamp(safety.lowHealthHearts, 0, 10);
        safety.playerRadius = clamp(safety.playerRadius, 0, 64);
        if (safety.lowHealthAction == null) safety.lowHealthAction = "STOP";
        if (safety.playerAction == null) safety.playerAction = "STOP";
        if (reply.replies == null) reply.replies = new ArrayList<>();
        reply.cooldownMs = clamp(reply.cooldownMs, 2000, 600_000);

        AttackCfg a = attack;
        if (a.hostile == null) a.hostile = new CategoryCfg(true, false);
        if (a.peaceful == null) a.peaceful = new CategoryCfg(false, false);
        if (a.neutral == null) a.neutral = new CategoryCfg(false, false);
        if (a.players == null) a.players = new CategoryCfg(false, false);
        if (a.other == null) a.other = new CategoryCfg(false, true);
        for (EntityCategory c : EntityCategory.values()) {
            CategoryCfg cc = a.cat(c);
            if (cc.disabledTypes == null) cc.disabledTypes = new LinkedHashSet<>();
            if (cc.enabledTypes == null) cc.enabledTypes = new LinkedHashSet<>();
        }
        if (a.whitelist == null) a.whitelist = new LinkedHashSet<>();
        if (a.blacklist == null) a.blacklist = new LinkedHashSet<>();
        if (a.rotation == null) a.rotation = new RotationCfg();
        a.intervalMs = clamp(a.intervalMs, 50, 5000);
        a.radius = clamp(a.radius, 1f, 6f);
        if (a.friends == null) a.friends = new LinkedHashSet<>();
        a.pauseBelowHearts = clamp(a.pauseBelowHearts, 0, 10);
        if (a.priority == null) a.priority = "NEAREST";
        a.aimSpeed = clamp(a.aimSpeed, 1f, 60f);
        RotationCfg r = a.rotation;
        if (r.mode == null) r.mode = "FIXED";
        if (r.direction == null) r.direction = "RIGHT";
        if (!r.migrated) {
            // переводим старые настройки в новые: направление в градусах и разброс
            r.dirDeg = switch (r.direction) {
                case "UP" -> 90f;
                case "LEFT" -> 180f;
                case "DOWN" -> 270f;
                default -> 0f;
            };
            if ("RANDOM".equals(r.mode)) {
                float lo = Math.min(r.minAngle, r.maxAngle), hi = Math.max(r.minAngle, r.maxAngle);
                r.angle = (lo + hi) / 2f;
                r.angleSpread = (hi - lo) / 2f;
                if (r.randomDirection) r.dirSpread = 180f;
            }
            r.migrated = true;
        }
        r.angle = clamp(r.angle, 1f, 360f);
        r.dirDeg = ((r.dirDeg % 360f) + 360f) % 360f;
        r.dirSpread = clamp(r.dirSpread, 0f, 180f);
        r.angleSpread = clamp(r.angleSpread, 0f, 180f);
        r.speed = clamp(r.speed, 0.5f, 180f);
        r.returnSpeed = clamp(r.returnSpeed, 0.5f, 180f);

        if (chat.messages == null) chat.messages = new ArrayList<>();
        if (chat.mode == null) chat.mode = "SEQUENTIAL";
        chat.intervalMs = clamp(chat.intervalMs, 1000, 3_600_000);
        chat.initialDelayMs = clamp(chat.initialDelayMs, 0, 600_000);
        chat.minDelayMs = clamp(chat.minDelayMs, 1000, 3_600_000);
        chat.maxDelayMs = clamp(chat.maxDelayMs, chat.minDelayMs, 3_600_000);

        if (food.item == null) food.item = "";
        food.thresholdUnits = clamp(food.thresholdUnits, 1, 10);
        food.checkIntervalMs = clamp(food.checkIntervalMs, 100, 10_000);

        antiIdle.intervalMs = clamp(antiIdle.intervalMs, 2000, 3_600_000);
        jump.intervalMs = clamp(jump.intervalMs, 100, 60_000);
        if (turn.direction == null) turn.direction = "RIGHT";
        turn.intervalMs = clamp(turn.intervalMs, 200, 600_000);
        turn.stepAngle = clamp(turn.stepAngle, 1f, 360f);
        turn.speed = clamp(turn.speed, 0.5f, 30f);

        recovery.healthHearts = clamp(recovery.healthHearts, 1, 10);
        if (recovery.items == null) recovery.items = new LinkedHashSet<>();
        recovery.cooldownMs = clamp(recovery.cooldownMs, 250, 30_000);

        if (binds == null) binds = new LinkedHashMap<>();
        Map<String, Integer> def = new LinkedHashMap<>();
        defaultBinds(def);
        for (Map.Entry<String, Integer> e : def.entrySet()) binds.putIfAbsent(e.getKey(), e.getValue());

        configVersion = VERSION;
    }

    /** Миграции старых версий конфигурации (пока версия одна — заглушка для будущих обновлений). */
    public void migrate() {
        // if (configVersion < 2) { ... }
    }

    public static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    public static float clamp(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }
}
