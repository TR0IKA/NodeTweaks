package dev.nodevin.tweaks.gui.components;

import dev.nodevin.tweaks.util.I18n;
import dev.nodevin.tweaks.config.ConfigManager;
import dev.nodevin.tweaks.gui.ThemeManager;
import dev.nodevin.tweaks.gui.ThemeManager.Kind;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;

import java.util.HashMap;
import java.util.Map;

/**
 * Небольшой immediate-mode UI-тулкит поверх DrawContext. Кнопки срабатывают по «тапу»
 * (отпускание без движения), поэтому прокрутка перетаскиванием работает и на телефоне.
 */
public final class Ui {
    public static final class R {
        public final int x, y, w, h;

        public R(int x, int y, int w, int h) {
            this.x = x;
            this.y = y;
            this.w = w;
            this.h = h;
        }

        public boolean has(int px, int py) {
            return px >= x && py >= y && px < x + w && py < y + h;
        }

        public int x2() {
            return x + w;
        }

        public int y2() {
            return y + h;
        }

        public R inset(int i) {
            return new R(x + i, y + i, Math.max(0, w - 2 * i), Math.max(0, h - 2 * i));
        }

        public R[] cols(int n, int gap) {
            R[] out = new R[n];
            int cw = (w - gap * (n - 1)) / n;
            for (int i = 0; i < n; i++) out[i] = new R(x + i * (cw + gap), y, cw, h);
            return out;
        }
    }

    private static final class Scroll {
        float pos;
        int contentH;
    }

    public DrawContext g;
    public TextRenderer tr;
    public MinecraftClient mc;
    public int mx, my;
    public boolean down;
    public boolean inputEnabled = true;
    public boolean enterHit;

    private boolean pendingClick, moved, autoFocus;
    private int clickX, clickY, pressX, pressY;
    private long pressTime;
    private boolean holdFired;
    private int activeId, focusId, idc;
    private double scrollAcc;
    private String dragScroll;
    private float dragStartPos;
    private final StringBuilder chars = new StringBuilder();
    private int backspaces;
    private boolean enter;
    private String pasteText;
    private final Map<Integer, Float> anims = new HashMap<>();
    private final Map<String, Scroll> scrolls = new HashMap<>();
    private Scroll curScroll;
    private String curScrollKey;
    private R curVp;
    private int scrollStartY;
    private R clip = new R(0, 0, 100000, 100000);

    public int lx, ly, lw;
    private int flowX, flowY, flowRowH;

    // ------------------------------------------------------------------ frame / events

    public void beginFrame(DrawContext g, int mx, int my) {
        this.g = g;
        this.mc = MinecraftClient.getInstance();
        this.tr = mc.textRenderer;
        this.mx = mx;
        this.my = my;
        this.idc = 0;
        this.clip = new R(0, 0, 100000, 100000);
    }

    public void endFrame() {
        if (pendingClick && inputEnabled) focusId = 0; // тап мимо поля — снять фокус
        pendingClick = false;
        chars.setLength(0);
        backspaces = 0;
        enter = false;
        pasteText = null;
        enterHit = false;
        scrollAcc = 0;
    }

    public void beginPage(int seed) {
        idc = seed * 500;
    }

    public void press(int x, int y) {
        down = true;
        moved = false;
        pressX = x;
        pressY = y;
        pressTime = System.currentTimeMillis();
        holdFired = false;
        activeId = 0;
    }

    public void dragTo(int x, int y) {
        if (down && (Math.abs(x - pressX) > 4 || Math.abs(y - pressY) > 4)) moved = true;
    }

    public void release() {
        if (down && !moved && activeId == 0 && !holdFired) {
            pendingClick = true;
            clickX = pressX;
            clickY = pressY;
        }
        down = false;
        activeId = 0;
        dragScroll = null;
    }

    public void scroll(double amount) {
        scrollAcc += amount;
    }

    public void typed(String s) {
        for (char c : s.toCharArray()) if (c >= 32 && c != 127) chars.append(c);
    }

    public void backspace() {
        backspaces++;
    }

    public void enter() {
        enter = true;
    }

    public void paste(String s) {
        pasteText = s;
    }

    public void clearFocus() {
        focusId = 0;
    }

    public boolean hasFocus() {
        return focusId != 0;
    }

    // ------------------------------------------------------------------ input helpers

    private int nextId() {
        return ++idc;
    }

    public boolean hovered(R r) {
        return inputEnabled && r.has(mx, my) && clip.has(mx, my);
    }

