package dev.nodevin.tweaks.modules;

import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

/** Только отображение: рисуется в util/Hud. */
public final class TargetHud extends Module {
    public TargetHud() {
        super("targethud", "Target HUD", "Здоровье и дистанция цели", new ItemStack(Items.NAME_TAG));
    }

    @Override
    public void tick(MinecraftClient mc) {}
}
