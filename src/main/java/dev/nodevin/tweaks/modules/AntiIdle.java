package dev.nodevin.tweaks.modules;

import dev.nodevin.tweaks.config.ConfigManager;
import dev.nodevin.tweaks.config.Settings.AntiIdleCfg;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public final class AntiIdle extends Module {
    private static final Random RNG = new Random();
    private long nextAt;
    private int jumpTicks, sneakTicks, fwdTicks, backTicks;
    private float lookLeft, lookApplied;

    public AntiIdle() {
        super("antiidle", "Anti-AFK Quick", "Быстрые действия против бездействия", new ItemStack(Items.CLOCK));
    }

    @Override
    protected void onEnable() {
        nextAt = System.currentTimeMillis() + ConfigManager.get().antiIdle.intervalMs;
    }

    @Override
    protected void onDisable() {
        MinecraftClient mc = MinecraftClient.getInstance();
        releaseKeys(mc);
        if (mc.player != null && lookApplied != 0) mc.player.setYaw(mc.player.getYaw() - lookApplied);
        lookApplied = lookLeft = 0;
    }

    private void releaseKeys(MinecraftClient mc) {
        jumpTicks = sneakTicks = fwdTicks = backTicks = 0;
        if (mc.options == null) return;
        mc.options.jumpKey.setPressed(false);
        mc.options.sneakKey.setPressed(false);
        mc.options.forwardKey.setPressed(false);
        mc.options.backKey.setPressed(false);
    }

    @Override
    public void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null) return;

        if (jumpTicks > 0 && --jumpTicks == 0) mc.options.jumpKey.setPressed(false);
        if (sneakTicks > 0 && --sneakTicks == 0) mc.options.sneakKey.setPressed(false);
        if (fwdTicks > 0 && --fwdTicks == 0) {
            mc.options.forwardKey.setPressed(false);
            backTicks = 6;
            mc.options.backKey.setPressed(true);
        } else if (backTicks > 0 && --backTicks == 0) mc.options.backKey.setPressed(false);

        // небольшой «взгляд по сторонам»: вернуться в исходное положение
        if (lookLeft != 0) {
            float step = Math.signum(lookLeft) * Math.min(Math.abs(lookLeft), 3f);
            p.setYaw(p.getYaw() + step);
            lookApplied += step;
            lookLeft -= step;
        } else if (lookApplied != 0) {
            float step = -Math.signum(lookApplied) * Math.min(Math.abs(lookApplied), 3f);
            p.setYaw(p.getYaw() + step);
            lookApplied += step;
            if (Math.abs(lookApplied) < 0.01f) lookApplied = 0;
        }

        long now = System.currentTimeMillis();
        if (now < nextAt || !ModuleManager.screenOk(mc) || UseCoordinator.isBusy()) return;
        AntiIdleCfg c = ConfigManager.get().antiIdle;
        nextAt = now + c.intervalMs;

        List<Runnable> acts = new ArrayList<>();
        if (c.swing) acts.add(() -> p.swingHand(Hand.MAIN_HAND));
        if (c.look) acts.add(() -> lookLeft = (RNG.nextBoolean() ? 1 : -1) * (8 + RNG.nextInt(12)));
        if (c.jump) acts.add(() -> {
            mc.options.jumpKey.setPressed(true);
            jumpTicks = 2;
        });
        if (c.sneak) acts.add(() -> {
            mc.options.sneakKey.setPressed(true);
            sneakTicks = 6;
        });
        if (c.step) acts.add(() -> {
            mc.options.forwardKey.setPressed(true);
            fwdTicks = 5;
        });
        if (!acts.isEmpty()) acts.get(RNG.nextInt(acts.size())).run();
    }
}
