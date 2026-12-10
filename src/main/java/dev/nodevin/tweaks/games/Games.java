package dev.nodevin.tweaks.games;

import dev.nodevin.tweaks.config.ConfigManager;
import dev.nodevin.tweaks.config.Settings.StudioCfg;
import dev.nodevin.tweaks.config.Settings.Widget;

import java.util.List;

/** Список игр мода. id игр используются в сохранениях и в Студии — не переименовывать. */
public final class Games {
    public static final List<Game> ALL = List.of(new Minesweeper(), new Clicker(), new Game2048(), new Reaction());

    private Games() {}

    public static Game get(String id) {
        for (Game g : ALL) if (g.id.equals(id)) return g;
        return null;
    }

    /** Игра по цели элемента Студии: game:&lt;id&gt;. */
    public static Game byTarget(String target) {
        if (target == null || !target.startsWith("game:")) return null;
        return get(target.substring(5));
    }

    public static void tick() {
        for (Game g : ALL) g.tick();
    }

    /** Ставит элемент-игру в окно Студии под остальными элементами и увеличивает окно, если игра не помещается. */
    public static void place(Widget w) {
        StudioCfg c = ConfigManager.get().studio;
        Game g = byTarget(w.target);
        int y = 8;
        for (Widget o : c.widgets) y = Math.max(y, o.y + o.h + 4);
        w.x = 8;
        w.y = y;
        w.w = g != null ? g.prefW : 150;
        w.h = g != null ? g.prefH : 150;
        c.width = Math.max(80, Math.min(400, Math.max(c.width, w.x + w.w + 8)));
        c.height = Math.max(40, Math.min(300, Math.max(c.height, w.y + w.h + 8)));
        w.w = Math.min(w.w, Math.max(8, c.width - w.x - 4));
        w.h = Math.min(w.h, Math.max(4, c.height - w.y - 4));
    }

    /** Добавляет игру в окно Студии (со страницы «Игры»). */
    public static void addToStudio(Game g) {
        Widget w = new Widget();
        w.type = "GAME";
        w.target = "game:" + g.id;
        place(w);
        ConfigManager.get().studio.widgets.add(w);
        ConfigManager.markDirty();
    }
}
