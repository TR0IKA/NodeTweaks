package dev.nodevin.afk.modules;

import dev.nodevin.afk.config.ConfigManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

/** Удерживает «ломать» (и по желанию «вперёд»). Пока идёт еда/лечение — отпускает клавиши. */
public final class AutoMine extends Module {
    private boolean holding;

    public AutoMine() {
        super("automine", "Auto Mine", "Удерживает добычу блоков, может идти вперёд", new ItemStack(Items.IRON_PICKAXE));
    }

    @Override
    protected void onDisable() {
        release(MinecraftClient.getInstance());
    }

    private void release(MinecraftClient mc) {
        if (mc.options == null || !holding) return;
        mc.options.attackKey.setPressed(false);
        if (ConfigManager.get().mine.walkForward) mc.options.forwardKey.setPressed(false);
        holding = false;
    }

    @Override
    public void tick(MinecraftClient mc) {
        if (mc.player == null) return;
        boolean pause = mc.currentScreen != null || UseCoordinator.isBusy() || mc.player.isUsingItem();
        if (pause) {
            release(mc);
            return;
        }
        mc.options.attackKey.setPressed(true);
        if (ConfigManager.get().mine.walkForward) mc.options.forwardKey.setPressed(true);
        else mc.options.forwardKey.setPressed(false);
        holding = true;
    }
}
