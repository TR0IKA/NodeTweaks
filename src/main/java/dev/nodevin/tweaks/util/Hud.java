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
        if (mc.options.hudHidden || mc.player == null) return;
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

    private static void draw(DrawContext g, MinecraftClient mc, String s, boolean right, int w, int y, int color) {
        int x = right ? w - mc.textRenderer.getWidth(s) - 4 : 4;
        g.drawText(mc.textRenderer, s, x, y, color, true);
    }
}
