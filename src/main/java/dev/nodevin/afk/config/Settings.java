package dev.nodevin.afk.config;

import dev.nodevin.afk.combat.EntityCategory;

import java.util.*;

/** Полный снимок настроек (он же содержимое файла профиля). */
public class Settings {
    public static final int VERSION = 1;

    public int configVersion = VERSION;
    public String theme = "MINIMALISM";
    public int accent = 0xE5484D;
    public boolean notifications = true;

    public AttackCfg attack = new AttackCfg();
    public ChatCfg chat = new ChatCfg();
    public FoodCfg food = new FoodCfg();
    public AntiIdleCfg antiIdle = new AntiIdleCfg();
    public JumpCfg jump = new JumpCfg();
    public TurnCfg turn = new TurnCfg();
    public RecoveryCfg recovery = new RecoveryCfg();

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
        public float minAngle = 5f;             // RANDOM
        public float maxAngle = 30f;
        public boolean randomDirection = true;
        public boolean regenerate = true;       // новое направление при каждом срабатывании
    }

    public static class AttackCfg {
        public int intervalMs = 625;
        public float radius = 3.0f;
        public boolean respectCooldown = true;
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

    // ---------------------------------------------------------------- Sanitize

    /** Приводит загруженные данные к валидному виду (null-ы, диапазоны, новые поля). */
    public void sanitize() {
        if (theme == null) theme = "MINIMALISM";
        accent &= 0xFFFFFF;
        if (attack == null) attack = new AttackCfg();
        if (chat == null) chat = new ChatCfg();
        if (food == null) food = new FoodCfg();
        if (antiIdle == null) antiIdle = new AntiIdleCfg();
        if (jump == null) jump = new JumpCfg();
        if (turn == null) turn = new TurnCfg();
        if (recovery == null) recovery = new RecoveryCfg();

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
        RotationCfg r = a.rotation;
        if (r.mode == null) r.mode = "FIXED";
        if (r.direction == null) r.direction = "RIGHT";
        r.angle = clamp(r.angle, 1f, 180f);
        r.minAngle = clamp(r.minAngle, 1f, 180f);
        r.maxAngle = clamp(r.maxAngle, r.minAngle, 180f);
        r.speed = clamp(r.speed, 0.5f, 30f);
        r.returnSpeed = clamp(r.returnSpeed, 0.5f, 30f);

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
