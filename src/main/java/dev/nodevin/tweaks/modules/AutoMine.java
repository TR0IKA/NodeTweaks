package dev.nodevin.tweaks.modules;

import dev.nodevin.tweaks.config.ConfigManager;
import net.minecraft.client.Minecraft;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** Удерживает «ломать» (и по желанию «вперёд»). Пока идёт еда/лечение — отпускает клавиши. */
public final class AutoMine extends Module {
    private boolean holding;

    public AutoMine() {
        super("automine", "Auto Mine", "Удерживает добычу блоков, может идти вперёд", new ItemStack(Items.IRON_PICKAXE));
    }

    @Override
    protected void onDisable() {
        release(Minecraft.getInstance());
    }

    private void release(Minecraft mc) {
        if (mc.options == null || !holding) return;
        mc.options.keyAttack.setDown(false);
        if (ConfigManager.get().mine.walkForward) mc.options.keyUp.setDown(false);
        holding = false;
    }

    @Override
    public void tick(Minecraft mc) {
        if (mc.player == null) return;
        boolean pause = !ModuleManager.screenOk(mc) || UseCoordinator.isBusy() || mc.player.isUsingItem();
        if (pause) {
            release(mc);
            return;
        }
        if (mc.screen != null) {
            // курсор свободен (открыто окно мода): ваниль сама блок не ломает, поэтому ломаем вручную по блоку под прицелом
            mc.options.keyAttack.setDown(false);
            mc.options.keyUp.setDown(ConfigManager.get().mine.walkForward);
            holding = true;
            if (mc.gameMode != null) {
                if (mc.hitResult instanceof BlockHitResult bhr && bhr.getType() == HitResult.Type.BLOCK) {
                    if (mc.gameMode.continueDestroyBlock(bhr.getBlockPos(), bhr.getDirection())) mc.player.swing(InteractionHand.MAIN_HAND);
                } else {
                    mc.gameMode.stopDestroyBlock();
                }
            }
            return;
        }
        mc.options.keyAttack.setDown(true);
        if (ConfigManager.get().mine.walkForward) mc.options.keyUp.setDown(true);
        else mc.options.keyUp.setDown(false);
        holding = true;
    }
}
