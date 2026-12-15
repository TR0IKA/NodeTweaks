package dev.nodevin.tweaks.util;

import dev.nodevin.tweaks.util.I18n;
import dev.nodevin.tweaks.config.ConfigManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public final class Notify {
    private Notify() {}

    public static void toggled(String name, boolean on) {
        if (!ConfigManager.get().notifications) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        mc.player.sendMessage(Text.literal("[NodeTweaks] ").formatted(Formatting.RED)
                .append(Text.literal(name + ": ").formatted(Formatting.WHITE))
                .append(Text.literal(on ? I18n.t("ВКЛ") : I18n.t("ВЫКЛ")).formatted(on ? Formatting.GREEN : Formatting.GRAY)), true);
    }

    public static void info(String msg) {
        Stats.log(msg);
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        mc.player.sendMessage(Text.literal("[NodeTweaks] ").formatted(Formatting.RED)
                .append(Text.literal(msg).formatted(Formatting.WHITE)), true);
    }
}
