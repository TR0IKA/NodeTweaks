package dev.nodevin.tweaks.modules;

import dev.nodevin.tweaks.config.ConfigManager;
import dev.nodevin.tweaks.config.Settings.JumpCfg;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

public final class AutoJump extends Module {
    private long nextAt;
    private boolean releasePending;

    public AutoJump() {
        super("autojump", "Auto Jump", "Прыгает с заданным интервалом", new ItemStack(Items.RABBIT_FOOT));
    }

    @Override
    protected void onEnable() {
        nextAt = 0;
    }

    @Override
    protected void onDisable() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.options != null && releasePending) mc.options.jumpKey.setPressed(false);
        releasePending = false;
    }

    @Override
    public void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null) return;
        if (releasePending) {
            mc.options.jumpKey.setPressed(false);
            releasePending = false;
        }
        JumpCfg c = ConfigManager.get().jump;
        long now = System.currentTimeMillis();
        if (now < nextAt || !ModuleManager.screenOk(mc)) return;
        if (c.onlyOnGround && !p.isOnGround()) return;
        if (c.skipInLiquid && (p.isTouchingWater() || p.isInLava())) return;
        if (c.skipWhileSneaking && p.isSneaking()) return;
        mc.options.jumpKey.setPressed(true);
        releasePending = true;
        nextAt = now + c.intervalMs;
    }
}
