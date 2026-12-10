package dev.nodevin.tweaks.util;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/** Статистика сессии и журнал событий (хранится только в памяти). */
public final class Stats {
    public static int hits, eaten, messages, fish, shields, totems, armor;
    private static final Deque<String> LOG = new ArrayDeque<>();
    private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final java.util.Map<String, Long> THROTTLE = new java.util.HashMap<>();

    private Stats() {}

    public static void reset() {
        hits = eaten = messages = fish = shields = totems = armor = 0;
        LOG.clear();
    }

    public static synchronized void log(String msg) {
        LOG.addFirst(LocalTime.now().format(FMT) + "  " + msg);
        while (LOG.size() > 60) LOG.removeLast();
    }

    /** Запись не чаще раза в N мс для одного ключа (чтобы журнал не засорялся). */
    public static void logThrottled(String key, String msg, long ms) {
        long now = System.currentTimeMillis();
        Long last = THROTTLE.get(key);
        if (last != null && now - last < ms) return;
        THROTTLE.put(key, now);
        log(msg);
    }

    public static synchronized List<String> lines() {
        return new ArrayList<>(LOG);
    }
}
