package dev.nodevin.tweaks.util;

import dev.nodevin.tweaks.config.ConfigManager;
import dev.nodevin.tweaks.config.Settings;
import dev.nodevin.tweaks.config.Settings.AfkBlock;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** Числовые настройки, которые можно вынести на ползунок в окне Anti-AFK. */
public final class SettingsRegistry {
    public static final class Entry {
        public final String key, label, suffix;
        public final float min, max, step;
        public final Supplier<Float> get;
        public final Consumer<Float> set;

        Entry(String key, String label, float min, float max, float step, String suffix, Supplier<Float> get, Consumer<Float> set) {
            this.key = key;
            this.label = label;
            this.min = min;
            this.max = max;
            this.step = step;
            this.suffix = suffix;
            this.get = get;
            this.set = set;
        }
    }

    private SettingsRegistry() {}

    private static Settings c() {
        return ConfigManager.get();
    }

    public static List<Entry> all() {
        List<Entry> l = new ArrayList<>();
        l.add(new Entry("attack.interval", "Автоатака: интервал", 50, 2000, 25, " мс", () -> (float) c().attack.intervalMs, v -> c().attack.intervalMs = Math.round(v)));
        l.add(new Entry("attack.radius", "Автоатака: радиус", 1, 6, 0.1f, " бл.", () -> c().attack.radius, v -> c().attack.radius = v));
        l.add(new Entry("shield.hold", "Щит: держать после угрозы", 2, 40, 1, " тик.", () -> (float) c().shield.holdTicks, v -> c().shield.holdTicks = Math.round(v)));
        l.add(new Entry("food.threshold", "Автоеда: порог голода", 1, 10, 1, " ед.", () -> (float) c().food.thresholdUnits, v -> c().food.thresholdUnits = Math.round(v)));
        l.add(new Entry("food.interval", "Автоеда: интервал проверки", 250, 5000, 250, " мс", () -> (float) c().food.checkIntervalMs, v -> c().food.checkIntervalMs = Math.round(v)));
        l.add(new Entry("heal.hearts", "Лечение: порог здоровья", 1, 10, 1, " сердец", () -> (float) c().recovery.healthHearts, v -> c().recovery.healthHearts = Math.round(v)));
        l.add(new Entry("jump.interval", "Прыжок: интервал", 100, 10000, 50, " мс", () -> (float) c().jump.intervalMs, v -> c().jump.intervalMs = Math.round(v)));
        l.add(new Entry("turn.interval", "Поворот: интервал", 200, 60000, 100, " мс", () -> (float) c().turn.intervalMs, v -> c().turn.intervalMs = Math.round(v)));
        l.add(new Entry("turn.angle", "Поворот: угол", 5, 360, 5, "°", () -> c().turn.stepAngle, v -> c().turn.stepAngle = v));
        l.add(new Entry("click.interval", "Auto Use: интервал", 50, 5000, 50, " мс", () -> (float) c().click.intervalMs, v -> c().click.intervalMs = Math.round(v)));
        l.add(new Entry("fish.delay", "Рыбалка: пауза", 200, 5000, 100, " мс", () -> (float) c().fish.castDelayMs, v -> c().fish.castDelayMs = Math.round(v)));
        l.add(new Entry("chat.interval", "Авточат: интервал", 1, 600, 1, " с", () -> c().chat.intervalMs / 1000f, v -> c().chat.intervalMs = Math.round(v) * 1000));
        l.add(new Entry("guard.health", "Guard: порог здоровья", 0, 10, 1, " сердец", () -> (float) c().safety.lowHealthHearts, v -> c().safety.lowHealthHearts = Math.round(v)));
        l.add(new Entry("guard.players", "Guard: радиус игрока", 0, 64, 1, " бл.", () -> (float) c().safety.playerRadius, v -> c().safety.playerRadius = Math.round(v)));
        l.add(new Entry("games.flaghold", "Сапёр: удержание для флажка", 150, 1500, 50, " мс", () -> (float) c().flagHoldMs, v -> c().flagHoldMs = Math.round(v)));
        for (AfkBlock b : c().studio.blocks) l.add(blockEntry(b));
        return l;
    }

    private static Entry blockEntry(AfkBlock b) {
        return new Entry("blockint:" + b.id, "Интервал: " + b.name, 1, 900, 1, " с",
                () -> b.intervalMs / 1000f, v -> b.intervalMs = Math.round(v) * 1000);
    }

    /** Ключ вида setting:attack.interval или blockint:<id>. */
    public static Entry find(String target) {
        if (target == null) return null;
        String key = target.startsWith("setting:") ? target.substring(8) : target;
        for (Entry e : all()) if (e.key.equals(key)) return e;
        return null;
    }
}
