package dev.nodevin.tweaks.combat;

import dev.nodevin.tweaks.config.ConfigManager;
import dev.nodevin.tweaks.modules.ModuleManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Плавное наведение: цель задаётся по тикам, а камера двигается каждый кадр (как мышью), поэтому не дёргается. */
public final class SmoothAim {
    private static Entity target;
    private static Vec3 offset;
    private static float maxSpeed;
    private static long setAt, lastFrame, blockedUntil;
    private static int stuck;

    private SmoothAim() {}

    /** speed — предел скорости поворота, градусов в секунду. Вызывать каждый тик, пока нужно наводиться. */
    public static void set(Entity e, Vec3 point, float speed) {
        if (System.currentTimeMillis() < blockedUntil) return; // перед этим камера не слушалась (например, Freelook)
        target = e;
        offset = new Vec3(point.x - e.getX(), point.y - e.getY(), point.z - e.getZ());
        maxSpeed = speed;
        setAt = System.currentTimeMillis();
        if (System.nanoTime() - lastFrame > 200_000_000L) frame(); // HUD не рисуется (F1) — двигаем из тика
    }

    public static boolean near(LocalPlayer p, Vec3 point, float degrees) {
        float[] d = delta(p, point);
        return Math.abs(d[0]) < degrees && Math.abs(d[1]) < degrees;
    }

    private static float[] delta(LocalPlayer p, Vec3 to) {
        Vec3 eye = p.getEyePosition();
        double dx = to.x - eye.x, dy = to.y - eye.y, dz = to.z - eye.z;
        double h = Math.sqrt(dx * dx + dz * dz);
        float yaw = (float) (Mth.atan2(dz, dx) * 180.0 / Math.PI) - 90f;
        float pitch = (float) -(Mth.atan2(dy, h) * 180.0 / Math.PI);
        return new float[]{Mth.wrapDegrees(yaw - p.getYRot()), pitch - p.getXRot()};
    }

    public static void clear() {
        target = null;
    }

    /** Вызывается каждый кадр из HUD. */
    public static void frame() {
        long now = System.nanoTime();
        float dt = Math.min(0.05f, (now - lastFrame) / 1_000_000_000f);
        lastFrame = now;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (target == null) return;
        if (p == null || !target.isAlive() || System.currentTimeMillis() - setAt > 150 || !ModuleManager.screenOk(mc)) {
            target = null;
            return;
        }
        float[] d = delta(p, new Vec3(target.getX() + offset.x, target.getY() + offset.y, target.getZ() + offset.z));
        float k = 1f - (float) Math.exp(-dt * ConfigManager.get().tweaks.aimSmooth * 2f);
        float sy = d[0] * k, sp = d[1] * k;
        float len = (float) Math.sqrt(sy * sy + sp * sp), max = maxSpeed * dt;
        if (len > max && len > 0) {
            sy *= max / len;
            sp *= max / len;
        }
        // changeLookDirection умножает значения на 0.15 — так же поворачивает камеру мышь
        float oy = p.getYRot(), op = p.getXRot();
        p.turn(sy / 0.15, sp / 0.15);
        // если взгляд игрока не двигается (Freelook перехватывает поворот), не крутим камеру бесконечно
        if (Math.abs(p.getYRot() - oy) < 0.0001f && Math.abs(p.getXRot() - op) < 0.0001f && Math.max(Math.abs(sy), Math.abs(sp)) > 0.01f) {
            if (++stuck >= 3) {
                target = null;
                stuck = 0;
                blockedUntil = System.currentTimeMillis() + 3000;
            }
        } else stuck = 0;
    }
}
