package dev.nodevin.tweaks.modules;

import dev.nodevin.tweaks.config.ConfigManager;
import dev.nodevin.tweaks.config.Settings.ClickCfg;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

/** Автокликер правой кнопкой (фермы, раздатчики, кнопки). */
public final class AutoClick extends Module {
    private long nextAt;
    private boolean releasePending, held;

    public AutoClick() {
        super("autoclick", "Auto Use", "Нажимает «использовать» по таймеру или удерживает", new ItemStack(Items.STONE_BUTTON));
    }

    @Override
    protected void onDisable() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.options != null && (releasePending || held)) mc.options.useKey.setPressed(false);
        releasePending = held = false;
    }

    @Override
    public void tick(MinecraftClient mc) {
        if (mc.player == null) return;
        ClickCfg c = ConfigManager.get().click;
        if (releasePending) {
            mc.options.useKey.setPressed(false);
            releasePending = false;
        }
        if (!ModuleManager.screenOk(mc) || UseCoordinator.isBusy()) {
            if (held) held = false; // клавишей сейчас управляет координатор использования
            return;
        }
        if (c.hold) {
            mc.options.useKey.setPressed(true);
            held = true;
            return;
        }
        held = false;
        long now = System.currentTimeMillis();
        if (now < nextAt) return;
        nextAt = now + c.intervalMs;
        mc.options.useKey.setPressed(true);
        releasePending = true;
    }
}
