package dev.nodevin.tweaks.gui;

import dev.nodevin.tweaks.util.Icons;
import dev.nodevin.tweaks.util.I18n;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import dev.nodevin.tweaks.NodeTweaks;
import dev.nodevin.tweaks.config.ConfigManager;
import dev.nodevin.tweaks.gui.Modals.Modal;
import dev.nodevin.tweaks.gui.components.Ui;
import dev.nodevin.tweaks.gui.components.Ui.R;
import dev.nodevin.tweaks.keybind.KeybindManager;

/** Главное окно NodeTweaks: шапка, навигация, страницы и модальные окна. */
public class MainScreen extends Screen {
    public enum Page {
        HOME("Главная", Items.NETHER_STAR),
        PVP("PvP", Items.DIAMOND_SWORD),
        PVE("PvE", Items.IRON_SWORD),
        SURVIVAL("Выживание", Items.COOKED_BEEF),
        FARM("Фарм", Items.WHEAT),
        MOVE("Движение", Items.LEATHER_BOOTS),
        TWEAKS("Твики", Items.REDSTONE),
        GHOST("GhostBlocks", Items.GLASS),
        CHAT("Чат", Items.WRITABLE_BOOK),
        ANTIAFK("Anti-AFK", Items.CLOCK),
        GAMES("Игры", Items.JUKEBOX),
        SETTINGS("Настройки", Items.COMPARATOR);

        final String title;
        final net.minecraft.world.item.Item icon;

        Page(String t, net.minecraft.world.item.Item i) {
            title = t;
            icon = i;
        }
    }

    private final Screen parent;
    private final Ui ui = new Ui();

    Page page = Page.HOME;
    int attackTab = 0;
    int tab = 0;
    Modal modal;
    String listening;
    String keyInfo;
    boolean keyWarn;
    String flash;
    long flashUntil;
    String confirmDelete;
    String hexBuf;
    String glassHexBuf;
    int gameIdx;

    public MainScreen(Screen parent) {
        this(parent, Page.HOME);
    }

    public MainScreen(Screen parent, Page start) {
        super(Component.literal("NodeTweaks"));
        this.parent = parent;
        this.page = start;
    }

    // ------------------------------------------------------------------ helpers used by pages

    void flash(String msg) {
        flash = msg;
        flashUntil = System.currentTimeMillis() + 4000;
    }

    static Page pageOf(String moduleId) {
        return switch (moduleId) {
            case "aimassist", "shieldbreaker", "automace", "sprintreset", "targethud", "autoshield", "autototem" -> Page.PVP;
            case "autoattack" -> Page.PVE;
            case "autofood", "autorecovery", "autoarmor", "safety" -> Page.SURVIVAL;
            case "automine", "autoclick", "autofish", "autoplant", "autoharvest", "autoshear", "autovault" -> Page.FARM;
            case "armorhud", "autotool", "autorefill", "autorespawn", "nightvision", "infohud" -> Page.TWEAKS;
            case "ghostblocks" -> Page.GHOST;
            case "autochat", "autoreply" -> Page.CHAT;
            case "antiafk", "antiidle" -> Page.ANTIAFK;
            default -> Page.MOVE;
        };
    }

    void openModulePage(String moduleId) {
        page = pageOf(moduleId);
        tab = switch (moduleId) {
            case "autoshield", "shieldbreaker", "autorecovery" -> 1;
            case "automace" -> 2;
            case "autototem", "sprintreset", "targethud" -> 4;
            case "autoarmor" -> 2;
            case "safety" -> 3;
            case "autoturn" -> 1;
            case "autosprint", "autowalk" -> 2;
            case "automine" -> 1;
            case "autoclick", "autofish" -> 2;
            case "infohud", "armorhud" -> 1;
            case "antiidle" -> 1;
            case "autovault" -> 3;
            default -> 0;
        };
    }

    // ------------------------------------------------------------------ screen

    @Override
    public boolean isPauseScreen() {
        return false; // в одиночной игре мир продолжает идти — модули работают
    }

    @Override
    public void removed() {
        ConfigManager.saveNow();
        dev.nodevin.tweaks.games.GameStore.saveNow();
    }

