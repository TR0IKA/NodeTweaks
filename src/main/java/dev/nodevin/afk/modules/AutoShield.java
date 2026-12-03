package dev.nodevin.afk.modules;

import dev.nodevin.afk.config.ConfigManager;
import dev.nodevin.afk.config.Settings.ShieldCfg;
import dev.nodevin.afk.util.Gear;
import dev.nodevin.afk.util.Stats;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.Monster;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.Vec3d;

/**
 * Поднимает щит только при реальной угрозе:
 *  1) летящий снаряд (стрела, трезубец, фаербол): по скорости считаем, пролетит ли он рядом с вами в ближайшие ~0,6 с;
 *  2) моб/игрок натягивает лук или арбалет и смотрит на вас;
 *  3) враждебный моб вплотную (между ударами, если включена автоатака).
 * Щит должен быть в руке (во второй руке — тогда в основной должен быть меч/инструмент или пусто).
 */
public final class AutoShield extends Module {
    private int ticks;
    private int lastRanged = -1000;
    private boolean pressed, melee, ranged;

    public AutoShield() {
        super("autoshield", "Auto Shield", "Поднимает щит только когда вас сейчас ударят", new ItemStack(Items.SHIELD));
    }

    @Override
    protected void onDisable() {
        release(MinecraftClient.getInstance());
    }

    private void release(MinecraftClient mc) {
        if (!pressed) return;
        if (mc.options != null) mc.options.useKey.setPressed(false);
        pressed = false;
    }

    @Override
    public void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null) return;
        ticks++;
        ShieldCfg c = ConfigManager.get().shield;
        ItemStack main = p.getMainHandStack(), off = p.getOffHandStack();
        boolean shieldMain = main.isOf(Items.SHIELD);
        boolean usable = shieldMain || (off.isOf(Items.SHIELD) && Gear.isMeleeOrTool(main));
        if (!usable || mc.currentScreen != null || UseCoordinator.isBusy()) {
            release(mc);
            return;
        }
        scan(mc, p, c);
        if (ranged) lastRanged = ticks;
        boolean want = ranged || ticks - lastRanged <= c.holdTicks || melee;
        if (want) {
            if (!pressed) {
                pressed = true;
                Stats.shields++;
                Stats.logThrottled("shield", ranged ? "Щит: летит снаряд / лучник целится" : "Щит: враг вплотную", 3000);
            }
            mc.options.useKey.setPressed(true);
        } else release(mc);
    }

    private void scan(MinecraftClient mc, ClientPlayerEntity p, ShieldCfg c) {
        ranged = false;
        melee = false;
        Vec3d center = p.getBoundingBox().getCenter();
        Vec3d eye = p.getEyePos();
        double meleeSq = (double) c.meleeRange * c.meleeRange;
        boolean cooling = p.getAttackCooldownProgress(0f) < 0.9f;
        Module atk = ModuleManager.get("autoattack");
        boolean attackOn = atk != null && atk.isEnabled();

        for (Entity e : mc.world.getEntities()) {
            if (e == p || !e.isAlive()) continue;
            double dSq = p.squaredDistanceTo(e);
            if (dSq > 34 * 34) continue;

            if (c.projectiles && e instanceof ProjectileEntity pr) {
                if (pr.getOwner() == p) continue;
                Vec3d v = pr.getVelocity();
                double v2 = v.lengthSquared();
                if (v2 < 0.04) continue; // стоит/воткнулась
                Vec3d pos = new Vec3d(pr.getX(), pr.getY(), pr.getZ());
                double t = center.subtract(pos).dotProduct(v) / v2;
                if (t < 0 || t > 12) continue;
                Vec3d closest = pos.add(v.multiply(t));
                if (closest.squaredDistanceTo(center) < 1.6 * 1.6) ranged = true;
            } else if (e instanceof LivingEntity le) {
                if (c.archers && le.isUsingItem() && isRangedWeapon(le.getActiveItem()) && dSq < 30 * 30) {
                    Vec3d look = le.getRotationVec(1.0f).normalize();
                    Vec3d to = eye.subtract(le.getEyePos()).normalize();
                    if (look.dotProduct(to) > 0.93) ranged = true;
                }
                if (c.melee && le instanceof Monster && dSq <= meleeSq && (!attackOn || cooling)) melee = true;
            }
        }
    }

    private static boolean isRangedWeapon(ItemStack s) {
        return s.isOf(Items.BOW) || s.isOf(Items.CROSSBOW) || s.isOf(Items.TRIDENT);
    }
}
