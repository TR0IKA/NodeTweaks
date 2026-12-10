package dev.nodevin.tweaks.modules;

import dev.nodevin.tweaks.config.ConfigManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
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
        boolean pause = !ModuleManager.screenOk(mc) || UseCoordinator.isBusy() || mc.player.isUsingItem();
        if (pause) {
            release(mc);
            return;
        }
        if (mc.currentScreen != null) {
            // курсор свободен (открыто окно мода): ваниль сама блок не ломает, поэтому ломаем вручную по блоку под прицелом
            mc.options.attackKey.setPressed(false);
            mc.options.forwardKey.setPressed(ConfigManager.get().mine.walkForward);
            holding = true;
            if (mc.interactionManager != null) {
                if (mc.crosshairTarget instanceof BlockHitResult bhr && bhr.getType() == HitResult.Type.BLOCK) {
                    if (mc.interactionManager.updateBlockBreakingProgress(bhr.getBlockPos(), bhr.getSide())) mc.player.swingHand(Hand.MAIN_HAND);
                } else {
                    mc.interactionManager.cancelBlockBreaking();
                }
            }
            return;
        }
        mc.options.attackKey.setPressed(true);
        if (ConfigManager.get().mine.walkForward) mc.options.forwardKey.setPressed(true);
        else mc.options.forwardKey.setPressed(false);
        holding = true;
    }
}