    /** Тап по прямоугольнику (потребляет клик). */
    public boolean tapped(R r) {
        if (inputEnabled && pendingClick && r.has(clickX, clickY) && clip.has(clickX, clickY)) {
            pendingClick = false;
            return true;
        }
        return false;
    }

    /** Тап по прямоугольнику с координатами касания {x, y} (потребляет клик) или null. Для игр. */
    public int[] tapAt(R r) {
        if (inputEnabled && pendingClick && r.has(clickX, clickY) && clip.has(clickX, clickY)) {
            pendingClick = false;
            return new int[]{clickX, clickY};
        }
        return null;
    }

    /** Долгое нажатие (палец не двигался ms миллисекунд) в r: возвращает {x, y} один раз, отпускание после этого тапом не считается. */
    public int[] holdAt(R r, long ms) {
        if (inputEnabled && down && !moved && !holdFired && activeId == 0
                && r.has(pressX, pressY) && clip.has(pressX, pressY)
                && System.currentTimeMillis() - pressTime >= ms) {
            holdFired = true;
            return new int[]{pressX, pressY};
        }
        return null;
    }

    /** Нажатие, которое началось в r и ещё удерживается (для ползунков). */
    private boolean claim(int id, R r) {
        if (!inputEnabled) return false;
        if (down && activeId == 0 && r.has(pressX, pressY) && clip.has(pressX, pressY)) activeId = id;
        return down && activeId == id;
    }

    private int dragLastX, dragLastY;
    public int dragDX, dragDY;

    /** Перетаскивание: true, пока нажатие, начатое в r, удерживается. dragDX/dragDY — сдвиг с прошлого кадра. */
    public boolean dragging(R r, int id) {
        if (!inputEnabled) return false;
        if (down && activeId == 0 && r.has(pressX, pressY) && clip.has(pressX, pressY)) {
            activeId = id;
            dragLastX = pressX;
            dragLastY = pressY;
        }
        if (down && activeId == id) {
            dragDX = mx - dragLastX;
            dragDY = my - dragLastY;
            dragLastX = mx;
            dragLastY = my;
            return true;
        }
        return false;
    }

    /** Началось ли нажатие в этом кадре внутри r (для выбора элемента при касании). */
    public boolean pressStartedIn(R r) {
        return down && inputEnabled && r.has(pressX, pressY) && clip.has(pressX, pressY);
    }

    public float anim(int id, float target) {
        float a = anims.getOrDefault(id, target);
        a += (target - a) * 0.3f;
        if (Math.abs(target - a) < 0.01f) a = target;
        anims.put(id, a);
        return a;
    }

    private void changed() {
        ConfigManager.markDirty();
    }

    // ------------------------------------------------------------------ drawing primitives

    public static int argb(int rgb, int alpha) {
        return (alpha << 24) | (rgb & 0xFFFFFF);
    }

    public static int mix(int a, int b, float t) {
        int r = 0;
        for (int s = 24; s >= 0; s -= 8) {
            int ca = (a >>> s) & 255, cb = (b >>> s) & 255;
            r |= ((int) (ca + (cb - ca) * t) & 255) << s;
        }
        return r;
    }

    public void fill(int x, int y, int w, int h, int c) {
        g.fill(x, y, x + w, y + h, c);
    }

    public void rrect(int x, int y, int w, int h, int r, int c) {
        if (r <= 0 || w < 2 * r + 1 || h < 2 * r + 1) {
            g.fill(x, y, x + w, y + h, c);
            return;
        }
        g.fill(x, y + r, x + w, y + h - r, c);
        for (int i = 0; i < r; i++) {
            double dy = r - i - 0.5;
            int inset = r - (int) Math.round(Math.sqrt(r * (double) r - dy * dy));
            g.fill(x + inset, y + i, x + w - inset, y + i + 1, c);
            g.fill(x + inset, y + h - 1 - i, x + w - inset, y + h - i, c);
        }
    }

    public void box(R r, int fill, int border, int rad) {
        rrect(r.x, r.y, r.w, r.h, rad, border);
        rrect(r.x + 1, r.y + 1, r.w - 2, r.h - 2, Math.max(0, rad - 1), fill);
    }

