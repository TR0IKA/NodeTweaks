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
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.ExplosiveProjectileEntity;
import net.minecraft.entity.projectile.PersistentProjectileEntity;
import net.minecraft.entity.projectile.ProjectileEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/**
 * Умный щит. Поднимается только при реальной угрозе и опускается, когда вы бьёте.
 *
 * Угрозы: летящий снаряд (траектория на N тиков вперёд), лучник/арбалетчик, целящийся в вас, враг вплотную.
 * Щит прикрывает только спереди, поэтому по умолчанию угрозы сзади игнорируются (или мод разворачивает вас к ним).
 */
public final class AutoShield extends Module {
    private static AutoShield instance;

    private int ticks;
    private int lastRanged = -1000;
    private int raisedAt = -1000;
    private int suppress;
    private boolean pressed;
    private boolean ranged, melee;
    private Vec3d faceDir;

    public AutoShield() {
        super("autoshield", "Auto Shield", "Поднимает щит только когда вас сейчас ударят", new ItemStack(Items.SHIELD));
        instance = this;
    }

    /** Опустить щит прямо сейчас (удар). Возвращает false, если модуль выключен. */
    public static boolean lowerForAction(MinecraftClient mc, ClientPlayerEntity p) {
        AutoShield s = instance;
        if (s == null || !s.isEnabled()) return false;
        s.lower(mc, p);
        s.suppress = Math.max(s.suppress, ConfigManager.get().shield.postAttackTicks);
        return true;
    }

    @Override
    protected void onDisable() {
        MinecraftClient mc = MinecraftClient.getInstance();
        release(mc);
    }

    private void release(MinecraftClient mc) {
        if (!pressed) return;
        if (mc.options != null) mc.options.useKey.setPressed(false);
        pressed = false;
    }

    private void lower(MinecraftClient mc, ClientPlayerEntity p) {
        release(mc);
        if (mc.options != null) mc.options.useKey.setPressed(false);
        if (p.isUsingItem() && p.getActiveItem().isOf(Items.SHIELD) && mc.interactionManager != null) {
            mc.interactionManager.stopUsingItem(p);
        }
    }

    private static boolean on(String id) {
        Module m = ModuleManager.get(id);
        return m != null && m.isEnabled();
    }

