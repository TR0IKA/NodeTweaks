package dev.nodevin.tweaks.modules;

import dev.nodevin.tweaks.config.ConfigManager;
import dev.nodevin.tweaks.config.Settings.TurnCfg;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

public final class AutoTurn extends Module {
    private long nextAt;
    private float remaining;
    private boolean flip;

    public AutoTurn() {
        super("autoturn", "Auto Look", "Периодически поворачивает камеру", new ItemStack(Items.COMPASS));
    }

    @Override
    protected void onEnable() {
        nextAt = System.currentTimeMillis() + ConfigManager.get().turn.intervalMs;
        remaining = 0;
    }

    @Override
    public void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null) return;
        TurnCfg c = ConfigManager.get().turn;
        if (remaining != 0) {
            float step = Math.signum(remaining) * Math.min(Math.abs(remaining), c.speed);
            p.setYaw(p.getYaw() + step);
            remaining -= step;
            return;
        }
        long now = System.currentTimeMillis();
        if (now < nextAt || !ModuleManager.screenOk(mc)) return;
        nextAt = now + c.intervalMs;
        float dir = switch (c.direction) {
            case "LEFT" -> -1f;
            case "ALTERNATE" -> (flip = !flip) ? 1f : -1f;
            default -> 1f;
        };
        remaining = dir * c.stepAngle;
    }
}
