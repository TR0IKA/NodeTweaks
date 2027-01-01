package dev.nodevin.tweaks.util;

import dev.nodevin.tweaks.util.I18n;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import dev.nodevin.tweaks.config.ConfigManager;

public final class Notify {
    private Notify() {}

    public static void toggled(String name, boolean on) {
        if (!ConfigManager.get().notifications) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        mc.player.displayClientMessage(Component.literal("[NodeTweaks] ").withStyle(ChatFormatting.RED)
                .append(Component.literal(name + ": ").withStyle(ChatFormatting.WHITE))
                .append(Component.literal(on ? I18n.t("ВКЛ") : I18n.t("ВЫКЛ")).withStyle(on ? ChatFormatting.GREEN : ChatFormatting.GRAY)), true);
    }

    public static void info(String msg) {
        Stats.log(msg);
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        mc.player.displayClientMessage(Component.literal("[NodeTweaks] ").withStyle(ChatFormatting.RED)
                .append(Component.literal(msg).withStyle(ChatFormatting.WHITE)), true);
    }
}
