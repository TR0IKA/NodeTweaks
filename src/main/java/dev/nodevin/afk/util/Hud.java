package dev.nodevin.afk.util;

import dev.nodevin.afk.NodevinAFK;
import dev.nodevin.afk.config.ConfigManager;
import dev.nodevin.afk.modules.Module;
import dev.nodevin.afk.modules.ModuleManager;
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
        HudElementRegistry.addLast(Identifier.of(NodevinAFK.MOD_ID, "active_modules"), (ctx, tick) -> render(ctx));
    }

    private static void render(DrawContext g) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.options.hudHidden || mc.player == null) return;
        drawStudio(g, mc);
        if (!ConfigManager.get().hud) return;
        List<String> lines = new ArrayList<>();
        for (Module m : ModuleManager.all()) if (m.isEnabled()) lines.add(m.name);
        if (lines.isEmpty()) return;
        int corner = ConfigManager.get().hudCorner;
        int w = mc.getWindow().getScaledWidth(), h = mc.getWindow().getScaledHeight();
        int lh = 10, total = (lines.size() + 1) * lh;
        int y = corner >= 2 ? h - total - 4 : 4;
        boolean right = corner == 1 || corner == 3;
        draw(g, mc, "Nodevin AFK", right, w, y, 0xFFE5484D);
        y += lh;
        for (String l : lines) {
            draw(g, mc, l, right, w, y, 0xFFFFFFFF);
            y += lh;
        }
    }

    private static void drawStudio(DrawContext g, MinecraftClient mc) {
        var sc = ConfigManager.get().studio;
        if (!sc.overlay || OverlayInput.ownScreen(mc)) return;
        int[] o = OverlayInput.origin(mc, sc);
        int[] m = mc.currentScreen != null || sc.mobileTap ? OverlayInput.guiMouse(mc) : new int[]{-1, -1};
        dev.nodevin.afk.gui.WindowView.draw(g, mc.textRenderer, sc, o[0], o[1], m[0], m[1], null, false);
    }

    private static void draw(DrawContext g, MinecraftClient mc, String s, boolean right, int w, int y, int color) {
        int x = right ? w - mc.textRenderer.getWidth(s) - 4 : 4;
        g.drawText(mc.textRenderer, s, x, y, color, true);
    }
}
