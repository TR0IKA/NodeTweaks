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
        if (!ConfigManager.get().hud || mc.options.hudHidden || mc.player == null) return;
        drawStudio(g, mc);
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
        Module m = ModuleManager.get("antiafk");
        var sc = ConfigManager.get().studio;
        if (m == null || !m.isEnabled() || !sc.overlay) return;
        int[] sz = dev.nodevin.afk.util.StudioRenderer.size(sc, false);
        int w = mc.getWindow().getScaledWidth(), h = mc.getWindow().getScaledHeight();
        int x = 4 + (w - sz[0] - 8) * sc.posX / 100;
        int y = 4 + (h - sz[1] - 8) * sc.posY / 100;
        dev.nodevin.afk.util.StudioRenderer.draw(g, mc.textRenderer, sc, x, y, false);
    }

    private static void draw(DrawContext g, MinecraftClient mc, String s, boolean right, int w, int y, int color) {
        int x = right ? w - mc.textRenderer.getWidth(s) - 4 : 4;
        g.drawText(mc.textRenderer, s, x, y, color, true);
    }
}
