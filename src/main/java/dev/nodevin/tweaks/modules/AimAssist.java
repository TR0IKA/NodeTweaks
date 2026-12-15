package dev.nodevin.tweaks.modules;

import dev.nodevin.tweaks.util.I18n;
import dev.nodevin.tweaks.combat.SmoothAim;
import dev.nodevin.tweaks.combat.TargetFilter;
import dev.nodevin.tweaks.config.ConfigManager;
import dev.nodevin.tweaks.config.Settings.AttackCfg;
import dev.nodevin.tweaks.config.Settings.TweakCfg;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.passive.TameableEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.math.Vec3d;

import java.util.Locale;

/** Плавно доворачивает камеру к ближайшей цели, пока вы атакуете (или всегда — по настройке). */
public final class AimAssist extends Module {
    /** Для индикатора на экране: пусто — модуль сейчас не работает. */
    public static String status = "";
    private static int ticks, lastAttack = -1000;
    private Entity current;
    private int activeUntil;

    public AimAssist() {
        super("aimassist", "Aim Assist", "Плавно доворачивает камеру при атаке", new ItemStack(Items.SPYGLASS));
    }

    public static void onAttack() {
        lastAttack = ticks;
    }

    @Override
    protected void onDisable() {
        current = null;
        status = "";
    }

    @Override
    public void tick(MinecraftClient mc) {
        ticks++;
        ClientPlayerEntity p = mc.player;
        TweakCfg t = ConfigManager.get().tweaks;
        status = "";
        if (p == null || !p.isAlive() || p.isSpectator() || !ModuleManager.screenOk(mc) || UseCoordinator.isBusy()) {
            current = null;
            return;
        }
        // автоатака со своим наведением главнее
        Module aa = ModuleManager.get("autoattack");
        if (aa != null && aa.isEnabled() && ConfigManager.get().attack.aim) return;
        if (!t.aimOnAttack) activeUntil = ticks + 1;
        else if (mc.options.attackKey.isPressed() || p.handSwinging || ticks - lastAttack < 5) activeUntil = ticks + 15;
        if (ticks > activeUntil) {
            current = null;
            return;
        }
        if (current == null || !valid(p, current, t)) current = find(mc, p, t);
        if (current == null) {
            status = I18n.t("Aim: нет цели");
            return;
        }
        if (dev.nodevin.tweaks.combat.RotationController.isActive()) return;
        status = "Aim: " + current.getName().getString();
        SmoothAim.set(current, current.getBoundingBox().getCenter(), t.aimSpeed);
    }

    private static Entity find(MinecraftClient mc, ClientPlayerEntity p, TweakCfg t) {
        Entity best = null;
        double bestAngle = Double.MAX_VALUE;
        Vec3d eye = p.getEyePos(), look = p.getRotationVec(1.0f);
        for (Entity e : mc.world.getEntities()) {
            if (!valid(p, e, t)) continue;
            double angle = Math.acos(Math.max(-1, Math.min(1, e.getBoundingBox().getCenter().subtract(eye).normalize().dotProduct(look))));
            if (angle < bestAngle) {
                best = e;
                bestAngle = angle;
            }
        }
        return best;
    }

    private static boolean valid(ClientPlayerEntity p, Entity e, TweakCfg t) {
        if (e == p || !e.isAlive() || !(e instanceof LivingEntity le) || le.isDead() || e instanceof ArmorStandEntity) return false;
        Vec3d to = e.getBoundingBox().getCenter().subtract(p.getEyePos());
        if (to.lengthSquared() > (double) t.aimRange * t.aimRange) return false;
        double cos = to.normalize().dotProduct(p.getRotationVec(1.0f));
        if (cos < Math.cos(Math.toRadians(t.aimFov / 2.0))) return false;
        AttackCfg a = ConfigManager.get().attack;
        if (e instanceof PlayerEntity pl) {
            if (!t.aimPlayers || a.friends.contains(pl.getName().getString().toLowerCase(Locale.ROOT))) return false;
        } else {
            if (e instanceof TameableEntity te && te.isTamed()) return false;
            if (!((t.aimMobs && TargetFilter.allowed(e, a)) || t.aimPassive)) return false;
        }
        return p.canSee(e);
    }
}
