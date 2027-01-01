package dev.nodevin.tweaks.modules;

import dev.nodevin.tweaks.util.I18n;
import dev.nodevin.tweaks.config.ConfigManager;
import dev.nodevin.tweaks.config.Settings.ShieldCfg;
import dev.nodevin.tweaks.util.Gear;
import dev.nodevin.tweaks.util.Stats;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.hurtingprojectile.AbstractHurtingProjectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * Умный щит. Поднимается только при реальной угрозе и опускается, когда вы бьёте.
 *
 * Угрозы: летящий снаряд (траектория на N тиков вперёд), лучник/арбалетчик, целящийся в вас.
 * Щит прикрывает только спереди, поэтому по умолчанию угрозы сзади игнорируются (или мод разворачивает вас к ним).
 */
public final class AutoShield extends Module {
    private static AutoShield instance;

    private int ticks;
    private int lastRanged = -1000;
    private int raisedAt = -1000;
    private int suppress;
    private boolean pressed;
    private boolean ranged;
    private Vec3 faceDir;

    public AutoShield() {
        super("autoshield", "Auto Shield", "Поднимает щит только когда вас сейчас ударят", new ItemStack(Items.SHIELD));
        instance = this;
    }

    /** Опустить щит прямо сейчас (удар). Возвращает false, если модуль выключен. */
    public static boolean lowerForAction(Minecraft mc, LocalPlayer p) {
        AutoShield s = instance;
        if (s == null || !s.isEnabled()) return false;
        s.lower(mc, p);
        s.suppress = Math.max(s.suppress, ConfigManager.get().shield.postAttackTicks);
        return true;
    }

    @Override
    protected void onDisable() {
        Minecraft mc = Minecraft.getInstance();
        release(mc);
    }

    private void release(Minecraft mc) {
        if (!pressed) return;
        if (mc.options != null) mc.options.keyUse.setDown(false);
        pressed = false;
    }

    private void lower(Minecraft mc, LocalPlayer p) {
        release(mc);
        if (mc.options != null) mc.options.keyUse.setDown(false);
        if (p.isUsingItem() && p.getUseItem().is(Items.SHIELD) && mc.gameMode != null) {
            mc.gameMode.releaseUsingItem(p);
        }
    }

    private static boolean on(String id) {
        Module m = ModuleManager.get(id);
        return m != null && m.isEnabled();
    }

    @Override
    public void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null) return;
        ticks++;
        if (suppress > 0) suppress--;
        ShieldCfg c = ConfigManager.get().shield;

        ItemStack main = p.getMainHandItem(), off = p.getOffhandItem();
        boolean shieldMain = main.is(Items.SHIELD);
        boolean usable = shieldMain || (off.is(Items.SHIELD) && Gear.isMeleeOrTool(main));
        if (!usable || !ModuleManager.screenOk(mc) || UseCoordinator.isBusy()) {
            release(mc);
            return;
        }

        // ваш собственный удар: щит опускается в момент удара
        if (c.lowerOnManualAttack && mc.options.keyAttack.isDown() && !on("automine")) {
            lower(mc, p);
            suppress = Math.max(suppress, c.postAttackTicks);
            return;
        }

        scan(mc, p, c);
        if (ranged) lastRanged = ticks;
        boolean want = ranged || ticks - lastRanged <= c.holdTicks;

        if (want && ranged && faceDir != null && c.faceThreat) face(p, faceDir);

        if (want && suppress == 0) {
            if (!pressed) {
                pressed = true;
                raisedAt = ticks;
                Stats.shields++;
                Stats.logThrottled("shield", I18n.t("Щит: летит снаряд / лучник целится"), 3000);
            }
            mc.options.keyUse.setDown(true);
        } else if (pressed && (suppress > 0 || ticks - raisedAt >= c.minRaiseTicks)) {
            lower(mc, p);
        }
    }

    // ------------------------------------------------------------------ угрозы

    private void register(LocalPlayer p, ShieldCfg c, Vec3 dir) {
        boolean front = frontal(p, dir);
        if (!front) {
            if (c.faceThreat) faceDir = dir;
            else if (c.onlyFrontal) return;
        }
        ranged = true;
    }

    private static boolean frontal(LocalPlayer p, Vec3 dir) {
        Vec3 look = p.getViewVector(1.0f);
        double ll = Math.sqrt(look.x * look.x + look.z * look.z);
        double dl = Math.sqrt(dir.x * dir.x + dir.z * dir.z);
        if (ll < 1e-4 || dl < 1e-4) return true; // смотрим строго вверх/вниз или угроза над головой
        return (look.x * dir.x + look.z * dir.z) / (ll * dl) > 0.15;
    }

    private void face(LocalPlayer p, Vec3 dir) {
        float target = (float) (Mth.atan2(dir.z, dir.x) * 180.0 / Math.PI) - 90f;
        float d = Mth.wrapDegrees(target - p.getYRot());
        p.setYRot(p.getYRot() + Mth.clamp(d, -30f, 30f));
    }

    private void scan(Minecraft mc, LocalPlayer p, ShieldCfg c) {
        ranged = false;
        faceDir = null;
        Vec3 center = p.getBoundingBox().getCenter();
        Vec3 eye = p.getEyePosition();
        double farSq = Math.max(c.archerRange, 34f) * Math.max(c.archerRange, 34f);
        double cosArcher = Math.cos(Math.toRadians(c.archerAngle));

        for (Entity e : mc.level.entitiesForRendering()) {
            if (e == p || !e.isAlive()) continue;
            double dSq = p.distanceToSqr(e);
            if (dSq > farSq) continue;

            if (c.projectiles && e instanceof Projectile pr) {
                boolean isArrow = pr instanceof AbstractArrow;
                boolean isFire = pr instanceof AbstractHurtingProjectile;
                boolean allowed = (isArrow && c.arrows) || (isFire && c.fireballs) || (!isArrow && !isFire && c.otherProjectiles);
                if (!allowed || pr.getOwner() == p) continue;
                Vec3 v = pr.getDeltaMovement();
                double v2 = v.lengthSqr();
                if (v2 < 0.01) continue; // стоит / воткнулась
                Vec3 pos = new Vec3(pr.getX(), pr.getY(), pr.getZ());
                double t = center.subtract(pos).dot(v) / v2;
                if (t < 0 || t > c.predictTicks) continue;
                Vec3 closest = pos.add(v.scale(t));
                if (closest.distanceToSqr(center) < (double) c.hitRadius * c.hitRadius) {
                    register(p, c, new Vec3(pos.x - p.getX(), 0, pos.z - p.getZ()));
                }
            } else if (e instanceof LivingEntity le) {
                Vec3 dir = new Vec3(le.getX() - p.getX(), 0, le.getZ() - p.getZ());
                if (c.archers && le.isUsingItem() && isRangedWeapon(le.getUseItem())
                        && dSq < (double) c.archerRange * c.archerRange) {
                    Vec3 look = le.getViewVector(1.0f).normalize();
                    Vec3 to = eye.subtract(le.getEyePosition()).normalize();
                    if (look.dot(to) > cosArcher && (!c.archerNeedSight || p.hasLineOfSight(le))) {
                        register(p, c, dir);
                    }
                }
            }
        }
    }

    private static boolean isRangedWeapon(ItemStack s) {
        return s.is(Items.BOW) || s.is(Items.CROSSBOW) || s.is(Items.TRIDENT);
    }
}
