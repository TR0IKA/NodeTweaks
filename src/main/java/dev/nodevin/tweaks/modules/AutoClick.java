package dev.nodevin.tweaks.modules;

import dev.nodevin.tweaks.config.ConfigManager;
import dev.nodevin.tweaks.config.Settings.ClickCfg;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Автокликер правой кнопкой (фермы, раздатчики, кнопки). */
public final class AutoClick extends Module {
    private long nextAt;
    private boolean releasePending, held;

    public AutoClick() {
        super("autoclick", "Auto Use", "Нажимает «использовать» по таймеру или удерживает", new ItemStack(Items.STONE_BUTTON));
    }

    @Override
    protected void onDisable() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options != null && (releasePending || held)) mc.options.keyUse.setDown(false);
        releasePending = held = false;
    }

    @Override
    public void tick(Minecraft mc) {
        if (mc.player == null) return;
        ClickCfg c = ConfigManager.get().click;
        if (releasePending) {
            mc.options.keyUse.setDown(false);
            releasePending = false;
        }
        if (!ModuleManager.screenOk(mc) || UseCoordinator.isBusy()) {
            if (held) held = false; // клавишей сейчас управляет координатор использования
            return;
        }
        if (c.hold) {
            mc.options.keyUse.setDown(true);
            held = true;
            return;
        }
        held = false;
        long now = System.currentTimeMillis();
        if (now < nextAt) return;
        nextAt = now + c.intervalMs;
        mc.options.keyUse.setDown(true);
        releasePending = true;
    }
}