    private void bevel(R r, int fill, boolean raised) {
        fill(r.x, r.y, r.w, r.h, 0xFF000000);
        fill(r.x + 1, r.y + 1, r.w - 2, r.h - 2, fill);
        int hi = raised ? 0x55FFFFFF : 0x55000000, lo = raised ? 0x66000000 : 0x33FFFFFF;
        fill(r.x + 1, r.y + 1, r.w - 2, 1, hi);
        fill(r.x + 1, r.y + 1, 1, r.h - 2, hi);
        fill(r.x + 1, r.y + r.h - 2, r.w - 2, 1, lo);
        fill(r.x + r.w - 2, r.y + 1, 1, r.h - 2, lo);
    }

    public void background(int w, int h) {
        Kind k = ThemeManager.kind();
        switch (k) {
            case MINIMALISM -> g.fill(0, 0, w, h, 0xFF0A0A0C);
            case GLASS -> {
                // Матовое стекло: за окном ничего не рисуем — видна игра
            }
            case MINECRAFT -> {
                for (int y = 0; y < h; y += 16)
                    for (int x = 0; x < w; x += 16)
                        g.fill(x, y, x + 16, y + 16, (((x ^ y) >> 4) & 1) == 0 ? 0xFF2E2E2E : 0xFF353535);
                g.fill(0, 0, w, h, 0x60000000);
            }
        }
    }

    /** Мягкое светящееся пятно (несколько вложенных кругов). */
    private void orb(int cx, int cy, int r, int color) {
        int a = color >>> 24;
        for (int k = 0; k < 4; k++) {
            int rr = r - k * r / 5;
            rrect(cx - rr, cy - rr, rr * 2, rr * 2, rr, (Math.max(4, a / 3) << 24) | (color & 0xFFFFFF));
        }
    }

    /** Мягкая тень под панелью. */
    public void shadow(R r) {
        int rad = ThemeManager.kind() == Kind.MINECRAFT ? 0 : ThemeManager.radius() + 1;
        rrect(r.x - 2, r.y + 1, r.w + 4, r.h + 5, rad + 1, 0x14000000);
        rrect(r.x - 1, r.y + 2, r.w + 2, r.h + 3, rad, 0x20000000);
    }

    /** Тонкая контурная линия по краю скруглённого прямоугольника (без заливки внутри). */
    public void outline(R r, int rad, int color) {
        if (r.w < 4 || r.h < 4) return;
        int rd = Math.max(0, Math.min(rad, Math.min(r.w, r.h) / 2 - 1));
        fill(r.x + rd, r.y, r.w - rd * 2, 1, color);
        fill(r.x + rd, r.y2() - 1, r.w - rd * 2, 1, color);
        fill(r.x, r.y + rd, 1, r.h - rd * 2, color);
        fill(r.x2() - 1, r.y + rd, 1, r.h - rd * 2, color);
        for (int i = 0; i < rd; i++) {
            double dy = rd - i - 0.5;
            int inset = rd - (int) Math.round(Math.sqrt(rd * (double) rd - dy * dy));
            fill(r.x + inset, r.y + i, 1, 1, color);
            fill(r.x2() - inset - 1, r.y + i, 1, 1, color);
            fill(r.x + inset, r.y2() - 1 - i, 1, 1, color);
            fill(r.x2() - inset - 1, r.y2() - 1 - i, 1, 1, color);
        }
    }

    public void panel(R r) {
        switch (ThemeManager.kind()) {
            case MINIMALISM -> box(r, ThemeManager.panel(), ThemeManager.border(), 3);
            case GLASS -> {
                // матовое стекло: тонировка (цвет и прозрачность из настроек) + лёгкая дымка + тонкая кромка
                rrect(r.x, r.y, r.w, r.h, 6, ThemeManager.glassTint());
                rrect(r.x, r.y, r.w, r.h, 6, 0x14FFFFFF);
                outline(r, 6, 0x50FFFFFF);
            }
                        case MINECRAFT -> bevel(r, ThemeManager.panel(), true);
        }
    }

    public void card(R r, boolean hover) {
        int base = ThemeManager.card();
        switch (ThemeManager.kind()) {
            case MINIMALISM -> {
                box(r, hover ? mix(base, 0xFF2A2A30, 0.8f) : base, ThemeManager.border(), 3);
                if (hover) fill(r.x, r.y + 3, 2, Math.max(0, r.h - 6), ThemeManager.accent());
            }
            case GLASS -> {
                rrect(r.x, r.y, r.w, r.h, 5, hover ? 0x30FFFFFF : 0x1CFFFFFF);
                outline(r, 5, hover ? 0x70FFFFFF : 0x3CFFFFFF);
            }
                        case MINECRAFT -> bevel(r, hover ? 0xFF585858 : base, true);
        }
    }

