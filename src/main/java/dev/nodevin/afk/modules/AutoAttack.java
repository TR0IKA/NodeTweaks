package dev.nodevin.afk.modules;

import dev.nodevin.afk.combat.RotationController;
import dev.nodevin.afk.combat.TargetFilter;
import dev.nodevin.afk.config.ConfigManager;
import dev.nodevin.afk.config.Settings.AttackCfg;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;

public final class AutoAttack extends Module {
    private long nextAt;

    public AutoAttack() {
        super("autoattack", "Auto Attack", "Бьёт выбранные цели рядом с вами", new ItemStack(Items.IRON_SWORD));
    }

    @Override
    protected void onEnable() {
        nextAt = 0;
        RotationController.reseed();
    }

    @Override
    protected void onDisable() {
        RotationController.release();
    }

    @Override
    public void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.world == null || mc.interactionManager == null) return;
        if (mc.currentScreen != null || !p.isAlive() || p.isSpectator()) return;
        if (UseCoordinator.isBusy() || p.isUsingItem()) return; // не прерываем еду/блок щитом

        AttackCfg c = ConfigManager.get().attack;
        long now = System.currentTimeMillis();
        if (now < nextAt) return;
        if (c.respectCooldown && p.getAttackCooldownProgress(0f) < 0.99f) return;

        Entity target = findTarget(mc, p, c);
        if (target == null) return;

        mc.interactionManager.attackEntity(p, target);
        p.swingHand(Hand.MAIN_HAND);
        nextAt = now + c.intervalMs;
        RotationController.trigger();
    }

    private Entity findTarget(MinecraftClient mc, ClientPlayerEntity p, AttackCfg c) {
        double maxSq = (double) c.radius * c.radius;
        Entity best = null;
        double bestSq = Double.MAX_VALUE;
        for (Entity e : mc.world.getEntities()) {
            if (e == p || !e.isAlive() || !e.isAttackable()) continue;
            if (e instanceof LivingEntity le && le.isDead()) continue;
            double d = p.squaredDistanceTo(e);
            if (d > maxSq || d >= bestSq) continue;
            if (!TargetFilter.allowed(e, c)) continue;
            if (!p.canSee(e)) continue;
            best = e;
            bestSq = d;
        }
        return best;
    }
}
