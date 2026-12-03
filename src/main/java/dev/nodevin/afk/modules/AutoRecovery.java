package dev.nodevin.afk.modules;

import dev.nodevin.afk.config.ConfigManager;
import dev.nodevin.afk.config.Settings.RecoveryCfg;
import dev.nodevin.afk.util.ItemCatalog;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

public final class AutoRecovery extends Module {
    private long nextAt;

    public AutoRecovery() {
        super("autorecovery", "Auto Recovery", "Лечится выбранными предметами при низком здоровье",
                new ItemStack(Items.GOLDEN_APPLE));
    }

    @Override
    protected void onEnable() {
        nextAt = 0;
    }

    @Override
    public void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || UseCoordinator.isBusy() || UseCoordinator.onCooldown()) return;
        RecoveryCfg c = ConfigManager.get().recovery;
        long now = System.currentTimeMillis();
        if (now < nextAt || c.items.isEmpty()) return;
        if (p.getHealth() > c.healthHearts * 2f) return;
        nextAt = now + c.cooldownMs;
        UseCoordinator.start(mc, s -> !ItemCatalog.isBucket(ItemCatalog.id(s.getItem())) && c.items.contains(ItemCatalog.id(s.getItem())));
    }
}