    public void insetBox(R r, boolean focus) {
        int border = focus ? ThemeManager.accent() : ThemeManager.border();
        switch (ThemeManager.kind()) {
            case MINIMALISM -> box(r, ThemeManager.field(), border, ThemeManager.radius());
            case GLASS -> {
                rrect(r.x, r.y, r.w, r.h, 4, ThemeManager.field());
                outline(r, 4, focus ? ThemeManager.accent() : 0x50FFFFFF);
            }
            case MINECRAFT -> {
                bevel(r, ThemeManager.field(), false);
                if (focus) fill(r.x, r.y + r.h - 1, r.w, 1, ThemeManager.accent());
            }
        }
    }

    public void buttonBox(R r, boolean hover, boolean accent) {
        int ac = ThemeManager.accent();
        switch (ThemeManager.kind()) {
            case MINIMALISM -> {
                int fill = accent ? (hover ? mix(ac, 0xFFFFFFFF, 0.15f) : ac)
                        : (hover ? mix(ThemeManager.card(), 0x40FFFFFF, 0.6f) : ThemeManager.card());
                box(r, fill, accent ? fill : ThemeManager.border(), ThemeManager.radius());
            }
            case GLASS -> {
                int fill = accent ? argb(ac, hover ? 0xE0 : 0xC0) : (hover ? 0x40FFFFFF : 0x26FFFFFF);
                rrect(r.x, r.y, r.w, r.h, 5, fill);
                outline(r, 5, accent ? argb(ac, 0xFF) : 0x55FFFFFF);
            }
                        case MINECRAFT -> bevel(r, accent ? (hover ? 0xFF6CC84A : 0xFF5DB33A) : (hover ? 0xFF7A7AA8 : 0xFF6F6F6F), true);
        }
    }

    // ------------------------------------------------------------------ text

    public int tw(String s) {
        return tr.getWidth(I18n.t(s));
    }

    public void text(String s, int x, int y, int color) {
        s = I18n.t(s);
        // у тёмного текста тень сливается с ним (чёрный на жёлтом) — рисуем без неё
        g.drawText(tr, s, x, y, color, ThemeManager.shadow() && dev.nodevin.tweaks.util.TextFx.shadow(color));
    }

    public void textC(String s, R r, int color) {
        text(s, r.x + (r.w - tw(s)) / 2, r.y + (r.h - 8) / 2, color);
    }

    public String fit(String s, int w) {
        s = I18n.t(s);
        return tw(s) <= w ? s : tr.trimToWidth(s, Math.max(0, w - tw("…"))) + "…";
    }

    public void item(ItemStack s, int x, int y) {
        if (s != null && !s.isEmpty()) g.drawItem(s, x, y);
    }

    // ------------------------------------------------------------------ layout

    public void startLayout(int x, int y, int w) {
        lx = x;
        ly = y;
        lw = w;
    }

    public R row(int h) {
        R r = new R(lx, ly, lw, h);
        ly += h + 3;
        return r;
    }

    public void space(int h) {
        ly += h;
    }

    public void flowBegin() {
        flowX = lx;
        flowY = ly;
        flowRowH = 0;
    }

    public R flow(int w, int h) {
        w = Math.min(w, lw);
        if (flowX > lx && flowX + w > lx + lw) {
            flowX = lx;
            flowY += flowRowH + 3;
            flowRowH = 0;
        }
        R r = new R(flowX, flowY, w, h);
        flowX += w + 3;
        flowRowH = Math.max(flowRowH, h);
        return r;
    }

    public void flowEnd() {
        ly = flowY + flowRowH + 3;
    }

    // ------------------------------------------------------------------ scroll

    public void beginScroll(String key, R vp) {
        Scroll s = scrolls.computeIfAbsent(key, k -> new Scroll());
        curScroll = s;
        curScrollKey = key;
        curVp = vp;
        if (inputEnabled && scrollAcc != 0 && vp.has(mx, my)) {
            s.pos -= (float) scrollAcc * 16f;
            scrollAcc = 0;
        }
        s.pos = MathHelper.clamp(s.pos, 0, Math.max(0, s.contentH - vp.h));
        g.enableScissor(vp.x, vp.y, vp.x2(), vp.y2());
        clip = vp;
        startLayout(vp.x, vp.y - (int) s.pos, vp.w - 7);
        scrollStartY = ly;
    }