    @Override
    public void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null) return;
        ticks++;
        if (suppress > 0) suppress--;
        ShieldCfg c = ConfigManager.get().shield;

        ItemStack main = p.getMainHandStack(), off = p.getOffHandStack();
        boolean shieldMain = main.isOf(Items.SHIELD);
        boolean usable = shieldMain || (off.isOf(Items.SHIELD) && Gear.isMeleeOrTool(main));
        if (!usable || mc.currentScreen != null || UseCoordinator.isBusy()) {
            release(mc);
            return;
        }

        // ваш собственный удар: щит опускается в момент удара
        if (c.lowerOnManualAttack && mc.options.attackKey.isPressed() && !on("automine")) {
            lower(mc, p);
            suppress = Math.max(suppress, c.postAttackTicks);
            return;
        }

        scan(mc, p, c);
        if (ranged) lastRanged = ticks;
        boolean want = ranged || melee || ticks - lastRanged <= c.holdTicks;

        if (want && (ranged || melee) && faceDir != null && c.faceThreat) face(p, faceDir);

        if (want && suppress == 0) {
            if (!pressed) {
                pressed = true;
                raisedAt = ticks;
                Stats.shields++;
                Stats.logThrottled("shield", ranged ? "Щит: летит снаряд / лучник целится" : "Щит: враг вплотную", 3000);
            }
            mc.options.useKey.setPressed(true);
        } else if (pressed && (suppress > 0 || ticks - raisedAt >= c.minRaiseTicks)) {
            lower(mc, p);
        }
    }

    // ------------------------------------------------------------------ угрозы

    private void register(ClientPlayerEntity p, ShieldCfg c, boolean isRanged, Vec3d dir) {
        boolean front = frontal(p, dir);
        if (!front) {
            if (c.faceThreat) faceDir = dir;
            else if (c.onlyFrontal) return;
        }
        if (isRanged) ranged = true;
        else melee = true;
    }

    private static boolean frontal(ClientPlayerEntity p, Vec3d dir) {
        Vec3d look = p.getRotationVec(1.0f);
        double ll = Math.sqrt(look.x * look.x + look.z * look.z);
        double dl = Math.sqrt(dir.x * dir.x + dir.z * dir.z);
        if (ll < 1e-4 || dl < 1e-4) return true; // смотрим строго вверх/вниз или угроза над головой
        return (look.x * dir.x + look.z * dir.z) / (ll * dl) > 0.15;
    }

    private void face(ClientPlayerEntity p, Vec3d dir) {
        float target = (float) (MathHelper.atan2(dir.z, dir.x) * 180.0 / Math.PI) - 90f;
        float d = MathHelper.wrapDegrees(target - p.getYaw());
        p.setYaw(p.getYaw() + MathHelper.clamp(d, -30f, 30f));
    }

    private void scan(MinecraftClient mc, ClientPlayerEntity p, ShieldCfg c) {
        ranged = false;
        melee = false;
        faceDir = null;
        Vec3d center = p.getBoundingBox().getCenter();
        Vec3d eye = p.getEyePos();
        double meleeSq = (double) c.meleeRange * c.meleeRange;
        double farSq = Math.max(c.archerRange, 34f) * Math.max(c.archerRange, 34f);
        boolean cooling = p.getAttackCooldownProgress(0f) < 0.9f;
        boolean attackOn = on("autoattack");
        double cosArcher = Math.cos(Math.toRadians(c.archerAngle));

        for (Entity e : mc.world.getEntities()) {
            if (e == p || !e.isAlive()) continue;
            double dSq = p.squaredDistanceTo(e);
            if (dSq > farSq) continue;

            if (c.projectiles && e instanceof ProjectileEntity pr) {
                boolean isArrow = pr instanceof PersistentProjectileEntity;
                boolean isFire = pr instanceof ExplosiveProjectileEntity;
                boolean allowed = (isArrow && c.arrows) || (isFire && c.fireballs) || (!isArrow && !isFire && c.otherProjectiles);
                if (!allowed || pr.getOwner() == p) continue;
                Vec3d v = pr.getVelocity();
                double v2 = v.lengthSquared();
                if (v2 < 0.01) continue; // стоит / воткнулась
                Vec3d pos = new Vec3d(pr.getX(), pr.getY(), pr.getZ());
                double t = center.subtract(pos).dotProduct(v) / v2;
                if (t < 0 || t > c.predictTicks) continue;
                Vec3d closest = pos.add(v.multiply(t));
                if (closest.squaredDistanceTo(center) < (double) c.hitRadius * c.hitRadius) {
                    register(p, c, true, new Vec3d(pos.x - p.getX(), 0, pos.z - p.getZ()));
                }
            } else if (e instanceof LivingEntity le) {
                Vec3d dir = new Vec3d(le.getX() - p.getX(), 0, le.getZ() - p.getZ());
                if (c.archers && le.isUsingItem() && isRangedWeapon(le.getActiveItem())
                        && dSq < (double) c.archerRange * c.archerRange) {
                    Vec3d look = le.getRotationVec(1.0f).normalize();
                    Vec3d to = eye.subtract(le.getEyePos()).normalize();
                    if (look.dotProduct(to) > cosArcher && (!c.archerNeedSight || p.canSee(le))) {
                        register(p, c, true, dir);
                    }
                }
                if (c.melee && dSq <= meleeSq && (!attackOn || !c.meleeOnlyRecharging || cooling)) {
                    boolean threat = le instanceof Monster
                            || (c.meleePlayers && le instanceof PlayerEntity && Gear.isWeapon(le.getMainHandStack()));
                    if (threat && c.meleeFacing) {
                        Vec3d look = le.getRotationVec(1.0f).normalize();
                        threat = look.dotProduct(eye.subtract(le.getEyePos()).normalize()) > 0.5;
                    }
                    if (threat) register(p, c, false, dir);
                }
            }
        }
    }

    private static boolean isRangedWeapon(ItemStack s) {
        return s.isOf(Items.BOW) || s.isOf(Items.CROSSBOW) || s.isOf(Items.TRIDENT);
    }
}