    @Override
    public void onClose() {
        if (minecraft != null) minecraft.gui.setScreen(parent);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        ui.beginFrame(g, mouseX, mouseY);
        ui.inputEnabled = modal == null;
        ui.background(width, height);

        int ww = Math.min(width - 10, 560), wh = Math.min(height - 10, 330);
        R win = new R((width - ww) / 2, (height - wh) / 2, ww, wh);
        ui.shadow(win);
        ui.panel(win);

        // шапка
        drawLogo(win.x + 6, win.y + 5, 18);
        ui.text("NodeTweaks", win.x + 28, win.y + 6, ThemeManager.text());
        boolean compact = win.w < 340;
        // на узком экране панель навигации — одни значки, поэтому название раздела пишем в шапке
        ui.text(compact ? ui.fit(page.title, win.w - 28 - ui.tw("NodeTweaks") - 40) : "v" + NodeTweaks.VERSION,
                win.x + 28 + ui.tw("NodeTweaks") + 5, win.y + 6, ThemeManager.dim());
        R x = new R(win.x2() - 22, win.y + 5, 16, 16);
        if (ui.button(x, "×", false)) onClose();
        ui.fill(win.x + 4, win.y + 26, win.w - 8, 1, ThemeManager.border());

        // навигация
        int navW = compact ? 28 : 92;
        int top = win.y + 30;
        R navVp = new R(win.x + 4, top, navW + 7, win.y2() - top - 6);
        ui.beginScroll("nav", navVp);
        for (Page p : Page.values()) {
            R r = ui.row(22);
            boolean sel = p == page;
            if (ui.tapped(r)) {
                page = p;
                tab = 0;
                confirmDelete = null;
            }
            if (sel) {
                ui.rrect(r.x, r.y, r.w, r.h, ThemeManager.radius(), Ui.argb(ThemeManager.accent(), 0x30));
                ui.fill(r.x, r.y + 4, 2, r.h - 8, ThemeManager.accent());
            } else if (ui.hovered(r)) {
                ui.fill(r.x, r.y, r.w, r.h, 0x18FFFFFF);
            }
            ui.item(Icons.of(p.icon), r.x + 6, r.y + 3);
            if (!compact) ui.text(ui.fit(p.title, r.w - 28), r.x + 26, r.y + 7, sel ? ThemeManager.text() : ThemeManager.dim());
        }
        ui.endScroll();

        // содержимое
        R vp = new R(win.x + navW + 16, top, win.w - navW - 22, win.y2() - top - 6);
        ui.fill(vp.x - 5, top, 1, vp.h, ThemeManager.border());
        ui.beginPage(page.ordinal() + 1);
        ui.beginScroll("page" + page.ordinal() + (page == Page.PVE ? "t" + attackTab : "t" + tab), vp);
        switch (page) {
            case HOME -> Pages.home(ui, this);
            case PVP -> Pages2.pvp(ui, this);
            case PVE -> Pages.attack(ui, this);
            case SURVIVAL -> Pages2.survival(ui, this);
            case FARM -> Pages2.farm(ui, this);
            case MOVE -> Pages2.move(ui, this);
            case TWEAKS -> Pages2.tweaks(ui, this);
            case GHOST -> Pages2.ghost(ui, this);
            case CHAT -> Pages.chat(ui, this);
            case ANTIAFK -> Pages2.antiafk(ui, this);
            case GAMES -> PagesGames.games(ui, this);
            case SETTINGS -> Pages.settings(ui, this);
        }
        ui.space(6);
        ui.endScroll();

        // модальное окно поверх
        if (modal != null) {
            ui.inputEnabled = true;
            g.fill(0, 0, width, height, ThemeManager.kind() == ThemeManager.Kind.GLASS ? 0x58000000 : 0xA0000000);
            Modal m = modal;
            if (m.draw(ui, width, height)) {
                if (modal == m) modal = null;
                ui.clearFocus();
            }
        }
        ui.endFrame();
    }

    private void drawLogo(int x, int y, int s) {
        ui.fill(x, y, s, s, 0xFF111114);
        ui.fill(x, y, s, 1, 0xFF2A2A30);
        ui.fill(x, y + s - 1, s, 1, 0xFF2A2A30);
        ui.fill(x, y, 1, s, 0xFF2A2A30);
        ui.fill(x + s - 1, y, 1, s, 0xFF2A2A30);
        int bar = Math.max(2, s / 6), l = x + s / 5, r = x + s - s / 5, t = y + s / 5, b = y + s - s / 5;
        ui.fill(l, t, bar, b - t, 0xFFEDEDF0);
        ui.fill(r - bar, t, bar, b - t, 0xFFEDEDF0);
        for (int yy = t; yy < b; yy++) {
            int xx = l + (int) ((yy - t) / (float) (b - t) * (r - l - bar));
            ui.fill(xx, yy, bar, 1, 0xFFE5484D);
        }
    }

    // ------------------------------------------------------------------ input

    private void assignBind(int code) {
        String id = listening;
        listening = null;
        if (id == null) return;
        ConfigManager.get().binds.put(id, code);
        ConfigManager.markDirty();
        String c = KeybindManager.conflict(id, code);
        keyWarn = c != null;
        keyInfo = I18n.t("Назначено: ") + KeybindManager.keyName(code) + (c != null ? I18n.t("  — совпадает: ") + c : "");
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        if (listening != null) {
            int b = click.button();
            if (b >= 2) assignBind(KeybindManager.MOUSE_BASE + b);
            else listening = null;
            return true;
        }
        ui.press((int) click.x(), (int) click.y());
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent click) {
        ui.release();
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent click, double offsetX, double offsetY) {
        ui.dragTo((int) click.x(), (int) click.y());
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        ui.scroll(verticalAmount);
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        int key = input.key();
        if (listening != null) {
            if (key == 256) listening = null;
            else assignBind(key);
            return true;
        }
        if (key == 256) {
            if (modal != null) {
                modal = null;
                ui.clearFocus();
            } else if (ui.hasFocus()) ui.clearFocus();
            else onClose();
            return true;
        }
        if (ui.hasFocus()) {
            if (key == 259) ui.backspace();
            else if (key == 257 || key == 335) ui.enter();
            else if (key == 86 && (input.modifiers() & 2) != 0 && minecraft != null) ui.paste(minecraft.keyboardHandler.getClipboard());
            return true;
        }
        if (modal == null && key == ConfigManager.get().binds.getOrDefault(KeybindManager.MENU, -1)) {
            onClose();
            return true;
        }
        return false;
    }

    @Override
    public boolean charTyped(CharacterEvent input) {
        if (ui.hasFocus()) ui.typed(new String(Character.toChars(input.codepoint())));
        return true;
    }
}
