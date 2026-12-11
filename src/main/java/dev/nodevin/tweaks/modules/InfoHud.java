package dev.nodevin.tweaks.modules;

import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

/** Только отображение: рисуется в util/Hud. */
public final class InfoHud extends Module {
    public InfoHud() {
        super("infohud", "Info HUD", "FPS, координаты и направление на экране", new ItemStack(Items.COMPASS));
    }

    @Override
    public void tick(MinecraftClient mc) {}
}
