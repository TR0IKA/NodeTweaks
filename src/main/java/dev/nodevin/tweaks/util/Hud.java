package dev.nodevin.tweaks.util;

import dev.nodevin.tweaks.util.I18n;
import dev.nodevin.tweaks.NodeTweaks;
import dev.nodevin.tweaks.combat.RotationController;
import dev.nodevin.tweaks.combat.SmoothAim;
import dev.nodevin.tweaks.config.ConfigManager;
import dev.nodevin.tweaks.modules.AimAssist;
import dev.nodevin.tweaks.modules.Module;
import dev.nodevin.tweaks.modules.ModuleManager;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import java.util.ArrayList;
import java.util.List;

/** Плашки на экране: список модулей, Info HUD, Armor HUD, Target HUD. У всего есть подложка, чтобы текст читался на любом фоне. */
public final class Hud {
    private static final int BACK = 0x88000000;

    private Hud() {}

    public static void register() {
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath(NodeTweaks.MOD_ID, "active_modules"), (ctx, tick) -> render(ctx));
    }

    private static void render(GuiGraphicsExtractor g) {
        Minecraft mc = Minecraft.getInstance();
        SmoothAim.frame();
        RotationController.frame();
        if (mc.gui.hud.isHidden() || mc.player == null) return;
        int w = mc.getWindow().getGuiScaledWidth(), h = mc.getWindow().getGuiScaledHeight();

        // список модулей
        var cfg = ConfigManager.get();
        List<String> lines = new ArrayList<>();
        if (cfg.hud) for (Module m : ModuleManager.all()) if (m.isEnabled()) lines.add(m.name);
        int corner = cfg.hudCorner;
        int listH = lines.isEmpty() ? 0 : (lines.size() + 1) * 10 + 2;
        boolean right = corner == 1 || corner == 3, bottom = corner >= 2;
        if (!lines.isEmpty()) {
            int y = bottom ? h - listH - 4 : 4;
            line(g, mc, "NodeTweaks", right, w, y, 0xFFFF6B70);
            y += 10;
            for (String l : lines) {
                line(g, mc, l, right, w, y, 0xFFFFFFFF);
                y += 10;
            }
        }
        info(g, mc, !right && !bottom ? listH + 4 : 0);
        armor(g, mc, w, h, right ? (bottom ? 0 : listH + 4) : 0, right && bottom ? listH + 8 : 0);
        target(g, mc, w, h);
        if (on("aimassist") && !AimAssist.status.isEmpty()) center(g, mc, AimAssist.status, w, h / 2 + 30, 0xFFFFD866);
    }

    private static boolean on(String id) {
        Module m = ModuleManager.get(id);
        return m != null && m.isEnabled();
    }

    private static void info(GuiGraphicsExtractor g, Minecraft mc, int skip) {
        if (!on("infohud")) return;
        var p = mc.player;
        String dir = switch (p.getDirection()) {
            case NORTH -> I18n.t("север (-Z)");
            case SOUTH -> I18n.t("юг (+Z)");
            case WEST -> I18n.t("запад (-X)");
            default -> I18n.t("восток (+X)");
        };
        int y = 4 + skip;
        line(g, mc, "FPS: " + mc.getFps(), false, 0, y, 0xFFFFFFFF);
        line(g, mc, "XYZ: " + p.getBlockX() + " " + p.getBlockY() + " " + p.getBlockZ(), false, 0, y + 10, 0xFFFFFFFF);
        line(g, mc, I18n.t("Смотрите: ") + dir, false, 0, y + 20, 0xFFFFFFFF);
    }

    private static void armor(GuiGraphicsExtractor g, Minecraft mc, int w, int h, int topSkip, int bottomSkip) {
        if (!on("armorhud")) return;
        EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET, EquipmentSlot.MAINHAND};
        int shown = 0;
        for (var sl : slots) {
            var st = mc.player.getItemBySlot(sl);
            if (!st.isEmpty() && st.isDamageableItem()) shown++;
        }
        if (shown == 0) return;
        int y = h / 2 - shown * 9;
        y = Math.max(y, 4 + topSkip);
        y = Math.min(y, h - shown * 18 - 4 - bottomSkip);
        for (var sl : slots) {
            var st = mc.player.getItemBySlot(sl);
            if (st.isEmpty() || !st.isDamageableItem()) continue;
            int pct = Math.round(100f * (st.getMaxDamage() - st.getDamageValue()) / st.getMaxDamage());
            String t = pct + "%";
            int tw = mc.font.width(t);
            int x = w - 4 - 18 - tw - 4;
            g.fill(x - 2, y - 1, w - 2, y + 17, BACK);
            g.item(st, x, y);
            g.text(mc.font, t, x + 18, y + 4, pct < 15 ? 0xFFFF6B6B : 0xFFFFFFFF, true);
            y += 18;
        }
    }

    private static void target(GuiGraphicsExtractor g, Minecraft mc, int w, int h) {
        if (!on("targethud") || !(mc.crosshairPickEntity instanceof LivingEntity t) || !t.isAlive()) return;
        String s = t.getName().getString() + "  " + String.format("%.1f", t.getHealth()) + " / "
                + String.format("%.0f", t.getMaxHealth()) + "  ·  " + String.format("%.1f", mc.player.distanceTo(t)) + I18n.t(" бл.");
        center(g, mc, s, w, h / 2 + 16, 0xFFFFFFFF);
    }

    private static void center(GuiGraphicsExtractor g, Minecraft mc, String s, int w, int y, int color) {
        String t = mc.font.plainSubstrByWidth(s, w - 16);
        int x = (w - mc.font.width(t)) / 2;
        g.fill(x - 3, y - 2, x + mc.font.width(t) + 3, y + 10, BACK);
        g.text(mc.font, t, x, y, color, true);
    }

    private static void line(GuiGraphicsExtractor g, Minecraft mc, String s, boolean right, int w, int y, int color) {
        int tw = mc.font.width(s);
        int x = right ? w - tw - 4 : 4;
        g.fill(x - 2, y - 1, x + tw + 2, y + 9, BACK);
        g.text(mc.font, s, x, y, color, true);
    }
}
