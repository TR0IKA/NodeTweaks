package dev.nodevin.tweaks.games;

import dev.nodevin.tweaks.util.I18n;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.item.Items;

/** Реакция: дождитесь зелёного и нажмите как можно быстрее. */
public final class Reaction extends Game {
    private static final int IDLE = 0, WAIT = 1, GO = 2, RESULT = 3, EARLY = 4;

    private final Random rng = new Random();
    private int state = IDLE;
    private long goAt, lastMs;

    public Reaction() {
        super("reaction", "Реакция", Items.CLOCK, 150, 110);
    }

    @Override
    public void tick() {
        if (state == WAIT && System.currentTimeMillis() >= goAt) state = GO;
    }

    @Override
    protected void draw(GuiGraphicsExtractor g, Font tr, int x, int y, int w, int h, int mx, int my) {
        tick();
        int color;
        String l1, l2 = "";
        switch (state) {
            case WAIT -> {
                color = 0xFFB3363A;
                l1 = I18n.t("Ждите зелёного…");
            }
            case GO -> {
                color = 0xFF2E9E5B;
                l1 = I18n.t("ЖМИТЕ!");
            }
            case RESULT -> {
                color = 0xFF2A4D8F;
                l1 = lastMs + I18n.t(" мс");
                l2 = I18n.t("Нажмите, чтобы ещё раз");
            }
            case EARLY -> {
                color = 0xFF8A5A14;
                l1 = I18n.t("Слишком рано!");
                l2 = I18n.t("Нажмите, чтобы ещё раз");
            }
            default -> {
                color = 0xFF2A4D8F;
                l1 = I18n.t("Проверка реакции");
                l2 = I18n.t("Нажмите, чтобы начать");
            }
        }
        rrectV(g, x + 4, y + 4, w - 8, h - 8, 6, mix(color, 0xFFFFFFFF, 0.12f), color);
        outline(g, x + 4, y + 4, w - 8, h - 8, 6, 0x55FFFFFF);
        textC(g, tr, l1, x + 3, y + h / 2 - 8, w - 6, 0xFFFFFFFF);
        if (!l2.isEmpty()) textC(g, tr, l2, x + 3, y + h / 2 + 4, w - 6, 0xFFDDE6FF);
    }

    @Override
    public void click(int lx, int ly, int w, int h) {
        long now = System.currentTimeMillis();
        switch (state) {
            case WAIT -> {
                if (now >= goAt) { // зелёный уже загорелся, но кадр ещё не обновился
                    state = GO;
                    click(lx, ly, w, h);
                    return;
                }
                state = EARLY;
                GameStore.add(id, "early", 1);
            }
            case GO -> {
                lastMs = Math.max(1, now - goAt);
                state = RESULT;
                GameStore.add(id, "attempts", 1);
                GameStore.add(id, "sum", lastMs);
                GameStore.minPositive(id, "best", lastMs);
            }
            default -> {
                state = WAIT;
                goAt = now + 1500 + rng.nextInt(3000);
            }
        }
    }

    @Override
    public List<String> statLines() {
        List<String> out = new ArrayList<>();
        long n = GameStore.get(id, "attempts"), best = GameStore.get(id, "best");
        out.add(I18n.t("Попыток: ") + n + I18n.t("   Фальстартов: ") + GameStore.get(id, "early"));
        out.add(I18n.t("Лучшее: ") + (best > 0 ? best + I18n.t(" мс") : "—") + I18n.t("   Среднее: ") + (n > 0 ? GameStore.get(id, "sum") / n + I18n.t(" мс") : "—"));
        return out;
    }

    @Override
    protected void onReset() {
        state = IDLE;
    }
}
