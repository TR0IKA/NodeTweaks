package dev.nodevin.tweaks.combat;

import dev.nodevin.tweaks.config.ConfigManager;
import dev.nodevin.tweaks.config.Settings.RotationCfg;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.util.math.MathHelper;

import java.util.Random;

/**
 * Плавный поворот камеры при ударе. Контроллер помнит, сколько градусов он сам «добавил» к взгляду,
 * и возвращает только это количество — поэтому ручное управление игрока не ломается.
 */
public final class RotationController {
    private enum Phase { IDLE, OUT, BACK }

    private static final Random RNG = new Random();
    private static Phase phase = Phase.IDLE;
    private static float goalYaw, goalPitch;
    private static float appYaw, appPitch;
    private static String cachedDir;
    private static float cachedAngle = -1;

    private RotationController() {}

    public static boolean isActive() {
        return phase != Phase.IDLE;
    }

    public static void reseed() {
        cachedDir = null;
        cachedAngle = -1;
    }

    public static void trigger() {
        RotationCfg r = ConfigManager.get().attack.rotation;
        if (!r.enabled || phase != Phase.IDLE) return;
        String dir;
        float angle;
        if ("RANDOM".equals(r.mode)) {
            if (r.regenerate || cachedDir == null) {
                cachedDir = r.randomDirection ? new String[]{"LEFT", "RIGHT", "UP", "DOWN"}[RNG.nextInt(4)] : r.direction;
                float lo = Math.min(r.minAngle, r.maxAngle), hi = Math.max(r.minAngle, r.maxAngle);
                cachedAngle = lo + RNG.nextFloat() * (hi - lo);
            }
            dir = cachedDir;
            angle = cachedAngle;
        } else {
            dir = r.direction;
            angle = r.angle;
        }
        goalYaw = 0;
        goalPitch = 0;
        switch (dir) {
            case "LEFT" -> goalYaw = -angle;
            case "RIGHT" -> goalYaw = angle;
            case "UP" -> goalPitch = -angle;
            default -> goalPitch = angle;
        }
        phase = Phase.OUT;
    }

    /** Модуль выключен: вернуть камеру назад (даже если «возврат» отключён). */
    public static void release() {
        if (Math.abs(appYaw) > 0.01f || Math.abs(appPitch) > 0.01f) phase = Phase.BACK;
        else {
            phase = Phase.IDLE;
            appYaw = appPitch = 0;
        }
    }

    public static void tick(MinecraftClient mc) {
        if (phase == Phase.IDLE) return;
        ClientPlayerEntity p = mc.player;
        if (p == null) {
            phase = Phase.IDLE;
            appYaw = appPitch = 0;
            return;
        }
        RotationCfg r = ConfigManager.get().attack.rotation;
        if (phase == Phase.OUT && !r.enabled) release();

        if (phase == Phase.OUT) {
            step(p, goalYaw, goalPitch, r.speed);
            if (Math.abs(goalYaw - appYaw) < 0.01f && Math.abs(goalPitch - appPitch) < 0.01f) {
                if (r.returnEnabled) phase = Phase.BACK;
                else {
                    phase = Phase.IDLE;
                    appYaw = appPitch = 0; // камера остаётся повёрнутой — это выбор пользователя
                }
            }
        } else {
            step(p, 0, 0, r.returnSpeed);
            if (Math.abs(appYaw) < 0.01f && Math.abs(appPitch) < 0.01f) {
                phase = Phase.IDLE;
                appYaw = appPitch = 0;
            }
        }
    }

    private static void step(ClientPlayerEntity p, float toYaw, float toPitch, float speed) {
        float dy = toYaw - appYaw, dp = toPitch - appPitch;
        float dist = (float) Math.sqrt(dy * dy + dp * dp);
        if (dist < 0.0001f) return;
        float k = dist <= speed ? 1f : speed / dist;
        float sy = dy * k, sp = dp * k;
        p.setYaw(p.getYaw() + sy);
        float oldP = p.getPitch();
        float newP = MathHelper.clamp(oldP + sp, -90f, 90f);
        p.setPitch(newP);
        appYaw += sy;
        appPitch += newP - oldP;
        if (Math.abs(newP - oldP) < Math.abs(sp) - 0.001f) {
            // упёрлись в вертикальный предел — считаем цель достигнутой по этой оси
            goalPitch = appPitch;
        }
    }
}
