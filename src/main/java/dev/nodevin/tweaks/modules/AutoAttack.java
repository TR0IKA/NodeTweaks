package dev.nodevin.tweaks.modules;

import dev.nodevin.tweaks.combat.RotationController;
import dev.nodevin.tweaks.combat.SmoothAim;
import dev.nodevin.tweaks.combat.TargetFilter;
import dev.nodevin.tweaks.config.ConfigManager;
import dev.nodevin.tweaks.config.Settings.AttackCfg;
import dev.nodevin.tweaks.util.Gear;
import dev.nodevin.tweaks.util.Stats;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class AutoAttack extends Module {
    private long nextAt;
    private boolean jumpRelease;
    /** Точка хитбокса, в которую есть прямая видимость (для наведения). null — не вычислялась. */
    private Vec3 sightPoint;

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
        Minecraft mc = Minecraft.getInstance();
        if (jumpRelease && mc.options != null) mc.options.keyJump.setDown(false);
        jumpRelease = false;
    }

    @Override
    public void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null || mc.gameMode == null) return;
        if (jumpRelease) {
            mc.options.keyJump.setDown(false);
            jumpRelease = false;
        }
        if (!ModuleManager.screenOk(mc) || !p.isAlive() || p.isSpectator()) return;
        if (UseCoordinator.isBusy()) return; // не прерываем еду
        boolean shieldUp = p.isUsingItem() && p.getUseItem().is(Items.SHIELD);
        if (p.isUsingItem() && !shieldUp) return;

        AttackCfg c = ConfigManager.get().attack;
        if (c.pauseBelowHearts > 0 && p.getHealth() <= c.pauseBelowHearts * 2f) return;

        Entity target = findTarget(mc, p, c);
        if (target == null) return;

        // оружие: взять лучшее из хотбара или не бить без оружия
        if ((c.autoSwitch || c.weaponOnly) && !Gear.isWeapon(p.getMainHandItem())) {
            if (c.autoSwitch && switchToWeapon(p)) return; // слот сменится, бьём со следующего тика
            if (c.weaponOnly) return;
        }

        boolean aimed = true;
        if (c.aim && !RotationController.isActive()) aimed = aimAt(p, target, c.aimSpeed);

        // только цель под прицелом: бьём то, на что реально смотрит перекрестие (если не навелись — не бьём)
        if (c.onlyCrosshair) {
            Entity ce = mc.crosshairPickEntity;
            if (ce == null || ce == p || !ce.isAlive() || !ce.isAttackable() || !TargetFilter.allowed(ce, c)) return;
            AABB cb = ce.getBoundingBox();
            Vec3 eyeP = p.getEyePosition();
            double ddx = eyeP.x - Mth.clamp(eyeP.x, cb.minX, cb.maxX);
            double ddy = eyeP.y - Mth.clamp(eyeP.y, cb.minY, cb.maxY);
            double ddz = eyeP.z - Mth.clamp(eyeP.z, cb.minZ, cb.maxZ);
            double reach = Math.min(c.radius, p.entityInteractionRange());
            if (ddx * ddx + ddy * ddy + ddz * ddz > reach * reach) return;
            target = ce;
            aimed = true;
        }

        long now = System.currentTimeMillis();
        if (now < nextAt || !aimed) return;
        if (c.respectCooldown && p.getAttackStrengthScale(0f) < 0.99f) return;

        // критические удары: прыгнуть и ударить на спуске
        if (c.crit) {
            boolean falling = !p.onGround() && p.getDeltaMovement().y < -0.05 && !p.isInWater() && !p.onClimbable();
            if (p.onGround()) {
                mc.options.keyJump.setDown(true);
                jumpRelease = true;
                return;
            }
            if (!falling) return;
        }

        // щит опускается ровно в момент удара (если Auto Shield включён и это разрешено)
        if (shieldUp && (!ConfigManager.get().shield.lowerOnAutoAttack || !AutoShield.lowerForAction(mc, p))) return;

        mc.gameMode.attack(p, target);
        p.swing(InteractionHand.MAIN_HAND);
        Stats.hits++;
        nextAt = now + c.intervalMs;
        RotationController.trigger();
    }

    private boolean switchToWeapon(LocalPlayer p) {
        Inventory inv = p.getInventory();
        int best = -1, bestScore = -1;
        for (int i = 0; i < 9; i++) {
            ItemStack s = inv.getItem(i);
            if (!Gear.isWeapon(s)) continue;
            int score = Gear.tier(Gear.path(s));
            if (score > bestScore) {
                best = i;
                bestScore = score;
            }
        }
        if (best < 0 || best == inv.getSelectedSlot()) return false;
        inv.setSelectedSlot(best);
        return true;
    }

    /** Плавно наводит камеру на видимую точку хитбокса (по умолчанию центр). true — цель в прицеле. */
    private boolean aimAt(LocalPlayer p, Entity t, float speed) {
        Vec3 to = sightPoint != null ? sightPoint : t.getBoundingBox().getCenter();
        // настройка хранится в градусах за тик — переводим в градусы в секунду
        SmoothAim.set(t, to, speed * 20f);
        return SmoothAim.near(p, to, 8f);
    }

    private Entity findTarget(Minecraft mc, LocalPlayer p, AttackCfg c) {
        // Сервер засчитывает удар только в пределах дальности взаимодействия (обычно 3 блока) — до хитбокса, а не до центра.
        double reach = Math.min(c.radius, p.entityInteractionRange());
        double maxSq = reach * reach;
        Vec3 eye = p.getEyePosition();
        boolean lowHp = "LOWEST_HEALTH".equals(c.priority);
        Entity best = null;
        Vec3 bestPoint = null;
        double bestScore = Double.MAX_VALUE;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e == p || !e.isAlive() || !e.isAttackable()) continue;
            if (e instanceof LivingEntity le && le.isDeadOrDying()) continue;
            AABB b = e.getBoundingBox();
            double dx = eye.x - Mth.clamp(eye.x, b.minX, b.maxX);
            double dy = eye.y - Mth.clamp(eye.y, b.minY, b.maxY);
            double dz = eye.z - Mth.clamp(eye.z, b.minZ, b.maxZ);
            double d = dx * dx + dy * dy + dz * dz;
            if (d > maxSq) continue;
            if (!TargetFilter.allowed(e, c)) continue;
            Vec3 point = null;
            if (c.requireSight) {
                // Видимость проверяем по нескольким точкам хитбокса, а не только по глазам цели:
                // иначе мобы в ямах и на фермах (виден только низ/ноги) считались «за стеной».
                point = visiblePoint(mc, p, e, eye);
                if (point == null) continue;
            }
            double score = d;
            if (lowHp && e instanceof LivingEntity le) score = le.getHealth() * 1000.0 + d;
            if (score < bestScore) {
                best = e;
                bestPoint = point;
                bestScore = score;
            }
        }
        sightPoint = bestPoint;
        return best;
    }

    /** Первая точка хитбокса, до которой от глаз нет блоков на пути. null — цель действительно закрыта. */
    private static Vec3 visiblePoint(Minecraft mc, LocalPlayer p, Entity e, Vec3 eye) {
        AABB b = e.getBoundingBox();
        Vec3 center = b.getCenter();
        Vec3 near = new Vec3(
                Mth.clamp(eye.x, b.minX, b.maxX),
                Mth.clamp(eye.y, b.minY, b.maxY),
                Mth.clamp(eye.z, b.minZ, b.maxZ));
        // чуть вглубь хитбокса, чтобы луч не упирался в ребро соседнего блока
        Vec3 nearIn = near.add(center.subtract(near).scale(0.15));
        Vec3[] pts = {
                nearIn,
                center,
                new Vec3(center.x, b.minY + 0.1, center.z),   // ноги
                new Vec3(center.x, b.maxY - 0.1, center.z),   // голова
                e.getEyePosition()
        };
        for (Vec3 pt : pts) {
            ClipContext ctx = new ClipContext(eye, pt, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p);
            if (mc.level.clip(ctx).getType() == HitResult.Type.MISS) return pt;
        }
        return null;
    }
}
