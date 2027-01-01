package dev.nodevin.tweaks.modules;

import dev.nodevin.tweaks.config.ConfigManager;
import dev.nodevin.tweaks.config.Settings.JumpCfg;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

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
        Minecraft mc = Minecraft.getInstance();
        if (mc.options != null && releasePending) mc.options.keyJump.setDown(false);
        releasePending = false;
    }

    @Override
    public void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null) return;
        if (releasePending) {
            mc.options.keyJump.setDown(false);
            releasePending = false;
        }
        JumpCfg c = ConfigManager.get().jump;
        long now = System.currentTimeMillis();
        if (now < nextAt || !ModuleManager.screenOk(mc)) return;
        if (c.onlyOnGround && !p.onGround()) return;
        if (c.skipInLiquid && (p.isInWater() || p.isInLava())) return;
        if (c.skipWhileSneaking && p.isShiftKeyDown()) return;
        mc.options.keyJump.setDown(true);
        releasePending = true;
        nextAt = now + c.intervalMs;
    }
}
