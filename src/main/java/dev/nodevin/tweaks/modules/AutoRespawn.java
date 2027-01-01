package dev.nodevin.tweaks.modules;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Нажимает «Возродиться» за вас. */
public final class AutoRespawn extends Module {
    private int wait;

    public AutoRespawn() {
        super("autorespawn", "Auto Respawn", "Возрождает после смерти", dev.nodevin.tweaks.util.ItemCatalog.byId("minecraft:red_bed"));
    }

    @Override
    public void tick(Minecraft mc) {
        if (mc.player == null || !(mc.gui.screen() instanceof DeathScreen)) {
            wait = 0;
            return;
        }
        if (++wait < 20) return;
        mc.player.respawn();
        mc.gui.setScreen(null);
        wait = 0;
    }
}
