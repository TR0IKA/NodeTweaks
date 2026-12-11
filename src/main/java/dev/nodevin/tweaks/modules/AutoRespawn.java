package dev.nodevin.tweaks.modules;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.DeathScreen;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

/** Нажимает «Возродиться» за вас. */
public final class AutoRespawn extends Module {
    private int wait;

    public AutoRespawn() {
        super("autorespawn", "Auto Respawn", "Возрождает после смерти", new ItemStack(Items.RED_BED));
    }

    @Override
    public void tick(MinecraftClient mc) {
        if (mc.player == null || !(mc.currentScreen instanceof DeathScreen)) {
            wait = 0;
            return;
        }
        if (++wait < 20) return;
        mc.player.requestRespawn();
        mc.setScreen(null);
        wait = 0;
    }
}