    public void endScroll() {
        Scroll s = curScroll;
        s.contentH = ly - scrollStartY + 8; // небольшой запас снизу, чтобы последний элемент не прилипал к краю
        R vp = curVp;
        // перетаскивание фона для прокрутки (тач)
        if (inputEnabled && down && moved && activeId == 0 && vp.has(pressX, pressY)) {
            activeId = -1;
            dragScroll = curScrollKey;
            dragStartPos = s.pos;
        }
        if (down && curScrollKey.equals(dragScroll)) {
            s.pos = MathHelper.clamp(dragStartPos - (my - pressY), 0, Math.max(0, s.contentH - vp.h));
        }
        g.disableScissor();
        clip = new R(0, 0, 100000, 100000);
        if (s.contentH > vp.h) {
            int bh = Math.max(14, vp.h * vp.h / s.contentH);
            int by = vp.y + (int) ((vp.h - bh) * (s.pos / (s.contentH - vp.h)));
            rrect(vp.x2() - 4, by, 3, bh, 1, argb(ThemeManager.accent(), 0xB0));
        }
    }

    // ------------------------------------------------------------------ widgets

    public void title(String s) {
        R r = row(14);
        s = fit(s, r.w - 8);
        text(s, r.x, r.y + 3, ThemeManager.accent());
        fill(r.x + tw(s) + 5, r.y + 7, Math.max(0, r.w - tw(s) - 5), 1, ThemeManager.border());
    }

