package dev.nodevin.tweaks.modules;

import dev.nodevin.tweaks.combat.RotationController;
import dev.nodevin.tweaks.combat.TargetFilter;
import dev.nodevin.tweaks.config.ConfigManager;
import dev.nodevin.tweaks.config.Settings.AttackCfg;
import dev.nodevin.tweaks.util.Gear;
import dev.nodevin.tweaks.util.Stats;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

public final class AutoAttack extends Module {
    private long nextAt;
    private boolean jumpRelease;
    /** Точка хитбокса, в которую есть прямая видимость (для наведения). null — не вычислялась. */
    private Vec3d sightPoint;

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
        MinecraftClient mc = MinecraftClient.getInstance();
        if (jumpRelease && mc.options != null) mc.options.jumpKey.setPressed(false);
        jumpRelease = false;
    }

    @Override
    public void tick(MinecraftClient mc) {
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.world == null || mc.interactionManager == null) return;
        if (jumpRelease) {
            mc.options.jumpKey.setPressed(false);
            jumpRelease = false;
        }
        if (!ModuleManager.screenOk(mc) || !p.isAlive() || p.isSpectator()) return;
        if (UseCoordinator.isBusy()) return; // не прерываем еду
        boolean shieldUp = p.isUsingItem() && p.getActiveItem().isOf(Items.SHIELD);
        if (p.isUsingItem() && !shieldUp) return;

        AttackCfg c = ConfigManager.get().attack;
        if (c.pauseBelowHearts > 0 && p.getHealth() <= c.pauseBelowHearts * 2f) return;

        Entity target = findTarget(mc, p, c);
        if (target == null) return;

        // оружие: взять лучшее из хотбара или не бить без оружия
        if ((c.autoSwitch || c.weaponOnly) && !Gear.isWeapon(p.getMainHandStack())) {
            if (c.autoSwitch && switchToWeapon(p)) return; // слот сменится, бьём со следующего тика
            if (c.weaponOnly) return;
        }

        boolean aimed = true;
        if (c.aim && !RotationController.isActive()) aimed = aimAt(p, target, c.aimSpeed);

        // только цель под прицелом: бьём то, на что реально смотрит перекрестие (если не навелись — не бьём)
        if (c.onlyCrosshair) {
            Entity ce = mc.targetedEntity;
            if (ce == null || ce == p || !ce.isAlive() || !ce.isAttackable() || !TargetFilter.allowed(ce, c)) return;
            Box cb = ce.getBoundingBox();
            Vec3d eyeP = p.getEyePos();
            double ddx = eyeP.x - MathHelper.clamp(eyeP.x, cb.minX, cb.maxX);
            double ddy = eyeP.y - MathHelper.clamp(eyeP.y, cb.minY, cb.maxY);
            double ddz = eyeP.z - MathHelper.clamp(eyeP.z, cb.minZ, cb.maxZ);
            double reach = Math.min(c.radius, p.getEntityInteractionRange());
            if (ddx * ddx + ddy * ddy + ddz * ddz > reach * reach) return;
            target = ce;
            aimed = true;
        }

        long now = System.currentTimeMillis();
        if (now < nextAt || !aimed) return;
        if (c.respectCooldown && p.getAttackCooldownProgress(0f) < 0.99f) return;

        // критические удары: прыгнуть и ударить на спуске
        if (c.crit) {
            boolean falling = !p.isOnGround() && p.getVelocity().y < -0.05 && !p.isTouchingWater() && !p.isClimbing();
            if (p.isOnGround()) {
                mc.options.jumpKey.setPressed(true);
                jumpRelease = true;
                return;
            }
            if (!falling) return;
        }

        // щит опускается ровно в момент удара (если Auto Shield включён и это разрешено)
        if (shieldUp && (!ConfigManager.get().shield.lowerOnAutoAttack || !AutoShield.lowerForAction(mc, p))) return;

        mc.interactionManager.attackEntity(p, target);
        p.swingHand(Hand.MAIN_HAND);
        Stats.hits++;
        nextAt = now + c.intervalMs;
        RotationController.trigger();
    }

    private boolean switchToWeapon(ClientPlayerEntity p) {
        PlayerInventory inv = p.getInventory();
        int best = -1, bestScore = -1;
        for (int i = 0; i < 9; i++) {
            ItemStack s = inv.getStack(i);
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
    private boolean aimAt(ClientPlayerEntity p, Entity t, float speed) {
        Vec3d eye = p.getEyePos();
        Vec3d to = sightPoint != null ? sightPoint : t.getBoundingBox().getCenter();
        double dx = to.x - eye.x, dy = to.y - eye.y, dz = to.z - eye.z;
        double h = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float) (MathHelper.atan2(dz, dx) * 180.0 / Math.PI) - 90f;
        float pitch = (float) -(MathHelper.atan2(dy, h) * 180.0 / Math.PI);
        float dyaw = MathHelper.wrapDegrees(yaw - p.getYaw());
        float dpitch = pitch - p.getPitch();
        float sy = MathHelper.clamp(dyaw, -speed, speed);
        float sp = MathHelper.clamp(dpitch, -speed, speed);
        p.setYaw(p.getYaw() + sy);
        p.setPitch(MathHelper.clamp(p.getPitch() + sp, -90f, 90f));
        return Math.abs(dyaw - sy) < 8f && Math.abs(dpitch - sp) < 8f;
    }

    private Entity findTarget(MinecraftClient mc, ClientPlayerEntity p, AttackCfg c) {
        // Сервер засчитывает удар только в пределах дальности взаимодействия (обычно 3 блока) — до хитбокса, а не до центра.
        double reach = Math.min(c.radius, p.getEntityInteractionRange());
        double maxSq = reach * reach;
        Vec3d eye = p.getEyePos();
        boolean lowHp = "LOWEST_HEALTH".equals(c.priority);
        Entity best = null;
        Vec3d bestPoint = null;
        double bestScore = Double.MAX_VALUE;
        for (Entity e : mc.world.getEntities()) {
            if (e == p || !e.isAlive() || !e.isAttackable()) continue;
            if (e instanceof LivingEntity le && le.isDead()) continue;
            Box b = e.getBoundingBox();
            double dx = eye.x - MathHelper.clamp(eye.x, b.minX, b.maxX);
            double dy = eye.y - MathHelper.clamp(eye.y, b.minY, b.maxY);
            double dz = eye.z - MathHelper.clamp(eye.z, b.minZ, b.maxZ);
            double d = dx * dx + dy * dy + dz * dz;
            if (d > maxSq) continue;
            if (!TargetFilter.allowed(e, c)) continue;
            Vec3d point = null;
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
    private static Vec3d visiblePoint(MinecraftClient mc, ClientPlayerEntity p, Entity e, Vec3d eye) {
        Box b = e.getBoundingBox();
        Vec3d center = b.getCenter();
        Vec3d near = new Vec3d(
                MathHelper.clamp(eye.x, b.minX, b.maxX),
                MathHelper.clamp(eye.y, b.minY, b.maxY),
                MathHelper.clamp(eye.z, b.minZ, b.maxZ));
        // чуть вглубь хитбокса, чтобы луч не упирался в ребро соседнего блока
        Vec3d nearIn = near.add(center.subtract(near).multiply(0.15));
        Vec3d[] pts = {
                nearIn,
                center,
                new Vec3d(center.x, b.minY + 0.1, center.z),   // ноги
                new Vec3d(center.x, b.maxY - 0.1, center.z),   // голова
                e.getEyePos()
        };
        for (Vec3d pt : pts) {
            RaycastContext ctx = new RaycastContext(eye, pt, RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, p);
            if (mc.world.raycast(ctx).getType() == HitResult.Type.MISS) return pt;
        }
        return null;
    }
}
