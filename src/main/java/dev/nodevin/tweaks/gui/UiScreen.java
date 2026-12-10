package dev.nodevin.tweaks.gui;

import dev.nodevin.tweaks.config.ConfigManager;
import dev.nodevin.tweaks.gui.Modals.Modal;
import dev.nodevin.tweaks.gui.components.Ui;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;

/** Базовый экран на собственном UI-тулките: события мыши/клавиатуры, модальные окна, фон темы. */
public abstract class UiScreen extends Screen {
    protected final Screen parent;
    protected final Ui ui = new Ui();
    protected Modal modal;

    protected UiScreen(String title, Screen parent) {
        super(Text.literal(title));
        this.parent = parent;
    }

    protected abstract void content(DrawContext g, int mx, int my);

    /** Нажатая клавиша, когда нет модального окна и поле ввода не в фокусе. true — обработано. */
    protected boolean handleKey(int key) {
        return false;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void removed() {
        ConfigManager.saveNow();
    }

    @Override
    public void close() {
        if (client != null) client.setScreen(parent);
    }

    @Override
    public void render(DrawContext g, int mouseX, int mouseY, float delta) {
        ui.beginFrame(g, mouseX, mouseY);
        ui.inputEnabled = modal == null;
        ui.background(width, height);
        content(g, mouseX, mouseY);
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

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        ui.press((int) click.x(), (int) click.y());
        return true;
    }

    @Override
    public boolean mouseReleased(Click click) {
        ui.release();
        return true;
    }

    @Override
    public boolean mouseDragged(Click click, double offsetX, double offsetY) {
        ui.dragTo((int) click.x(), (int) click.y());
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        ui.scroll(verticalAmount);
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        int key = input.key();
        if (key == 256) {
            if (modal != null) {
                modal = null;
                ui.clearFocus();
            } else if (ui.hasFocus()) ui.clearFocus();
            else close();
            return true;
        }
        if (ui.hasFocus()) {
            if (key == 259) ui.backspace();
            else if (key == 257 || key == 335) ui.enter();
            else if (key == 86 && (input.modifiers() & 2) != 0 && client != null) ui.paste(client.keyboard.getClipboard());
            return true;
        }
        if (modal == null && handleKey(key)) return true;
        return false;
    }

    @Override
    public boolean charTyped(CharInput input) {
        if (ui.hasFocus()) ui.typed(new String(Character.toChars(input.codepoint())));
        return true;
    }
}
