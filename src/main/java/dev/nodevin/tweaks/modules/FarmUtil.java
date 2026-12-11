package dev.nodevin.tweaks.modules;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.ItemStack;

import java.util.function.Predicate;

final class FarmUtil {
    private FarmUtil() {}

    static boolean ready(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        return p != null && mc.world != null && mc.interactionManager != null && p.isAlive() && !p.isSpectator()
                && ModuleManager.screenOk(mc) && !UseCoordinator.isBusy() && !p.isUsingItem();
    }

    /** Слот хотбара с подходящим предметом (сначала текущий), -1 — нет. */
    static int hotbar(ClientPlayerEntity p, Predicate<ItemStack> match) {
        int sel = p.getInventory().getSelectedSlot();
        if (match.test(p.getInventory().getStack(sel))) return sel;
        for (int i = 0; i < 9; i++) if (match.test(p.getInventory().getStack(i))) return i;
        return -1;
    }
}
