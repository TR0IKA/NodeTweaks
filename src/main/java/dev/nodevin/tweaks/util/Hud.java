package dev.nodevin.tweaks.util;

import dev.nodevin.tweaks.NodeTweaks;
import dev.nodevin.tweaks.config.ConfigManager;
import dev.nodevin.tweaks.modules.Module;
import dev.nodevin.tweaks.modules.ModuleManager;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

/** Небольшая плашка со списком включённых модулей. */
public final class Hud {
    private Hud() {}

    public static void register() {
        HudElementRegistry.addLast(Identifier.of(NodeTweaks.MOD_ID, "active_modules"), (ctx, tick) -> render(ctx));
    }

    private static void render(DrawContext g) {
        MinecraftClient mc = MinecraftClient.getInstance();
        dev.nodevin.tweaks.combat.SmoothAim.frame();
        dev.nodevin.tweaks.combat.RotationController.frame();
        if (mc.options.hudHidden || mc.player == null) return;
        info(g, mc);
        target(g, mc);
        armor(g, mc);
        if (on("aimassist") && !dev.nodevin.tweaks.modules.AimAssist.status.isEmpty())
            g.drawText(mc.textRenderer, dev.nodevin.tweaks.modules.AimAssist.status,
                    (mc.getWindow().getScaledWidth() - mc.textRenderer.getWidth(dev.nodevin.tweaks.modules.AimAssist.status)) / 2,
                    mc.getWindow().getScaledHeight() / 2 + 28, 0xFFFFD866, true);
        if (!ConfigManager.get().hud) return;
        List<String> lines = new ArrayList<>();
        for (Module m : ModuleManager.all()) if (m.isEnabled()) lines.add(m.name);
        if (lines.isEmpty()) return;
        int corner = ConfigManager.get().hudCorner;
        int w = mc.getWindow().getScaledWidth(), h = mc.getWindow().getScaledHeight();
        int lh = 10, total = (lines.size() + 1) * lh;
        int y = corner >= 2 ? h - total - 4 : 4;
        boolean right = corner == 1 || corner == 3;
        draw(g, mc, "NodeTweaks", right, w, y, 0xFFE5484D);
        y += lh;
        for (String l : lines) {
            draw(g, mc, l, right, w, y, 0xFFFFFFFF);
            y += lh;
        }
    }

    private static boolean on(String id) {
        Module m = ModuleManager.get(id);
        return m != null && m.isEnabled();
    }

    private static void info(DrawContext g, MinecraftClient mc) {
        if (!on("infohud")) return;
        var p = mc.player;
        String dir = switch (p.getHorizontalFacing()) {
            case NORTH -> "север (-Z)";
            case SOUTH -> "юг (+Z)";
            case WEST -> "запад (-X)";
            default -> "восток (+X)";
        };
        int y = ConfigManager.get().hud && ConfigManager.get().hudCorner == 0 ? mc.getWindow().getScaledHeight() / 2 : 4;
        draw(g, mc, "FPS: " + mc.getCurrentFps(), false, 0, y, 0xFFFFFFFF);
        draw(g, mc, "XYZ: " + p.getBlockX() + " " + p.getBlockY() + " " + p.getBlockZ(), false, 0, y + 10, 0xFFFFFFFF);
        draw(g, mc, "Смотрите: " + dir, false, 0, y + 20, 0xFFFFFFFF);
    }

    private static void armor(DrawContext g, MinecraftClient mc) {
        if (!on("armorhud")) return;
        net.minecraft.entity.EquipmentSlot[] slots = {net.minecraft.entity.EquipmentSlot.HEAD, net.minecraft.entity.EquipmentSlot.CHEST,
                net.minecraft.entity.EquipmentSlot.LEGS, net.minecraft.entity.EquipmentSlot.FEET, net.minecraft.entity.EquipmentSlot.MAINHAND};
        int x = mc.getWindow().getScaledWidth() - 56, y = mc.getWindow().getScaledHeight() / 2 - 45;
        for (var sl : slots) {
            var st = mc.player.getEquippedStack(sl);
            if (st.isEmpty() || !st.isDamageable()) continue;
            int left = st.getMaxDamage() - st.getDamage();
            int pct = Math.round(100f * left / st.getMaxDamage());
            g.drawItem(st, x, y);
            g.drawText(mc.textRenderer, pct + "%", x + 18, y + 4, pct < 15 ? 0xFFFF5555 : 0xFFFFFFFF, true);
            y += 18;
        }
    }

    private static void target(DrawContext g, MinecraftClient mc) {
        if (!on("targethud") || !(mc.targetedEntity instanceof net.minecraft.entity.LivingEntity t) || !t.isAlive()) return;
        String s = t.getName().getString() + "  " + String.format("%.1f", t.getHealth()) + " / "
                + String.format("%.0f", t.getMaxHealth()) + "  ·  " + String.format("%.1f", mc.player.distanceTo(t)) + " бл.";
        int x = (mc.getWindow().getScaledWidth() - mc.textRenderer.getWidth(s)) / 2;
        g.drawText(mc.textRenderer, s, x, mc.getWindow().getScaledHeight() / 2 + 14, 0xFFFFFFFF, true);
    }

    private static void draw(DrawContext g, MinecraftClient mc, String s, boolean right, int w, int y, int color) {
        int x = right ? w - mc.textRenderer.getWidth(s) - 4 : 4;
        g.drawText(mc.textRenderer, s, x, y, color, true);
    }
}
