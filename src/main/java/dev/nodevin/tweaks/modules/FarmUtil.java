package dev.nodevin.tweaks.modules;

import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;

final class FarmUtil {
    private FarmUtil() {}

    static boolean ready(Minecraft mc) {
        LocalPlayer p = mc.player;
        return p != null && mc.level != null && mc.gameMode != null && p.isAlive() && !p.isSpectator()
                && ModuleManager.screenOk(mc) && !UseCoordinator.isBusy() && !p.isUsingItem();
    }

    /** Слот хотбара с подходящим предметом (сначала текущий), -1 — нет. */
    static int hotbar(LocalPlayer p, Predicate<ItemStack> match) {
        int sel = p.getInventory().getSelectedSlot();
        if (match.test(p.getInventory().getItem(sel))) return sel;
        for (int i = 0; i < 9; i++) if (match.test(p.getInventory().getItem(i))) return i;
        return -1;
    }
}