    /** Перенос по словам; слишком длинное слово режется по ширине, чтобы ничего не вылезало за край. */
    public java.util.List<String> wrap(String s, int width) {
        s = I18n.t(s);
        java.util.List<String> out = new java.util.ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : s.split(" ")) {
            while (tw(word) > width && width > 8) {
                String head = tr.trimToWidth(word, width);
                if (head.isEmpty()) break;
                if (line.length() > 0) {
                    out.add(line.toString());
                    line = new StringBuilder();
                }
                out.add(head);
                word = word.substring(head.length());
            }
            String t = line.length() == 0 ? word : line + " " + word;
            if (tw(t) > width && line.length() > 0) {
                out.add(line.toString());
                line = new StringBuilder(word);
            } else line = new StringBuilder(t);
        }
        if (line.length() > 0) out.add(line.toString());
        return out;
    }

    public void label(String s, int color) {
        for (String l : wrap(s, lw)) {
            R r = row(11);
            text(l, r.x, r.y + 1, color);
        }
    }

    public void note(String s) {
        label(s, ThemeManager.dim());
    }

    /** Пояснение под настройкой: серым, плотно к ней и с небольшим отступом после. */
    public void hint(String s) {
        ly -= 2;
        for (String l : wrap(s, lw)) {
            R r = row(10);
            text(l, r.x, r.y, ThemeManager.dim());
        }
        ly += 3;
    }

    public boolean button(String label) {
        return button(row(18), label, false);
    }

    public boolean button(R r, String label, boolean accent) {
        boolean hov = hovered(r);
        boolean tap = tapped(r);
        buttonBox(r, hov, accent);
        int col = accent ? ThemeManager.onAccent() : ThemeManager.text();
        if (ThemeManager.kind() == Kind.MINECRAFT) col = 0xFFFFFFFF;
        textC(fit(label, r.w - 6), r, col);
        return tap;
    }

    public boolean toggle(String label, boolean v) {
        return toggleIn(row(18), label, v);
    }

    public boolean toggleIn(R r, String label, boolean v) {
        int id = nextId();
        if (tapped(r)) {
            v = !v;
            changed();
        }
        float a = anim(id, v ? 1 : 0);
        boolean hov = hovered(r);
        text(fit(label, r.w - 46), r.x, r.y + (r.h - 8) / 2, hov ? ThemeManager.text() : mixText());
        int sw = 28, sh = 12;
        R t = new R(r.x2() - sw, r.y + (r.h - sh) / 2, sw, sh);
        drawSwitch(t, a);
        return v;
    }

    private int mixText() {
        return Ui.mix(ThemeManager.dim(), ThemeManager.text(), 0.7f);
    }

    public void drawSwitch(R t, float a) {
        if (ThemeManager.kind() == Kind.MINECRAFT) {
            bevel(t, a > 0.5f ? 0xFF5DB33A : 0xFF555555, true);
            textC(a > 0.5f ? I18n.t("ВКЛ") : I18n.t("ВЫК"), t, 0xFFFFFFFF);
            return;
        }
        rrect(t.x, t.y, t.w, t.h, 6, mix(ThemeManager.kind() == Kind.GLASS ? 0x55FFFFFF : 0xFF34343B, ThemeManager.accent(), a));
        int kx = t.x + 2 + (int) (a * (t.w - 12));
        rrect(kx, t.y + 2, 8, 8, 4, ThemeManager.kind() == Kind.MINIMALISM && a > 0.5f ? ThemeManager.onAccent() : 0xFFFFFFFF);
    }

    public float slider(String label, float v, float min, float max, float step, String suffix) {
        return slider(label, v, min, max, step, suffix, "%.1f");
    }

    public int sliderInt(String label, int v, int min, int max, int step, String suffix) {
        return Math.round(slider(label, v, min, max, step, suffix, "%.0f"));
    }

    public float slider(String label, float v, float min, float max, float step, String suffix, String fmt) {
        int id = nextId();
        R r = row(26);
        R track = new R(r.x, r.y + 16, r.w, 8);
        R hit = new R(r.x, r.y + 12, r.w, 14);
        boolean drag = claim(id, hit);
        boolean tap = tapped(hit);
        if (drag || tap) {
            int px = tap ? clickX : mx;
            float t = MathHelper.clamp((px - track.x) / (float) track.w, 0f, 1f);
            float nv = min + t * (max - min);
            nv = Math.round(nv / step) * step;
            nv = MathHelper.clamp(nv, min, max);
            if (nv != v) {
                v = nv;
                changed();
            }
        }
        String val = String.format(fmt, v) + (suffix == null ? "" : suffix);
        text(fit(label, r.w - tw(val) - 8), r.x, r.y + 1, mixText());
        text(val, r.x2() - tw(val), r.y + 1, ThemeManager.text());
        float t = (v - min) / (max - min);
        int ac = ThemeManager.accent();
        if (ThemeManager.kind() == Kind.MINECRAFT) {
            fill(track.x, track.y + 2, track.w, 4, 0xFF000000);
            fill(track.x + 1, track.y + 3, (int) ((track.w - 2) * t), 2, ac);
            int kx = track.x + (int) ((track.w - 6) * t);
            bevel(new R(kx, track.y, 6, 8), 0xFF8B8B8B, true);
        } else {
            rrect(track.x, track.y + 2, track.w, 4, 2, ThemeManager.kind() == Kind.GLASS ? 0x55FFFFFF : 0xFF2C2C32);
            rrect(track.x, track.y + 2, Math.max(4, (int) (track.w * t)), 4, 2, ac);
            int kx = track.x + (int) ((track.w - 8) * t);
            rrect(kx, track.y, 8, 8, 4, 0xFFFFFFFF);
        }
        return v;
    }

    public int segmented(R r, String[] labels, int sel) {
        return segRow(r, labels, 0, sel);
    }

    private int segRow(R r, String[] labels, int base, int sel) {
        int n = labels.length;
        R[] cols = r.cols(n, 2);
        for (int i = 0; i < n; i++) {
            boolean on = base + i == sel;
            if (tapped(cols[i]) && !on) {
                sel = base + i;
                changed();
                on = true;
            }
            buttonBox(cols[i], hovered(cols[i]), on);
            int col = on ? ThemeManager.onAccent() : ThemeManager.text();
            if (ThemeManager.kind() == Kind.MINECRAFT) col = 0xFFFFFFFF;
            textC(fit(labels[i], cols[i].w - 4), cols[i], col);
        }
        return sel;
    }

    /** Переключатель вкладок: если подписи не помещаются в одну строку, переносится на несколько. */
    public int segmented(String[] labels, int sel) {
        int n = labels.length, need = 0;
        for (String l : labels) need = Math.max(need, tw(l) + 10);
        int per = Math.max(1, Math.min(n, (lw + 2) / (need + 2)));
        int rows = (n + per - 1) / per;
        per = (n + rows - 1) / rows;
        for (int i = 0; i < n; i += per) {
            String[] part = java.util.Arrays.copyOfRange(labels, i, Math.min(n, i + per));
            sel = segRow(row(18), part, i, sel);
        }
        return sel;
    }

    /** Поле ввода. enterHit становится true, если нажат Enter в этом поле. */
    public String textField(R r, String value, String hint, int maxLen) {
        int id = nextId();
        if (autoFocus && inputEnabled) {
            focusId = id;
            autoFocus = false;
        }
        if (tapped(r)) focusId = id;
        boolean focused = focusId == id && inputEnabled;
        if (focused) {
            if (chars.length() > 0) value += chars;
            for (int i = 0; i < backspaces && !value.isEmpty(); i++) value = value.substring(0, value.length() - 1);
            if (pasteText != null) value += pasteText.replace("\n", " ").replace("\r", "");
            if (enter) enterHit = true;
            if (value.length() > maxLen) value = value.substring(0, maxLen);
        }
        insetBox(r, focused);
        int w = r.w - 8;
        if (value.isEmpty() && !focused) {
            text(fit(hint, w), r.x + 4, r.y + (r.h - 8) / 2, ThemeManager.dim());
        } else {
            String shown = tw(value) > w ? tr.trimToWidth(value, w - 6, true) : value;
            boolean blink = focused && (System.currentTimeMillis() / 500) % 2 == 0;
            text(shown + (blink ? "_" : ""), r.x + 4, r.y + (r.h - 8) / 2, ThemeManager.text());
        }
        return value;
    }

    public boolean isFocused() {
        return focusId != 0;
    }

    public void requestFocus() {
        autoFocus = true;
    }

    /** Тап вне прямоугольника (для закрытия модальных окон). */
    public boolean tappedOutside(R r) {
        if (inputEnabled && pendingClick && !r.has(clickX, clickY)) {
            pendingClick = false;
            return true;
        }
        return false;
    }

    public void dot(int x, int y, boolean on) {
        rrect(x, y, 6, 6, 3, on ? 0xFF3DD68C : 0xFF5A5A62);
    }

    // ------------------------------------------------------------------ special widgets

    /** Шкала голода: 10 иконок, выбранные яркие. Возвращает порог 1..10. */
    public int hungerBar(int units, ItemStack icon) {
        int size = 16, gap = 2;
        int perRow = Math.max(1, Math.min(10, (lw + gap) / (size + gap)));
        int rows = (10 + perRow - 1) / perRow;
        R area = row(rows * (size + gap) - gap + 4);
        for (int i = 0; i < 10; i++) {
            int rx = area.x + (i % perRow) * (size + gap);
            int ry = area.y + 2 + (i / perRow) * (size + gap);
            R cell = new R(rx, ry, size, size);
            if (tapped(cell) && units != i + 1) {
                units = i + 1;
                changed();
            }
        }
        for (int i = 0; i < 10; i++) {
            int rx = area.x + (i % perRow) * (size + gap);
            int ry = area.y + 2 + (i / perRow) * (size + gap);
            boolean on = i < units;
            if (hovered(new R(rx, ry, size, size)))
                fill(rx - 1, ry - 1, size + 2, size + 2, argb(ThemeManager.accent(), 0x55));
            item(icon, rx, ry);
            if (!on) fill(rx, ry, size, size, 0xB0101010);
        }
        return units;
    }

    private static final String[] HEART = {
            ".XX.XX.", "XXXXXXX", "XXXXXXX", ".XXXXX.", "..XXX..", "...X..."};

    public void heart(int x, int y, int color) {
        for (int j = 0; j < HEART.length; j++)
            for (int i = 0; i < 7; i++)
                if (HEART[j].charAt(i) == 'X') fill(x + i * 2, y + j * 2, 2, 2, color);
    }

    /** Шкала здоровья: 10 сердец. */
    public int heartBar(int units) {
        int size = 14, gap = 3;
        int perRow = Math.max(1, Math.min(10, (lw + gap) / (size + gap)));
        int rows = (10 + perRow - 1) / perRow;
        R area = row(rows * (size + gap) - gap + 4);
        for (int i = 0; i < 10; i++) {
            int rx = area.x + (i % perRow) * (size + gap);
            int ry = area.y + 2 + (i / perRow) * (size + gap);
            R cell = new R(rx, ry, size, size - 2);
            if (tapped(cell) && units != i + 1) {
                units = i + 1;
                changed();
            }
            heart(rx, ry, i < units ? 0xFFE0303A : 0xFF4A3033);
        }
        return units;
    }

    /** Круговой регулятор угла 1..180 градусов. */
    public float dial(float angle, int size) {
        int id = nextId();
        R r = row(size);
        R box = new R(r.x, r.y, size, size);
        int cx = box.x + size / 2, cy = box.y + size / 2, rad = size / 2 - 3;
        boolean drag = claim(id, box);
        boolean tap = tapped(box);
        if (drag || tap) {
            int px = tap ? clickX : mx, py = tap ? clickY : my;
            double deg = Math.toDegrees(Math.atan2(px - cx, -(py - cy)));
            float nv = MathHelper.clamp(Math.round(Math.abs((float) deg)), 1, 180);
            if (nv != angle) {
                angle = nv;
                changed();
            }
        }
        // кольцо
        int ac = ThemeManager.accent();
        for (int d = 0; d < 360; d += 6) {
            double a = Math.toRadians(d);
            int px = cx + (int) Math.round(Math.sin(a) * rad), py = cy - (int) Math.round(Math.cos(a) * rad);
            boolean lit = d <= angle || (360 - d) <= angle;
            fill(px, py, 2, 2, lit ? ac : ThemeManager.border());
        }
        // стрелка
        double a = Math.toRadians(angle);
        for (int i = 0; i <= rad - 2; i += 1) {
            int px = cx + (int) Math.round(Math.sin(a) * i), py = cy - (int) Math.round(Math.cos(a) * i);
            fill(px, py, 2, 2, ac);
        }
        fill(cx - 1, cy - 1, 3, 3, ThemeManager.text());
        String t = Math.round(angle) + "°";
        text(t, box.x2() + 8, box.y + size / 2 - 4, ThemeManager.text());
        return angle;
    }

    /** Круг выбора направления 0..360° (0 — вправо, 90 — вверх). Бледные линии показывают разброс ±spread. */
    public float compass(float deg, float spread, int size) {
        int id = nextId();
        R r = row(size);
        R box = new R(r.x, r.y, size, size);
        int cx = box.x + size / 2, cy = box.y + size / 2, rad = size / 2 - 3;
        boolean drag = claim(id, box);
        boolean tap = tapped(box);
        if (drag || tap) {
            int px = tap ? clickX : mx, py = tap ? clickY : my;
            double d = Math.toDegrees(Math.atan2(-(py - cy), px - cx));
            float nv = Math.round((d + 360.0) % 360.0);
            if (nv != deg) {
                deg = nv;
                changed();
            }
        }
        int ac = ThemeManager.accent();
        // кольцо с метками сторон
        for (int d = 0; d < 360; d += 6) {
            double a = Math.toRadians(d);
            int px = cx + (int) Math.round(Math.cos(a) * rad), py = cy - (int) Math.round(Math.sin(a) * rad);
            boolean main = d % 90 == 0;
            fill(px - (main ? 1 : 0), py - (main ? 1 : 0), main ? 3 : 2, main ? 3 : 2, main ? ThemeManager.text() : ThemeManager.border());
        }
        // разброс: две бледные линии
        if (spread > 0.5f && spread < 179.5f) {
            for (int sgn = -1; sgn <= 1; sgn += 2) {
                double a = Math.toRadians(deg + sgn * spread);
                for (int i = 4; i <= rad - 2; i += 2)
                    fill(cx + (int) Math.round(Math.cos(a) * i), cy - (int) Math.round(Math.sin(a) * i), 1, 1, argb(ac, 0x90));
            }
        } else if (spread >= 179.5f) {
            fill(cx - 2, cy - 2, 5, 5, argb(ac, 0x60));
        }
        // стрелка
        double a = Math.toRadians(deg);
        for (int i = 0; i <= rad - 2; i++)
            fill(cx + (int) Math.round(Math.cos(a) * i), cy - (int) Math.round(Math.sin(a) * i), 2, 2, ac);
        int hx = cx + (int) Math.round(Math.cos(a) * (rad - 1)), hy = cy - (int) Math.round(Math.sin(a) * (rad - 1));
        for (int s = -1; s <= 1; s += 2) {
            double b = a + Math.PI + s * 0.5;
            for (int i = 0; i < 5; i++)
                fill(hx + (int) Math.round(Math.cos(b) * i), hy - (int) Math.round(Math.sin(b) * i), 2, 2, ac);
        }
        fill(cx - 1, cy - 1, 3, 3, ThemeManager.text());
        String[] names = {I18n.t("вправо"), I18n.t("вправо-вверх"), I18n.t("вверх"), I18n.t("влево-вверх"), I18n.t("влево"), I18n.t("влево-вниз"), I18n.t("вниз"), I18n.t("вправо-вниз")};
        String word = names[Math.round(deg / 45f) % 8];
        text(Math.round(deg) + "°", box.x2() + 8, box.y + size / 2 - 10, ThemeManager.text());
        text(fit(word, Math.max(20, lw - size - 12)), box.x2() + 8, box.y + size / 2 + 2, ThemeManager.dim());
        return deg;
    }
}
