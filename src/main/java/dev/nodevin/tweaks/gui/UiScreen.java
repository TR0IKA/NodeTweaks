package dev.nodevin.tweaks.gui;

import dev.nodevin.tweaks.config.ConfigManager;
import dev.nodevin.tweaks.gui.Modals.Modal;
import dev.nodevin.tweaks.gui.components.Ui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Базовый экран на собственном UI-тулките: события мыши/клавиатуры, модальные окна, фон темы. */
public abstract class UiScreen extends Screen {
    protected final Screen parent;
    protected final Ui ui = new Ui();
    protected Modal modal;

    protected UiScreen(String title, Screen parent) {
        super(Component.literal(title));
        this.parent = parent;
    }

    protected abstract void content(GuiGraphicsExtractor g, int mx, int my);

    /** Нажатая клавиша, когда нет модального окна и поле ввода не в фокусе. true — обработано. */
    protected boolean handleKey(int key) {
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void removed() {
        ConfigManager.saveNow();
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
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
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
        if (modal == null && handleKey(key)) return true;
        return false;
    }

    @Override
    public boolean charTyped(CharacterEvent input) {
        if (ui.hasFocus()) ui.typed(new String(Character.toChars(input.codepoint())));
        return true;
    }
}
